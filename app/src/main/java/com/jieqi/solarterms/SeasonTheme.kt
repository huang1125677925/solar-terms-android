package com.jieqi.solarterms

import android.graphics.drawable.GradientDrawable
import androidx.annotation.DrawableRes

/**
 * 四季配色：春青绿、夏石榴、秋琥珀、冬黛蓝。
 * 页面头部、按钮、小组件都随当前节气的季节变色。
 */
object SeasonTheme {

    data class Palette(
        val season: String,
        /** 渐变起始色（较亮） */
        val gradientStart: Int,
        /** 渐变结束色（较深，用于状态栏） */
        val gradientEnd: Int,
        /** 主强调色（用于标题、按钮、当前高亮） */
        val accent: Int,
        /** 浅底色（用于标签、当前项底色） */
        val soft: Int,
        /** 深文字色（用于浅底上的强调文字） */
        val deep: Int,
        @DrawableRes val widgetBackground: Int
    )

    val spring = Palette("春", 0xFF56A67E.toInt(), 0xFF23684E.toInt(), 0xFF2C7A5B.toInt(), 0xFFE6F3EB.toInt(), 0xFF1B5A42.toInt(), R.drawable.widget_bg_spring)
    val summer = Palette("夏", 0xFFE07A5C.toInt(), 0xFFB53D2E.toInt(), 0xFFBB452F.toInt(), 0xFFFBEBE4.toInt(), 0xFF98301F.toInt(), R.drawable.widget_bg_summer)
    val autumn = Palette("秋", 0xFFCE9740.toInt(), 0xFF8C5814.toInt(), 0xFFA2651A.toInt(), 0xFFFAF0DC.toInt(), 0xFF784A0E.toInt(), R.drawable.widget_bg_autumn)
    val winter = Palette("冬", 0xFF5F93C8.toInt(), 0xFF2B4B77.toInt(), 0xFF35679B.toInt(), 0xFFE8EFF8.toInt(), 0xFF23406B.toInt(), R.drawable.widget_bg_winter)

    fun of(season: String): Palette = when (season) {
        "春" -> spring
        "夏" -> summer
        "秋" -> autumn
        else -> winter
    }

    /** 页面头部渐变背景，底部两角圆角 */
    fun headerGradient(palette: Palette, radiusPx: Float): GradientDrawable {
        val d = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.gradientStart, palette.gradientEnd)
        )
        d.cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, radiusPx, radiusPx, radiusPx, radiusPx)
        return d
    }

    /** 圆角纯色块 */
    fun rounded(color: Int, radiusPx: Float, strokeColor: Int = 0, strokeWidthPx: Int = 0): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.setColor(color)
        d.cornerRadius = radiusPx
        if (strokeWidthPx > 0) d.setStroke(strokeWidthPx, strokeColor)
        return d
    }

    /** 圆形纯色块 */
    fun circle(color: Int): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.OVAL
        d.setColor(color)
        return d
    }
}