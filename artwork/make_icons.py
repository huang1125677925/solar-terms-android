# -*- coding: utf-8 -*-
"""由 image_gen 生成的 2048px 原图制作 Android 图标资源 + 小组件预览图。"""
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "artwork")
RES = os.path.join(ROOT, "app", "src", "main", "res")

src = Image.open(os.path.join(ART, "icon_raw.png")).convert("RGB")
W, H = src.size
print("source:", W, H)

# ---------- 1. 传统方形图标（圆角 / 圆形） ----------
def rounded_mask(size, radius, circle=False):
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    if circle:
        d.ellipse((0, 0, size - 1, size - 1), fill=255)
    else:
        d.rounded_rectangle((0, 0, size - 1, size - 1), radius=int(radius), fill=255)
    return m

DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for dpi, px in DENSITIES.items():
    folder = os.path.join(RES, "mipmap-" + dpi)
    os.makedirs(folder, exist_ok=True)
    base = src.resize((px * 4, px * 4), Image.LANCZOS)
    sq = Image.new("RGBA", (px * 4, px * 4), (0, 0, 0, 0))
    sq.paste(base, (0, 0))
    sq.putalpha(rounded_mask(px * 4, px * 4 * 0.225))
    sq.resize((px, px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher.png"))
    rd = Image.new("RGBA", (px * 4, px * 4), (0, 0, 0, 0))
    rd.paste(base, (0, 0))
    rd.putalpha(rounded_mask(px * 4, 0, circle=True))
    rd.resize((px, px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_round.png"))

# ---------- 2. 自适应图标前景（108dp 画布，主体略缩小 + 镜像延展背景） ----------
arr = np.asarray(src)
SHRINK = 0.82  # 原图占画布的比例（自适应图标可见区约为画布的 66.7%）
pad = int(round(W * (1 - SHRINK) / 2))
padded = np.pad(arr, ((pad, pad), (pad, pad), (0, 0)), mode="reflect")
fg = Image.fromarray(padded)
for dpi, px in {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}.items():
    folder = os.path.join(RES, "mipmap-" + dpi)
    fg.resize((px, px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_foreground.png"))

# 背景渐变色取自原图角落像素
tl = tuple(int(v) for v in arr[12, 12])
br = tuple(int(v) for v in arr[-13, -13])
print("corner colors: #%02X%02X%02X -> #%02X%02X%02X" % (tl + br))
bg_xml = f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient android:angle="315" android:startColor="#{tl[0]:02X}{tl[1]:02X}{tl[2]:02X}" android:endColor="#{br[0]:02X}{br[1]:02X}{br[2]:02X}" android:type="linear" />
</shape>
'''
os.makedirs(os.path.join(RES, "drawable"), exist_ok=True)
open(os.path.join(RES, "drawable", "ic_launcher_background.xml"), "w").write(bg_xml)

adapt = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
'''
os.makedirs(os.path.join(RES, "mipmap-anydpi-v26"), exist_ok=True)
open(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"), "w").write(adapt)
open(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher_round.xml"), "w").write(adapt)

# ---------- 3. 自适应图标预览（自检裁切效果） ----------
def adaptive_preview(size=432, shape="circle"):
    canvas = Image.new("RGBA", (size, size), tl + (255,))
    f = fg.resize((size, size), Image.LANCZOS)
    canvas.paste(f, (0, 0))
    # 可见区为中间 72/108
    v = int(size * 72 / 108)
    off = (size - v) // 2
    vis = canvas.crop((off, off, off + v, off + v))
    mask = Image.new("L", (v, v), 0)
    d = ImageDraw.Draw(mask)
    if shape == "circle":
        d.ellipse((0, 0, v - 1, v - 1), fill=255)
    else:
        d.rounded_rectangle((0, 0, v - 1, v - 1), radius=int(v * 0.28), fill=255)
    out = Image.new("RGBA", (v, v), (0, 0, 0, 0))
    out.paste(vis, (0, 0), mask)
    return out

pv = Image.new("RGBA", (432 * 2 + 60, 432), (245, 242, 236, 255))
pv.paste(adaptive_preview(432, "circle"), (20, 0), adaptive_preview(432, "circle"))
pv.paste(adaptive_preview(432, "squircle"), (472, 0), adaptive_preview(432, "squircle"))
pv.convert("RGB").save(os.path.join(ART, "icon_preview.png"))

# README 用大图标
src.resize((512, 512), Image.LANCZOS).save(os.path.join(ART, "ic_launcher_512.png"))

# ---------- 4. 小组件预览图 ----------
def make_widget_preview():
    Wp, Hp = 720, 340
    S = 2  # 超采样
    w, h = Wp * S, Hp * S
    # 对角渐变（冬：蓝）
    c1 = np.array([0x5F, 0x93, 0xC8], dtype=float)
    c2 = np.array([0x29, 0x48, 0x73], dtype=float)
    yy, xx = np.mgrid[0:h, 0:w]
    t = np.clip((xx / w * 0.55 + yy / h * 0.45), 0, 1)[..., None]
    grad = (c1 * (1 - t) + c2 * t).astype(np.uint8)
    img = Image.fromarray(grad, "RGB").convert("RGBA")
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=40 * S, fill=255)
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    d = ImageDraw.Draw(out)
    font_bold = "/opt/vm/preinstall/npm-global/lib/node_modules/@larksuite/whiteboard-cli/dist/fonts/NotoSansSC-Bold.ttf"
    font_reg = "/opt/vm/preinstall/npm-global/lib/node_modules/@larksuite/whiteboard-cli/dist/fonts/NotoSansSC-Regular.ttf"
    f_label = ImageFont.truetype(font_bold, 22 * S)
    f_date = ImageFont.truetype(font_reg, 22 * S)
    f_name = ImageFont.truetype(font_bold, 62 * S)
    f_py = ImageFont.truetype(font_reg, 24 * S)
    f_sub = ImageFont.truetype(font_reg, 25 * S)
    padx = 34 * S
    d.text((padx, 24 * S), "廿四节气 · 冬", font=f_label, fill=(255, 255, 255, 217))
    right = "12月7日 10:52 交节"
    tw = d.textlength(right, font=f_date)
    d.text((w - padx - tw, 24 * S), right, font=f_date, fill=(255, 255, 255, 217))
    d.text((padx, 62 * S), "大雪", font=f_name, fill=(255, 255, 255, 255))
    nw = d.textlength("大雪", font=f_name)
    d.text((padx + nw + 18 * S, 62 * S + 46 * S), "Dà xuě", font=f_py, fill=(255, 255, 255, 191))
    d.text((padx, 226 * S), "距「冬至」还有 2 天 · 二候 · 虎始交", font=f_sub, fill=(255, 255, 255, 242))
    out = out.resize((Wp, Hp), Image.LANCZOS)
    os.makedirs(os.path.join(RES, "drawable-nodpi"), exist_ok=True)
    out.save(os.path.join(RES, "drawable-nodpi", "widget_preview.png"))
    out.save(os.path.join(ART, "widget_preview.png"))
    print("widget preview saved")

make_widget_preview()
print("done")