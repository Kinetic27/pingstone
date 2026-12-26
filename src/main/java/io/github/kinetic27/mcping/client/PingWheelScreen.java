package io.github.kinetic27.mcping.client;

import io.github.kinetic27.mcping.McPingConfig;
import io.github.kinetic27.mcping.PingType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class PingWheelScreen extends Screen {
    private final ClientLevel level;
    private final LocalPlayer player;
    private final List<PingType> layout = McPingConfig.WHEEL.stream().map(slot -> slot.get()).toList();

    public PingWheelScreen() {
        super(Component.translatable("screen.mcping.wheel"));
        this.level = this.minecraft.level;
        this.player = this.minecraft.player;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void tick() {
        if (!this.canSubmit()) {
            this.onClose();
        }
    }

    private boolean canSubmit() {
        return this.minecraft.gui.screen() == this && this.minecraft.gui.overlay() == null && this.minecraft.isWindowActive()
            && this.level != null && this.minecraft.level == this.level
            && this.player != null && this.minecraft.player == this.player && this.player.isAlive() && !this.player.isSpectator();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.onClose();
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (McPingClient.matchesActivationRelease(event)) {
            this.confirm();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (McPingClient.matchesActivationRelease(event)) {
            this.confirm();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void confirm() {
        PingType selected = this.canSubmit() ? PingType.selected(currentSector(), layout) : null;
        this.onClose();
        if (selected != null && this.minecraft.gui.screen() == null) {
            McPingClient.submitPing(selected);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft.gui.screen() == this) {
            // Consume the last drag delta while the cursor is still free, not as a camera turn.
            this.minecraft.mouseHandler.handleAccumulatedMovement();
            this.minecraft.gui.setScreen(null);
        }
    }

    @Override
    public void extractTransparentBackground(GuiGraphicsExtractor graphics) {
        // Keep the world undimmed while Screen still processes subtitles and Forge background events.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        PingVisuals.renderWheel(graphics, font, width / 2, height / 2, layout, currentSector(), scale(), true);
    }

    private float scale() {
        return Math.min(McPingConfig.WHEEL_SIZE.get() / 100.0F, (Math.min(width, height) - 4) / 192.0F);
    }

    private int currentSector() {
        var window = this.minecraft.getWindow();
        double dx = this.minecraft.mouseHandler.getScaledXPos(window) - this.width / 2;
        double dy = this.minecraft.mouseHandler.getScaledYPos(window) - this.height / 2;
        return PingType.sector(dx, dy, PingVisuals.WHEEL_DEADZONE_RADIUS * scale());
    }
}
