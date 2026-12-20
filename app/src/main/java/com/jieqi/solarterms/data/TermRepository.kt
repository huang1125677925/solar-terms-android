package com.jieqi.solarterms.data

import android.content.Context
import com.jieqi.solarterms.core.JieQiCalculator
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 节气数据仓库：从 assets 读取文案（terms.json）与交节时刻表（terms_times.txt）。
 * 全部数据在本地，离线可用。
 */
object TermRepository {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    @Volatile
    private var cachedTerms: List<SolarTerm>? = null

    @Volatile
    private var cachedCalculator: JieQiCalculator? = null

    /** 按传统顺序（立春 → 大寒）返回 24 个节气定义 */
    fun terms(context: Context): List<SolarTerm> {
        cachedTerms?.let { return it }
        synchronized(this) {
            cachedTerms?.let { return it }
            val json = context.applicationContext.assets.open("terms.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONObject(json).getJSONArray("terms")
            val list = ArrayList<SolarTerm>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val houArr = o.getJSONArray("hou")
                val hou = (0 until houArr.length()).map { j ->
                    val h = houArr.getJSONObject(j)
                    Hou(h.getString("name"), h.getString("desc"))
                }
                val customsArr = o.getJSONArray("customs")
                val customs = (0 until customsArr.length()).map { customsArr.getString(it) }
                val poemObj = o.getJSONObject("poem")
                val term = SolarTerm(
                    name = o.getString("name"),
                    pinyin = o.getString("pinyin"),
                    season = o.getString("season"),
                    tagline = o.getString("tagline"),
                    summary = o.getString("summary"),
                    hou = hou,
                    customs = customs,
                    health = o.getString("health"),
                    poem = Poem(poemObj.getString("text"), poemObj.getString("author")),
                    index = o.getInt("index"),
                    longitude = o.getInt("longitude")
                )
                list.add(term)
            }
            list.sortBy { it.index }
            check(list.size == 24) { "terms.json should contain 24 terms, got ${list.size}" }
            cachedTerms = list
            return list
        }
    }

    /** 按传统序号（0=立春 … 23=大寒）取节气定义 */
    fun byTraditionalIndex(context: Context, traditionalIndex: Int): SolarTerm =
        terms(context)[traditionalIndex]

    /** 按公历年内序号（0=小寒 … 23=冬至）取节气定义 */
    fun byCalendarIndex(context: Context, calendarIndex: Int): SolarTerm =
        terms(context).first { it.calendarIndex == calendarIndex }

    fun calculator(context: Context): JieQiCalculator {
        cachedCalculator?.let { return it }
        synchronized(this) {
            cachedCalculator?.let { return it }
            val table = HashMap<Int, LongArray>()
            context.applicationContext.assets.open("terms_times.txt")
                .bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.forEach { raw ->
                        val line = raw.trim()
                        if (line.isEmpty() || line.startsWith("#")) return@forEach
                        val parts = line.split(" ")
                        if (parts.size < 25) return@forEach
                        val year = parts[0].toIntOrNull() ?: return@forEach
                        val arr = LongArray(24)
                        for (i in 0..23) {
                            arr[i] = parseCompactTime(year, parts[i + 1])
                        }
                        table[year] = arr
                    }
                }
            check(table.isNotEmpty()) { "terms_times.txt is empty or malformed" }
            val calc = JieQiCalculator(table, zone)
            cachedCalculator = calc
            return calc
        }
    }

    /** 解析 "MMDDHHMM" 形式的北京时间 → UTC 毫秒时间戳 */
    private fun parseCompactInput(year: Int, s: String): Long {
        val month = s.substring(0, 2).toInt()
        val day = s.substring(2, 4).toInt()
        val hour = s.substring(4, 6).toInt()
        val minute = s.substring(6, 8).toInt()
        return LocalDateTime.of(year, month, day, hour, minute, 0)
            .atZone(zone).toInstant().toEpochMilli()
    }

    private fun parseCompactTime(year: Int, s: String): Long = parseCompactInput(year, s)
}