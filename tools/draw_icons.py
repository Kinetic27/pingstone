"""Generate the ping atlas in PingType declaration order (PyCairo)."""

from math import tau
from pathlib import Path

import cairo


SIZE = 128
OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/mcping/textures/gui/pings.png'
INK = 0x10121D
GOLD = (0xFFEFBC, 0xE9BB65)
BLUE = (0x76F3FF, 0x17AAFF)


def rgb(color):
    return tuple(((color >> shift) & 255) / 255 for shift in (16, 8, 0))


def paint(c, color, width=0, border=4):
    """Ink and shade the current path. A zero width denotes a filled silhouette."""
    y0, y1 = c.path_extents()[1::2]
    if border:
        c.set_line_width(width + 2 * border)
        path = c.copy_path()
        c.new_path()
        c.translate(0, 3)
        c.append_path(path)
        c.set_source_rgba(0, 0, 0, 0.55)
        c.stroke()
        c.translate(0, -3)
        c.append_path(path)
        c.set_source_rgb(*rgb(INK))
        c.stroke_preserve()
    if isinstance(color, tuple):
        gradient = cairo.LinearGradient(0, y0, 0, y1)
        for stop, tone in enumerate(color):
            gradient.add_color_stop_rgb(stop, *rgb(tone))
        c.set_source(gradient)
    else:
        c.set_source_rgb(*rgb(color))
    if width:
        c.set_line_width(width)
        c.stroke()
    else:
        c.fill()


def polygon(c, *points):
    c.move_to(*points[0])
    for point in points[1:]:
        c.line_to(*point)
    c.close_path()


def danger(c):
    polygon(c, (64, 16), (109, 103), (19, 103))
    paint(c, (0xFF5C70, 0xFA1C44), 12)
    polygon(c, (56, 50), (72, 50), (69, 75), (59, 75))
    c.new_sub_path()
    c.arc(64, 87, 7, 0, tau)
    paint(c, 0xFF5261, border=0)


def resource(c):
    polygon(c, (35, 19), (93, 19), (116, 49), (64, 112), (12, 49))
    paint(c, (0x5FFFE4, 0x0087B6), border=5)
    polygon(c, (12, 49), (35, 19), (41, 49))
    paint(c, 0xCEFFF9, border=0)
    polygon(c, (35, 19), (93, 19), (87, 49), (41, 49))
    paint(c, (0xC3FFF2, 0x4FFFD9), border=0)
    polygon(c, (93, 19), (116, 49), (87, 49))
    paint(c, 0x13CABF, border=0)
    polygon(c, (87, 49), (116, 49), (64, 112))
    paint(c, (0x019FAE, 0x005F92), border=0)
    polygon(c, (41, 49), (87, 49), (64, 112))
    paint(c, (0x8EFFF6, 0x02E6DE), border=0)


def gather(c):
    arrow = ((-38, -51), (-24, -37), (-10, -51), (-10, -10),
             (-51, -10), (-37, -24), (-51, -38))
    for sx in (-1, 1):
        for sy in (-1, 1):
            polygon(c, *((64 + sx * x, 64 + sy * y) for x, y in arrow))
            paint(c, (0xE9BFFF, 0xA568FF))


def monster(c):
    polygon(c, (12, 13), (43, 35), (64, 30), (85, 35), (116, 13),
            (110, 51), (116, 77), (88, 109), (64, 115), (40, 109),
            (12, 77), (18, 51))
    paint(c, (0xFFB454, 0xFF5047), border=5)
    for side in (-1, 1):
        c.save()
        c.translate(64, 0)
        c.scale(side, 1)
        polygon(c, (52, 13), (39, 46), (21, 35))
        paint(c, 0xFFE192, border=0)
        polygon(c, (6, 64), (38, 49), (34, 69), (9, 73))
        paint(c, INK, border=0)
        c.restore()
    polygon(c, (34, 79), (64, 84), (94, 79), (81, 99), (47, 99))
    paint(c, INK, border=0)
    for x in (49, 79):
        polygon(c, (x - 6, 81), (x + 6, 81), (x, 94))
        paint(c, 0xFFF1CA, border=0)


def retreat(c):
    for x in (18, 66):
        c.move_to(x + 40, 22)
        c.line_to(x, 64)
        c.line_to(x + 40, 106)
        paint(c, (0xFF909A, 0xFF324F), 19, border=5)


def push(c):
    polygon(c, (15, 98), (85, 28), (98, 41), (28, 111))
    paint(c, GOLD)
    c.move_to(26, 19)
    c.curve_to(66, 6, 111, 42, 104, 87)
    c.line_to(82, 57)
    c.line_to(71, 57)
    c.line_to(56, 42)
    c.line_to(56, 36)
    c.close_path()
    paint(c, GOLD)
    for x in (60, 90):
        c.move_to(x, 74)
        c.line_to(x + 19, 92)
        c.line_to(x, 110)
        paint(c, GOLD, 12)


def on_my_way(c):
    polygon(c, (51, 13), (77, 13), (77, 53), (110, 53), (64, 94),
            (18, 53), (51, 53))
    paint(c, BLUE)
    c.rectangle(26, 103, 76, 10)
    paint(c, 0x29C4FF, border=3)


def attack(c):
    for direction in (-1, 1):
        c.save()
        c.translate(64, 63)
        c.scale(direction, 1)
        polygon(c, (-48, 36), (-31, 19), (-42, 8), (-32, -2), (-21, 9),
                (34, -46), (48, -46), (48, -32), (-7, 23), (4, 34),
                (-6, 44), (-17, 33), (-34, 50), (-48, 50))
        paint(c, GOLD)
        polygon(c, (-21, 9), (34, -46), (48, -46), (-14, 16))
        paint(c, 0xFFF9DA, border=0)
        c.restore()


def help_flag(c):
    c.move_to(29, 28)
    c.curve_to(60, -1, 72, 45, 111, 15)
    c.line_to(102, 47)
    c.line_to(114, 67)
    c.curve_to(85, 94, 61, 55, 39, 81)
    c.close_path()
    paint(c, (0x63FFC4, 0x00D885))
    c.move_to(18, 20)
    c.line_to(36, 106)
    paint(c, (0x86FFDA, 0x07E490), 13)


def defend(c):
    polygon(c, (64, 13), (110, 26), (101, 81), (64, 112), (27, 81), (18, 26))
    paint(c, GOLD)
    polygon(c, (64, 31), (91, 39), (85, 72), (64, 91), (43, 72), (37, 39))
    paint(c, INK, border=0)
    polygon(c, (64, 41), (80, 46), (76, 67), (64, 78))
    paint(c, GOLD, border=0)


def question(c):
    c.move_to(34, 47)
    c.curve_to(34, 13, 94, 12, 94, 44)
    c.curve_to(94, 63, 64, 60, 64, 78)
    paint(c, (0xFFF460, 0xFFB700), 20)
    polygon(c, (64, 91), (76, 103), (64, 115), (52, 103))
    paint(c, 0xFFCF10, border=3)


def bait(c):
    c.move_to(41, 42)
    c.line_to(51, 85)
    c.curve_to(58, 115, 104, 109, 96, 75)
    c.line_to(96, 71)
    paint(c, GOLD, 15)
    polygon(c, (106, 77), (92, 46), (73, 75))
    paint(c, GOLD)
    polygon(c, (88, 70), (103, 70), (104, 79), (89, 80))
    paint(c, GOLD, border=0)
    c.arc(38, 29, 14, 0, tau)
    paint(c, GOLD, 11)


def generic(c):
    c.move_to(64, 82)
    c.curve_to(58, 76, 30, 60, 30, 44)
    c.curve_to(30, 1, 98, 1, 98, 44)
    c.curve_to(98, 60, 70, 76, 64, 82)
    paint(c, BLUE)
    c.arc(64, 43, 13, 0, tau)
    paint(c, INK, border=0)
    c.move_to(26, 76)
    c.line_to(64, 107)
    c.line_to(102, 76)
    paint(c, BLUE, 13)


def main():
    icons = (danger, resource, on_my_way, attack, help_flag, gather, question, monster,
             retreat, push, defend, bait, generic)
    atlas = cairo.ImageSurface(cairo.FORMAT_ARGB32, SIZE * len(icons), SIZE)
    c = cairo.Context(atlas)
    c.set_line_join(cairo.LINE_JOIN_ROUND)
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    for icon in icons:
        icon(c)
        c.translate(SIZE, 0)
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    atlas.write_to_png(str(OUTPUT))


if __name__ == '__main__':
    main()
