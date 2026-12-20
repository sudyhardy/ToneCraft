package com.example.tonecraft.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tonecraft.R
import com.example.tonecraft.data.RewriteResult
import com.example.tonecraft.databinding.ItemHistoryBinding

class HistoryAdapter(
    private val onClick: (RewriteResult) -> Unit,
    private val onDelete: (RewriteResult, Int) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.Holder>() {

    private val items = mutableListOf<RewriteResult>()

    fun submit(data: List<RewriteResult>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    fun itemAt(position: Int): RewriteResult? = items.getOrNull(position)

    fun removeAt(position: Int) {
        if (position !in items.indices) return
        items.removeAt(position)
        notifyItemRemoved(position)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class Holder(
        private val binding: ItemHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: RewriteResult) {
            binding.tvHistoryMeta.text = binding.root.context.getString(
                R.string.meta_tone_length,
                item.tone.displayName,
                item.lengthLevel.displayName
            )
            binding.tvHistoryRewrite.text = item.rewrittenText
            binding.tvHistoryOriginal.text = item.originalText
            binding.root.setOnClickListener { onClick(item) }
            binding.btnDelete.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onDelete(item, pos)
                }
            }
        }
    }
}
