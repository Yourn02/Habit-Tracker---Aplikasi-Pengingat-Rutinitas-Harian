package com.example.aplikasipengingatrutinitasharian.ui.home

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitWithStatus
import com.example.aplikasipengingatrutinitasharian.databinding.ItemHabitBinding
import java.util.Locale

class HabitAdapter(
    private val onToggleCheck: (Int) -> Unit,
    private val onItemClick: (Int) -> Unit
) : ListAdapter<HabitWithStatus, HabitAdapter.HabitViewHolder>(HabitDiffCallback) {

    inner class HabitViewHolder(
        private val binding: ItemHabitBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HabitWithStatus) {
            val habit = item.habit
            binding.tvHabitTitle.text = habit.title
            binding.tvHabitCategory.text = habit.category
            binding.tvHabitStreak.text = "🔥 ${item.currentStreak} hari"

            binding.tvHabitTime.text = if (habit.isReminderEnabled) {
                String.format(Locale.getDefault(), "⏰ %02d:%02d", habit.reminderHour, habit.reminderMinute)
            } else {
                "🔕 Nonaktif"
            }

            binding.tvHabitTitle.paintFlags = if (item.isCompletedToday) {
                binding.tvHabitTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.tvHabitTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            binding.tvHabitTitle.alpha = if (item.isCompletedToday) 0.55f else 1.0f

            binding.cbHabitDone.setOnCheckedChangeListener(null)
            binding.cbHabitDone.isChecked = item.isCompletedToday
            binding.cbHabitDone.setOnCheckedChangeListener { _, _ ->
                onToggleCheck(habit.id)
            }

            binding.root.setOnClickListener {
                onItemClick(habit.id)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val binding = ItemHabitBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HabitViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object HabitDiffCallback : DiffUtil.ItemCallback<HabitWithStatus>() {
        override fun areItemsTheSame(oldItem: HabitWithStatus, newItem: HabitWithStatus): Boolean {
            return oldItem.habit.id == newItem.habit.id
        }

        override fun areContentsTheSame(oldItem: HabitWithStatus, newItem: HabitWithStatus): Boolean {
            return oldItem == newItem
        }
    }
}