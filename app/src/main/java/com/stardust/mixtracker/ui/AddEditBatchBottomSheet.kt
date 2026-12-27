package com.stardust.mixtracker.ui

import android.animation.ValueAnimator
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.picker.app.SeslDatePickerDialog
import com.stardust.mixtracker.R
import com.stardust.mixtracker.data.AppPreferences
import com.stardust.mixtracker.data.ConcreteBatch
import com.stardust.mixtracker.databinding.SheetAddEditBatchBinding
import com.stardust.mixtracker.util.DateUtils
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import dev.oneuiproject.oneui.app.SemBottomSheetDialogFragment
import dev.oneuiproject.oneui.widget.SemToast
import java.time.LocalDate

class AddEditBatchBottomSheet : SemBottomSheetDialogFragment() {

    private var _binding: SheetAddEditBatchBinding? = null
    private val binding get() = _binding!!

    private var selectedDate: LocalDate = LocalDate.now()
    private var editingBatchId: Long = 0L
    private var createdAtMillis: Long = System.currentTimeMillis()
    private var enable56Day: Boolean = false

    var onSaveListener: ((ConcreteBatch) -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetAddEditBatchBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Material's BottomSheetDialogFragment always hands its dialog the Material sheet theme,
     * which ignores the One UI sheet theme set on the app theme. Returning the One UI sheet theme
     * here gives the sheet the library's surface, corner radius and enter / exit animation.
     */
    override fun getTheme(): Int = R.style.AppBottomSheetTheme

    /**
     * The One UI open animation is played on the sheet itself (see [animateIn]) with the library's
     * own animation resource. The dialog window animation is switched off: it slides the whole
     * window, so the scrim would travel together with the sheet instead of fading in place, which
     * is not how the Samsung reference dialog behaves. Closing keeps the sheet's own hide
     * animation, so the dismiss path is untouched.
     */
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.setWindowAnimations(0)
        return dialog
    }

    override fun onStart() {
        super.onStart()
        animateIn()
    }

    /** The Material sheet view that holds our content; its id comes from the Material library. */
    private fun sheetView(): View? {
        val dialog = dialog ?: return null
        val id = resources.getIdentifier("design_bottom_sheet", "id", "com.google.android.material")
        return if (id == 0) null else dialog.findViewById(id)
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun animateIn() {
        val dialog = dialog ?: return
        val sheet = sheetView() ?: return
        val window = dialog.window ?: return
        sheet.post {
            if (!isAdded || sheet.height == 0) return@post
            sheet.clearAnimation()
            sheet.startAnimation(
                AnimationUtils.loadAnimation(
                    requireContext(),
                    dev.oneuiproject.oneui.design.R.anim.oui_des_bottom_sheet_enter
                )
            )
        }
        val dimTarget = if (isNightMode()) 0.65f else 0.35f
        ValueAnimator.ofFloat(0f, dimTarget).apply {
            duration = 165
            addUpdateListener { window.setDimAmount(it.animatedValue as Float) }
            start()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Open directly in the expanded state: the One UI animation is played on the sheet itself,
        // so the Material expand animation must not run underneath it.
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }

        val prefs = AppPreferences(requireContext())
        enable56Day = prefs.is56DayEnabled

        val grades = resources.getStringArray(R.array.concrete_grades)
        val spinnerAdapter = ArrayAdapter(
            requireContext(),
            R.layout.spinner_item_oneui,
            grades
        ).apply {
            setDropDownViewResource(R.layout.spinner_dropdown_item_oneui)
        }
        binding.spinnerGrade.adapter = spinnerAdapter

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
                args?.getLong(ARG_EPOCH_DAY, LocalDate.now().toEpochDay()) ?: LocalDate.now().toEpochDay()
            )
            createdAtMillis = args?.getLong(ARG_CREATED_AT, System.currentTimeMillis()) ?: System.currentTimeMillis()
            val savedGrade = args?.getString(ARG_GRADE, prefs.defaultConcreteGrade) ?: prefs.defaultConcreteGrade
            val idx = grades.indexOf(savedGrade).takeIf { it >= 0 } ?: grades.indexOf("C30").coerceAtLeast(0)
            binding.spinnerGrade.setSelection(idx)
        } else {
            binding.tvSheetTitle.setText(R.string.sheet_add_title)
            val defaultIdx = grades.indexOf(prefs.defaultConcreteGrade).takeIf { it >= 0 } ?: 2
            binding.spinnerGrade.setSelection(defaultIdx)
            selectedDate = LocalDate.now()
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

        binding.btnPickDate.setOnClickListener {
            openSeslDatePicker()
        }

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
            onSaveListener?.invoke(batch)
            dismiss()
        }
    }

    private fun openSeslDatePicker() {
        val dialog = SeslDatePickerDialog(
            requireContext(),
            { _, year, monthOfYear, dayOfMonth ->
                selectedDate = LocalDate.of(year, monthOfYear + 1, dayOfMonth)
                updateDatePreview()
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        )
        dialog.show()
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "AddEditBatchBottomSheet"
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
