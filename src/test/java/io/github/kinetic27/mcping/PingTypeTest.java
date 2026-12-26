package io.github.kinetic27.mcping;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PingTypeTest {
    private static final double DEADZONE = 18.0D;

    @Test
    void centerDragStaysGeneric() {
        assertEquals(-1, PingType.sector(0.0D, 0.0D, DEADZONE));
        assertEquals(-1, PingType.sector(10.0D, 8.0D, DEADZONE));
        assertEquals(PingType.GENERIC, PingType.selected(-1, PingType.defaults()));
    }

    @Test
    void directionsRunClockwiseFromTop() {
        assertEquals(0, PingType.sector(0.0D, -40.0D, DEADZONE));
        assertEquals(1, PingType.sector(40.0D, -40.0D, DEADZONE));
        assertEquals(2, PingType.sector(40.0D, 0.0D, DEADZONE));
        assertEquals(3, PingType.sector(40.0D, 40.0D, DEADZONE));
        assertEquals(4, PingType.sector(0.0D, 40.0D, DEADZONE));
        assertEquals(5, PingType.sector(-40.0D, 40.0D, DEADZONE));
        assertEquals(6, PingType.sector(-40.0D, 0.0D, DEADZONE));
        assertEquals(7, PingType.sector(-40.0D, -40.0D, DEADZONE));
    }

    @Test
    void shallowDragsStayInCardinalSectors() {
        assertEquals(PingType.ON_MY_WAY, defaultDrag(60.0D, 20.0D));
        assertEquals(PingType.HELP, defaultDrag(20.0D, 60.0D));
        assertEquals(PingType.QUESTION, defaultDrag(-60.0D, 20.0D));
        assertEquals(PingType.DANGER, defaultDrag(20.0D, -60.0D));
    }

    @Test
    void deadzoneIncludesItsCircularBoundary() {
        assertEquals(PingType.GENERIC, defaultDrag(0.0D, -DEADZONE));
        assertEquals(PingType.DANGER, defaultDrag(0.0D, -Math.nextUp(DEADZONE)));
        assertEquals(-1, PingType.sector(3.0D, 4.0D, 5.0D));
        assertEquals(3, PingType.sector(4.0D, 4.0D, 5.0D));
    }

    @Test
    void topSectorSpansTwentyTwoAndAHalfDegreesOnEitherSide() {
        assertEquals(PingType.DANGER, dragAtDegrees(22.49D));
        assertEquals(PingType.RESOURCE, dragAtDegrees(22.51D));
        assertEquals(PingType.MONSTER, dragAtDegrees(337.49D));
        assertEquals(PingType.DANGER, dragAtDegrees(337.51D));
    }

    private static PingType dragAtDegrees(double clockwiseFromTop) {
        double angle = Math.toRadians(clockwiseFromTop);
        return defaultDrag(40.0D * Math.sin(angle), -40.0D * Math.cos(angle));
    }

    private static PingType defaultDrag(double dx, double dy) {
        return PingType.selected(PingType.sector(dx, dy, DEADZONE), PingType.defaults());
    }

    @Test
    void remappingChangesOnlyTheChosenSlotAndKeepsCenterGeneric() {
        List<PingType> layout = new ArrayList<>(PingType.defaults());
        layout.set(5, PingType.DEFEND);
        assertEquals(PingType.DEFEND, PingType.selected(PingType.sector(-40.0D, 40.0D, DEADZONE), layout));
        assertEquals(PingType.HELP, PingType.selected(PingType.sector(0.0D, 40.0D, DEADZONE), layout));
        assertEquals(PingType.GENERIC, PingType.selected(PingType.sector(0.0D, 0.0D, DEADZONE), layout));
        assertEquals(PingType.GATHER, defaultDrag(-40.0D, 40.0D));
    }

    @Test
    void wheelAndIconsFollowClockwiseOrderWithExtrasBeforeCenter() {
        List<PingType> choices = List.of(PingType.DANGER, PingType.RESOURCE, PingType.ON_MY_WAY, PingType.ATTACK,
                PingType.HELP, PingType.GATHER, PingType.QUESTION, PingType.MONSTER,
                PingType.RETREAT, PingType.PUSH, PingType.DEFEND, PingType.BAIT);
        assertEquals(choices.subList(0, 8), PingType.defaults());
        assertEquals(choices, PingType.choices());
        List<String> ids = List.of("danger", "resource", "on_my_way", "attack", "help", "gather", "question",
                "monster", "retreat", "push", "defend", "bait", "generic");
        PingType[] types = PingType.values();
        assertEquals(ids.size(), types.length);
        for (int i = 0; i < types.length; i++) {
            assertEquals(i, types[i].iconIndex());
            assertEquals(ids.get(i), types[i].id());
        }
        assertEquals(12, PingType.GENERIC.iconIndex());
    }
}
