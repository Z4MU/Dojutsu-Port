package com.zamu.dojutsu.jutsu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Las esperas de los 89 jutsus de {@code docs/JUTSUS_RESTANTES.md} son las del datapack (DJT-406). La tabla se saco de
 * sus {@code .mcfunction}; cada fila dice de que linea.
 */
class DatapackCooldownTest {

    /** Una fila de la tabla. Con nota, el mod aun no sigue esa espera a proposito. */
    private record Row(String id, int ticks, String note) {
    }

    @Test
    void lasEsperasSonLasDelDatapack() throws IOException, URISyntaxException {
        Map<String, JutsuEntry> jutsus = jutsus();
        for (Row row : rows()) {
            if (row.note().isEmpty()) {
                assertEquals(row.ticks(), jutsus.get(row.id()).definition().cooldownTicks(), row.id());
            }
        }
    }

    /** Si un pendiente ya coincide, sobra su nota: asi la lista de excepciones no se queda vieja. */
    @Test
    void losPendientesSiguenSiendoDistintos() throws IOException, URISyntaxException {
        Map<String, JutsuEntry> jutsus = jutsus();
        for (Row row : rows()) {
            if (!row.note().isEmpty()) {
                assertNotEquals(row.ticks(), jutsus.get(row.id()).definition().cooldownTicks(), row.id());
            }
        }
    }

    @Test
    void laTablaTieneLosOchentaYNueve() throws IOException {
        List<Row> rows = rows();
        assertEquals(89, rows.stream().map(Row::id).distinct().count());
        assertTrue(rows.stream().filter(row -> !row.note().isEmpty()).count() <= 12, "no se anaden excepciones");
    }

    private static List<Row> rows() throws IOException {
        try (InputStream in = DatapackCooldownTest.class.getResourceAsStream("/esperas_datapack.csv")) {
            return new String(Objects.requireNonNull(in).readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.startsWith("#"))
                    .map(line -> line.split(";", 4))
                    .map(cell -> new Row(cell[0], Integer.parseInt(cell[1]), cell[3]))
                    .toList();
        }
    }

    private static Map<String, JutsuEntry> jutsus() throws IOException, URISyntaxException {
        Path blizzard = Path.of(Objects.requireNonNull(DatapackCooldownTest.class
                .getResource("/data/dojutsu/jutsu/ice/blizzard.json")).toURI());
        try (Stream<Path> files = Files.walk(blizzard.getParent().getParent())) {
            return files.filter(file -> file.toString().endsWith(".json")).map(DatapackCooldownTest::read)
                    .collect(Collectors.toMap(JutsuEntry::id, Function.identity()));
        }
    }

    private static JutsuEntry read(Path file) {
        try {
            return JutsuEntry.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file))).getOrThrow();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
