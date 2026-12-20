package com.jieqi.solarterms

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.jieqi.solarterms.core.TermOccurrence
import com.jieqi.solarterms.data.TermRepository
import com.jieqi.solarterms.databinding.ActivityMainBinding
import com.jieqi.solarterms.databinding.ItemHouBinding
import com.jieqi.solarterms.widget.JieQiWidgetProvider
import com.jieqi.solarterms.widget.WidgetUpdater
import java.time.LocalDate

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var gridAdapter: TermGridAdapter
    private var currentOccurrence: TermOccurrence? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        gridAdapter = TermGridAdapter { occ -> openDetail(occ) }
        binding.rvTerms.layoutManager = GridLayoutManager(this, 4)
        binding.rvTerms.adapter = gridAdapter
        binding.rvTerms.isNestedScrollingEnabled = false

        binding.cardInsight.setOnClickListener { currentOccurrence?.let { openDetail(it) } }
        binding.btnAddWidget.setOnClickListener { pinWidget() }
    }

    override fun onResume() {
        super.onResume()
        render()
        // 打开 App 时顺带刷新桌面小组件，保证前后台一致
        WidgetUpdater.updateAll(this)
    }

    private fun render() {
        val calc = TermRepository.calculator(this)
        val now = System.currentTimeMillis()
        val occ = calc.current(now)
        currentOccurrence = occ
        val term = TermRepository.byCalendarIndex(this, occ.calendarIndex)
        val next = calc.next(now)
        val nextTerm = TermRepository.byCalendarIndex(this, next.calendarIndex)
        val palette = SeasonTheme.of(term.season)

        // ---------- 顶部头图 ----------
        binding.header.background = SeasonTheme.headerGradient(palette, dp(30f).toFloat())
        binding.headerWatermark.text = term.season
        window.statusBarColor = palette.gradientEnd
        window.navigationBarColor = getColor(R.color.bg_page)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }

        val today = LocalDate.now(calc.zone)
        binding.tvToday.text = "${today.monthValue}月${today.dayOfMonth}日 · ${weekday(today)}"
        binding.tvTermName.text = term.name
        binding.tvTermPinyin.text = term.pinyin
        binding.tvTermMeta.text = "${term.season}季 · 第 ${term.index} 个节气 · 太阳黄经 ${term.longitude}°"

        val occTime = calc.localDateTime(occ.timeMillis)
        binding.tvTermTime.text = "${occTime.monthValue}月${occTime.dayOfMonth}日 ${hhmm(occTime)} 交节"

        val days = calc.daysBetween(now, next.timeMillis)
        val nextTime = calc.localDateTime(next.timeMillis)
        binding.tvCountdown.text = when {
            days >= 2L -> "距「${nextTerm.name}」还有 $days 天"
            days == 1L -> "明日 ${hhmm(nextTime)} 交「${nextTerm.name}」"
            else -> "今日 ${hhmm(nextTime)} 交「${nextTerm.name}」"
        }

        // ---------- 三候 ----------
        val houIdx = calc.houIndex(occ, now)
        val dayInHou = (calc.dayOfTerm(occ, now) - 1) % 5 + 1
        binding.tvHouNow.text = "今日 · ${term.houLabels[houIdx]} · 第 $dayInHou 天"

        binding.houContainer.removeAllViews()
        term.hou.forEachIndexed { i, hou ->
            val row = ItemHouBinding.inflate(LayoutInflater.from(this), binding.houContainer, false)
            val isCur = i == houIdx
            row.tvBadge.text = trimHouLabel(term.houLabels[i])
            row.tvBadge.background = SeasonTheme.circle(if (isCur) palette.accent else palette.soft)
            row.tvBadge.setTextColor(if (isCur) Color.WHITE else palette.accent)
            row.tvHouName.text = "${term.houLabels[i]} · ${hou.name}"
            row.tvHouName.setTextColor(if (isCur) palette.deep else getColor(R.color.text_primary))
            row.tvHouDesc.text = hou.desc
            row.tvHouDesc.setTextColor(getColor(R.color.text_secondary))
            row.tvHouTag.visibility = if (isCur) View.VISIBLE else View.GONE
            row.tvHouTag.setTextColor(palette.accent)
            row.houRoot.background = if (isCur) SeasonTheme.rounded(palette.soft, dp(14f).toFloat()) else null
            binding.houContainer.addView(row.root)
        }

        // ---------- 节气小识 ----------
        binding.tvTagline.text = term.tagline
        binding.tvTagline.setTextColor(palette.deep)
        binding.tvSummary.text = term.summary
        binding.tvLinkDetail.setTextColor(palette.accent)
        binding.ivLinkArrow.setColorFilter(palette.accent)

        // ---------- 全年节气 ----------
        val solarYear = calc.solarYearOf(now)
        val defs = TermRepository.terms(this)
        binding.tvYearTitle.text = "${ganzhiYear(solarYear)}年 · 二十四节气"
        binding.tvYearRange.text = "立春 $solarYear → 大寒 ${solarYear + 1}"
        val items = calc.cycle(solarYear).mapIndexed { i, o ->
            val state = when {
                o.timeMillis == occ.timeMillis -> TermGridAdapter.State.CURRENT
                o.timeMillis < occ.timeMillis -> TermGridAdapter.State.PAST
                else -> TermGridAdapter.State.UPCOMING
            }
            val dt = calc.localDateTime(o.timeMillis)
            TermGridAdapter.Item(
                term = defs[i],
                occurrence = o,
                state = state,
                dateText = "${dt.monthValue}月${dt.dayOfMonth}日"
            )
        }
        gridAdapter.submit(items, palette)

        // ---------- 按钮配色 ----------
        binding.btnAddWidget.backgroundTintList = ColorStateList.valueOf(palette.accent)
        binding.btnAddWidget.setTextColor(Color.WHITE)
        binding.ivWidgetIcon.setColorFilter(palette.accent)
        binding.ivWidgetIcon.background = SeasonTheme.rounded(palette.soft, dp(12f).toFloat())
    }

    private fun openDetail(occ: TermOccurrence) {
        startActivity(
            Intent(this, TermDetailActivity::class.java)
                .putExtra(TermDetailActivity.EXTRA_TIME, occ.timeMillis)
                .putExtra(TermDetailActivity.EXTRA_YEAR, occ.calendarYear)
                .putExtra(TermDetailActivity.EXTRA_INDEX, occ.calendarIndex)
        )
    }

    /** 请求系统把小组件固定到桌面（Android 8.0+，需桌面 Launcher 支持） */
    private fun pinWidget() {
        try {
            val manager = AppWidgetManager.getInstance(this)
            if (manager.isRequestPinAppWidgetSupported) {
                val provider = ComponentName(this, JieQiWidgetProvider::class.java)
                val ok = manager.requestPinAppWidget(provider, null, null)
                Toast.makeText(
                    this,
                    if (ok) R.string.widget_pin_success else R.string.widget_pin_unsupported,
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(this, R.string.widget_pin_unsupported, Toast.LENGTH_LONG).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, R.string.widget_pin_unsupported, Toast.LENGTH_LONG).show()
        }
    }

    private fun trimHouLabel(label: String): String = label.removeSuffix("候")

    private fun weekday(date: LocalDate): String =
        arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[date.dayOfWeek.value - 1]

    private fun ganzhiYear(year: Int): String {
        val tiangan = "甲乙丙丁戊己庚辛壬癸"
        val dizhi = "子丑寅卯辰巳午未申酉戌亥"
        return "${tiangan[(year - 4).mod(10)]}${dizhi[(year - 4).mod(12)]}"
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun hhmm(t: java.time.LocalDateTime): String =
        String.format(java.util.Locale.CHINA, "%02d:%02d", t.hour, t.minute)
}