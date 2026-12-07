package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.modules.bosses.infra.BossAttackGeometry;
import fr.elias.ultimateChristmas.modules.bosses.infra.BossAttackGeometry.Shape;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BossAttackGeometryTest {
    @Test void coneOnlyHitsInFrontAndInsideItsRadius() {
        assertTrue(BossAttackGeometry.contains(Shape.CONE, 0, 0, 4, 0, 1, 5, .5));
        assertFalse(BossAttackGeometry.contains(Shape.CONE, 0, 0, -4, 0, 1, 5, .5));
        assertFalse(BossAttackGeometry.contains(Shape.CONE, 4, 0, 0, 0, 1, 5, .5));
        assertFalse(BossAttackGeometry.contains(Shape.CONE, 0, 0, 6, 0, 1, 5, .5));
    }
    @Test void lineRespectsYawWidthAndLength() {
        assertTrue(BossAttackGeometry.contains(Shape.LINE, -8, 0, 1, -1, 0, 9, 1.5));
        assertFalse(BossAttackGeometry.contains(Shape.LINE, -8, 0, 2, -1, 0, 9, 1.5));
        assertFalse(BossAttackGeometry.contains(Shape.LINE, 2, 0, 0, -1, 0, 9, 1.5));
        assertFalse(BossAttackGeometry.contains(Shape.LINE, -10, 0, 0, -1, 0, 9, 1.5));
    }
    @Test void radialAndTargetZonesAllowDodgingAndRejectOtherFloors() {
        assertTrue(BossAttackGeometry.contains(Shape.RADIUS, 3, 0, 4, 0, 1, 5, 0));
        assertFalse(BossAttackGeometry.contains(Shape.RADIUS, 3, 0, 4, 0, 1, 4, 0));
        assertFalse(BossAttackGeometry.contains(Shape.TARGET_ZONE, 0, 4, 0, 0, 1, 2.5, 0));
        assertFalse(BossAttackGeometry.contains(Shape.TARGET_ZONE, 3, 0, 0, 0, 1, 2.5, 0));
    }
}
