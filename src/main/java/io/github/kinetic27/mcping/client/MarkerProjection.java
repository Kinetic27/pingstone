package io.github.kinetic27.mcping.client;

record MarkerProjection(int x, int y, double distance, boolean clamped, float angle) {
    private static final int MARGIN = 25;
    private static final double LOCAL_RANGE = 128.0D;

    static MarkerProjection project(double camX, double camY, double camZ, double fovDegrees,
                                    int width, int height, boolean longDistance, double distance) {
        if (width <= 2 * MARGIN || height <= 2 * MARGIN || !(fovDegrees > 0 && fovDegrees < 180)) {
            return null;
        }
        double lateral = Math.hypot(camX, camY);
        if (!Double.isFinite(lateral) || !Double.isFinite(camZ) || (lateral == 0 && camZ == 0)
                || !Double.isFinite(distance) || (!longDistance && (camZ <= 0 || distance > LOCAL_RANGE))) {
            return null;
        }

        double cx = width * 0.5D;
        double cy = height * 0.5D;
        double focal = cy / Math.tan(Math.toRadians(fovDegrees) * 0.5D);
        if (!Double.isFinite(focal)) {
            return null;
        }

        // Trace the same screen-space ray on either side of the camera plane.
        double dx = lateral == 0 ? 0 : camX / lateral;
        double dy = lateral == 0 ? 1 : -camY / lateral;
        double edge = Math.min((cx - MARGIN) / Math.abs(dx), (cy - MARGIN) / Math.abs(dy));
        double radius = camZ > 0 ? lateral / camZ * focal : Double.POSITIVE_INFINITY;
        // Allow for roundoff at the exact margin (e.g. tan(45 degrees)).
        boolean clamped = radius > edge + 4 * Math.ulp(edge);
        if (clamped && !longDistance) {
            return null;
        }

        double offset = Math.min(radius, edge);
        int x = (int) Math.round(cx + dx * offset);
        int y = (int) Math.round(cy + dy * offset);
        float angle = offset == 0 ? 0 : (float) Math.atan2(dy, dx);
        return new MarkerProjection(x, y, distance, clamped, angle);
    }
}
