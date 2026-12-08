package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.modules.bosses.infra.BossAppearance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class BossAppearanceTest {
    private static final Logger LOG = Logger.getLogger("BossAppearanceTest");

    @Test
    void absentModePreservesLegacyConfiguration() {
        var yaml = new YamlConfiguration();
        assertEquals(BossAppearance.Type.MODEL, BossAppearance.read(yaml, true, LOG).type());
        assertEquals(BossAppearance.Type.VANILLA, BossAppearance.read(yaml, false, LOG).type());
        assertEquals(BossAppearance.Type.VANILLA, BossAppearance.read(null, false, LOG).type());
    }

    @Test
    void explicitModesOverrideLegacyModelAndAreCaseInsensitive() {
        var yaml = new YamlConfiguration();
        yaml.set("appearance.type", "skin");
        yaml.set("appearance.skin", "Notch");
        assertEquals(new BossAppearance(BossAppearance.Type.SKIN, "Notch"),
                BossAppearance.read(yaml, true, LOG));
        yaml.set("appearance.type", "VANILLA");
        assertEquals(BossAppearance.Type.VANILLA, BossAppearance.read(yaml, true, LOG).type());
        yaml.set("appearance.type", "MODEL");
        assertEquals(BossAppearance.Type.MODEL, BossAppearance.read(yaml, false, LOG).type());
    }

    @Test
    void invalidSkinOrModeFallsBackToVanilla() {
        var yaml = new YamlConfiguration();
        yaml.set("appearance.type", "SKIN");
        for (String invalid : new String[]{"", "bad username", "a".repeat(17)}) {
            yaml.set("appearance.skin", invalid);
            assertEquals(BossAppearance.Type.VANILLA, BossAppearance.read(yaml, true, LOG).type());
        }
        yaml.set("appearance.type", "unknown");
        assertEquals(BossAppearance.Type.VANILLA, BossAppearance.read(yaml, true, LOG).type());
        yaml.set("appearance", "broken");
        assertEquals(BossAppearance.Type.VANILLA, BossAppearance.read(yaml, true, LOG).type());
    }

    @Test
    void legacyMinionAppearanceCanBeIndependentOfBoss() {
        var yaml = new YamlConfiguration();
        yaml.set("appearance.type", "MODEL");
        yaml.set("minions.appearance.type", "SKIN");
        yaml.set("minions.appearance.skin", "Notch");
        assertEquals(BossAppearance.Type.MODEL, BossAppearance.read(yaml, true, LOG).type());
        assertEquals(BossAppearance.Type.SKIN,
                BossAppearance.read(yaml.getConfigurationSection("minions"), true, LOG).type());
    }
}
