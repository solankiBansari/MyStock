package com.example.mystock

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class CategorySummaryAdapter(private val onCategoryClick: (String) -> Unit) : ListAdapter<CategorySummary, CategorySummaryAdapter.SummaryViewHolder>(SummaryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SummaryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_category_summary, parent, false)
        return SummaryViewHolder(view, onCategoryClick)
    }

    override fun onBindViewHolder(holder: SummaryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SummaryViewHolder(itemView: View, private val onCategoryClick: (String) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val tvCategory: TextView = itemView.findViewById(R.id.tvSummaryCategory)
        private val tvCount: TextView = itemView.findViewById(R.id.tvSummaryCount)

        fun bind(summary: CategorySummary) {
            tvCategory.text = summary.category
            tvCount.text = "${summary.totalQuantity} items"
            
            itemView.setOnClickListener {
                onCategoryClick(summary.category)
            }
        }
    }

    class SummaryDiffCallback : DiffUtil.ItemCallback<CategorySummary>() {
        override fun areItemsTheSame(oldItem: CategorySummary, newItem: CategorySummary): Boolean {
            return oldItem.category == newItem.category
        }

        override fun areContentsTheSame(oldItem: CategorySummary, newItem: CategorySummary): Boolean {
            return oldItem == newItem
        }
    }
}