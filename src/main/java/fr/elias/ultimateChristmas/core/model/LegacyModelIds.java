package fr.elias.ultimateChristmas.core.model;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/** Stable, compiler-matched CustomModelData for clients before item_model. */
public final class LegacyModelIds {
    private LegacyModelIds() { }

    public static int forKey(String key) {
        CRC32 crc = new CRC32();
        crc.update(key.getBytes(StandardCharsets.UTF_8));
        return 1_000_000 + (int) (crc.getValue() % 14_000_000L);
    }
}
