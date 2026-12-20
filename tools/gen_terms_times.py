# -*- coding: utf-8 -*-
"""生成 2020-2060 年 24 节气精确交节时刻表（北京时间 UTC+8）。
主算法：Swiss Ephemeris (pyswisseph) 求太阳视黄经达到 285°,300°,... 的时刻；
交叉校验：sxtwl（寿星天文历），两者差异应小于 1 分钟。
输出：terms_times.json  {"2020": ["010605:30", ... 24 项], ...}，按公历年内时间排序，从「小寒」到「冬至」。
"""
import json, datetime, sys
import swisseph as swe
import sxtwl

NAMES = ["小寒","大寒","立春","雨水","惊蛰","春分","清明","谷雨","立夏","小满","芒种","夏至",
         "小暑","大暑","立秋","处暑","白露","秋分","寒露","霜降","立冬","小雪","大雪","冬至"]
START_YEAR, END_YEAR = 2020, 2060

def swe_lon(jd_ut):
    pos = swe.calc_ut(jd_ut, swe.SUN, swe.FLG_SWIEPH | swe.FLG_SPEED)
    return pos[0][0], pos[0][3]

def swe_term(jd_guess, target):
    jd = jd_guess
    for _ in range(40):
        lon, spd = swe_lon(jd)
        diff = (target - lon + 180) % 360 - 180
        jd += diff / spd
        if abs(diff) < 1e-10:
            break
    return jd

def jd_to_dt_bj(jd):
    return datetime.datetime(2000, 1, 1, 12) + datetime.timedelta(days=jd - 2451545.0) + datetime.timedelta(hours=8)

def sxtwl_year_terms(year):
    """返回 {name: [datetime,...]}，sxtwl 的 jq 序号: 0=冬至,1=小寒,...,23=大雪"""
    out = {}
    d = datetime.date(year, 1, 1)
    while d.year == year:
        day = sxtwl.fromSolar(d.year, d.month, d.day)
        if day.hasJieQi():
            jq = day.getJieQi()
            name = NAMES[(jq - 1) % 24]  # jq=1 -> 小寒(索引0)
            jd = day.getJieQiJD()
            t = datetime.datetime(2000, 1, 1, 12) + datetime.timedelta(days=jd - 2451545.0)  # sxtwl 的 JD 已按北京时间表示
            out.setdefault(name, []).append(t)
        d += datetime.timedelta(days=1)
    return out

table = {}
max_diff = 0.0
for year in range(START_YEAR, END_YEAR + 1):
    sx = sxtwl_year_terms(year)
    entries = []
    for i, name in enumerate(NAMES):
        target = (285 + 15 * i) % 360
        # 小寒 ~ 1/5，往后每 15 天左右一个
        guess = swe.julday(year, 1, 1, 0) + 4 + i * 15.218
        jd = swe_term(guess, target)
        dt = jd_to_dt_bj(jd)
        assert dt.year == year, (year, name, dt)
        if name in sx:
            diff = abs((sx[name][0] - dt).total_seconds())
            max_diff = max(max_diff, diff)
            if diff > 90:
                print(f"WARN {year} {name}: swe={dt} sxtwl={sx[name][0]} diff={diff:.0f}s", file=sys.stderr)
        # 发布口径：四舍五入到分钟（与香港天文台、紫金山天文台公布时间一致）
        entries.append(dt + datetime.timedelta(seconds=30))
    entries.sort()
    table[str(year)] = [t.strftime("%m%d%H%M") for t in entries]

print("max diff (s) between swe and sxtwl:", max_diff)
with open("terms_times.json", "w", encoding="utf-8") as f:
    json.dump(table, f, ensure_ascii=False, separators=(",", ":"))
print("sample 2026:", table["2026"])
print("sample 2027 first 3:", table["2027"][:3])
print("bytes:", len(json.dumps(table, separators=(",", ":"))))

# 同时输出 App 直接读取的纯文本表：每行 "年份 MMDDHHMM x24"
with open("terms_times.txt", "w", encoding="utf-8") as f:
    f.write("# 24 节气交节时刻表（北京时间 UTC+8），2020-2060\n")
    f.write("# 每行：年份 + 24 个 MMDDHHMM，按公历年内时间排序，依次为 小寒→冬至\n")
    for y in range(START_YEAR, END_YEAR + 1):
        f.write(y.__str__() + " " + " ".join(table[str(y)]) + "\n")
print("txt written")
