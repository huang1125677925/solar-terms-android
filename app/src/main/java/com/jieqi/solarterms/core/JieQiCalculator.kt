package com.jieqi.solarterms.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 一次具体的交节事件。
 *
 * @param calendarYear 交节所在的公历年份
 * @param calendarIndex 公历年内序号：0=小寒, 1=大寒, 2=立春 … 23=冬至
 * @param timeMillis 交节时刻（UTC 毫秒时间戳）
 */
data class TermOccurrence(
    val calendarYear: Int,
    val calendarIndex: Int,
    val timeMillis: Long
) {
    /** 传统顺序序号：0=立春 … 22=小寒, 23=大寒 */
    val traditionalIndex: Int get() = (calendarIndex + 22) % 24
}

/**
 * 二十四节气计算器（纯 Kotlin，无 Android 依赖，可在 JVM 单元测试中直接运行）。
 *
 * 计算口径：以太阳视黄经达到 285°、300°、…（每 15° 一个节气）的时刻为交节时刻，
 * 时区固定为北京时间（Asia/Shanghai）。
 *
 * 数据来源：[times] 为 2020–2060 年逐年 24 个交节时刻（由 Swiss Ephemeris 求得，
 * 并与寿星天文历交叉校验）。超出数据范围的年份使用寿星公式做近似推算。
 */
class JieQiCalculator(
    times: Map<Int, LongArray>,
    val zone: ZoneId = ZoneId.of("Asia/Shanghai")
) {
    private val occurrences: List<TermOccurrence>
    private val tableYears: Set<Int>

    init {
        require(times.isNotEmpty()) { "times table must not be empty" }
        tableYears = times.keys.toSet()
        val list = ArrayList<TermOccurrence>(times.size * 24)
        times.keys.sorted().forEach { year ->
            val arr = times.getValue(year)
            require(arr.size == 24) { "year $year must have 24 entries" }
            arr.forEachIndexed { calIndex, ms ->
                list.add(TermOccurrence(year, calIndex, ms))
            }
        }
        list.sortBy { it.timeMillis }
        occurrences = list
    }

    /** 是否落在精确时刻表覆盖的年份内 */
    fun coversYear(year: Int): Boolean = year in tableYears

    /** 当前所处节气（[nowMillis] 时刻最近一次已交节的节气） */
    fun current(nowMillis: Long): TermOccurrence {
        if (nowMillis in occurrences.first().timeMillis..occurrences.last().timeMillis) {
            return occurrences[indexOfLastNotAfter(nowMillis)]
        }
        // 超出精确时刻表范围：结合表内数据与近似推算兜底
        return fallbackCandidates(Instant.ofEpochMilli(nowMillis).atZone(zone).year)
            .lastOrNull { it.timeMillis <= nowMillis }
            ?: fallbackCandidates(Instant.ofEpochMilli(nowMillis).atZone(zone).year).first()
    }

    /** 下一个节气（相对于 [nowMillis] 严格晚于当前时刻的第一次交节） */
    fun next(nowMillis: Long): TermOccurrence {
        val cur = current(nowMillis)
        val idx = indexOf(cur)
        if (idx >= 0) {
            val following = occurrences.getOrNull(idx + 1)
            if (following != null) return following
            // 落在时刻表最后一个节气内：向后近似推算
            val tail = fallbackCandidates(cur.calendarYear + 1).filter { it.timeMillis > cur.timeMillis }
            if (tail.isNotEmpty()) return tail.first()
        } else {
            val cands = fallbackCandidates(cur.calendarYear).filter { it.timeMillis > nowMillis }
            if (cands.isNotEmpty()) return cands.first()
        }
        return cur
    }

    /** 前后平移若干节气（用于详情页上/下一个节气），超出范围返回 null */
    fun shift(occ: TermOccurrence, delta: Int): TermOccurrence? {
        val idx = indexOf(occ)
        if (idx < 0) return null
        return occurrences.getOrNull(idx + delta)
    }

    /** “节气年”的立春所在公历年份：立春之前仍属于上一轮 */
    fun solarYearOf(nowMillis: Long): Int {
        val year = Instant.ofEpochMilli(nowMillis).atZone(zone).year
        val lichun = occurrenceOf(year, 0)?.timeMillis ?: return year
        return if (nowMillis >= lichun) year else year - 1
    }

    /**
     * 取某个节气年（[solarYear] 年立春起）中的第 [traditionalIndex] 个节气（0=立春 … 23=大寒）。
     * 小寒、大寒落在下一公历年。
     */
    fun occurrenceOf(solarYear: Int, traditionalIndex: Int): TermOccurrence? {
        if (traditionalIndex !in 0..23) return null
        val calIndex = (traditionalIndex + 2) % 24
        val calYear = if (traditionalIndex <= 21) solarYear else solarYear + 1
        val arr = tableTimes(calYear) ?: return null
        return TermOccurrence(calYear, calIndex, arr[calIndex])
    }

    /** 一整轮 24 个节气（立春 → 大寒） */
    fun cycle(solarYear: Int): List<TermOccurrence> =
        (0..23).mapNotNull { occurrenceOf(solarYear, it) }

    /** 距节气开始（交节时刻）已过几天，用于确定当前处于初候/二候/三候 */
    fun houIndex(occ: TermOccurrence, nowMillis: Long): Int {
        val days = ((nowMillis - occ.timeMillis) / DAY_MS).toInt().coerceAtLeast(0)
        return (days / 5).coerceAtMost(2)
    }

    /** 距节气开始已经过的天数（交节当日记为第 1 天） */
    fun dayOfTerm(occ: TermOccurrence, nowMillis: Long): Int =
        ((nowMillis - occ.timeMillis) / DAY_MS).toInt().coerceAtLeast(0) + 1

    /** 两个时刻之间相差的自然日天数（按节气时区的日历日计算，可为负） */
    fun daysBetween(fromMillis: Long, toMillis: Long): Long {
        val from = Instant.ofEpochMilli(fromMillis).atZone(zone).toLocalDate()
        val to = Instant.ofEpochMilli(toMillis).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(from, to)
    }

    fun localDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun localDateTime(millis: Long): LocalDateTime = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()

    // ---------------------------------------------------------------- internals

    private fun indexOfLastNotAfter(millis: Long): Int {
        var lo = 0
        var hi = occurrences.size - 1
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (occurrences[mid].timeMillis <= millis) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    private fun indexOf(occ: TermOccurrence): Int {
        var lo = 0
        var hi = occurrences.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val m = occurrences[mid]
            when {
                m.timeMillis < occ.timeMillis -> lo = mid + 1
                m.timeMillis > occ.timeMillis -> hi = mid - 1
                else -> return mid
            }
        }
        return -1
    }

    /** 取某公历年的 24 个时刻；不在表内时按寿星公式近似 */
    private fun tableTimes(calYear: Int): LongArray? {
        return rawTimes[calYear] ?: if (calYear in MIN_APPROX_YEAR..MAX_APPROX_YEAR) approxTimes(calYear) else null
    }

    private val rawTimes: Map<Int, LongArray> = times

    /** 某公历年前后三年的节气候选：表内年份用精确值，表外年份用寿星公式近似 */
    private fun fallbackCandidates(year: Int): List<TermOccurrence> {
        val out = ArrayList<TermOccurrence>(24 * 3)
        for (yy in intArrayOf(year - 1, year, year + 1)) {
            val arr = rawTimes[yy] ?: if (yy in MIN_APPROX_YEAR..MAX_APPROX_YEAR) approxTimes(yy) else null
            arr?.forEachIndexed { i, ms -> out.add(TermOccurrence(yy, i, ms)) }
        }
        out.sortBy { it.timeMillis }
        return out
    }

    /**
     * 寿星公式（21 世纪通用式）近似推算某公历年 24 个节气日期，时刻按当日 12:00（北京时间）。
     * 仅在超出精确时刻表范围时作为兜底。
     */
    private fun approxTimes(year: Int): LongArray {
        val out = LongArray(24)
        val y = year % 100 // 寿星公式中的年份取后两位
        for (i in 0..23) {
            val month = APPROX_MONTHS[i]
            val rawDay = (y * 0.2422 + CENTURY_21_C[i]).toInt() - y / 4
            val day = rawDay.coerceIn(1, java.time.YearMonth.of(year, month).lengthOfMonth())
            out[i] = LocalDateTime.of(year, month, day, 12, 0).atZone(zone).toInstant().toEpochMilli()
        }
        return out
    }

    companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
        private const val MIN_APPROX_YEAR = 1900
        private const val MAX_APPROX_YEAR = 2099

        /** 公历年内月份：小寒→冬至 所在的月份 */
        private val APPROX_MONTHS = intArrayOf(
            1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6,
            7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12
        )

        /** 21 世纪寿星公式常数 C（小寒→冬至） */
        private val CENTURY_21_C = doubleArrayOf(
            5.4055, 20.12, 3.87, 18.73, 5.63, 20.646, 4.81, 20.1,
            5.52, 21.04, 5.678, 21.37, 7.108, 22.83, 7.5, 23.13,
            7.646, 23.042, 8.318, 23.438, 7.438, 22.36, 7.18, 21.94
        )
    }
}