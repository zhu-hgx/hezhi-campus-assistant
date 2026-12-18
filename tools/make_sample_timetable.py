#!/usr/bin/env python3
"""生成用于 OCR 与版面解析回归的合成课表样本（无任何真实个人数据）。"""

from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "assets" / "samples" / "timetable_sample.png"
EXPECTED = ROOT / "samples" / "timetable_sample_expected.json"
ASSET_EXPECTED = ROOT / "app" / "src" / "main" / "assets" / "samples" / "timetable_sample_expected.json"
FONT = "/system/fonts/NotoSansCJK-Regular.ttc"
FONT_BOLD = "/system/fonts/NotoSansCJK-Bold.ttc"

W = 1240
H = 1420
LEFT = 110
TOP = 300
HEADER_H = 78
ROW_H = 202
DAYS = ["星期一", "星期二", "星期三", "星期四", "星期五"]
PERIODS = ["1-2节", "3-4节", "5-6节", "7-8节", "9-10节"]

# 字体不存在时退回系统可选字体
if not Path(FONT).exists():
    FONT = "/system/fonts/FZZWXBTOT_Uni.ttf"
if not Path(FONT_BOLD).exists():
    FONT_BOLD = FONT


def font(size: int, bold: bool = False):
    path = FONT_BOLD if bold else FONT
    # Noto Sans CJK 的 .ttc 默认取第 0 个字面（JP）。课表样本必须用简体中文
    # （SC）字形，否则 ML Kit 的中文模型会把「数/学/治/媒/听」等字形误读。
    for index in range(10):
        try:
            face = ImageFont.truetype(path, size, index=index)
        except OSError:
            break
        if "SC" in face.getname()[0]:
            return face
    return ImageFont.truetype(path, size)


# 预设课程：块内只有课程名、周次、教室；星期/节次由版面位置决定，验证版面解析。
COURSES = [
    # (day_index 0..6, row_index 0..4, name, weeks, room, color)
    (0, 0, "高等数学", "1-16周", "教A101", "#E7F1EC"),
    (0, 1, "大学英语", "1-16周", "教B203", "#F7EEE1"),
    (1, 0, "计算机应用基础", "1-16周", "实训楼302", "#E8EEF8"),
    (1, 2, "体育与健康", "2-16周", "体育馆", "#EAF3E6"),
    (2, 1, "电工电子技术", "1-8周", "实训楼105", "#F4E9EC"),
    (2, 3, "机械制图", "1-16周(单)", "教C204", "#ECE8F6"),
    (3, 0, "思想政治", "1-16周", "教A205", "#F6EEE6"),
    (3, 2, "数字媒体技术", "1-8周", "机房401", "#E4F1F0"),
    (4, 1, "英语听说", "1-16周", "语音室202", "#EEF0F7"),
    (4, 3, "劳动教育", "1-8周", "教B101", "#F3F0E7"),
]

EXPECTED_COURSES = [
    {
        "name": name,
        "weeks": weeks,
        "weekday": day + 1,
        "startPeriod": row * 2 + 1,
        "endPeriod": row * 2 + 2,
        "classroom": room,
    }
    for day, row, name, weeks, room, _ in COURSES
]


def rounded_rect(draw: ImageDraw.ImageDraw, box, radius: int, fill: str, outline: str | None = None, width: int = 1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def wrap_text(draw: ImageDraw.ImageDraw, text: str, fnt, max_width: int) -> list[str]:
    lines: list[str] = []
    cur = ""
    for ch in text:
        if draw.textlength(cur + ch, font=fnt) <= max_width:
            cur += ch
        else:
            if cur:
                lines.append(cur)
            cur = ch
    if cur:
        lines.append(cur)
    return lines or [text]


def main() -> None:
    OUT.parent.mkdir(parents=True, exist_ok=True)
    EXPECTED.parent.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGB", (W, H), "#F7F9F8")
    d = ImageDraw.Draw(img)

    # 顶部标题
    d.text((60, 44), "合肥职业技术学校", font=font(44, True), fill="#15181C")
    d.text((60, 108), "2026—2027学年 第一学期 课程表", font=font(30), fill="#4E5560")
    d.text((60, 162), "2026.09 — 2027.01", font=font(24), fill="#7B818A")
    day_w = (W - LEFT - 40) / len(DAYS)
    table_top = 232

    # 表头
    rounded_rect(d, (40, table_top, W - 30, table_top + HEADER_H), 20, "#FFFFFF", "#DCE0E4", 2)
    d.text((40 + (LEFT - 40) / 2 - 30, table_top + 20), "节次", font=font(28, True), fill="#3F454D")
    for i, day in enumerate(DAYS):
        cx = LEFT + day_w * (i + 0.5)
        tw = d.textlength(day, font=font(30, True))
        d.text((cx - tw / 2, table_top + 19), day, font=font(30, True), fill="#2A2E34")

    # 网格
    grid_top = table_top + HEADER_H
    for r in range(len(PERIODS) + 1):
        y = grid_top + r * ROW_H
        d.line([(40, y), (W - 30, y)], fill="#DFE3E6", width=2)
    d.line([(40, grid_top), (40, grid_top + len(PERIODS) * ROW_H)], fill="#DFE3E6", width=2)
    d.line([(LEFT - 8, grid_top), (LEFT - 8, grid_top + len(PERIODS) * ROW_H)], fill="#DFE3E6", width=2)
    d.line([(W - 30, grid_top), (W - 30, grid_top + len(PERIODS) * ROW_H)], fill="#DFE3E6", width=2)
    for i in range(len(DAYS) + 1):
        x = LEFT + day_w * i
        d.line([(x, grid_top), (x, grid_top + len(PERIODS) * ROW_H)], fill="#E3E7EA", width=2)

    # 节次标签
    for r, label in enumerate(PERIODS):
        cy = grid_top + r * ROW_H + ROW_H / 2
        tw = d.textlength(label, font=font(26, True))
        d.text((40 + (LEFT - 40 - tw) / 2, cy - 18), label, font=font(26, True), fill="#3F454D")

    # 课程块
    for day, row, name, weeks, room, _color in COURSES:
        x0 = LEFT + day * day_w + 10
        x1 = LEFT + (day + 1) * day_w - 10
        y0 = grid_top + row * ROW_H + 10
        y1 = grid_top + (row + 1) * ROW_H - 10
        # 自检样本以“易读、接近打印课表”为优先：不要彩色底和装饰竖条。它们会增加
        # ML Kit 的行切分噪声（会把竖条识别成 “|”），而课表识别的用户原图多为白底。
        rounded_rect(d, (x0, y0, x1, y1), 18, "#FFFFFF", "#C9D0D6", 2)
        tx = x0 + 22
        ty = y0 + 16
        name_font = font(34)
        name_line_height = 44
        name_lines = wrap_text(d, name, name_font, int(x1 - tx - 12))
        if len(name_lines) > 2:
            name_font = font(28)
            name_line_height = 36
            name_lines = wrap_text(d, name, name_font, int(x1 - tx - 12))
        for line in name_lines:
            d.text((tx, ty), line, font=name_font, fill="#171A1E")
            ty += name_line_height
        ty += 4
        for line_text, fnt, fill in [(weeks, font(26), "#4B5563"), (room, font(26), "#4B5563")]:
            for line in wrap_text(d, line_text, fnt, int(x1 - tx - 12)):
                d.text((tx, ty), line, font=fnt, fill=fill)
                ty += 34

    # 底部标注
    d.text((60, H - 54), "（样本由 tools/make_sample_timetable.py 合成，仅用于 OCR 回归，不含真实个人信息）",
           font=font(20), fill="#8A9099")

    img.save(OUT, optimize=True)
    EXPECTED.write_text(
        json.dumps(
            {
                "image": str(OUT.relative_to(ROOT)),
                "school": "合肥职业技术学校",
                "note": "合成回归样本，非真实课表",
                "courses": EXPECTED_COURSES,
            },
            ensure_ascii=False,
            indent=2,
        ) + "\n",
        encoding="utf-8",
    )
    ASSET_EXPECTED.write_text(EXPECTED.read_text(encoding="utf-8"), encoding="utf-8")
    print(f"sample image: {OUT}")
    print(f"expected: {EXPECTED}")
    print(f"courses: {len(EXPECTED_COURSES)}")


if __name__ == "__main__":
    main()
