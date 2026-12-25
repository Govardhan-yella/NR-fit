package com.yourbrand.fitness.ui.calories

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.WaterLog
import java.text.SimpleDateFormat
import java.util.Locale

class WaterLogAdapter(
    private val onDeleteClick: (WaterLog) -> Unit
) : ListAdapter<WaterLog, WaterLogAdapter.WaterLogViewHolder>(DIFF) {

    class WaterLogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvWaterAmount: TextView = itemView.findViewById(R.id.tvWaterAmount)
        val tvWaterTime: TextView = itemView.findViewById(R.id.tvWaterTime)
        val btnDeleteWater: ImageButton = itemView.findViewById(R.id.btnDeleteWater)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WaterLogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_water_log, parent, false)
        return WaterLogViewHolder(view)
    }

    override fun onBindViewHolder(holder: WaterLogViewHolder, position: Int) {
        val log = getItem(position)
        holder.tvWaterAmount.text = holder.tvWaterAmount.context.getString(R.string.kt_water_add, log.amountMl.toInt())
        holder.tvWaterTime.text = timeFormat().format(log.loggedAt)
        holder.btnDeleteWater.setOnClickListener { onDeleteClick(log) }
    }

    private fun timeFormat(): SimpleDateFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<WaterLog>() {
            override fun areItemsTheSame(oldItem: WaterLog, newItem: WaterLog): Boolean = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: WaterLog, newItem: WaterLog): Boolean = oldItem == newItem
        }
    }
}
