"""Generate transparent HUD textures with Python 3 and pycairo."""

from math import pi, tau
from pathlib import Path

import cairo


OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/mcping/textures/gui'
HALF = pi / 8
HUB = 36
RIM = 84


def radial(*stops):
    gradient = cairo.RadialGradient(0, 0, 0, 0, 0, stops[-1][0])
    for radius, rgba in stops:
        gradient.add_color_stop_rgba(radius / stops[-1][0], *(v / 255 for v in bytes.fromhex(rgba)))
    return gradient


def circle(ctx, radius, paint, width=0):
    ctx.arc(0, 0, radius, 0, tau)
    ctx.set_source(paint)
    if width:
        ctx.set_line_width(width)
        ctx.stroke()
    else:
        ctx.fill()


def wedge(ctx):
    ctx.new_path()
    ctx.arc(0, 0, 96, -HALF, HALF)
    ctx.arc_negative(0, 0, HUB, HALF, -HALF)
    ctx.close_path()


def wheel(ctx):
    # The longer cardinal rays dissolve into the world beyond the fine rim.
    cardinal = radial((36, '070b12f7'), (60, '111924e5'), (79, '14212ca2'), (96, '14212c00'))
    diagonal = radial((36, '0b121af2'), (60, '232c37d6'), (80, '24313da8'), (84, '24313d00'))
    circle(ctx, RIM, radial((36, '04070bff'), (55, '04070be0'), (84, '04070b00')))
    for i in range(8):
        wedge(ctx)
        ctx.set_source(diagonal if i % 2 else cardinal)
        ctx.fill()
        ctx.rotate(tau / 8)

    circle(ctx, RIM, cairo.SolidPattern(.93, .81, .56, .35), .58)
    ctx.rotate(HALF)
    ctx.set_source(radial((36, 'f4d897c6'), (66, 'dfc18b89'), (84, 'dfc18b4d'), (95, 'dfc18b00')))
    ctx.set_line_width(.75)
    for _ in range(8):
        ctx.move_to(HUB, 0)
        ctx.line_to(95, 0)
        ctx.rotate(tau / 8)
    ctx.stroke()

    circle(ctx, 41, radial((36, '00040acc'), (41, '00040a00')))
    circle(ctx, HUB, radial((10, '09131bf9'), (24, '0b232df9'), (33, '104151ff'), (36, '061820ff')))
    gold = cairo.LinearGradient(0, -36, 0, 36)
    gold.add_color_stop_rgb(0, 1, .92, .68)
    gold.add_color_stop_rgb(.52, .72, .54, .30)
    gold.add_color_stop_rgb(1, .96, .81, .48)
    circle(ctx, 35.9, gold, .65)
    circle(ctx, 34.1, gold, 1.05)


def sector(ctx):
    ctx.rotate(-pi / 2)
    wedge(ctx)
    ctx.set_source(radial((36, 'efbd6399'), (43, '37dedb6a'), (60, '1488a57d'),
                          (77, '2bc2c696'), (84, 'ffe4a7ba'), (96, 'f6d19000')))
    ctx.fill_preserve()
    ctx.clip()
    for width, alpha in [(8, .09), (4, .18), (1.5, .95)]:
        ctx.set_source_rgba(1, .88, .57, alpha)
        ctx.set_line_width(width)
        ctx.arc(0, 0, HUB, -HALF, HALF)
        ctx.arc_negative(0, 0, RIM, HALF, -HALF)
        ctx.close_path()
        ctx.stroke()


def marker(ctx):
    circle(ctx, 64, radial((55, '00020ae6'), (59, '00020a7c'), (64, '00020a00')))
    circle(ctx, 55, radial((0, '070d16fb'), (41, '0b1922fa'), (55, '164355ff')))
    circle(ctx, 53.5, cairo.SolidPattern(.96, .81, .54, .95), 3)


def pulse(ctx):
    circle(ctx, 64, radial((54, 'ffffff00'), (58, 'ffffff33'), (59, 'ffffffc0'),
                           (61, 'ffffffc0'), (62, 'ffffff33'), (64, 'ffffff00')))


if __name__ == '__main__':
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for draw, pixels, units in [(wheel, 512, 192), (sector, 512, 192), (marker, 128, 128), (pulse, 128, 128)]:
        surface = cairo.ImageSurface(cairo.FORMAT_ARGB32, pixels, pixels)
        context = cairo.Context(surface)
        context.set_antialias(cairo.ANTIALIAS_BEST)
        context.translate(pixels / 2, pixels / 2)
        context.scale(pixels / units, pixels / units)
        draw(context)
        surface.write_to_png(str(OUTPUT / f'{draw.__name__}.png'))
