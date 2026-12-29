package com.stardust.mixtracker.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.stardust.mixtracker.R
import com.stardust.mixtracker.data.ConcreteBatch
import com.stardust.mixtracker.databinding.ItemConcreteBatchBinding
import com.stardust.mixtracker.util.DateUtils
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class ConcreteBatchAdapter(
    private val onEdit: (ConcreteBatch) -> Unit,
    private val onShare: (ConcreteBatch) -> Unit,
    private val onDelete: (ConcreteBatch) -> Unit
) : ListAdapter<ConcreteBatch, ConcreteBatchAdapter.BatchViewHolder>(DiffCallback) {

    var show56Day: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (itemCount > 0) {
                    notifyItemRangeChanged(0, itemCount)
                }
            }
        }

    var currentDate: LocalDate = LocalDate.now()
        set(value) {
            if (field != value) {
                field = value
                if (itemCount > 0) {
                    notifyItemRangeChanged(0, itemCount)
                }
            }
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BatchViewHolder {
        val binding = ItemConcreteBatchBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BatchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BatchViewHolder, position: Int) {
        holder.bind(getItem(position), show56Day, currentDate)
    }

    inner class BatchViewHolder(
        private val binding: ItemConcreteBatchBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(batch: ConcreteBatch, enable56: Boolean, today: LocalDate) {
            val ctx = binding.root.context
            val pourDate = LocalDate.ofEpochDay(batch.castingDateEpochDay)

            val mixTitle = batch.elementName.ifBlank {
                batch.projectName.ifBlank { ctx.getString(R.string.unnamed_batch) }
            }
            binding.tvMixName.text = mixTitle

            val pourDateStr = DateUtils.formatShortDate(pourDate)
            val pourPrefix = ctx.getString(R.string.pour_date_label, pourDateStr)
            binding.tvProjectName.text = if (batch.projectName.isNotBlank() && batch.elementName.isNotBlank()) {
                "${batch.projectName} • $pourPrefix"
            } else {
                pourPrefix
            }

            binding.tvGradeBadge.text = batch.concreteGrade.ifBlank { "C30" }
            binding.tvCubesBadge.text = ctx.getString(R.string.cubes_count_badge, batch.cubeCount)

            bindStage(
                dateView = binding.tvDate7,
                statusView = binding.tvStatus7,
                targetDate = pourDate.plusDays(7),
                today = today
            )

            bindStage(
                dateView = binding.tvDate28,
                statusView = binding.tvStatus28,
                targetDate = pourDate.plusDays(28),
                today = today
            )

            binding.tile56Day.isVisible = enable56
            if (enable56) {
                bindStage(
                    dateView = binding.tvDate56,
                    statusView = binding.tvStatus56,
                    targetDate = pourDate.plusDays(56),
                    today = today
                )
            }

            binding.tvNotes.isVisible = batch.notes.isNotBlank()
            binding.tvNotes.text = batch.notes

            binding.cardRoot.setOnClickListener { onEdit(batch) }
            binding.btnEdit.setOnClickListener { onEdit(batch) }
            binding.btnShare.setOnClickListener { onShare(batch) }
            binding.btnDelete.setOnClickListener { onDelete(batch) }
        }

        private fun bindStage(
            dateView: TextView,
            statusView: TextView,
            targetDate: LocalDate,
            today: LocalDate
        ) {
            val ctx = statusView.context
            dateView.text = DateUtils.formatShortDate(targetDate)

            val daysRemaining = ChronoUnit.DAYS.between(today, targetDate)
            val (label, bgColorRes, fgColorRes) = when {
                daysRemaining == 0L -> Triple(
                    ctx.getString(R.string.status_today_short),
                    R.color.status_today_bg,
                    R.color.status_today_fg
                )
                daysRemaining == 1L -> Triple(
                    ctx.getString(R.string.status_tomorrow_short),
                    R.color.status_tomorrow_bg,
                    R.color.status_tomorrow_fg
                )
                daysRemaining > 1L -> Triple(
                    ctx.getString(R.string.status_in_days, daysRemaining.toInt()),
                    R.color.status_upcoming_bg,
                    R.color.status_upcoming_fg
                )
                else -> Triple(
                    ctx.getString(R.string.status_done),
                    R.color.status_done_bg,
                    R.color.status_done_fg
                )
            }

            statusView.text = label
            statusView.setTextColor(ContextCompat.getColor(ctx, fgColorRes))
            statusView.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColorRes))
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<ConcreteBatch>() {
        override fun areItemsTheSame(oldItem: ConcreteBatch, newItem: ConcreteBatch): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ConcreteBatch, newItem: ConcreteBatch): Boolean =
            oldItem == newItem
    }
}
