package com.jieqi.solarterms

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jieqi.solarterms.core.TermOccurrence
import com.jieqi.solarterms.data.SolarTerm
import com.jieqi.solarterms.databinding.ItemTermBinding

/** 全年 24 节气网格：4 列，当前节气高亮，已过节气置灰，未到节气为白底描边 */
class TermGridAdapter(private val onClick: (TermOccurrence) -> Unit) :
    RecyclerView.Adapter<TermGridAdapter.VH>() {

    enum class State { PAST, CURRENT, UPCOMING }

    data class Item(
        val term: SolarTerm,
        val occurrence: TermOccurrence,
        val state: State,
        val dateText: String
    )

    private var items: List<Item> = emptyList()
    private var palette: SeasonTheme.Palette = SeasonTheme.winter

    fun submit(newItems: List<Item>, newPalette: SeasonTheme.Palette) {
        items = newItems
        palette = newPalette
        notifyDataSetChanged()
    }

    class VH(val binding: ItemTermBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemTermBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val b = holder.binding
        val ctx = holder.itemView.context
        val density = ctx.resources.displayMetrics.density
        val radius = (16 * density + 0.5f)

        (b.root.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val m = (4 * density + 0.5f).toInt()
            lp.setMargins(m, m, m, m)
            b.root.layoutParams = lp
        }

        b.tvTermName.text = item.term.name
        b.tvTermDate.text = item.dateText

        when (item.state) {
            State.CURRENT -> {
                b.root.background = SeasonTheme.rounded(palette.accent, radius)
                b.tvTermName.setTextColor(Color.WHITE)
                b.tvTermDate.setTextColor(0xCCFFFFFF.toInt())
            }
            State.PAST -> {
                b.root.background = SeasonTheme.rounded(Color.TRANSPARENT, radius)
                b.tvTermName.setTextColor(ctx.getColor(R.color.text_tertiary))
                b.tvTermDate.setTextColor(ctx.getColor(R.color.text_tertiary))
            }
            State.UPCOMING -> {
                b.root.background = SeasonTheme.rounded(
                    ctx.getColor(R.color.bg_card), radius,
                    ctx.getColor(R.color.card_stroke), (1 * density + 0.5f).toInt()
                )
                b.tvTermName.setTextColor(ctx.getColor(R.color.text_primary))
                b.tvTermDate.setTextColor(ctx.getColor(R.color.text_secondary))
            }
        }
        b.root.setOnClickListener { onClick(item.occurrence) }
    }
}