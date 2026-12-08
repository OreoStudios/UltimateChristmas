package fr.elias.ultimateChristmas.modules.bosses.infra;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.logging.Logger;

/** Mutually exclusive visual modes; missing settings retain legacy model behavior. */
public record BossAppearance(Type type, String skin) {
    public enum Type { MODEL, SKIN, VANILLA }

    public static BossAppearance read(ConfigurationSection parent, boolean hasLegacyModel, Logger logger) {
        Type legacy = hasLegacyModel ? Type.MODEL : Type.VANILLA;
        if (parent == null || !parent.contains("appearance")) {
            return new BossAppearance(legacy, "");
        }
        ConfigurationSection section = parent.getConfigurationSection("appearance");
        if (section == null) {
            logger.warning(parent.getCurrentPath() + ": invalid appearance section; using vanilla.");
            return new BossAppearance(Type.VANILLA, "");
        }
        String configured = section.getString("type", legacy.name());
        Type type;
        try {
            type = Type.valueOf(configured.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            logger.warning(parent.getCurrentPath() + ": unknown appearance type '" + configured + "'; using vanilla.");
            return new BossAppearance(Type.VANILLA, "");
        }
        String skin = section.getString("skin", "").trim();
        if (type == Type.SKIN && !skin.matches("[A-Za-z0-9_]{1,16}")) {
            logger.warning(parent.getCurrentPath() + ": SKIN needs a Minecraft username; using vanilla.");
            return new BossAppearance(Type.VANILLA, "");
        }
        return new BossAppearance(type, type == Type.SKIN ? skin : "");
    }
}
