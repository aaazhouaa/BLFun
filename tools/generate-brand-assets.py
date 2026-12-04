#!/usr/bin/env python3
"""从手绘电视原图生成全部品牌资产（启动图标、开屏、关于页、README 图）。

原图是白纸底 RGB 位图，没有 alpha。这里把纸底全抠掉（包括笔触间的小缝隙），
只保留笔触本身和笔触围出的白屏幕；笔触外缘按蓝度估 alpha 并做去白底反预乘，
贴到深色背景上不会出现白边。白色屏幕保持不透明白，避免深色模式下凹出黑洞。

不预制圆角或遮罩：自适应图标交给桌面裁切，这里只保证图形落在 108dp 画布的安全区内。
仅依赖 Pillow；重跑后所有产物可复现。
"""

from pathlib import Path
from PIL import Image, ImageDraw
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "tools/icon-assets/brand-mark-source.png"
RES = ROOT / "app/src/main/res"

# 背景是暖白纸色；图形是可辨认的蓝色（B 明显大于 R）。
BG_CHROMA = 6.0
# 笔触核心的蓝度阈值：不透明的稳定笔触。
INK_CHROMA = 45.0
# 笔触外缘与地面涂鸦按蓝度换算 alpha，这个值对应「完全被笔触盖住」。
FULL_CHROMA = 130.0


def screen_area(paper: np.ndarray, chroma: np.ndarray) -> np.ndarray:
    """白屏幕：从图像中心出发、被笔触围住的同一片纸白。

    只能从中心取一块：电视脚下的地面涂鸦彼此也围出小片纸白，那些属于背景。
    """
    if not paper[paper.shape[0] // 2, paper.shape[1] // 2]:
        raise SystemExit("图像中心不在白色屏幕上，抠图阈值需要重调")
    marker = Image.fromarray(np.where(paper, 255, 0).astype(np.uint8), "L").copy()
    marker.load()
    ImageDraw.floodfill(marker, (paper.shape[1] // 2, paper.shape[0] // 2), 128, thresh=0)
    return np.asarray(marker) == 128


def cutout(path: Path) -> Image.Image:
    raw = np.asarray(Image.open(path).convert("RGB")).astype(np.float32)
    chroma = raw[..., 2] - raw[..., 0]

    # 纸底是近白且不带蓝：除白屏幕外，所有纸白都透明。
    paper = (raw.min(axis=2) >= 240.0) & (chroma <= BG_CHROMA)
    screen = screen_area(paper, chroma)

    # 笔触核心完全不透明；笔触外缘按蓝度给 alpha，地面涂鸦这类稀疏线条同理。
    stroke = np.clip(chroma / FULL_CHROMA, 0.0, 1.0)
    alpha = np.where(chroma >= INK_CHROMA, 1.0, stroke)
    alpha = np.where(paper & ~screen, 0.0, alpha)
    alpha = np.where(screen, 1.0, alpha)

    # 半透明像素 = alpha*笔触色 + (1-alpha)*纸白，反解出笔触色避免白边。
    with np.errstate(divide="ignore", invalid="ignore"):
        unmixed = (raw - (1.0 - alpha[..., None]) * 255.0) / np.maximum(alpha[..., None], 1e-3)
    partial = (alpha < 0.999) & (alpha > 0.0)
    color = np.where(partial[..., None], np.clip(unmixed, 0.0, 255.0), raw)

    return Image.fromarray(np.dstack([color, alpha * 255.0]).astype(np.uint8), "RGBA")


def trimmed(mark: Image.Image) -> Image.Image:
    box = mark.split()[3].point(lambda value: 255 if value > 8 else 0).getbbox()
    return mark.crop(box)


def centered(mark: Image.Image, canvas: int, side: int) -> Image.Image:
    """等比缩放到 side 边长，居中放进透明画布。"""
    scale = side / max(mark.size)
    size = (max(1, round(mark.width * scale)), max(1, round(mark.height * scale)))
    scaled = mark.resize(size, Image.LANCZOS)
    layer = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    layer.paste(scaled, ((canvas - size[0]) // 2, (canvas - size[1]) // 2), scaled)
    return layer


def rounded_icon(mark: Image.Image, size: int, scale: float = 0.76) -> Image.Image:
    """旧密度回退图标：白底圆角方块，图形居中。"""
    supersample = 4
    big = size * supersample
    canvas = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    plate = Image.new("L", (big, big), 0)
    ImageDraw.Draw(plate).rounded_rectangle(
        (0, 0, big - 1, big - 1), radius=int(big * 0.22), fill=255,
    )
    canvas.paste(Image.new("RGBA", (big, big), (255, 255, 255, 255)), (0, 0), plate)
    art = centered(mark, big, int(big * scale))
    canvas.alpha_composite(art)
    return canvas.resize((size, size), Image.LANCZOS)


def main() -> None:
    mark = trimmed(cutout(SOURCE))
    # 开屏与关于页共用同一张方形透明图，宽高比固定为 1，便于 Compose 侧对齐。
    brand = centered(mark, 768, 720)
    brand.save(RES / "drawable-nodpi/islet_splash.png", optimize=True)
    brand.save(RES / "drawable-nodpi/islet_about.png", optimize=True)
    brand.save(ROOT / "docs/icon.png", optimize=True)

    # 自适应图标：1080px 对应 108dp，图形 600px（60dp）完全落在中央 72dp 安全圆内。
    centered(mark, 1080, 600).save(RES / "drawable-nodpi/ic_launcher_adaptive_foreground.png", optimize=True)
    Image.new("RGBA", (1080, 1080), (255, 255, 255, 255)).save(
        RES / "drawable-nodpi/ic_launcher_adaptive_background.png"
    )

    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for density, size in densities.items():
        icon = rounded_icon(mark, size)
        icon.save(RES / f"mipmap-{density}/ic_launcher.png")
        if size == 192:
            icon.save(ROOT / "tools/icon-assets/legacy-launcher-192.png")
            icon.save(ROOT / "docs/settings-organizer/assets/app.png")

    render_preview(mark)


def render_preview(mark: Image.Image) -> None:
    """四种桌面遮罩的静态对照，检查图形不被裁切。"""
    shapes = ("Rounded-rectangle", "Circle", "Squircle", "Teardrop")
    art = centered(mark, 720, 600)
    backdrop = Image.new("RGBA", (720, 720), (0, 0, 0, 0))
    backdrop.alpha_composite(art)
    tiles = []
    for index, name in enumerate(shapes):
        mask = Image.new("L", (720, 720), 0)
        draw = ImageDraw.Draw(mask)
        if index == 0:
            draw.rounded_rectangle((0, 0, 719, 719), radius=162, fill=255)
        elif index == 1:
            draw.ellipse((0, 0, 719, 719), fill=255)
        elif index == 2:
            draw.rounded_rectangle((0, 0, 719, 719), radius=250, fill=255)
        else:
            # 水滴：左上/右上/左下圆角，右下直角。
            draw.rounded_rectangle((0, 0, 719, 719), radius=250, fill=255)
            draw.rectangle((480, 480, 719, 719), fill=255)
        tile = Image.new("RGBA", (320, 368), (32, 32, 38, 255))
        # 与桌面一致：先用遮罩裁一块白色底板，再把图形叠上去；
        # 不能用 putalpha 直接盖掉图形自带的透明区，否则透明处会变黑。
        plate = Image.new("RGBA", (720, 720), (255, 255, 255, 255))
        plate.putalpha(mask)
        clipped = Image.composite(plate, Image.new("RGBA", (720, 720), (0, 0, 0, 0)), mask)
        # 图案不裁：遮罩外的部分直接漏到深底上，一眼能看出哪里被桌面切掉。
        clipped.alpha_composite(art)
        tile.alpha_composite(clipped.resize((320, 320), Image.LANCZOS), (0, 0))
        draw_text = ImageDraw.Draw(tile)
        draw_text.text((12, 340), name, fill=(235, 235, 240, 255))
        tiles.append(tile)
    preview = Image.new("RGB", (320 * len(tiles) + 40, 408), (32, 32, 38))
    for index, tile in enumerate(tiles):
        preview.paste(tile, (20 + index * 320, 20), tile)
    preview.save(ROOT / "docs/adaptive-icon-preview.png")


if __name__ == "__main__":
    main()
