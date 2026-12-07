package fr.elias.ultimateChristmas.modules.bosses.infra;

/** Horizontal footprints shared by special attack telegraphs and hit detection. */
public final class BossAttackGeometry {
    public enum Shape { CONE, LINE, RADIUS, TARGET_ZONE }

    private BossAttackGeometry() { }

    public static boolean contains(Shape shape, double dx, double dy, double dz,
                                   double forwardX, double forwardZ, double range, double width) {
        if (Math.abs(dy) > 3) return false;
        double distanceSquared = dx * dx + dz * dz;
        double along = dx * forwardX + dz * forwardZ;
        double across = dx * forwardZ - dz * forwardX;
        return switch (shape) {
            case CONE -> distanceSquared <= range * range
                    && along >= width * Math.sqrt(distanceSquared);
            case LINE -> along >= 0 && along <= range && Math.abs(across) <= width;
            case RADIUS, TARGET_ZONE -> distanceSquared <= range * range;
        };
    }
}
