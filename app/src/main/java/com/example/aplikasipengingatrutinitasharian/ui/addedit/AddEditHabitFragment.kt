package com.example.aplikasipengingatrutinitasharian.ui.addedit

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.aplikasipengingatrutinitasharian.R
import com.example.aplikasipengingatrutinitasharian.databinding.FragmentAddEditHabitBinding
import com.example.aplikasipengingatrutinitasharian.util.ViewModelFactory
import com.example.aplikasipengingatrutinitasharian.worker.ReminderScheduler
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.time.LocalTime
import java.util.Locale

class AddEditHabitFragment : Fragment() {

    private var _binding: FragmentAddEditHabitBinding? = null
    private val binding get() = _binding!!

    private val args: AddEditHabitFragmentArgs by navArgs()

    private val viewModel: AddEditViewModel by viewModels {
        ViewModelFactory.getInstance(requireContext())
    }

    private var selectedHour: Int = LocalTime.now().hour
    private var selectedMinute: Int = LocalTime.now().minute

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddEditHabitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (args.habitId != -1) {
            binding.tvFormHeader.text = "Edit Kebiasaan"
            binding.btnSaveHabit.text = "Perbarui Kebiasaan"
            viewModel.loadHabit(args.habitId)
        } else {
            val now = LocalTime.now()
            selectedHour = now.hour
            selectedMinute = now.minute
        }

        updateTimeButtonText()

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.btnBackForm.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.switchReminder.setOnCheckedChangeListener { _, isChecked ->
            binding.btnPickTime.isEnabled = isChecked
        }

        binding.btnPickTime.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(selectedHour)
                .setMinute(selectedMinute)
                .setTitleText("Pilih Jam Pengingat")
                .build()

            picker.addOnPositiveButtonClickListener {
                selectedHour = picker.hour
                selectedMinute = picker.minute
                updateTimeButtonText()
            }
            picker.show(parentFragmentManager, "HABIT_TIME_PICKER")
        }

        binding.btnSaveHabit.setOnClickListener {
            val title = binding.etHabitTitle.text?.toString()?.trim().orEmpty()
            val targetDesc = binding.etTargetDescription.text?.toString()?.trim().orEmpty()

            if (title.isEmpty()) {
                binding.tilHabitTitle.error = "Nama kebiasaan wajib diisi"
                return@setOnClickListener
            } else {
                binding.tilHabitTitle.error = null
            }

            val category = when (binding.chipGroupCategory.checkedChipId) {
                R.id.chipCatKesehatan -> "Kesehatan"
                R.id.chipCatIbadah -> "Ibadah"
                R.id.chipCatProduktivitas -> "Produktivitas"
                else -> "Belajar"
            }

            viewModel.saveHabit(
                habitId = args.habitId,
                title = title,
                category = category,
                targetDescription = if (targetDesc.isEmpty()) "Target harian rutin" else targetDesc,
                reminderHour = selectedHour,
                reminderMinute = selectedMinute,
                isReminderEnabled = binding.switchReminder.isChecked
            )
        }
    }

    private fun observeViewModel() {
        viewModel.existingHabit.observe(viewLifecycleOwner) { habit ->
            if (habit != null) {
                binding.etHabitTitle.setText(habit.title)
                binding.etTargetDescription.setText(habit.targetDescription)
                selectedHour = habit.reminderHour
                selectedMinute = habit.reminderMinute
                binding.switchReminder.isChecked = habit.isReminderEnabled
                binding.btnPickTime.isEnabled = habit.isReminderEnabled
                updateTimeButtonText()

                when (habit.category) {
                    "Kesehatan" -> binding.chipCatKesehatan.isChecked = true
                    "Ibadah" -> binding.chipCatIbadah.isChecked = true
                    "Produktivitas" -> binding.chipCatProduktivitas.isChecked = true
                    else -> binding.chipCatBelajar.isChecked = true
                }
            }
        }

        viewModel.savedHabitEvent.observe(viewLifecycleOwner) { savedHabit ->
            if (savedHabit != null) {
                ReminderScheduler.scheduleReminder(requireContext(), savedHabit)
                Toast.makeText(requireContext(), "Kebiasaan tersimpan", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
    }

    private fun updateTimeButtonText() {
        binding.btnPickTime.text = String.format(
            Locale.getDefault(),
            "Jam Pengingat: %02d:%02d",
            selectedHour,
            selectedMinute
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}