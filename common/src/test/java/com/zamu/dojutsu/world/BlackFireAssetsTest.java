package com.zamu.dojutsu.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** El fuego negro (DJT-374) tiene todos sus modelos y texturas, y el juego lo cuenta como fuego. */
class BlackFireAssetsTest {

    private static final String ASSETS = "/assets/dojutsu/";

    @Test
    void everyModelAndTextureExists() throws IOException {
        Set<String> textures = new HashSet<>();
        for (JsonElement part : json(ASSETS + "blockstates/black_fire.json").getAsJsonArray("multipart")) {
            for (JsonElement apply : part.getAsJsonObject().getAsJsonArray("apply")) {
                JsonObject model = json(ASSETS + "models/" + path(apply.getAsJsonObject().get("model")) + ".json");
                assertEquals("minecraft:cutout", model.get("render_type").getAsString(), "transparencia en NeoForge");
                textures.add(path(model.getAsJsonObject("textures").get("fire")));
            }
        }
        assertEquals(2, textures.size());
        for (String texture : textures) {
            try (InputStream in = open(ASSETS + "textures/" + texture + ".png")) {
                BufferedImage image = ImageIO.read(in);
                assertTrue(image.getHeight() > image.getWidth() && image.getHeight() % image.getWidth() == 0, "fotogramas enteros");
            }
            assertTrue(json(ASSETS + "textures/" + texture + ".png.mcmeta").has("animation"));
        }
    }

    /** De esta etiqueta dependen Control de llama, las botellas de agua y que las criaturas lo esquiven. */
    @Test
    void countsAsFire() throws IOException {
        assertTrue(json("/data/minecraft/tags/block/fire.json").getAsJsonArray("values").toString().contains("dojutsu:black_fire"));
    }

    private static String path(JsonElement id) {
        return id.getAsString().replace("dojutsu:", "");
    }

    private static JsonObject json(String file) throws IOException {
        try (InputStreamReader in = new InputStreamReader(open(file), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    private static InputStream open(String file) {
        InputStream in = BlackFireAssetsTest.class.getResourceAsStream(file);
        assertNotNull(in, file);
        return in;
    }
}
