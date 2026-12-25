package com.zamu.dojutsu.jutsu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Que jutsus se traga Preta (DJT-504). Si este test falla por un jutsu nuevo que vuela, hay que decidir y escribir en su JSON
 * {@code "absorbable": true} (es chakra: fuego, agua, viento...) o {@code false}.
 */
class AbsorbableMarkTest {

    /** Los del datapack que de verdad se absorben. Tres de ellos el mod los hace en una zona. */
    private static final Set<String> FROM_DATAPACK = Set.of("boiling_mist_dragon", "crystal_needles", "drilling_air_bullet",
            "exploding_dragon_strike", "extremely_steaming_murder", "fire_bullet", "fire_dragon_flame_bullet", "great_fireball",
            "great_fire_annihilation", "great_steaming_explosive_blast", "judgment", "lava_snake_bullet", "lightning_net", "rising_water_slicer",
            "rock_gun", "steel_projectile", "steel_spike", "water_severing_wave", "wind_torpedo");

    @Test
    void todoLoQueVuelaDiceSiSeAbsorbe() throws Exception {
        for (JsonObject jutsu : all()) {
            if (jutsu.get("effect").getAsString().equals("projectile")) {
                assertTrue(jutsu.has("absorbable"), jutsu.get("id") + ": falta \"absorbable\": true o false");
            }
        }
    }

    @Test
    void soloSeAbsorbeLoQueElModSabeAbsorber() throws Exception {
        for (JsonObject jutsu : all()) {
            if (jutsu.has("absorbable") && jutsu.get("absorbable").getAsBoolean()) {
                assertTrue(Set.of("projectile", "area").contains(jutsu.get("effect").getAsString()), jutsu.get("id").getAsString());
            }
        }
    }

    /** Desvio del datapack aprobado por el usuario (DJT-411): Blizzard si, y Frozen Waste no, que son picos que salen del suelo. */
    @Test
    void delHieloSoloSeAbsorbeBlizzard() throws Exception {
        List<String> ice = all().stream().filter(jutsu -> jutsu.has("absorbable") && jutsu.get("absorbable").getAsBoolean())
                .filter(jutsu -> jutsu.get("category").getAsString().equals("ice")).map(jutsu -> jutsu.get("id").getAsString()).toList();
        assertEquals(List.of("blizzard"), ice);
    }

    @Test
    void losDelDatapackEstanTodos() throws Exception {
        Set<String> marked = new TreeSet<>();
        for (JsonObject jutsu : all()) {
            if (jutsu.has("absorbable") && jutsu.get("absorbable").getAsBoolean()) {
                marked.add(jutsu.get("id").getAsString());
            }
        }
        assertTrue(marked.containsAll(FROM_DATAPACK), "faltan: " + marked);
        assertEquals(19, FROM_DATAPACK.size());
    }

    private static List<JsonObject> all() throws IOException, URISyntaxException {
        Path root = Path.of(AbsorbableMarkTest.class.getResource("/data/dojutsu/jutsu").toURI());
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(file -> file.toString().endsWith(".json")).map(AbsorbableMarkTest::read).filter(json -> json.has("effect")).toList();
        }
    }

    private static JsonObject read(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(file.toString(), e);
        }
    }
}
