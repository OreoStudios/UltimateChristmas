package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.core.config.BossSpawnLocations;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class BossSpawnLocationsTest {
    @Test void repairsFlatAndNestedListsWithoutLosingValidEntries() {
        var expected = BossSpawnLocations.serialize("Christmas", -94, 98, 121);
        var normalized = BossSpawnLocations.normalize(List.of("Christmas", -94, 98, 121,
                "world,1,2,3", List.of("Christmas", -94, 98, 121), "unknown"));
        assertEquals(List.of(expected, "world,1,2,3", expected, "unknown"), normalized);
        assertEquals(normalized, BossSpawnLocations.normalize(normalized));
    }

    @Test void mapSurvivesYamlRoundTrip() throws Exception {
        var yaml = new YamlConfiguration();
        var location = BossSpawnLocations.serialize("Christmas", -94, 98, 121);
        yaml.set("locations", List.of(location));
        var reread = new YamlConfiguration();
        reread.loadFromString(yaml.saveToString());
        assertEquals(List.of(location), reread.getMapList("locations"));
        assertThrows(IllegalArgumentException.class,
                () -> BossSpawnLocations.serialize("world", Double.NaN, 0, 0));
    }
}
