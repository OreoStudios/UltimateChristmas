package fr.elias.ultimateChristmas.modules.cosmetics.infra;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** Configuration for stat-free wardrobe hats, including old helmet configs. */
public record HatAppearance(Mode mode, String texture, String model) {
    public enum Mode { HEAD, MODEL }

    private static final Map<String, String> DEFAULT_TEXTURES = Map.of(
            "santa_hat", "eeffba9338e8b5fa618cc46fade0c14a4dc2540a21e912313b66e2872fd9b",
            "elf_hat", "db20506bd752c0801cb6a2be5751e3d6e6208cc933870c3aa8e3813e11baf8",
            "snow_crown", "a93dfb3ae8177784a645779dca2c12dfba1258c202afdc04d87d80f2cecea1d7");

    public static HatAppearance read(String id, ConfigurationSection config, Logger log) {
        String raw = config.getString("appearance.type", "HEAD");
        Mode mode;
        try {
            mode = Mode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            log.warning("Unknown hat appearance '" + raw + "' for " + id + "; using HEAD.");
            mode = Mode.HEAD;
        }
        String texture = first(config.getString("appearance.texture"), config.getString("head"),
                config.getString("head_texture"), config.getString("skull"),
                DEFAULT_TEXTURES.get(id), "MHF_Snowman");
        String model = first(config.getString("appearance.model"),
                DEFAULT_TEXTURES.containsKey(id) ? "ultimatechristmas:boss/hat_" + id : null);
        if (mode == Mode.MODEL && (model == null || !model.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))) {
            log.warning("Missing or invalid hat model for " + id + "; using HEAD.");
            mode = Mode.HEAD;
        }
        return new HatAppearance(mode, texture, model);
    }

    private static String first(String... values) {
        for (String value : values) if (value != null && !value.isBlank()) return value.trim();
        return null;
    }
}
