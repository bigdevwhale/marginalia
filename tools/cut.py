"""Cuts the Codex sheets in art/sheets into the app's pictures (res/drawable-nodpi), and makes the launcher icon.

    python tools/cut.py            # everything
    python tools/cut.py hero dr1   # only these sheets

st_<stage>      stage miniatures (whole pictures)
hero_<0..7>     walk, pickaxe, tired, twig, climb, kneel, asleep, rejoice
g_<0..15>       guardians (order of GUARDIANS in gen_art.py)
wanted_<0..3>   the wanted poster as it gets better
it_<name>       branch, leaf, gold, indulgence, file, seal, pick, quill
dr_<0..59>      drolleries (order of DROLLERIES in gen_art.py)
bg_page         an empty manuscript page
The magenta background is flood-filled from the edges, plus enclosed pure-magenta holes; each frame is cropped to its picture.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
SHEETS = ROOT / "art" / "sheets"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
ITEMS = ["branch", "leaf", "gold", "indulgence", "file", "seal", "pick", "quill"]


def dist(arr):
    r, g, b = arr[..., 0].astype(float), arr[..., 1].astype(float), arr[..., 2].astype(float)
    return np.sqrt((255 - r) ** 2 + g ** 2 + (255 - b) ** 2)


def key(im):
    arr = np.array(im.convert("RGBA"))
    d = dist(arr)
    near = d < 110
    lab, _ = ndimage.label(near)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    bg = np.isin(lab, list(edge))
    lab2, n2 = ndimage.label(d < 40)
    if n2:
        sizes = ndimage.sum(np.ones_like(lab2), lab2, range(n2 + 1))
        holes = np.isin(lab2, [k for k in range(1, n2 + 1) if sizes[k] >= 25])
        bg = bg | ndimage.binary_dilation(holes, iterations=2) & near
    alpha = arr[..., 3].astype(float)
    alpha[bg & (d < 70)] = 0
    fringe = bg & (d >= 70)
    k = np.clip((110 - d) / 40, 0, 1)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(fringe, ch - (ch - arr[..., 1]) * k, ch).astype(np.uint8)
    alpha = np.where(fringe, alpha * (1 - k), alpha)
    arr[..., 3] = alpha.astype(np.uint8)
    # pink cast left along the cut
    r, g, b = (arr[..., i].astype(float) for i in range(3))
    m = np.minimum(r, b) - g
    band = ndimage.binary_dilation(arr[..., 3] < 20, iterations=4) & (arr[..., 3] > 0)
    pink = (band & (m > 20)) | ((arr[..., 3] > 0) & (m > 60))
    kk = np.clip((m - 20) / 70, 0, 1)
    for c, ch in ((0, r), (2, b)):
        arr[..., c] = np.where(pink, ch - (ch - g) * np.maximum(kk, 0.6), ch).astype(np.uint8)
    a = arr[..., 3].astype(float)
    arr[..., 3] = np.where(pink, a * (1 - 0.85 * kk), a).astype(np.uint8)
    return Image.fromarray(arr)


def border_clean(cell):
    arr = np.array(cell)
    lab, n = ndimage.label(arr[:, :, 3] > 30)
    if not n:
        return cell
    sizes = ndimage.sum(np.ones_like(lab), lab, range(n + 1))
    big = max(range(1, n + 1), key=lambda k: sizes[k])
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    for k in edge:
        if k != big:
            arr[lab == k, 3] = 0
    # specks far smaller than the picture
    for k in range(1, n + 1):
        if sizes[k] < 40:
            arr[lab == k, 3] = 0
    return Image.fromarray(arr)


def frames(sheet, cols, rows, size):
    im = key(Image.open(sheet))
    w, h = im.size
    cw, ch = w / cols, h / rows
    out = []
    for j in range(rows):
        for i in range(cols):
            cell = border_clean(im.crop((int(i * cw), int(j * ch), int((i + 1) * cw), int((j + 1) * ch))))
            box = cell.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox()
            cell = cell.crop(box) if box else cell
            cell.thumbnail((size, size), Image.LANCZOS)
            out.append(cell)
    return out


def save(im, name, q=88):
    im.save(OUT / f"{name}.webp", "WEBP", quality=q, method=6)


def want(name, w):
    return (SHEETS / f"{name}.png").exists() and (not w or name in w)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    w = set(sys.argv[1:])
    for f in sorted(SHEETS.glob("st_*.png")):
        if w and f.stem not in w and "st" not in w:
            continue
        g = Image.open(f).convert("RGB")
        g = g.resize((960, round(960 * g.height / g.width)), Image.LANCZOS)
        save(g, f.stem, 80)
    print("stages")
    if want("hero", w):
        for n, fr in enumerate(frames(SHEETS / "hero.png", 4, 2, 360)):
            save(fr, f"hero_{n}")
        print("hero")
    if want("heroine", w):
        for n, fr in enumerate(frames(SHEETS / "heroine.png", 4, 2, 360)):
            save(fr, f"heroine_{n}")
        print("heroine")
    for sheet, start in (("guardians1", 0), ("guardians2", 8)):
        if want(sheet, w):
            for n, fr in enumerate(frames(SHEETS / f"{sheet}.png", 4, 2, 380)):
                save(fr, f"g_{start + n}")
            print(sheet)
    if want("wanted", w):
        for n, fr in enumerate(frames(SHEETS / "wanted.png", 2, 2, 520)):
            save(fr, f"wanted_{n}")
        print("wanted")
    if want("wantedf", w):
        for n, fr in enumerate(frames(SHEETS / "wantedf.png", 2, 2, 520)):
            save(fr, f"wantedf_{n}")
        print("wantedf")
    if want("items", w):
        for name, fr in zip(ITEMS, frames(SHEETS / "items.png", 4, 2, 220)):
            save(fr, f"it_{name}")
        print("items")
    for s in range(1, 9):
        name = f"dr{s}"
        if want(name, w):
            rows = 1 if s == 8 else 2
            for n, fr in enumerate(frames(SHEETS / f"{name}.png", 4, rows, 300)):
                save(fr, f"dr_{(s - 1) * 8 + n}")
            print(name)
    if want("page", w):
        g = Image.open(SHEETS / "page.png").convert("RGB")
        g = g.resize((720, round(720 * g.height / g.width)), Image.LANCZOS)
        save(g, "bg_page", 78)
        print("page")
    if want(ICON_SHEET, w) or "icon" in w:
        icon()


ICON_SHEET = "icon_b"          # the lion paying a twig
ICON_BG = (0x24, 0x3A, 0x78)   # muted lapis, the app's own


def icon():
    """The lion on a flat background: the background is keyed out (flood from the edges) so the launcher's own
    shape and colour sit behind him; the monochrome icon is his silhouette."""
    src = Image.open(SHEETS / f"{ICON_SHEET}.png").convert("RGB")
    arr = np.array(src).astype(int)
    bg = np.median(np.concatenate([arr[:8].reshape(-1, 3), arr[-8:].reshape(-1, 3), arr[:, :8].reshape(-1, 3), arr[:, -8:].reshape(-1, 3)]), axis=0)
    near = np.sqrt(((arr - bg) ** 2).sum(-1)) < 70
    lab, _ = ndimage.label(near)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    back = np.isin(lab, list(edge))
    alpha = (~back).astype(np.uint8) * 255
    alpha = np.array(Image.fromarray(alpha).filter(__import__("PIL.ImageFilter", fromlist=["x"]).GaussianBlur(1.2)))
    rgba = np.dstack([np.array(src), alpha]).astype(np.uint8)
    subj = Image.fromarray(rgba, "RGBA")
    # crop to the subject and fit it into the adaptive icon's safe circle (about 60% of the canvas)
    box = subj.getbbox()
    subj = subj.crop(box)
    k = 432 * 0.50 / max(subj.size)
    subj = subj.resize((round(subj.width * k), round(subj.height * k)), Image.LANCZOS)
    fg = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
    fg.paste(subj, ((432 - subj.width) // 2, (432 - subj.height) // 2), subj)
    save(fg, "ic_launcher_fg", 92)
    mono = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
    white = Image.new("RGBA", subj.size, (255, 255, 255, 255))
    mono.paste(white, ((432 - subj.width) // 2, (432 - subj.height) // 2), subj.split()[3])
    save(mono, "ic_launcher_mono", 92)
    print("icon_bg #%02X%02X%02X" % ICON_BG)
    full = Image.new("RGBA", (432, 432), ICON_BG + (255,))
    full.alpha_composite(fg)
    big = full.crop((54, 54, 378, 378)).resize((512, 512), Image.LANCZOS)
    m = Image.new("L", (512, 512), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, 511, 511), 112, fill=255)
    logo = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    logo.paste(big, (0, 0), m)
    (ROOT / "docs").mkdir(exist_ok=True)
    logo.save(ROOT / "docs/logo.png")
    big.convert("RGB").save(ROOT / "docs/icon-512.png")
    print("icon")


if __name__ == "__main__":
    main()
