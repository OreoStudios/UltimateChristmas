package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.core.model.ModelPackVersion;
import fr.elias.ultimateChristmas.core.model.LegacyModelIds;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModelPackVersionTest {
    @Test void selectsLegacyOnlyForTheIntendedServerVersions() {
        for (String version : new String[]{"1.21", "1.21-R0.1-SNAPSHOT", "1.21.1", "1.21.2", "1.21.3", "1.21.4-R0.1-SNAPSHOT"}) {
            assertEquals(ModelPackVersion.LEGACY, ModelPackVersion.filename(version));
            assertEquals("legacy", ModelPackVersion.url(version, "modern", "legacy"));
            assertEquals("modern", ModelPackVersion.url(version, "modern", ""));
        }
        assertEquals(ModelPackVersion.MODERN, ModelPackVersion.filename("1.21.8-R0.1-SNAPSHOT"));
        assertEquals("modern", ModelPackVersion.url("1.21.8", "modern", "legacy"));
        assertEquals(ModelPackVersion.MODERN, ModelPackVersion.filename("1.21.10"));
    }

    @Test void legacyIdsAreStableAndFitOldFloatPredicates() {
        int id = LegacyModelIds.forKey("ultimatechristmas:boss/grinch_head");
        assertEquals(id, LegacyModelIds.forKey("ultimatechristmas:boss/grinch_head"));
        assertNotEquals(id, LegacyModelIds.forKey("ultimatechristmas:boss/grinch_body"));
        assertEquals(id, (int) (float) id);
        assertTrue(id >= 1_000_000 && id < 15_000_000);
    }
}
