package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.modules.cosmetics.infra.HatAppearance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.util.logging.Logger;
import static org.junit.jupiter.api.Assertions.*;

class HatAppearanceTest {
    private static final Logger LOG = Logger.getLogger("HatAppearanceTest");

    @Test void oldHelmetConfigurationsUseHeadTextures() {
        var yaml = new YamlConfiguration();
        yaml.set("material", "GOLDEN_HELMET");
        for (String id : new String[]{"santa_hat", "elf_hat", "snow_crown"}) {
            var hat = HatAppearance.read(id, yaml, LOG);
            assertEquals(HatAppearance.Mode.HEAD, hat.mode());
            assertTrue(hat.texture().matches("[a-f0-9]{60,64}"));
        }
    }

    @Test void modelModeUsesBuiltinModelAndSupportsCustomId() {
        var yaml = new YamlConfiguration();
        yaml.set("appearance.type", "model");
        assertEquals("ultimatechristmas:boss/hat_elf_hat", HatAppearance.read("elf_hat", yaml, LOG).model());
        yaml.set("appearance.model", "custom:hat");
        assertEquals(HatAppearance.Mode.MODEL, HatAppearance.read("custom", yaml, LOG).mode());
        assertEquals("custom:hat", HatAppearance.read("custom", yaml, LOG).model());
    }

    @Test void invalidModeOrModelFallsBackToHead() {
        var yaml = new YamlConfiguration();
        yaml.set("appearance.type", "MODEL");
        assertEquals(HatAppearance.Mode.HEAD, HatAppearance.read("unknown", yaml, LOG).mode());
        yaml.set("appearance.model", "BAD ID");
        assertEquals(HatAppearance.Mode.HEAD, HatAppearance.read("santa_hat", yaml, LOG).mode());
        yaml.set("appearance.type", "other");
        assertEquals(HatAppearance.Mode.HEAD, HatAppearance.read("santa_hat", yaml, LOG).mode());
    }

    @Test void customHeadOverridesDefault() {
        var yaml = new YamlConfiguration();
        yaml.set("head", "MHF_Snowman");
        assertEquals("MHF_Snowman", HatAppearance.read("santa_hat", yaml, LOG).texture());
        yaml.set("appearance.texture", "https://textures.minecraft.net/texture/custom");
        assertEquals("https://textures.minecraft.net/texture/custom",
                HatAppearance.read("santa_hat", yaml, LOG).texture());
    }
}
