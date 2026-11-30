package com.example.myapplication

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.ItemWishBinding
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class WishAdapter(
    private val onItemClick: (WishItem) -> Unit,
    private val onItemDelete: (WishItem, Int) -> Unit,
) : ListAdapter<WishItem, WishAdapter.WishViewHolder>(WishDiffCallback()) {

    private val decimalFormat = DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.getDefault()))

    inner class WishViewHolder(private val binding: ItemWishBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(wish: WishItem) {
            val context = binding.root.context
            binding.tvWishTitle.text = wish.title
            binding.tvWishDescription.text = wish.description
            binding.tvWishPrice.text = context.getString(R.string.price_format, decimalFormat.format(wish.price))
            binding.ivWishIcon.setImageResource(wish.iconResId)
            binding.tvHolidayTag.text = wish.holiday

            applyHolidayStyle(wish.holiday)

            if (wish.isFulfilled) {
                binding.tvWishTitle.paintFlags =
                    binding.tvWishTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.tvWishStatus.text = "Здійснено! ✨"
                binding.tvWishStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.holiday_christmas),
                )
                binding.cardWish.alpha = 0.75f
            } else {
                binding.tvWishTitle.paintFlags =
                    binding.tvWishTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.tvWishStatus.text = "Очікується 🎁"
                binding.tvWishStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary),
                )
                binding.cardWish.alpha = 1.0f
            }

            binding.root.setOnClickListener {
                onItemClick(wish)
            }

            binding.btnDeleteWish.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemDelete(wish, position)
                }
            }
        }

        private fun applyHolidayStyle(holiday: String) {
            val context = binding.root.context
            when {
                holiday.contains("Новий", ignoreCase = true) -> {
                    binding.tvHolidayTag.setTextColor(
                        ContextCompat.getColor(context, R.color.holiday_new_year)
                    )
                }
                holiday.contains("Народження", ignoreCase = true) || holiday.contains("ДН", ignoreCase = true) -> {
                    binding.tvHolidayTag.setTextColor(
                        ContextCompat.getColor(context, R.color.holiday_birthday)
                    )
                }
                holiday.contains("Різдво", ignoreCase = true) || holiday.contains("Миколай", ignoreCase = true) -> {
                    binding.tvHolidayTag.setTextColor(
                        ContextCompat.getColor(context, R.color.holiday_christmas)
                    )
                }
                else -> {
                    binding.tvHolidayTag.setTextColor(
                        ContextCompat.getColor(context, R.color.holiday_other)
                    )
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WishViewHolder {
        val binding = ItemWishBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WishViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WishViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class WishDiffCallback : DiffUtil.ItemCallback<WishItem>() {
        override fun areItemsTheSame(oldItem: WishItem, newItem: WishItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: WishItem, newItem: WishItem): Boolean {
            return oldItem == newItem
        }
    }
}
