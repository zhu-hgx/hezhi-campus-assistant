#!/usr/bin/env python3
"""Generate launcher icons from the school emblem (white background)."""

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
LOGO = ROOT / "samples" / "school_logo.png"
WHITE = (255, 255, 255, 255)


def fit_logo(canvas_size: int, ratio: float) -> Image.Image:
    """透明正方形画布上居中放一枚校徽；ratio 是校徽占画布边长的比例。"""
    logo = Image.open(LOGO).convert("RGBA")
    target = max(1, round(canvas_size * ratio))
    logo = logo.resize((target, target), Image.LANCZOS)
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    offset = (canvas_size - target) // 2
    canvas.alpha_composite(logo, (offset, offset))
    return canvas


def main() -> None:
    legacy = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    foreground = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    for density, size in legacy.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        logo = fit_logo(size, 0.82)

        # 传统方形图标：四周为白底
        square = Image.new("RGBA", (size, size), WHITE)
        square.alpha_composite(logo)
        square.save(folder / "ic_launcher.png")

        # 传统圆形图标：白色圆底，圆外透明
        round_img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        d = ImageDraw.Draw(round_img)
        d.ellipse((0, 0, size - 1, size - 1), fill=WHITE)
        round_img.alpha_composite(logo)
        round_img.save(folder / "ic_launcher_round.png")

    for density, size in foreground.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        # Adaptive icon 背景层由颜色资源提供白色；前景校徽放在 66dp 安全区内
        fit_logo(size, 0.58).save(folder / "ic_launcher_foreground.png")

    print("icons written to", RES)


if __name__ == "__main__":
    main()
