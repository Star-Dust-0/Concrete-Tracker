package com.stardust.mixtracker.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.picker.app.SeslDatePickerDialog
import com.stardust.mixtracker.R
import com.stardust.mixtracker.data.AppPreferences
import com.stardust.mixtracker.data.ConcreteBatch
import com.stardust.mixtracker.databinding.SheetAddEditBatchBinding
import com.stardust.mixtracker.util.DateUtils
import dev.oneuiproject.oneui.app.SemBottomSheetDialogFragment
import dev.oneuiproject.oneui.widget.SemToast
import java.time.LocalDate

/**
 * Add / edit sheet, built the way the One UI design library expects it:
 * [SemBottomSheetDialogFragment] supplies the sheet itself (expand behaviour, corners, blur,
 * tablet max width) and the theme supplies the library's enter / exit window animation, so this
 * class does not touch the dialog window at all.
 */
class AddEditBatchBottomSheet : SemBottomSheetDialogFragment(R.layout.sheet_add_edit_batch) {

    private var _binding: SheetAddEditBatchBinding? = null
    private val binding get() = _binding!!

    // Activity-scoped, so a configuration change keeps the same view model the sheet saves to.
    private val viewModel: MainViewModel by lazy {
        ViewModelProvider(requireActivity())[MainViewModel::class.java]
    }

    private var selectedDate: LocalDate = LocalDate.now()
    private var editingBatchId: Long = 0L
    private var createdAtMillis: Long = System.currentTimeMillis()
    private var enable56Day: Boolean = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = SheetAddEditBatchBinding.bind(view)

        // Set from code: the SESL NestedScrollView throws if this is applied from XML.
        binding.nsvSheet.isNestedScrollingEnabled = true

        val prefs = AppPreferences(requireContext())
        enable56Day = prefs.is56DayEnabled

        val grades = resources.getStringArray(R.array.concrete_grades)
        binding.spinnerGrade.adapter = ArrayAdapter(
            requireContext(),
            R.layout.spinner_item_oneui,
            grades
        ).apply {
            setDropDownViewResource(R.layout.spinner_dropdown_item_oneui)
        }

        val args = arguments
        editingBatchId = args?.getLong(ARG_ID, 0L) ?: 0L
        val isEdit = editingBatchId != 0L

        if (isEdit) {
            binding.tvSheetTitle.setText(R.string.sheet_edit_title)
            binding.etMixName.setText(args?.getString(ARG_ELEMENT, "").orEmpty())
            binding.etProjectName.setText(args?.getString(ARG_PROJECT, "").orEmpty())
            binding.etCubeCount.setText((args?.getInt(ARG_CUBES, 6) ?: 6).toString())
            binding.etNotes.setText(args?.getString(ARG_NOTES, "").orEmpty())
            selectedDate = LocalDate.ofEpochDay(
                args?.getLong(ARG_EPOCH_DAY, LocalDate.now().toEpochDay())
                    ?: LocalDate.now().toEpochDay()
            )
            createdAtMillis = args?.getLong(ARG_CREATED_AT, System.currentTimeMillis())
                ?: System.currentTimeMillis()
            val savedGrade = args?.getString(ARG_GRADE, prefs.defaultConcreteGrade)
                ?: prefs.defaultConcreteGrade
            val idx = grades.indexOf(savedGrade).takeIf { it >= 0 }
                ?: grades.indexOf("C30").coerceAtLeast(0)
            binding.spinnerGrade.setSelection(idx)
        } else {
            binding.tvSheetTitle.setText(R.string.sheet_add_title)
            val defaultIdx = grades.indexOf(prefs.defaultConcreteGrade).takeIf { it >= 0 } ?: 2
            binding.spinnerGrade.setSelection(defaultIdx)
            selectedDate = LocalDate.now()
        }

        // The date the user picked survives a configuration change.
        savedInstanceState?.getLong(STATE_EPOCH_DAY)?.let {
            if (it != 0L) selectedDate = LocalDate.ofEpochDay(it)
        }

        binding.preview56Container.isVisible = enable56Day
        binding.preview56Divider.isVisible = enable56Day
        updateDatePreview()

        binding.btnQuickToday.setOnClickListener {
            selectedDate = LocalDate.now()
            updateDatePreview()
        }

        binding.btnQuickYesterday.setOnClickListener {
            selectedDate = LocalDate.now().minusDays(1)
            updateDatePreview()
        }

        binding.gradeRow.setOnClickListener { binding.spinnerGrade.performClick() }
        binding.btnPickDate.setOnClickListener { openSeslDatePicker() }
        binding.btnCancel.setOnClickListener { dismiss() }

        binding.btnSave.setOnClickListener {
            val mixName = binding.etMixName.text?.toString()?.trim().orEmpty()
            val projectName = binding.etProjectName.text?.toString()?.trim().orEmpty()
            if (mixName.isEmpty() && projectName.isEmpty()) {
                SemToast.makeText(
                    requireContext(),
                    R.string.error_mix_name_required,
                    SemToast.LENGTH_SHORT
                ).show()
                binding.etMixName.requestFocus()
                return@setOnClickListener
            }

            val grade = binding.spinnerGrade.selectedItem?.toString() ?: prefs.defaultConcreteGrade
            val cubes = binding.etCubeCount.text?.toString()?.toIntOrNull()?.coerceIn(1, 999) ?: 6
            val notes = binding.etNotes.text?.toString()?.trim().orEmpty()

            val batch = ConcreteBatch(
                id = editingBatchId,
                projectName = projectName,
                elementName = mixName,
                castingDateEpochDay = selectedDate.toEpochDay(),
                concreteGrade = grade,
                cubeCount = cubes,
                notes = notes,
                createdAtEpochMillis = createdAtMillis
            )
            // Saving goes through the shared view model, so it survives a configuration change
            // and the sheet no longer holds an in-memory callback into the activity.
            val context = requireContext().applicationContext
            viewModel.saveBatch(batch) { isEdit ->
                val msgRes = if (isEdit) R.string.batch_updated_success else R.string.batch_saved_success
                SemToast.makeText(context, msgRes, SemToast.LENGTH_SHORT).show()
            }
            dismiss()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_EPOCH_DAY, selectedDate.toEpochDay())
    }

    private fun openSeslDatePicker() {
        SeslDatePickerDialog(
            requireContext(),
            { _, year, monthOfYear, dayOfMonth ->
                selectedDate = LocalDate.of(year, monthOfYear + 1, dayOfMonth)
                updateDatePreview()
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).show()
    }

    private fun updateDatePreview() {
        binding.tvSelectedPourDate.text = DateUtils.formatArabicDate(selectedDate)
        binding.tvPreview7.text = DateUtils.formatShortDate(selectedDate.plusDays(7))
        binding.tvPreview28.text = DateUtils.formatShortDate(selectedDate.plusDays(28))
        if (enable56Day) {
            binding.tvPreview56.text = DateUtils.formatShortDate(selectedDate.plusDays(56))
        }
        val today = LocalDate.now()
        binding.btnQuickToday.isSelected = selectedDate == today
        binding.btnQuickYesterday.isSelected = selectedDate == today.minusDays(1)
    }

    override fun onStart() {
        super.onStart()
        // Pin the sheet surface to one solid colour. The library draws it from SESL theme colours
        // (and lets the window blur through), which shifts with the device theme; the approved
        // screenshots measured #252528 in dark and #FCFCFF in light, and those are now fixed.
        val surface = ContextCompat.getColor(requireContext(), R.color.oneui_sheet_surface)
        dialog?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.backgroundTintList = ColorStateList.valueOf(surface)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "AddEditBatchBottomSheet"
        private const val STATE_EPOCH_DAY = "state_epoch_day"
        private const val ARG_ID = "arg_id"
        private const val ARG_PROJECT = "arg_project"
        private const val ARG_ELEMENT = "arg_element"
        private const val ARG_EPOCH_DAY = "arg_epoch_day"
        private const val ARG_GRADE = "arg_grade"
        private const val ARG_CUBES = "arg_cubes"
        private const val ARG_NOTES = "arg_notes"
        private const val ARG_CREATED_AT = "arg_created_at"

        fun newInstance(batch: ConcreteBatch? = null): AddEditBatchBottomSheet {
            return AddEditBatchBottomSheet().apply {
                if (batch != null) {
                    arguments = Bundle().apply {
                        putLong(ARG_ID, batch.id)
                        putString(ARG_PROJECT, batch.projectName)
                        putString(ARG_ELEMENT, batch.elementName)
                        putLong(ARG_EPOCH_DAY, batch.castingDateEpochDay)
                        putString(ARG_GRADE, batch.concreteGrade)
                        putInt(ARG_CUBES, batch.cubeCount)
                        putString(ARG_NOTES, batch.notes)
                        putLong(ARG_CREATED_AT, batch.createdAtEpochMillis)
                    }
                }
            }
        }
    }
}
