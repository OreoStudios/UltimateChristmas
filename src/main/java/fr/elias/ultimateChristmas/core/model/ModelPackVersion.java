package fr.elias.ultimateChristmas.core.model;

import java.util.regex.Pattern;

/** Server-version selection; mixed-protocol proxies must distribute packs per client. */
public final class ModelPackVersion {
    public static final String MODERN = "UltimateChristmas-Models.zip";
    public static final String LEGACY = "UltimateChristmas-Models-Legacy.zip";
    private static final Pattern VERSION = Pattern.compile("^1\\.21(?:\\.(\\d+))?(?:[-+].*)?$");

    private ModelPackVersion() { }

    public static boolean legacy(String version) {
        if (version == null) return false;
        var match = VERSION.matcher(version);
        if (!match.matches()) return false;
        try {
            return match.group(1) == null || Integer.parseInt(match.group(1)) <= 4;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    public static String filename(String version) {
        return legacy(version) ? LEGACY : MODERN;
    }

    public static String url(String version, String modern, String legacy) {
        return legacy(version) && legacy != null && !legacy.isBlank() ? legacy : modern;
    }
}
