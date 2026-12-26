package io.github.kinetic27.mcping.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkerProjectionTest {
    private static MarkerProjection project(double x, double y, double z, double fov, int width, int height, boolean longDistance) {
        // First-person camera at the player's eye.
        return MarkerProjection.project(x, y, z, fov, width, height, longDistance, Math.sqrt(x * x + y * y + z * z));
    }

    @Test
    void verticalFovGivesEqualPixelScaleOnBothAxesRegardlessOfWidth() {
        MarkerProjection wide = project(3, 4, 12, 90, 400, 240, false);
        assertEquals(230, wide.x());
        assertEquals(80, wide.y());
        assertFalse(wide.clamped());

        MarkerProjection narrow = project(3, 4, 12, 90, 160, 240, false);
        assertEquals(110, narrow.x());
        assertEquals(80, narrow.y());
        assertEquals(252, project(3, 4, 12, 60, 400, 240, false).x());
    }

    @Test
    void thirdPersonCameraOffsetDoesNotChangeThePlayersRange() {
        MarkerProjection center = MarkerProjection.project(0, 0, 132, 90, 400, 200, false, 128);
        assertEquals(200, center.x());
        assertEquals(100, center.y());
        assertEquals(128, center.distance());
        assertFalse(center.clamped());
        assertNull(MarkerProjection.project(1, 0, 125, 90, 400, 200, false, 129));
        assertFalse(MarkerProjection.project(1, 0, 125, 90, 400, 200, true, 129).clamped());
    }

    @Test
    void localVisibilityEndsAtTheInsetEdgeBeforePixelRounding() {
        MarkerProjection boundary = project(0, 3, 4, 90, 400, 200, false);
        assertEquals(25, boundary.y());
        assertFalse(boundary.clamped());
        assertNull(project(0, 3.001, 4, 90, 400, 200, false));
        assertNull(project(1, 0, 0, 90, 400, 200, false));
        assertNull(project(0, 0, -1, 90, 400, 200, false));
    }

    @Test
    void crossingCameraPlaneKeepsTheSameDiagonalInsteadOfMirroringOrSnappingToCorner() {
        for (double z : new double[] { 1, 0, -1 }) {
            assertEdge(project(2, 1, z, 90, 400, 200, true), 350, 25, -Math.atan(0.5));
        }
        assertEdge(project(-7, -3, -1, 90, 400, 200, true), 25, 175, Math.atan2(3, -7));
        assertEdge(project(1, -1, 1, 90, 200, 400, true), 175, 275, Math.PI / 4);
    }

    @Test
    void axialDirectionsAndDirectlyBehindHaveDefinedBearings() {
        assertEdge(project(1, 0, 0, 90, 400, 200, true), 375, 100, 0);
        assertEdge(project(-1, 0, 0, 90, 400, 200, true), 25, 100, -Math.PI);
        assertEdge(project(0, 1, -1, 90, 400, 200, true), 200, 25, -Math.PI / 2);
        assertEdge(project(0, 0, -1, 90, 400, 200, true), 200, 175, Math.PI / 2);
    }

    @Test
    void rejectsUndefinedPositionsAndInvalidCameraParameters() {
        assertNull(project(0, 0, 0, 90, 400, 200, true));
        assertNull(project(Double.NaN, 0, 1, 90, 400, 200, true));
        assertNull(project(0, 0, Double.POSITIVE_INFINITY, 90, 400, 200, true));
        assertNull(project(0, 0, 1, Double.NaN, 400, 200, true));
        assertNull(project(0, 0, 1, 180, 400, 200, true));
        assertNull(project(0, 0, 1, 90, 50, 200, true));
    }

    private static void assertEdge(MarkerProjection marker, int x, int y, double angle) {
        assertTrue(marker.clamped());
        assertEquals(x, marker.x());
        assertEquals(y, marker.y());
        assertEquals(angle, marker.angle(), 1e-6);
    }
}
