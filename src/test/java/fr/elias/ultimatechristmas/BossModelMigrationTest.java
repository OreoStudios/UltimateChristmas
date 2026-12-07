package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.core.config.BossModelMigration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class BossModelMigrationTest {
    @TempDir Path directory;

    @Test
    void upgradeKeepsEncounterCustomizationAndBacksUpTheOldConfig() throws Exception {
        Path file = directory.resolve("bosses.yml");
        Files.writeString(file, """
                bosses:
                  grinch:
                    health: 777
                    speed: 0.30
                    spawn: {world: winter, x: 12, y: 70, z: 24}
                    rewards: {custom: {weight: 1, shards: 321}}
                    entity-type: ZOMBIE
                    model: {id: custom_grinch, provider: none, animations: {spawn: laugh}}
                    minions: {max-alive: 2, despawn-after-seconds: 33}
                    auto-spawn: {locations: [Christmas, -94, 98, 121]}
                  custom_boss: {health: 333, speed: 0.11}
                """);
        String before = Files.readString(file);
        assertTrue(BossModelMigration.migrate(file, getClass().getResourceAsStream("/modules/bosses.yml")));
        var config = YamlConfiguration.loadConfiguration(file.toFile());
        assertEquals(777, config.getInt("bosses.grinch.health"));
        assertEquals(12, config.getInt("bosses.grinch.spawn.x"));
        assertEquals(321, config.getInt("bosses.grinch.rewards.custom.shards"));
        assertEquals(.30, config.getDouble("bosses.grinch.speed"));
        assertEquals("ZOMBIE", config.getString("bosses.grinch.entity-type"));
        assertEquals("none", config.getString("bosses.grinch.model.provider"));
        assertEquals("custom_grinch", config.getString("bosses.grinch.model.id"));
        assertEquals(2, config.getInt("bosses.grinch.minions.max-alive"));
        assertEquals(33, config.getInt("bosses.grinch.minions.despawn-after-seconds"));
        assertEquals("Christmas", config.getMapList("bosses.grinch.auto-spawn.locations").getFirst().get("world"));
        assertEquals(.11, config.getDouble("bosses.custom_boss.speed"));
        assertEquals("death", config.getString("bosses.grinch.model.animations.death"));
        assertEquals(3, config.getStringList("bosses.grinch.minions.types").size());
        assertEquals(before, Files.readString(directory.resolve("bosses.yml.before-" + BossModelMigration.REVISION)));
        String upgraded = Files.readString(file);
        assertFalse(BossModelMigration.migrate(file, getClass().getResourceAsStream("/modules/bosses.yml")));
        assertEquals(upgraded, Files.readString(file));
    }

    @Test
    void expansionAddsMissingModelsButPreservesExplicitVanillaAndCustomModels() throws Exception {
        Path file = directory.resolve("bosses.yml");
        Files.writeString(file, """
                model-assets-revision: grinch-config-safe-20261207
                bosses:
                  krampus:
                    health: 500
                    abilities: [roar]
                    model: {provider: none, id: custom_krampus}
                  frost_monarch:
                    speed: 0.17
                    abilities: [frost, roar, summon, leap]
                """);
        assertTrue(BossModelMigration.migrate(file, getClass().getResourceAsStream("/modules/bosses.yml")));
        var config = YamlConfiguration.loadConfiguration(file.toFile());
        assertEquals("none", config.getString("bosses.krampus.model.provider"));
        assertEquals("custom_krampus", config.getString("bosses.krampus.model.id"));
        assertEquals(500, config.getInt("bosses.krampus.health"));
        assertEquals("display", config.getString("bosses.frost_monarch.model.provider"));
        assertEquals("frost_monarch", config.getString("bosses.frost_monarch.model.id"));
        assertEquals("frost", config.getString("bosses.frost_monarch.model.ability-animations.frost"));
        assertEquals(.17, config.getDouble("bosses.frost_monarch.speed"));
        assertEquals(java.util.List.of("roar"), config.getStringList("bosses.krampus.abilities"));
        assertTrue(config.getStringList("bosses.frost_monarch.abilities").contains("ice_lance"));
        assertFalse(config.contains("bosses.grinch"));
        assertFalse(BossModelMigration.migrate(file, getClass().getResourceAsStream("/modules/bosses.yml")));
    }

    @Test
    void aSlowerGrinchStaysSlowAndInvalidYamlIsNotOverwritten() throws Exception {
        Path file = directory.resolve("bosses.yml");
        Files.writeString(file, "bosses:\n  grinch:\n    speed: 0.12\n");
        BossModelMigration.migrate(file, getClass().getResourceAsStream("/modules/bosses.yml"));
        assertEquals(.12, YamlConfiguration.loadConfiguration(file.toFile()).getDouble("bosses.grinch.speed"));
        Files.writeString(file, "bosses: [unterminated");
        assertThrows(Exception.class, () -> BossModelMigration.migrate(file,
                getClass().getResourceAsStream("/modules/bosses.yml")));
        assertEquals("bosses: [unterminated", Files.readString(file));
    }
}
