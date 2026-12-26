package com.example.aplikasipengingatrutinitasharian.ui.detail

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.aplikasipengingatrutinitasharian.R
import com.example.aplikasipengingatrutinitasharian.data.repository.DayConsistency
import com.example.aplikasipengingatrutinitasharian.data.repository.DayStatus
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitDetailModel
import com.example.aplikasipengingatrutinitasharian.databinding.FragmentDetailHabitBinding
import com.example.aplikasipengingatrutinitasharian.util.ViewModelFactory
import com.example.aplikasipengingatrutinitasharian.worker.ReminderScheduler
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class DetailHabitFragment : Fragment() {

    private var _binding: FragmentDetailHabitBinding? = null
    private val binding get() = _binding!!

    private val args: DetailHabitFragmentArgs by navArgs()

    private val viewModel: DetailViewModel by viewModels {
        ViewModelFactory.getInstance(requireContext())
    }

    private var currentDetail: HabitDetailModel? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailHabitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeDetail()
    }

    private fun setupListeners() {
        binding.btnBackDetail.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnEditHabit.setOnClickListener {
            val action = DetailHabitFragmentDirections
                .actionDetailHabitFragmentToAddEditHabitFragment(args.habitId)
            findNavController().navigate(action)
        }

        binding.btnDeleteHabit.setOnClickListener {
            val habit = currentDetail?.habit ?: return@setOnClickListener
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Hapus Kebiasaan?")
                .setMessage("Riwayat streak untuk \"${habit.title}\" akan ikut dihapus permanen.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ ->
                    ReminderScheduler.cancelReminder(requireContext(), habit.id)
                    viewModel.deleteHabit(habit) {
                        Toast.makeText(requireContext(), "Kebiasaan dihapus", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }
                .show()
        }

        binding.btnToggleTodayDetail.setOnClickListener {
            viewModel.toggleTodayCompletion(args.habitId)
        }

        binding.btnTestDemoNotification.setOnClickListener {
            val habit = currentDetail?.habit ?: return@setOnClickListener
            ReminderScheduler.scheduleQuickDemoReminder(requireContext(), habit)
            Toast.makeText(
                requireContext(),
                "Notifikasi dijadwalkan 5 detik lagi. Silakan tutup aplikasi untuk menguji!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun observeDetail() {
        viewModel.getHabitDetail(args.habitId).observe(viewLifecycleOwner) { detail ->
            if (detail == null) return@observe
            currentDetail = detail

            val habit = detail.habit
            binding.tvDetailCategory.text = habit.category
            binding.tvDetailTitle.text = habit.title
            binding.tvDetailTarget.text = "Target: ${habit.targetDescription}"

            val timeFormatted = String.format(
                Locale.getDefault(),
                "%02d:%02d",
                habit.reminderHour,
                habit.reminderMinute
            )
            binding.tvDetailReminder.text = if (habit.isReminderEnabled) {
                "⏰ Pengingat Harian: $timeFormatted (Aktif)"
            } else {
                "🔕 Pengingat Harian: Nonaktif"
            }

            binding.tvCurrentStreak.text = "${detail.currentStreak} hari"
            binding.tvBestStreak.text = "${detail.bestStreak} hari"
            binding.tvTotalDone.text = "${detail.totalCompletions}x"

            binding.btnToggleTodayDetail.text = if (detail.isCompletedToday) {
                "✓ Selesai Hari Ini (Ketuk untuk Batal)"
            } else {
                "Tandai Selesai Hari Ini"
            }

            bindWeeklyCards(detail.weeklyConsistency)
        }
    }

    private fun bindWeeklyCards(days: List<DayConsistency>) {
        if (days.size < 7) return

        val cards = listOf(
            binding.cardDay0, binding.cardDay1, binding.cardDay2, binding.cardDay3,
            binding.cardDay4, binding.cardDay5, binding.cardDay6
        )
        val labels = listOf(
            binding.tvDayLabel0, binding.tvDayLabel1, binding.tvDayLabel2, binding.tvDayLabel3,
            binding.tvDayLabel4, binding.tvDayLabel5, binding.tvDayLabel6
        )
        val statuses = listOf(
            binding.tvDayStatus0, binding.tvDayStatus1, binding.tvDayStatus2, binding.tvDayStatus3,
            binding.tvDayStatus4, binding.tvDayStatus5, binding.tvDayStatus6
        )

        val doneColor = ContextCompat.getColor(requireContext(), R.color.status_done)
        val missedColor = ContextCompat.getColor(requireContext(), R.color.status_missed)
        val neutralColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        days.forEachIndexed { index, item ->
            labels[index].text = item.dayLabel
            when (item.status) {
                DayStatus.COMPLETED -> {
                    cards[index].setCardBackgroundColor(Color.parseColor("#E8F5E9"))
                    statuses[index].text = "✓"
                    statuses[index].setTextColor(doneColor)
                }
                DayStatus.MISSED -> {
                    cards[index].setCardBackgroundColor(Color.parseColor("#FFEBEE"))
                    statuses[index].text = "✕"
                    statuses[index].setTextColor(missedColor)
                }
                DayStatus.UPCOMING -> {
                    cards[index].setCardBackgroundColor(Color.parseColor("#F1F3F5"))
                    statuses[index].text = "•"
                    statuses[index].setTextColor(neutralColor)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}