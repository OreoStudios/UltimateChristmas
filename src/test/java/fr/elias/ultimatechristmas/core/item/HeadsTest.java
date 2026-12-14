package fr.elias.ultimateChristmas.core.item;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class HeadsTest {
    @Test void hexadecimalHashIsNotMistakenForBase64() {
        String hash = "eeffba9338e8b5fa618cc46fade0c14a4dc2540a21e912313b66e2872fd9b";
        String decoded = new String(Base64.getDecoder().decode(Heads.textureValue(hash)), StandardCharsets.UTF_8);
        assertEquals("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}", decoded);
    }

    @Test void urlAndBase64RoundTrip() {
        String url = "https://textures.minecraft.net/texture/example";
        String encoded = Heads.textureValue(url);
        assertEquals(encoded, Heads.textureValue(encoded));
        assertTrue(new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8).contains(url));
    }
}
