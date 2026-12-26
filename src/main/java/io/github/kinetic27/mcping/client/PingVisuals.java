package io.github.kinetic27.mcping.client;

import io.github.kinetic27.mcping.McPingMod;
import io.github.kinetic27.mcping.PingType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

final class PingVisuals {
    static final int WHEEL_DEADZONE_RADIUS = 36;
    private static final int WHEEL_SIZE = 192;
    private static final int ICON_RADIUS = 60;
    private static final Identifier WHEEL = texture("wheel");
    private static final Identifier SECTOR = texture("sector");
    private static final Identifier ICONS = texture("pings");
    private static final Identifier MARKER = texture("marker");
    private static final Identifier PULSE = texture("pulse");
    private static final Component CANCEL = Component.translatable("wheel.mcping.cancel");

    private PingVisuals() {
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(McPingMod.MODID, "textures/gui/" + name + ".png");
    }

    static void renderWheel(GuiGraphicsExtractor g, Font font, int x, int y, List<PingType> layout, int sector,
                            float scale, boolean cancelHint) {
        PingType selected = PingType.selected(sector, layout);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale);
        image(g, WHEEL, 0, 0, WHEEL_SIZE, 0xFFFFFFFF);
        if (sector >= 0) {
            g.pose().pushMatrix();
            g.pose().rotate((float) angle(sector));
            image(g, SECTOR, 0, 0, WHEEL_SIZE, 0xFFFFFFFF);
            g.pose().popMatrix();
        }
        for (int i = 0; i < layout.size(); i++) {
            double angle = angle(i);
            int cx = (int) Math.round(ICON_RADIUS * Math.sin(angle));
            int cy = (int) Math.round(-ICON_RADIUS * Math.cos(angle));
            icon(g, layout.get(i), cx, cy, i == sector ? 28 : 21, 1.0F);
        }

        icon(g, selected, 0, cancelHint ? -13 : -8, 21, 1.0F);
        Component label = Component.translatable("ping.mcping." + selected.id());
        g.centeredText(font, label, 0, cancelHint ? 1 : 6, selected == PingType.GENERIC ? 0xFF62DFFF : 0xFFFFE6AD);
        if (cancelHint) {
            g.pose().translate(0, 15);
            g.pose().scale(0.72F);
            g.centeredText(font, CANCEL, 0, 0, 0xFFB5C4C7);
        }
        g.pose().popMatrix();
    }

    private static double angle(int sector) {
        return Math.TAU * sector / PingType.defaults().size();
    }

    static void renderWorldMarker(GuiGraphicsExtractor g, Font font, MarkerProjection p, PingType type,
                                  String sender, SmartTarget target, MarkerStyle style, long age, List<ScreenRectangle> labels) {
        float opacity = style.alpha(age);
        if (opacity < 0.01F) {
            return;
        }
        int x = p.x();
        int y = p.y();
        boolean edge = p.clamped();
        int size = Math.round((edge ? 24 : 30) * style.size() / 100.0F);
        int badgeY = edge ? y : Math.max(size / 2 + 2, y - size / 2 - 4);
        int color = type == PingType.GENERIC ? 0xFF59CCFF : type.color();
        if (edge) {
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().rotate(p.angle());
            g.pose().translate(size / 2 - 12, 0);
            for (int i = 0; i < 6; i++) {
                g.fill(14 + i, i - 6, 15 + i, 6 - i, tint(color, opacity));
            }
            g.pose().popMatrix();
        } else {
            float wave = age % 1050L / 1050.0F;
            image(g, PULSE, x, y, 10 + (int) (34 * wave), tint(color, (1.0F - wave) * opacity));
            g.fill(x - 1, y - 2, x + 1, y + 1, tint(color, opacity));
        }

        int bounce = (int) Math.round(6 * Math.sin(Math.PI * Math.min(1, age / 320.0)));
        image(g, MARKER, x, badgeY, size + bounce, tint(0xFFFFFFFF, opacity));
        g.pose().pushMatrix();
        g.pose().translate(x, badgeY);
        if (type == PingType.QUESTION) {
            g.pose().rotate((float) Math.sin(age / 330.0) * 0.25F);
        }
        icon(g, type, 0, 0, Math.round(size * 0.66F) + bounce, opacity);
        g.pose().popMatrix();

        String name = style.smart() ? font.plainSubstrByWidth(target.name().getString(), 116) : "";
        if (!style.labels() && name.isEmpty()) {
            return;
        }
        Component label = style.labels() ? Component.translatable("marker.mcping.label", sender, Math.round(p.distance())) : Component.empty();
        boolean block = !name.isEmpty() && !target.icon().isEmpty();
        int padding = block ? 18 : 0;
        int w = Math.max(font.width(label), font.width(name)) + padding + 8;
        int h = !name.isEmpty() && style.labels() ? 24 : block ? 20 : 14;
        if (w > g.guiWidth()) {
            return;
        }
        int left = Math.clamp(x - w / 2, 0, g.guiWidth() - w);
        boolean below = badgeY < h + size / 2 + 5;
        int top = below ? badgeY + size / 2 + 7 : badgeY - size / 2 - h - 3;
        // Keep badges at their world coordinates, staggering only nearby nameplates.
        for (int row = 0; row < 3; row++) {
            var box = new ScreenRectangle(left, top, w, h);
            if (box.top() < 0 || box.bottom() > g.guiHeight()) {
                return;
            }
            if (labels.stream().noneMatch(box::intersects)) {
                labels.add(box);
                g.fill(left, top, left + w, top + h, tint(0xFF05111A, opacity * 0.8F));
                int center = left + (w + padding) / 2;
                if (block && opacity > 0.10F) {
                    g.fakeItem(target.icon(), left + 3, top + h / 2 - 8);
                }
                if (!name.isEmpty()) {
                    g.centeredText(font, name, center, top + (style.labels() ? 3 : h / 2 - 4), tint(0xFFFFE4A3, opacity));
                }
                if (style.labels()) {
                    g.centeredText(font, label, center, top + h - 11, tint(0xFFFFFFFF, opacity));
                }
                return;
            }
            top += below ? h + 2 : -h - 2;
        }
    }

    static void icon(GuiGraphicsExtractor g, PingType type, int x, int y, int size, float opacity) {
        g.blit(GuiPipeline.TEXTURED, ICONS, x - size / 2, y - size / 2, type.iconIndex(), 0,
            size, size, 1, 1, PingType.choices().size() + 1, 1, tint(0xFFFFFFFF, opacity));
    }

    private static void image(GuiGraphicsExtractor g, Identifier texture, int x, int y, int size, int color) {
        g.blit(GuiPipeline.TEXTURED, texture, x - size / 2, y - size / 2, 0, 0, size, size, 1, 1, 1, 1, color);
    }

    private static int tint(int color, float opacity) {
        return Math.round(255 * opacity) << 24 | (color & 0xFFFFFF);
    }
}
