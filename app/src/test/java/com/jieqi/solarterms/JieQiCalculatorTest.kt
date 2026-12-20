package com.jieqi.solarterms

import com.jieqi.solarterms.core.JieQiCalculator
import com.jieqi.solarterms.core.TermOccurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 针对节气计算核心的 JVM 单元测试。
 * 直接读取 app/src/main/assets/terms_times.txt（Gradle 单元测试的工作目录为 app/）。
 */
class JieQiCalculatorTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private lateinit var table: Map<Int, LongArray>
    private lateinit var calc: JieQiCalculator

    private fun ts(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0): Long =
        LocalDateTime.of(y, mo, d, h, mi, s).atZone(zone).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        val file = File("src/main/assets/terms_times.txt")
        assertTrue("terms_times.txt should exist at ${file.absolutePath}", file.exists())
        val map = HashMap<Int, LongArray>()
        file.readLines(Charsets.UTF_8).forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            val parts = line.split(" ")
            val year = parts[0].toInt()
            assertTrue("year $year should have 24 entries", parts.size == 25)
            map[year] = LongArray(24) { i ->
                val s = parts[i + 1]
                ts(
                    year,
                    s.substring(0, 2).toInt(),
                    s.substring(2, 4).toInt(),
                    s.substring(4, 6).toInt(),
                    s.substring(6, 8).toInt()
                )
            }
        }
        table = map
        calc = JieQiCalculator(table, zone)
    }

    @Test
    fun table_covers_2020_to_2060_with_24_strictly_increasing_terms() {
        assertEquals(41, table.size)
        assertTrue(table.containsKey(2020))
        assertTrue(table.containsKey(2060))
        for ((year, arr) in table) {
            assertEquals(24, arr.size)
            for (i in 1 until 24) {
                val gapDays = (arr[i] - arr[i - 1]) / JieQiCalculator.DAY_MS
                assertTrue("$year gap $i = $gapDays days should be in 14..16", gapDays in 14..16)
                assertTrue(arr[i] > arr[i - 1])
            }
        }
    }

    @Test
    fun known_published_times_match() {
        // 2024 立春 2月4日 16:27、2024 冬至 12月21日 17:21（四舍五入到分钟）
        assertEquals(ts(2024, 2, 4, 16, 27), table.getValue(2024)[2])
        assertEquals(ts(2024, 12, 21, 17, 21), table.getValue(2024)[23])
        // 2025 立春 2月3日 22:10
        assertEquals(ts(2025, 2, 3, 22, 10), table.getValue(2025)[2])
        // 2026 夏至 6月21日 16:25
        assertEquals(ts(2026, 6, 21, 16, 25), table.getValue(2026)[11])
        // 2026 立春 2月4日 04:02、春分 3月20日 22:46、冬至 12月22日 04:50
        assertEquals(ts(2026, 2, 4, 4, 2), table.getValue(2026)[2])
        assertEquals(ts(2026, 3, 20, 22, 46), table.getValue(2026)[5])
        assertEquals(ts(2026, 12, 22, 4, 50), table.getValue(2026)[23])
    }

    @Test
    fun current_and_next_on_2026_12_20() {
        val now = ts(2026, 12, 20, 17, 0)
        val cur = calc.current(now)
        assertEquals(2026, cur.calendarYear)
        assertEquals(22, cur.calendarIndex) // 大雪
        assertEquals(20, cur.traditionalIndex) // 传统序号 21 → 0-based 20
        assertEquals(ts(2026, 12, 7, 10, 53), cur.timeMillis)

        val next = calc.next(now)
        assertEquals(23, next.calendarIndex) // 冬至
        assertEquals(ts(2026, 12, 22, 4, 50), next.timeMillis)
        assertEquals(2L, calc.daysBetween(now, next.timeMillis))
    }

    @Test
    fun boundary_switches_exactly_at_occurrence_time() {
        val before = ts(2026, 12, 22, 4, 49, 59)
        val after = ts(2026, 12, 22, 4, 50, 0)
        assertEquals(22, calc.current(before).calendarIndex) // 大雪
        assertEquals(23, calc.current(after).calendarIndex)  // 冬至
        assertEquals(ts(2026, 12, 22, 4, 50), calc.current(after).timeMillis)
    }

    @Test
    fun hou_index_advances_every_five_days() {
        val cur = calc.current(ts(2026, 12, 20, 12, 0)) // 大雪，12-07 10:53 交节
        val start = cur.timeMillis
        val day = JieQiCalculator.DAY_MS
        assertEquals(0, calc.houIndex(cur, start))
        assertEquals(0, calc.houIndex(cur, start + 5 * day - 1))
        assertEquals(1, calc.houIndex(cur, start + 5 * day))
        assertEquals(1, calc.houIndex(cur, start + 10 * day - 1))
        assertEquals(2, calc.houIndex(cur, start + 10 * day))
        assertEquals(2, calc.houIndex(cur, ts(2026, 12, 20, 12, 0)))
    }

    @Test
    fun solar_year_starts_at_lichun() {
        // 2026-01-20（大寒）仍属于 2025 节气年（2025 立春 → 2026 大寒）
        assertEquals(2025, calc.solarYearOf(ts(2026, 1, 20, 12, 0)))
        // 2026-02-04 04:01 仍属于上一轮
        assertEquals(2025, calc.solarYearOf(ts(2026, 2, 4, 4, 1)))
        assertEquals(2026, calc.solarYearOf(ts(2026, 2, 4, 4, 3)))
        assertEquals(2026, calc.solarYearOf(ts(2026, 12, 20, 17, 0)))
    }

    @Test
    fun cycle_2026_runs_from_lichun_to_dahan_next_year() {
        val cycle = calc.cycle(2026)
        assertEquals(24, cycle.size)
        assertEquals(ts(2026, 2, 4, 4, 2), cycle.first().timeMillis) // 立春
        assertEquals(ts(2027, 1, 20, 15, 30), cycle.last().timeMillis) // 大寒
        // 小寒、大寒落在下一公历年
        val xiaohan = cycle[22]
        assertEquals(2027, xiaohan.calendarYear)
        assertEquals(0, xiaohan.calendarIndex)
        val dahan = calc.occurrenceOf(2026, 23)
        assertNotNull(dahan)
        assertEquals(1, dahan!!.calendarIndex)
        assertEquals(2027, dahan.calendarYear)
    }

    @Test
    fun shift_moves_to_previous_and_next_term() {
        val dongzhi = calc.current(ts(2026, 12, 22, 12, 0))
        val prev = calc.shift(dongzhi, -1)
        val next = calc.shift(dongzhi, 1)
        assertNotNull(prev)
        assertNotNull(next)
        assertEquals(22, prev!!.calendarIndex) // 大雪
        assertEquals(0, next!!.calendarIndex)  // 小寒
        assertEquals(2027, next.calendarYear)
    }

    @Test
    fun out_of_table_years_fall_back_to_approximation() {
        // 2099 不在精确表内，但寿星公式可给出近似日期
        val approx = calc.occurrenceOf(2099, 0) // 立春
        assertNotNull(approx)
        val dt = calc.localDateTime(approx!!.timeMillis)
        assertEquals(2099, dt.year)
        assertEquals(2, dt.monthValue)
        assertTrue("approx 立春 day=${dt.dayOfMonth}", dt.dayOfMonth in 3..5)

        // 2099 年中的 current/next 也能正常返回
        val mid = ts(2099, 6, 25, 12, 0)
        val cur = calc.current(mid)
        assertEquals(2099, cur.calendarYear)
        val next = calc.next(mid)
        assertTrue(next.timeMillis > mid)

        // 完全超出可推算范围则返回 null
        assertNull(calc.occurrenceOf(2200, 0))
    }
}