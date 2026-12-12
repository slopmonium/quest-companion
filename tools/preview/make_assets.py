#!/usr/bin/env python3
"""
Builds the sample images used by the preview server (./gradlew previewServer) and README screenshots.

Usage: python3 tools/preview/make_assets.py <path to a GregTech-Modern checkout (1.20.1 branch)>

Item icons are GregTech CEu Modern textures (LGPL-3.0), tinted per material the same way the game does.
Recipe pictures are a static approximation of what EMI draws, assembled from GregTech GUI textures.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

GT = Path(sys.argv[1]) / "src/main/resources/assets/gtceu/textures"
OUT = Path(__file__).resolve().parents[2] / "src/test/resources/preview/img"
OUT.mkdir(parents=True, exist_ok=True)
RECIPE_SCALE = 4   # recipe pictures are stored at 4 px per GUI pixel
PAD = 4            # must match RecipeCardMapper.PADDING
FONT = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26)


def tex(rel):
    img = Image.open(GT / rel).convert("RGBA")
    return img.crop((0, 0, 16, 16)) if img.height > img.width else img  # animated: first frame


def material(icon_set, part, rgb):
    """Material item = base texture multiplied by the material colour, with the untinted overlay on top."""
    base = tex(f"item/material_sets/{icon_set}/{part}.png")
    r, g, b = ((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255)
    px = base.load()
    for y in range(base.height):
        for x in range(base.width):
            pr, pg, pb, pa = px[x, y]
            px[x, y] = (pr * r // 255, pg * g // 255, pb * b // 255, pa)
    overlay = GT / f"item/material_sets/{icon_set}/{part}_overlay.png"
    if overlay.exists():
        base.alpha_composite(tex(f"item/material_sets/{icon_set}/{part}_overlay.png"))
    return base


def fluid(rgb):
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    for y in range(16):
        shade = 1.0 - (y % 4) * 0.05
        c = tuple(int(((rgb >> s) & 255) * shade) for s in (16, 8, 0))
        d.line([(1, y), (14, y)], fill=c + (255,))
    return img


def crafting_icon():
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, 14, 14], fill=(156, 112, 66, 255), outline=(84, 58, 30, 255))
    for i in (5, 10):
        d.line([(1, i), (14, i)], fill=(84, 58, 30, 255))
        d.line([(i, 1), (i, 14)], fill=(84, 58, 30, 255))
    return img


def xp_orb():
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 12, 12], fill=(150, 230, 60, 255), outline=(60, 120, 20, 255))
    d.ellipse([5, 5, 7, 7], fill=(230, 255, 170, 255))
    return img


STEEL, IRON, WROUGHT = 0x808080, 0xC8C8C8, 0xC8B4B4
icons = {
    "s_steel_ingot": material("metallic", "ingot", STEEL),
    "s_steel_plate": material("metallic", "plate", STEEL),
    "s_steel_dust": material("metallic", "dust", STEEL),
    "s_steel_nugget": material("metallic", "nugget", STEEL),
    "s_iron_dust": material("metallic", "dust", IRON),
    "s_wrought_dust": material("metallic", "dust", WROUGHT),
    "s_wrought_ingot": material("metallic", "ingot", WROUGHT),
    "s_oxygen": fluid(0x93C5E8),
    "s_ebf": tex("block/casings/solid/machine_casing_heatproof.png"),
    "s_circuit": tex("item/basic_electronic_circuit.png"),
    "s_lv_motor": tex("item/lv_electric_motor.png"),
    "c_ebf": tex("block/casings/solid/machine_casing_heatproof.png"),
    "c_crafting": crafting_icon(),
    "q_xp": xp_orb(),
    "q_bronze": tex("block/casings/solid/machine_casing_bronze_plated_bricks.png"),
    "q_steel_casing": tex("block/casings/solid/machine_casing_solid_steel.png"),
    "q_stainless": tex("block/casings/solid/machine_casing_clean_stainless_steel.png"),
    "q_mv_motor": tex("item/mv_electric_motor.png"),
}
for name, img in icons.items():
    img.save(OUT / f"{name}.png")

# ---- recipe pictures -------------------------------------------------------------------------
slot = Image.open(GT / "gui/base/slot.png").convert("RGBA")
fluid_slot = Image.open(GT / "gui/base/fluid_slot.png").convert("RGBA")
arrow = Image.open(GT / "gui/progress_bar/progress_bar_arrow.png").convert("RGBA").crop((0, 20, 20, 40))


def up(img, s=RECIPE_SCALE):
    return img.resize((img.width * s, img.height * s), Image.NEAREST)


def recipe(name, w, h, slots, arrows, texts):
    """slots: (x, y, kind, icon, amount) in content coords; kind = item|fluid|big."""
    W, H = (w + PAD * 2) * RECIPE_SCALE, (h + PAD * 2) * RECIPE_SCALE
    img = Image.new("RGBA", (W, H), (198, 198, 198, 255))
    d = ImageDraw.Draw(img)
    for x, y, kind, icon, amount in slots:
        X, Y = (x + PAD) * RECIPE_SCALE, (y + PAD) * RECIPE_SCALE
        if kind == "big":
            frame = slot.resize((26, 26), Image.NEAREST)
            img.paste(up(frame), (X, Y))
            img.alpha_composite(up(icons[icon]), (X + 5 * RECIPE_SCALE, Y + 5 * RECIPE_SCALE))
            size = 26
        else:
            img.paste(up(fluid_slot if kind == "fluid" else slot), (X, Y))
            if icon:
                img.alpha_composite(up(icons[icon]), (X + RECIPE_SCALE, Y + RECIPE_SCALE))
            size = 18
        if amount:
            tw = d.textlength(amount, font=FONT)
            d.text((X + size * RECIPE_SCALE - tw - 2 + 3, Y + size * RECIPE_SCALE - 30 + 3), amount, font=FONT, fill=(63, 63, 63))
            d.text((X + size * RECIPE_SCALE - tw - 2, Y + size * RECIPE_SCALE - 30), amount, font=FONT, fill=(255, 255, 255))
    for x, y in arrows:
        img.alpha_composite(up(arrow), ((x + PAD) * RECIPE_SCALE, (y + PAD) * RECIPE_SCALE))
    for x, y, text in texts:
        d.text(((x + PAD) * RECIPE_SCALE, (y + PAD) * RECIPE_SCALE), text, font=FONT, fill=(64, 64, 64))
    img.save(OUT / f"{name}.png")


gt_text = lambda eu, secs, k: [(0, 24, f"Usage: {eu} EU/t (LV)"), (0, 34, f"Duration: {secs} secs"), (0, 44, f"Temperature: {k} K")]
recipe("r_ebf_iron", 112, 54, [(0, 0, "item", "s_iron_dust", ""), (18, 0, "fluid", "s_oxygen", "200"), (72, 0, "item", "s_steel_ingot", "")],
       [(44, 0)], gt_text(120, 25, "1,000"))
recipe("r_ebf_dust", 112, 54, [(0, 0, "item", "s_steel_dust", ""), (72, 0, "item", "s_steel_ingot", "")],
       [(44, 0)], gt_text(120, 40, "1,000"))
recipe("r_nuggets", 116, 54, [(x * 18, y * 18, "item", "s_steel_nugget", "") for y in range(3) for x in range(3)] + [(90, 14, "big", "s_steel_ingot", "")],
       [(62, 17)], [])
recipe("r_macerate", 112, 54, [(0, 0, "item", "s_steel_ingot", ""), (72, 0, "item", "s_steel_dust", ""), (90, 0, "item", "s_steel_dust", "")],
       [(44, 0)], [(0, 24, "Usage: 2 EU/t (ULV)"), (0, 34, "Duration: 4.5 secs"), (0, 44, "Chance: 10% (+0.5%/tier)")])
print("wrote", len(list(OUT.glob("*.png"))), "images to", OUT)
