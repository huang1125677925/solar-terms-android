package com.jieqi.solarterms

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.chip.Chip
import com.jieqi.solarterms.core.JieQiCalculator
import com.jieqi.solarterms.core.TermOccurrence
import com.jieqi.solarterms.data.SolarTerm
import com.jieqi.solarterms.data.TermRepository
import com.jieqi.solarterms.databinding.ActivityDetailBinding
import com.jieqi.solarterms.databinding.ItemHouBinding
import java.time.LocalDateTime
import java.util.Locale

/** 单个节气详情：三候、简介、习俗、养生、诗词，以及上一个 / 下一个节气切换 */
class TermDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TIME = "extra_time"
        const val EXTRA_YEAR = "extra_year"
        const val EXTRA_INDEX = "extra_index"
    }

    private lateinit var binding: ActivityDetailBinding
    private lateinit var calc: JieQiCalculator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        calc = TermRepository.calculator(this)

        binding.btnBack.setOnClickListener { finish() }

        val time = intent.getLongExtra(EXTRA_TIME, -1L)
        val occ = if (time > 0) {
            TermOccurrence(
                calendarYear = intent.getIntExtra(EXTRA_YEAR, 0),
                calendarIndex = intent.getIntExtra(EXTRA_INDEX, 0),
                timeMillis = time
            )
        } else {
            calc.current(System.currentTimeMillis())
        }
        render(occ)
    }

    private fun render(occ: TermOccurrence) {
        val term = TermRepository.byCalendarIndex(this, occ.calendarIndex)
        val palette = SeasonTheme.of(term.season)
        val now = System.currentTimeMillis()
        val isCurrent = calc.current(now).timeMillis == occ.timeMillis
        val dt = calc.localDateTime(occ.timeMillis)

        // ---------- 顶部 ----------
        binding.detailHeader.background = SeasonTheme.headerGradient(palette, dp(30f).toFloat())
        binding.detailWatermark.text = term.season
        window.statusBarColor = palette.gradientEnd
        window.navigationBarColor = getColor(R.color.bg_page)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }

        binding.tvDetailName.text = term.name
        binding.tvDetailPinyin.text = term.pinyin
        binding.tvDetailMeta.text = "第 ${term.index} 个节气 · ${term.season}季 · 太阳黄经 ${term.longitude}°"
        binding.tvDetailTime.text = "${dt.year}年${dt.monthValue}月${dt.dayOfMonth}日 ${hhmm(dt)} 交节（北京时间）"
        binding.tvDetailCurrentTag.visibility = if (isCurrent) View.VISIBLE else View.GONE

        // ---------- 三候 ----------
        val houIdx = if (isCurrent) calc.houIndex(occ, now) else -1
        binding.detailHouContainer.removeAllViews()
        term.hou.forEachIndexed { i, hou ->
            val row = ItemHouBinding.inflate(LayoutInflater.from(this), binding.detailHouContainer, false)
            val isCurHou = i == houIdx
            row.tvBadge.text = term.houLabels[i].removeSuffix("候")
            row.tvBadge.background = SeasonTheme.circle(if (isCurHou) palette.accent else palette.soft)
            row.tvBadge.setTextColor(if (isCurHou) Color.WHITE else palette.accent)
            row.tvHouName.text = "${term.houLabels[i]} · ${hou.name}"
            row.tvHouName.setTextColor(getColor(R.color.text_primary))
            row.tvHouDesc.text = hou.desc
            row.tvHouDesc.setTextColor(getColor(R.color.text_secondary))
            row.tvHouTag.visibility = if (isCurHou) View.VISIBLE else View.GONE
            row.tvHouTag.setTextColor(palette.accent)
            row.houRoot.background = if (isCurHou) SeasonTheme.rounded(palette.soft, dp(14f).toFloat()) else null
            binding.detailHouContainer.addView(row.root)
        }

        // ---------- 简介 ----------
        binding.tvDetailTagline.text = term.tagline
        binding.tvDetailTagline.setTextColor(palette.deep)
        binding.tvDetailSummary.text = term.summary

        // ---------- 习俗 ----------
        binding.chipGroup.removeAllViews()
        term.customs.forEach { custom ->
            val chip = Chip(this).apply {
                text = custom
                isCheckable = false
                isClickable = false
                isFocusable = false
                chipBackgroundColor = ColorStateList.valueOf(palette.soft)
                setTextColor(palette.deep)
                chipStrokeWidth = 0f
                chipStartPadding = dp(12f).toFloat()
                chipEndPadding = dp(12f).toFloat()
                chipMinHeight = dp(34f).toFloat()
                textSize = 13f
                chipCornerRadius = dp(16f).toFloat()
                setEnsureMinTouchTargetSize(false)
            }
            binding.chipGroup.addView(chip)
        }

        // ---------- 养生 ----------
        binding.tvDetailHealth.text = term.health

        // ---------- 诗词 ----------
        binding.tvDetailPoem.text = "“${term.poem.text}”"
        binding.tvDetailPoemAuthor.text = "—— ${term.poem.author}"

        // ---------- 分享 ----------
        binding.btnShare.setOnClickListener {
            val text = buildString {
                append("「${term.name}」")
                append("${dt.monthValue}月${dt.dayOfMonth}日 ${hhmm(dt)} 交节\n")
                append("${term.tagline}\n")
                append("${term.poem.text} —— ${term.poem.author}\n")
                append("来自「廿四节气」App")
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_chooser_title)))
        }

        // ---------- 上一个 / 下一个 ----------
        val prev = calc.shift(occ, -1)
        val next = calc.shift(occ, 1)
        bindNavButton(binding.btnPrev, prev, isPrev = true)
        bindNavButton(binding.btnNext, next, isPrev = false)
    }

    private fun bindNavButton(button: com.google.android.material.button.MaterialButton, target: TermOccurrence?, isPrev: Boolean) {
        if (target == null) {
            button.isEnabled = false
            button.text = if (isPrev) "已是第一个节气" else "已是最后一个节气"
            button.alpha = 0.45f
            return
        }
        val targetTerm = TermRepository.byCalendarIndex(this, target.calendarIndex)
        val palette = SeasonTheme.of(TermRepository.byCalendarIndex(this, target.calendarIndex).season)
        button.isEnabled = true
        button.alpha = 1f
        button.text = if (isPrev) "‹ ${targetTerm.name}" else "${targetTerm.name} ›"
        button.setTextColor(palette.accent)
        button.strokeColor = ColorStateList.valueOf(palette.accent)
        button.setOnClickListener {
            (binding.root as? androidx.core.widget.NestedScrollView)?.scrollTo(0, 0)
            render(target)
        }
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun hhmm(t: LocalDateTime): String =
        String.format(Locale.CHINA, "%02d:%02d", t.hour, t.minute)
}