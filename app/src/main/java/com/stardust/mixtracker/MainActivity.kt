package com.stardust.mixtracker

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.stardust.mixtracker.data.ConcreteBatch
import com.stardust.mixtracker.databinding.ActivityMainBinding
import com.stardust.mixtracker.notification.NotificationHelper
import com.stardust.mixtracker.ui.AddEditBatchBottomSheet
import com.stardust.mixtracker.ui.BatchFilter
import com.stardust.mixtracker.ui.ConcreteBatchAdapter
import com.stardust.mixtracker.ui.MainUiState
import com.stardust.mixtracker.ui.MainViewModel
import com.stardust.mixtracker.ui.about.AboutActivity
import com.stardust.mixtracker.ui.settings.SettingsActivity
import com.stardust.mixtracker.util.DateUtils
import com.google.android.material.tabs.TabLayout
import dev.oneuiproject.oneui.delegates.AppBarAwareYTranslator
import dev.oneuiproject.oneui.delegates.ViewYTranslator
import dev.oneuiproject.oneui.layout.ToolbarLayout
import dev.oneuiproject.oneui.recyclerview.ktx.enableCoreSeslFeatures
import dev.oneuiproject.oneui.recyclerview.ktx.hideSoftInputOnScroll
import dev.oneuiproject.oneui.widget.SemToast
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : AppCompatActivity(), ViewYTranslator by AppBarAwareYTranslator() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var adapter: ConcreteBatchAdapter
    private var calculatorVisible = false
    private var pendingHighlightBatchId: Long? = null

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            SemToast.makeText(
                this,
                R.string.notif_permission_denied,
                SemToast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        calculatorVisible = savedInstanceState?.getBoolean(STATE_CALCULATOR_VISIBLE, false) ?: false
        pendingHighlightBatchId = savedInstanceState?.getLong(STATE_PENDING_HIGHLIGHT_ID, 0L)
            ?.takeIf { it != 0L }

        setupToolbar()
        setupSectionTabs()
        setupFilterTabs()
        setupRecyclerView()
        setupEmptyStateTranslation()
        setupFab()
        observeUiState()
        requestNotificationPermissionIfNeeded()
        handleHighlightIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_CALCULATOR_VISIBLE, calculatorVisible)
        pendingHighlightBatchId?.let { outState.putLong(STATE_PENDING_HIGHLIGHT_ID, it) }
    }

    override fun onResume() {
        super.onResume()
        // The TODAY/UPCOMING filters are derived from the current date, so refresh it in case the
        // app stayed open across midnight.
        viewModel.refreshDate()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleHighlightIntent(intent)
    }

    private fun setupToolbar() {
        binding.toolbarLayout.setTitle(getString(R.string.app_name))
        binding.toolbarLayout.setSubtitle(getString(R.string.app_subtitle_empty))
    }

    private fun setupSectionTabs() {
        val tabLayout = binding.sectionTabs
        tabLayout.seslSetSubTabStyle()
        tabLayout.addTab(tabLayout.newTab().setText(R.string.section_samples))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.section_calculator))
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                showSection(tab.position == 1)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        if (calculatorVisible) {
            tabLayout.getTabAt(1)?.select()
            showSection(true)
        }
    }

    private fun showSection(calculator: Boolean) {
        calculatorVisible = calculator
        if (calculator && binding.toolbarLayout.isSearchMode) {
            // The calculator has nothing to search, so leave search mode rather than leaving an
            // empty search field over it.
            binding.toolbarLayout.endSearchMode()
        }
        binding.samplesContainer.isVisible = !calculator
        binding.dateCalculator.isVisible = calculator
        binding.fabAddBatch.isVisible = !calculator
        invalidateOptionsMenu()
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.menu_search)?.isVisible = !calculatorVisible
        return super.onPrepareOptionsMenu(menu)
    }

    private fun setupFilterTabs() {
        val tabLayout = binding.filterTabs
        tabLayout.seslSetSubTabStyle()
        val tabs = listOf(
            BatchFilter.ALL to R.string.filter_all,
            BatchFilter.TODAY to R.string.filter_today,
            BatchFilter.UPCOMING to R.string.filter_upcoming,
            BatchFilter.COMPLETED to R.string.filter_completed
        )
        tabs.forEach { (filter, labelRes) ->
            tabLayout.addTab(tabLayout.newTab().setText(labelRes).setTag(filter))
        }
        val activeFilterIndex = tabs.indexOfFirst { it.first == viewModel.uiState.value.filter }
            .coerceAtLeast(0)
        if (activeFilterIndex > 0) {
            tabLayout.getTabAt(activeFilterIndex)?.select()
        }
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val filter = tab.tag as? BatchFilter ?: BatchFilter.ALL
                viewModel.setFilter(filter)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun setupRecyclerView() {
        adapter = ConcreteBatchAdapter(
            onEdit = { batch -> openAddEditSheet(batch) },
            onShare = { batch -> shareBatch(batch) },
            onDelete = { batch -> confirmDeleteBatch(batch) }
        )
        binding.batchesRecycler.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
            enableCoreSeslFeatures(fastScrollerEnabled = false)
            hideSoftInputOnScroll()
            // The library FAB hides itself while the list scrolls down and comes back on scroll
            // up, so the activity no longer keeps its own offset listener.
            binding.fabAddBatch.hideOnScroll(this)
        }
    }

    private fun setupEmptyStateTranslation() {
        // Nested scrolling is turned on here rather than with android:nestedScrollingEnabled in the
        // layout: the framework applies that attribute from the View constructor, before
        // NestedScrollView has created its nested-scrolling child helper, which crashes at inflation.
        binding.nsvEmptyState.isNestedScrollingEnabled = true
        // The library's translator keeps the empty state centred while the header collapses, and
        // it unregisters itself with the activity lifecycle instead of leaking an offset listener.
        binding.emptyStateContainer.translateYWithAppBar(binding.toolbarLayout.appBarLayout, this)
    }

    private fun setupFab() {
        binding.fabAddBatch.setOnClickListener {
            openAddEditSheet(null)
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    private fun renderState(state: MainUiState) {
        adapter.show56Day = state.enable56Day
        adapter.currentDate = state.currentDate
        adapter.submitList(state.batches)

        val subtitle = when {
            state.totalCount == 0 -> getString(R.string.app_subtitle_empty)
            state.dueSoonCount > 0 -> getString(R.string.app_subtitle_count, state.totalCount, state.dueSoonCount)
            else -> getString(R.string.app_subtitle_all_clear, state.totalCount)
        }
        binding.toolbarLayout.setSubtitle(subtitle)

        val isEmpty = state.batches.isEmpty()
        binding.nsvEmptyState.isVisible = isEmpty
        binding.batchesRecycler.isVisible = !isEmpty
        if (isEmpty) {
            if (state.totalCount == 0) {
                binding.emptyTitle.setText(R.string.empty_title)
                binding.emptySubtitle.setText(R.string.empty_subtitle)
            } else {
                binding.emptyTitle.setText(R.string.empty_filtered_title)
                binding.emptySubtitle.setText(R.string.empty_filtered_subtitle)
            }
            // A list with nothing to scroll cannot bring the FAB back on its own.
            if (!calculatorVisible) {
                binding.fabAddBatch.show()
            }
        }
        openPendingBatch()
    }

    private fun handleHighlightIntent(intent: Intent?) {
        val source = intent ?: return
        val batchId = source.getLongExtra(EXTRA_HIGHLIGHT_BATCH_ID, 0L)
        if (batchId == 0L) return
        source.removeExtra(EXTRA_HIGHLIGHT_BATCH_ID)
        binding.sectionTabs.getTabAt(0)?.select()
        binding.filterTabs.getTabAt(0)?.select()
        if (binding.toolbarLayout.isSearchMode) {
            binding.toolbarLayout.endSearchMode()
        }
        viewModel.setFilter(BatchFilter.ALL)
        viewModel.setSearchQuery("")
        pendingHighlightBatchId = batchId
        openPendingBatch()
    }

    private fun openPendingBatch() {
        val batchId = pendingHighlightBatchId ?: return
        val index = adapter.currentList.indexOfFirst { it.id == batchId }
        if (index < 0) return
        pendingHighlightBatchId = null
        binding.batchesRecycler.scrollToPosition(index)
        openAddEditSheet(adapter.currentList[index])
    }

    private fun openAddEditSheet(batch: ConcreteBatch?) {
        if (supportFragmentManager.findFragmentByTag(AddEditBatchBottomSheet.TAG) != null) return
        // The sheet saves through the shared view model itself, so nothing to wire here.
        AddEditBatchBottomSheet.newInstance(batch)
            .show(supportFragmentManager, AddEditBatchBottomSheet.TAG)
    }

    private fun confirmDeleteBatch(batch: ConcreteBatch) {
        val label = batch.elementName.ifBlank {
            batch.projectName.ifBlank { getString(R.string.unnamed_batch) }
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_batch_title)
            .setMessage(getString(R.string.delete_batch_msg, label))
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewModel.deleteBatch(batch)
                SemToast.makeText(this, R.string.batch_deleted, SemToast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun shareBatch(batch: ConcreteBatch) {
        val pourDate = LocalDate.ofEpochDay(batch.castingDateEpochDay)
        val enable56 = viewModel.preferences.is56DayEnabled
        val mixLabel = batch.elementName.ifBlank { getString(R.string.unnamed_batch) }
        val projectLabel = batch.projectName.ifBlank { getString(R.string.no_project_label) }

        val shareText = buildString {
            appendLine(getString(R.string.share_header))
            appendLine("────────────────")
            appendLine(getString(R.string.share_mix_line, mixLabel))
            appendLine(getString(R.string.share_project_line, projectLabel))
            appendLine(getString(R.string.share_grade_line, batch.concreteGrade, batch.cubeCount))
            appendLine(getString(R.string.share_pour_line, DateUtils.formatArabicDate(pourDate)))
            appendLine()
            appendLine(getString(R.string.share_stage_line, 7, DateUtils.formatArabicDate(pourDate.plusDays(7))))
            appendLine(getString(R.string.share_stage_line, 28, DateUtils.formatArabicDate(pourDate.plusDays(28))))
            if (enable56) {
                appendLine(getString(R.string.share_stage_line, 56, DateUtils.formatArabicDate(pourDate.plusDays(56))))
            }
            if (batch.notes.isNotBlank()) {
                appendLine()
                appendLine(getString(R.string.share_notes_line, batch.notes))
            }
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_chooser)))
    }

    private fun startOneUiSearchMode() {
        binding.toolbarLayout.startSearchMode(
            object : ToolbarLayout.SearchModeListener {
                override fun onQueryTextSubmit(query: String?): Boolean {
                    viewModel.setSearchQuery(query.orEmpty())
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    viewModel.setSearchQuery(newText.orEmpty())
                    return true
                }

                override fun onSearchModeToggle(searchView: SearchView, isActive: Boolean) {
                    if (isActive) {
                        searchView.queryHint = getString(R.string.search_hint)
                        binding.fabAddBatch.hide()
                    } else {
                        viewModel.setSearchQuery("")
                        if (!calculatorVisible) {
                            binding.fabAddBatch.show()
                        }
                    }
                }
            }
        )
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            viewModel.preferences.areNotificationsEnabled &&
            !NotificationHelper.hasNotificationPermission(this)
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_search -> {
                startOneUiSearchMode()
                true
            }
            R.id.menu_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.menu_about -> {
                startActivity(Intent(this, AboutActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        const val EXTRA_HIGHLIGHT_BATCH_ID = "extra_highlight_batch_id"
        private const val STATE_CALCULATOR_VISIBLE = "state_calculator_visible"
        private const val STATE_PENDING_HIGHLIGHT_ID = "state_pending_highlight_id"
    }
}
