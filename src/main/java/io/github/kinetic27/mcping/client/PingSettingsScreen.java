package io.github.kinetic27.mcping.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.kinetic27.mcping.McPingConfig;
import io.github.kinetic27.mcping.PingNetwork;
import io.github.kinetic27.mcping.PingRules;
import io.github.kinetic27.mcping.PingTarget;
import io.github.kinetic27.mcping.PingType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

final class PingSettingsScreen extends Screen {
    private enum Page { DISPLAY, SOUND, WHEEL, SERVER }

    private static final int HEIGHT = 230;
    private static final int WHEEL_CENTER_Y = 55;
    private static final int GOLD = 0xFFFFD98F;
    private static final int AQUA = 0xFF7CE5EA;
    private static final List<PingType> SOUNDS = List.of(PingType.values());
    private final Screen parent;
    private final PingPreferences draft = new PingPreferences();
    private final SmartTarget sample = new SmartTarget(new PingTarget.Block(Identifier.withDefaultNamespace("diamond_ore")), Vec3.ZERO);
    private Page page = Page.DISPLAY;
    private PingType sound = PingType.GENERIC;
    private int slot;
    private int left, top, panelWidth, split, right, bodyY;
    private PingRules.Reply reply;
    private PingRules rules;
    private boolean requested;
    private long previewStart = Util.getMillis();

    PingSettingsScreen(Screen parent) {
        super(Component.translatable("screen.mcping.settings"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false; // The integrated server must keep processing rule queries.
    }

    @Override
    public void onClose() {
        if (parent == null) {
            // Consume the motion to Save or Cancel before the game grabs the mouse.
            minecraft.mouseHandler.handleAccumulatedMovement();
        }
        minecraft.gui.setScreen(parent);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("settings.mcping." + key, args);
    }

    private static Component pingName(PingType type) {
        return Component.translatable("ping.mcping." + type.id());
    }

    @Override
    protected void init() {
        panelWidth = Math.min(410, width - 12);
        left = (width - panelWidth) / 2;
        top = (height - HEIGHT) / 2;
        right = left + panelWidth - 9;
        split = left + Math.round(panelWidth * 0.42F);
        bodyY = top + 52;
        int tabWidth = (panelWidth - 16) / 4;
        for (Page tab : Page.values()) {
            Component name = text(tab.name().toLowerCase(Locale.ROOT));
            if (tab == page) {
                name = name.copy().withStyle(ChatFormatting.AQUA);
            }
            button(left + 9 + tab.ordinal() * tabWidth, top + 24, tabWidth - 2, name, () -> select(tab));
        }
        switch (page) {
            case DISPLAY -> displayControls();
            case SOUND -> soundControls();
            case WHEEL -> wheelControls();
            case SERVER -> serverControls();
        }
        int footerY = top + HEIGHT - 24;
        int w = (panelWidth - 26) / 3;
        button(left + 9, footerY, w, text("reset"), this::resetPage).active = page != Page.SERVER || canEditRules();
        button(right - 2 * w - 4, footerY, w, text("cancel"), this::onClose);
        button(right - w, footerY, w, text("save").copy().withStyle(ChatFormatting.GREEN), this::save);
    }

    private void select(Page tab) {
        page = tab;
        if (tab == Page.SERVER && !requested && minecraft.player != null) {
            requested = true;
            PingNetwork.CHANNEL.send(new PingRules.Request(Optional.empty()), PacketDistributor.SERVER.noArg());
        }
        rebuildWidgets();
    }

    void receiveRules(PingRules.Reply response) {
        if (requested && reply == null) {
            reply = response;
            rules = response.rules();
            if (page == Page.SERVER) {
                rebuildWidgets();
            }
        }
    }

    private boolean canEditRules() {
        return reply != null && reply.editable() && minecraft.player != null;
    }

    private void save() {
        draft.save();
        if (canEditRules() && !rules.equals(reply.rules())) {
            PingNetwork.CHANNEL.send(new PingRules.Request(Optional.of(rules)), PacketDistributor.SERVER.noArg());
        }
        onClose();
    }

    private void resetPage() {
        switch (page) {
            case DISPLAY -> draft.display(true);
            case SOUND -> draft.sound(true);
            case WHEEL -> draft.wheel(true);
            case SERVER -> rules = new PingRules(McPingConfig.SERVER_VISIBILITY_RANGE.getDefault(), McPingConfig.TEAM_ONLY.getDefault(),
                McPingConfig.COOLDOWN_TICKS.getDefault(), McPingConfig.BURST_LIMIT.getDefault());
        }
        rebuildWidgets();
    }

    private void displayControls() {
        // Leave room for the two-line sample with both scales at 150%.
        split = Math.max(split, left + 152);
        int w = right - split;
        int row = 19;
        sizeSlider(bodyY, "marker_size", draft.size, v -> draft.size = v);
        sizeSlider(bodyY + row, "info_text_size", draft.textSize, v -> draft.textSize = v);
        sizeSlider(bodyY + 2 * row, "info_box_size", draft.boxSize, v -> draft.boxSize = v);
        slider(split, bodyY + 3 * row, w, "duration", draft.durationMs, 1000, 10000, 100,
            v -> text("seconds", String.format(Locale.ROOT, "%.1f", v / 1000.0)), v -> {
                draft.durationMs = v;
                previewStart = Util.getMillis();
            });
        toggle(split, bodyY + 4 * row, w, "smart", draft.smart, v -> draft.smart = v);
        toggle(split, bodyY + 5 * row, w, "track", draft.track, v -> draft.track = v);
        toggle(split, bodyY + 6 * row, w, "labels", draft.labels, v -> draft.labels = v);
        toggle(split, bodyY + 7 * row, w, "far", draft.far, v -> draft.far = v);
        slider(left + 8, bodyY + 7 * row, split - left - 13, "opacity", draft.opacity, 20, 100, 1,
            PingSettingsScreen::percent, v -> draft.opacity = v);
    }

    private void sizeSlider(int y, String key, int initial, IntConsumer change) {
        slider(split, y, right - split, key, initial, McPingConfig.MIN_MARKER_SIZE, McPingConfig.MAX_MARKER_SIZE, 1,
            PingSettingsScreen::percent, change);
    }

    private void soundControls() {
        int w = right - split;
        slider(split, bodyY + 3, w, "volume", (int) Math.round(draft.volume * 100), 0, 100, 1,
            PingSettingsScreen::percent, v -> draft.volume = v / 100.0D);
        toggle(split, bodyY + 25, w, "self_sound", draft.selfSound, v -> draft.selfSound = v);
        cycle(bodyY + 57, pingName(sound), change -> {
            sound = SOUNDS.get(Math.floorMod(sound.ordinal() + change, SOUNDS.size()));
            rebuildWidgets();
        });
        slider(split, bodyY + 79, w, "effect", draft.effects.get(sound), 0, 100, 1, PingSettingsScreen::percent,
            v -> draft.effects.put(sound, v));
        button(split, bodyY + 108, w, text("preview"), () -> McPingClient.playSound(sound,
            (float) (draft.volume * draft.effects.get(sound) / 100.0), Vec3.ZERO, true));
    }

    private void wheelControls() {
        cycle(bodyY, text("slot." + slot), change -> {
            slot = Math.floorMod(slot + change, draft.layout.size());
            rebuildWidgets();
        });
        int cellWidth = (right - split + 2) / 4;
        for (PingType choice : PingType.choices()) {
            int i = choice.iconIndex();
            int x = split + (i % 4) * cellWidth;
            int y = bodyY + 22 + (i / 4) * 29;
            var builder = Button.builder(pingName(choice), b -> draft.layout.set(slot, choice))
                .bounds(x, y, cellWidth - 2, 27).tooltip(pingName(choice));
            addRenderableWidget(new Button.Plain(builder) {
                @Override
                protected void extractContents(GuiGraphicsExtractor g) {
                    boolean chosen = draft.layout.get(slot) == choice;
                    int color = chosen ? GOLD : isHighlighted() ? AQUA : 0xFF3A5261;
                    g.fill(getX(), getY(), getRight(), getBottom(), color);
                    g.fill(getX() + 1, getY() + 1, getRight() - 1, getBottom() - 1, chosen ? 0xFF25494E : 0xFF112532);
                    PingVisuals.icon(g, choice, getX() + getWidth() / 2, getY() + 13, 20, 1.0F);
                }
            });
        }
        slider(split, bodyY + 116, right - split, "wheel_size", draft.wheelSize, 75, 150, 1,
            PingSettingsScreen::percent, v -> draft.wheelSize = v);
        var mapping = McPingClient.ACTIVATE_KEY;
        int keyWidth = (split - left - 15) / 2;
        button(left + 8, bodyY + 116, keyWidth, text("default_key", mapping.getDefaultKey().getDisplayName()), () -> {
            draft.pingKey = mapping.getDefaultKey();
            draft.pingModifier = mapping.getDefaultKeyModifier();
            rebuildWidgets();
        }).active = !draft.pingKey.equals(mapping.getDefaultKey()) || draft.pingModifier != mapping.getDefaultKeyModifier();
        button(split - 5 - keyWidth, bodyY + 116, keyWidth, text("unbind"), () -> {
            draft.pingKey = InputConstants.UNKNOWN;
            draft.pingModifier = KeyModifier.NONE;
            rebuildWidgets();
        }).active = !draft.pingKey.equals(InputConstants.UNKNOWN);
    }

    private void serverControls() {
        if (rules == null) {
            return;
        }
        int x = left + 18;
        int w = panelWidth - 36;
        boolean edit = canEditRules();
        slider(x, bodyY + 8, w, "range", rules.range(), PingRules.MIN_RANGE, PingRules.MAX_RANGE, 1,
            v -> text("blocks", v), v -> rules = new PingRules(v, rules.teamOnly(), rules.cooldownTicks(), rules.burstLimit())).active = edit;
        toggle(x, bodyY + 33, w, "team", rules.teamOnly(),
            v -> rules = new PingRules(rules.range(), v, rules.cooldownTicks(), rules.burstLimit())).active = edit;
        slider(x, bodyY + 58, w, "cooldown", rules.cooldownTicks(), 0, PingRules.MAX_COOLDOWN, 1,
            v -> text("ticks", v), v -> rules = new PingRules(rules.range(), rules.teamOnly(), v, rules.burstLimit())).active = edit;
        toggle(x, bodyY + 83, w, "burst", rules.burstLimit(),
            v -> rules = new PingRules(rules.range(), rules.teamOnly(), rules.cooldownTicks(), v)).active = edit;
    }

    private Button button(int x, int y, int w, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, button -> action.run()).bounds(x, y, w, 18).build());
    }

    private void cycle(int y, Component label, IntConsumer change) {
        button(split, y, 22, Component.literal("<"), () -> change.accept(-1));
        button(split + 24, y, right - split - 48, label, () -> change.accept(1));
        button(right - 22, y, 22, Component.literal(">"), () -> change.accept(1));
    }

    private Button toggle(int x, int y, int w, String key, boolean initial, Consumer<Boolean> set) {
        return button(x, y, w, text(key).copy().append(": ").append(Component.translatable(initial ? "options.on" : "options.off")
            .withStyle(initial ? ChatFormatting.GREEN : ChatFormatting.GRAY)), () -> {
                set.accept(!initial);
                rebuildWidgets();
            });
    }

    private static Component percent(int value) {
        return Component.literal(value + "%");
    }

    private AbstractSliderButton slider(int x, int y, int w, String key, int initial, int min, int max, int step,
                                        IntFunction<Component> format, IntConsumer change) {
        return addRenderableWidget(new AbstractSliderButton(x, y, w, 18, Component.empty(), (double) (initial - min) / (max - min)) {
            { updateMessage(); }

            private int amount() {
                return min + step * (int) Math.round(value * (max - min) / step);
            }

            @Override
            protected void updateMessage() {
                setMessage(text(key).copy().append(": ").append(format.apply(amount())));
            }

            @Override
            protected void applyValue() {
                change.accept(amount());
            }
        });
    }

    private int previewX() {
        return (left + 4 + split) / 2;
    }

    private float previewScale() {
        return Math.min(110, split - left - 14) / 192.0F;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (page == Page.WHEEL && event.isLeftMouse()) {
            double x = (event.x() - previewX()) / previewScale();
            double y = (event.y() - bodyY - WHEEL_CENTER_Y) / previewScale();
            int selected = PingType.sector(x, y, PingVisuals.WHEEL_DEADZONE_RADIUS);
            if (selected >= 0 && Math.hypot(x, y) <= 96) {
                slot = selected;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int center = width / 2;
        g.fillGradient(left, top, left + panelWidth, top + HEIGHT, 0xFB102431, 0xFC07121C);
        g.fill(left, top, left + panelWidth, top + 1, GOLD);
        g.centeredText(font, title, center, top + 9, GOLD);
        int tabWidth = (panelWidth - 16) / 4;
        int activeX = left + 9 + page.ordinal() * tabWidth;
        g.fill(activeX, top + 43, activeX + tabWidth - 2, top + 45, AQUA);
        int x = previewX();
        if (page != Page.SERVER) {
            g.fill(left + 8, bodyY - 1, split - 5, bodyY + (page == Page.DISPLAY ? 130 : 138), 0x66000710);
        }
        switch (page) {
            case DISPLAY -> {
                long age = (Util.getMillis() - previewStart) % draft.durationMs;
                var p = new MarkerProjection(x, bodyY + 98, 24, false, 0);
                PingVisuals.renderWorldMarker(g, font, p, PingType.RESOURCE, "Steve", sample, draft.style(), age, new ArrayList<>());
            }
            case WHEEL -> {
                PingVisuals.renderWheel(g, font, x, bodyY + WHEEL_CENTER_Y, draft.layout, slot, previewScale(), false);
                g.centeredText(font, text("wheel_hint", draft.pingKeyName()), center, top + 193, AQUA);
            }
            case SOUND -> {
                PingVisuals.icon(g, sound, x, bodyY + 52, 52, 1.0F);
                g.centeredText(font, pingName(sound), x, bodyY + 88, GOLD);
                g.centeredText(font, text("sound_hint"), center, top + 193, AQUA);
            }
            case SERVER -> {
                if (rules == null) {
                    g.centeredText(font, text(requested ? "server_wait" : "server_offline"), center, bodyY + 60, GOLD);
                } else {
                    g.centeredText(font, text("server_hint"), center, bodyY + 111, AQUA);
                    if (!canEditRules()) {
                        g.centeredText(font, text("server_only"), center, bodyY + 128, GOLD);
                    }
                }
            }
        }
        super.extractRenderState(g);
    }
}
