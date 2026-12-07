package fr.elias.ultimateChristmas.core.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Add missing remaster defaults without replacing administrator settings. */
public final class BossModelMigration {
    public static final String REVISION = "boss-expansion-combat-4.1.11";
    private static final List<String> IDS = List.of("grinch", "grinch_sneaky", "grinch_strong", "grinch_crazy", "krampus", "frost_monarch");
    private BossModelMigration() { }

    public static boolean migrate(Path file, InputStream bundled) throws Exception {
        try (InputStream source = bundled) {
            if (source == null) throw new IOException("Missing bundled bosses.yml");
            if (!Files.exists(file)) return false;
            YamlConfiguration current = new YamlConfiguration();
            current.load(file.toFile()); // Invalid YAML must never be replaced.
            boolean upgrade = !REVISION.equals(current.getString("model-assets-revision"));
            boolean changed = false;
            if (upgrade) {
                YamlConfiguration defaults = new YamlConfiguration();
                defaults.load(new InputStreamReader(source, StandardCharsets.UTF_8));
                boolean needsVariants = current.isConfigurationSection("bosses.grinch")
                        && !current.contains("bosses.grinch.minions.types")
                        && !current.contains("bosses.grinch.minions.model");
                for (String id : IDS) {
                    String path = "bosses." + id;
                    if (!current.contains(path)) {
                        if (needsVariants && List.of("grinch_sneaky", "grinch_strong", "grinch_crazy").contains(id)) {
                            addMissing(current, defaults.getConfigurationSection(path), path);
                        }
                    } else if (current.isConfigurationSection(path)) {
                        addMissing(current, defaults.getConfigurationSection(path + ".model"), path + ".model");
                        // Only expand the original stock rotation. Preserve intentionally customized or empty lists.
                        List<String> oldAbilities = switch (id) {
                            case "krampus" -> List.of("roar", "leap", "summon", "frost");
                            case "frost_monarch" -> List.of("frost", "roar", "summon", "leap");
                            default -> null;
                        };
                        if (oldAbilities != null && (!current.contains(path + ".abilities")
                                || oldAbilities.equals(current.getStringList(path + ".abilities")))) {
                            current.set(path + ".abilities", defaults.getStringList(path + ".abilities"));
                        }
                        if (!current.contains(path + ".hitbox-scale")) {
                            current.set(path + ".hitbox-scale", defaults.getDouble(path + ".hitbox-scale", 1));
                        }
                    }
                }
                if (current.isConfigurationSection("bosses.grinch")) {
                    if (needsVariants) {
                        addMissing(current, defaults.getConfigurationSection("bosses.grinch.minions"), "bosses.grinch.minions");
                    }
                    // Do not change an existing legacy minion model or selected variants.
                }
                current.set("model-assets-revision", REVISION);
                changed = true;
            }
            var bosses = current.getConfigurationSection("bosses");
            if (bosses != null) {
                for (String id : bosses.getKeys(false)) {
                    String key = id + ".auto-spawn.locations";
                    List<?> raw = bosses.getList(key);
                    if (raw == null) continue;
                    List<Object> repaired = BossSpawnLocations.normalize(raw);
                    if (!raw.equals(repaired)) {
                        bosses.set(key, repaired);
                        changed = true;
                    }
                }
            }
            if (!changed) return false;
            Path backup = file.resolveSibling("bosses.yml.before-" + REVISION);
            if (!Files.exists(backup)) Files.copy(file, backup);
            saveAtomically(current, file);
            return true;
        }
    }

    public static void saveAtomically(YamlConfiguration config, Path file) throws IOException {
        Path temporary = Files.createTempFile(file.toAbsolutePath().getParent(), ".bosses-", ".yml");
        try {
            config.save(temporary.toFile());
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void addMissing(YamlConfiguration target, ConfigurationSection source, String path) {
        if (source == null) return;
        if (target.contains(path) && !target.isConfigurationSection(path)) return;
        if (!target.contains(path)) target.createSection(path);
        for (String key : source.getKeys(false)) {
            String full = path + "." + key;
            if (source.isConfigurationSection(key)) {
                addMissing(target, source.getConfigurationSection(key), full);
            } else if (!target.contains(full)) {
                target.set(full, source.get(key));
            }
        }
    }
}
