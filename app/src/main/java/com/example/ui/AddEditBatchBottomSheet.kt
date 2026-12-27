package com.example.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.picker.app.SeslDatePickerDialog
import com.example.R
import com.example.data.AppPreferences
import com.example.data.ConcreteBatch
import com.example.databinding.SheetAddEditBatchBinding
import com.example.util.DateUtils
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = AppPreferences(requireContext())
        enable56Day = prefs.is56DayEnabled

        val grades = resources.getStringArray(R.array.concrete_grades)
        val spinnerAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            grades
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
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
        updateDatePreview()

        binding.btnQuickToday.setOnClickListener {
            selectedDate = LocalDate.now()
            updateDatePreview()
        }

        binding.btnQuickYesterday.setOnClickListener {
            selectedDate = LocalDate.now().minusDays(1)
            updateDatePreview()
        }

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
