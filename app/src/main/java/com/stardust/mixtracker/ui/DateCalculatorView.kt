package com.stardust.mixtracker.ui

import android.content.Context
import android.os.Bundle
import android.os.Parcelable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.picker.app.SeslDatePickerDialog
import com.stardust.mixtracker.R
import com.stardust.mixtracker.databinding.ViewDateCalculatorBinding
import com.stardust.mixtracker.util.DateUtils
import com.google.android.material.tabs.TabLayout
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Date calculator tab.
 *
 * Two modes, switched by the One UI segmented pill ([dev.oneuiproject.oneui.widget.FloatingActionBar]):
 * - Date calculation: a reference date plus a number of days gives the target date.
 * - Days in between: the difference between two dates.
 *
 * Everything updates as soon as a value changes.
 */
class DateCalculatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val binding = ViewDateCalculatorBinding.inflate(LayoutInflater.from(context), this, true)

    private var referenceDate: LocalDate = LocalDate.now()
    private var fromDate: LocalDate = LocalDate.now().minusDays(28)
    private var toDate: LocalDate = LocalDate.now()

    private val mediumDate: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())
    private val weekdayFormat: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())

    init {
        // Set here rather than with android:nestedScrollingEnabled in XML: the framework applies
        // that attribute from the View constructor, before NestedScrollView has created its child
        // helper, which the SESL NestedScrollView dereferences -> NPE at inflation.
        binding.nsvCalculator.isNestedScrollingEnabled = true

        binding.modeTabs.seslSetSubTabStyle()
        binding.modeTabs.addTab(binding.modeTabs.newTab().setText(R.string.calc_mode_date))
        binding.modeTabs.addTab(binding.modeTabs.newTab().setText(R.string.calc_mode_between))
        binding.modeTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                applyMode(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        binding.btnReferenceDate.setOnClickListener {
            pickDate(referenceDate) { picked ->
                referenceDate = picked
                render()
            }
        }
        binding.btnFromDate.setOnClickListener {
            pickDate(fromDate) { picked ->
                fromDate = picked
                render()
            }
        }
        binding.btnToDate.setOnClickListener {
            pickDate(toDate) { picked ->
                toDate = picked
                render()
            }
        }

        binding.chip7.setOnClickListener { setDays(7) }
        binding.chip28.setOnClickListener { setDays(28) }
        binding.chip56.setOnClickListener { setDays(56) }

        binding.etDays.doAfterTextChanged { render() }

        binding.etDays.setText(DEFAULT_DAYS.toString())
        applyMode(0)
        render()
    }

    /** Fills in a day count, as if it had been typed. */
    private fun setDays(days: Int) {
        binding.etDays.setText(days.toString())
        binding.etDays.setSelection(binding.etDays.text?.length ?: 0)
    }

    private fun applyMode(index: Int) {
        val dateMode = index == 0
        binding.cardDateCalc.isVisible = dateMode
        binding.cardTarget.isVisible = dateMode
        binding.cardBetween.isVisible = !dateMode
    }
    private fun pickDate(initial: LocalDate, onPicked: (LocalDate) -> Unit) {
        SeslDatePickerDialog(
            context,
            { _, year, monthOfYear, dayOfMonth ->
                onPicked(LocalDate.of(year, monthOfYear + 1, dayOfMonth))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    private fun render() {
        renderCalculation()
        renderBetween()
    }

    private fun renderCalculation() {
        binding.tvReferenceDate.text = DateUtils.formatArabicDate(referenceDate)

        val days = dayCount()
        val target = referenceDate.plusDays(days.toLong())

        binding.tvTargetDate.text = target.format(mediumDate)
        val dayLabel = resources.getQuantityString(R.plurals.calc_days_count, days, days)
        binding.tvTargetDetail.text = resources.getString(
            R.string.calc_target_detail,
            target.format(weekdayFormat),
            dayLabel,
            referenceDate.format(mediumDate)
        )

        binding.chip7.isSelected = days == 7
        binding.chip28.isSelected = days == 28
        binding.chip56.isSelected = days == 56
    }

    private fun renderBetween() {
        binding.tvFromDate.text = DateUtils.formatArabicDate(fromDate)
        binding.tvToDate.text = DateUtils.formatArabicDate(toDate)

        val totalDays = abs(DateUtils.calculateDifference(fromDate, toDate).totalDays).toInt()
        binding.tvBetweenDays.text =
            resources.getQuantityString(R.plurals.calc_days_count, totalDays, totalDays)

        val weeks = totalDays / 7
        binding.tvBetweenDetail.text = resources.getString(
            R.string.calc_between_detail,
            resources.getQuantityString(R.plurals.calc_weeks_count, weeks, weeks),
            fromDate.format(mediumDate),
            toDate.format(mediumDate)
        )
    }

    private fun dayCount(): Int =
        binding.etDays.text?.toString()?.toIntOrNull()?.coerceIn(0, MAX_DAYS) ?: 0

    /** Keeps the mode, the dates and the typed day count across rotation and theme changes. */
    override fun onSaveInstanceState(): Parcelable {
        return Bundle().apply {
            putParcelable(KEY_SUPER, super.onSaveInstanceState())
            putInt(KEY_MODE, binding.modeTabs.selectedTabPosition)
            putLong(KEY_REFERENCE, referenceDate.toEpochDay())
            putLong(KEY_FROM, fromDate.toEpochDay())
            putLong(KEY_TO, toDate.toEpochDay())
            putString(KEY_DAYS, binding.etDays.text?.toString())
        }
    }

    @Suppress("DEPRECATION")
    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is Bundle) {
            super.onRestoreInstanceState(state)
            return
        }
        super.onRestoreInstanceState(state.getParcelable(KEY_SUPER))
        referenceDate = LocalDate.ofEpochDay(state.getLong(KEY_REFERENCE, referenceDate.toEpochDay()))
        fromDate = LocalDate.ofEpochDay(state.getLong(KEY_FROM, fromDate.toEpochDay()))
        toDate = LocalDate.ofEpochDay(state.getLong(KEY_TO, toDate.toEpochDay()))
        binding.etDays.setText(state.getString(KEY_DAYS) ?: DEFAULT_DAYS.toString())
        binding.modeTabs.getTabAt(state.getInt(KEY_MODE, 0))?.select()
        render()
    }

    private companion object {
        const val DEFAULT_DAYS = 28
        const val MAX_DAYS = 36_500
        const val KEY_SUPER = "super"
        const val KEY_MODE = "mode"
        const val KEY_REFERENCE = "reference"
        const val KEY_FROM = "from"
        const val KEY_TO = "to"
        const val KEY_DAYS = "days"
    }
}
