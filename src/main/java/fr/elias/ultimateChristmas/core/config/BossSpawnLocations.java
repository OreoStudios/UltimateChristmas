package fr.elias.ultimateChristmas.core.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Repairs legacy coordinate lists without silently discarding unknown entries. */
public final class BossSpawnLocations {
    private BossSpawnLocations() { }

    public static Map<String, Object> serialize(String world, double x, double y, double z) {
        if (world == null || world.isBlank() || !Double.isFinite(x)
                || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Invalid world or coordinates");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("world", world);
        result.put("x", x);
        result.put("y", y);
        result.put("z", z);
        return result;
    }

    public static List<Object> normalize(List<?> raw) {
        List<Object> result = new ArrayList<>();
        if (raw == null) return result;
        for (int i = 0; i < raw.size(); i++) {
            Object value = raw.get(i);
            Map<String, Object> repaired = null;
            if (value instanceof List<?> tuple) {
                repaired = tuple(tuple);
            } else if (value instanceof String world && !world.contains(",") && i + 3 < raw.size()) {
                repaired = tuple(raw.subList(i, i + 4));
                if (repaired != null) i += 3;
            }
            result.add(repaired == null ? value : repaired);
        }
        return result;
    }

    private static Map<String, Object> tuple(List<?> tuple) {
        if (tuple.size() != 4 || !(tuple.getFirst() instanceof String world)
                || world.contains(",")) return null;
        try {
            return serialize(world.trim(), Double.parseDouble(String.valueOf(tuple.get(1)).trim()),
                    Double.parseDouble(String.valueOf(tuple.get(2)).trim()),
                    Double.parseDouble(String.valueOf(tuple.get(3)).trim()));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
