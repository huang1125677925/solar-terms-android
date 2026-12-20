package com.jieqi.solarterms.data

/** 一候 */
data class Hou(val name: String, val desc: String)

/** 诗词 */
data class Poem(val text: String, val author: String)

/** 单个节气 */
data class SolarTerm(
    val name: String,
    val pinyin: String,
    val season: String,
    val tagline: String,
    val summary: String,
    val hou: List<Hou>,
    val customs: List<String>,
    val health: String,
    val poem: Poem,
    /** 传统序号 1..24（立春=1 … 大寒=24） */
    val index: Int,
    /** 太阳黄经（度） */
    val longitude: Int
) {
    /** 在“公历年内时刻表”里的序号：0=小寒, 1=大寒, 2=立春 … 23=冬至 */
    val calendarIndex: Int get() = (index + 1) % 24

    val houLabels: List<String> get() = listOf("初候", "二候", "三候")
}