package com.zamu.dojutsu.dojutsu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zamu.dojutsu.data.PlayerNinjaData;
import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.domain.eye.EyeFamily;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Que ojo se ve en la cara (F11/DJT-248). */
class EyeAppearanceTest {

    private static EyeState sharingan(int use) {
        return EyeState.DEFAULT.withActiveEye("sharingan").withUseLevel(EyeFamily.SHARINGAN, use);
    }

    @Test
    void sinOjoOConElApagadoNoSeVeNada() {
        assertEquals(Optional.empty(), EyeAppearance.textureKey(EyeState.DEFAULT));
        EyeState off = EyeState.DEFAULT.withActiveEye("rinnegan").withEnabled(false);
        assertEquals(Optional.empty(), EyeAppearance.textureKey(off));
        assertEquals(Optional.of("rinnegan"), EyeAppearance.textureKey(off.withEnabled(true)));
    }

    @Test
    void elSharinganGanaTomoeConElUso() {
        assertEquals("sharingan_1", EyeAppearance.textureKey(sharingan(144000)).orElseThrow());
        assertEquals("sharingan_2", EyeAppearance.textureKey(sharingan(144001)).orElseThrow());
        assertEquals("sharingan_2", EyeAppearance.textureKey(sharingan(215999)).orElseThrow());
        assertEquals("sharingan_3", EyeAppearance.textureKey(sharingan(216000)).orElseThrow());
    }

    @Test
    void elEternoTieneSuPropiaTextura() {
        EyeState eternal = EyeState.DEFAULT.withActiveEye("mangekyo_itachi").withEternal(true);
        assertEquals("mangekyo_itachi_eternal", EyeAppearance.textureKey(eternal).orElseThrow());
    }

    @Test
    void unRinneganQueVieneDeUnMangekyoEternoSeSigueViendo() {
        // la marca de eterno sobrevive al cambio de ojo: visto en partida, el Rinnegan salia invisible
        EyeState evolved = EyeState.DEFAULT.withActiveEye("mangekyo_itachi").withEternal(true)
                .withActiveEye("rinnegan");
        assertEquals("rinnegan", EyeAppearance.withoutEternal(EyeAppearance.textureKey(evolved).orElseThrow()));
        assertEquals("rinnegan", EyeAppearance.withoutEternal("rinnegan"));
    }

    @Test
    void losContadoresNoCambianElAspecto() {
        // pasan por setEye varias veces por segundo: si contaran como cambio, seria un paquete por tick a todos
        PlayerNinjaData data = new PlayerNinjaData();
        data.setEye(sharingan(100000));
        assertTrue(data.consumeEyeLookChanged());
        assertFalse(data.consumeEyeLookChanged());
        data.setEye(data.eye().withTimer("passive_cost", 7).withEyeStrain(20)
                .withUseLevel(EyeFamily.SHARINGAN, 100001));
        assertFalse(data.consumeEyeLookChanged());
        data.setEye(data.eye().withUseLevel(EyeFamily.SHARINGAN, 144001));
        assertTrue(data.consumeEyeLookChanged());
        data.setEye(data.eye().withEnabled(false));
        assertTrue(data.consumeEyeLookChanged());
    }

    @Test
    void sameLookYLaClaveNuncaSeContradicen() {
        EyeState[] states = {EyeState.DEFAULT, sharingan(1), sharingan(150000), sharingan(300000),
                sharingan(1).withEnabled(false), EyeState.DEFAULT.withActiveEye("byakugan"),
                EyeState.DEFAULT.withActiveEye("naka"), EyeState.DEFAULT.withActiveEye("naka").withEternal(true)};
        for (EyeState a : states) {
            for (EyeState b : states) {
                if (!EyeAppearance.textureKey(a).equals(EyeAppearance.textureKey(b))) {
                    assertFalse(EyeAppearance.sameLook(a, b), a + " / " + b);
                }
            }
        }
    }

    @Test
    void todosLosOjosDelModTienenTextura() throws Exception {
        Path dir = Path.of(EyeAppearanceTest.class.getResource("/data/dojutsu/eyes").toURI());
        int checked = 0;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (json.get("id").getAsString().equals("naka")) {
                    continue; // hueco sin dibujo a proposito: ver elNakaNoTieneDibujo
                }
                EyeState state = EyeState.DEFAULT.withActiveEye(json.get("id").getAsString());
                assertTexture(state);
                if (json.has("eternalRequirements")) {
                    assertTexture(state.withEternal(true));
                }
                checked++;
            }
        }
        assertTrue(checked >= 14, "solo se han mirado " + checked + " ojos");
        assertTexture(sharingan(150000));
        assertTexture(sharingan(300000));
    }

    /** Los ojos son dibujos propios de {@code tools/modelos/ojos.py}: 24, de 32x32 y ninguno repetido. */
    @Test
    void losOjosSonVeinticuatroDibujosPropiosYDistintos() throws Exception {
        Path dir = Path.of(EyeAppearanceTest.class.getResource("/assets/dojutsu/textures/eye").toURI());
        Map<String, String> seen = new HashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString();
                BufferedImage image = ImageIO.read(file.toFile());
                assertEquals(32, image.getWidth(), name);
                assertEquals(32, image.getHeight(), name);
                String pixels = Arrays.toString(image.getRGB(0, 0, 32, 32, null, 0, 32));
                assertNull(seen.put(pixels, name), name + " repite otro ojo");
            }
        }
        assertEquals(24, seen.size());
    }

    /** El Naka es un hueco sin tecnicas ni dibujo: con el comando se enciende y la cara se queda como esta. */
    @Test
    void elNakaNoTieneDibujo() {
        assertNull(EyeAppearanceTest.class.getResource("/assets/dojutsu/textures/eye/naka.png"));
        assertNull(EyeAppearanceTest.class.getResource("/assets/dojutsu/textures/eye/naka_eternal.png"));
    }

    private static void assertTexture(EyeState state) {
        String key = EyeAppearance.textureKey(state).orElseThrow();
        assertNotNull(EyeAppearanceTest.class.getResource("/assets/dojutsu/textures/eye/" + key + ".png"), key);
    }
}
