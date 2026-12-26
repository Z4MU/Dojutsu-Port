package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** La cupula de Ice Rock Dome (DJT-401), el pincho de Ice Spear (DJT-402) y las formas por celdas. */
class CellShapeTest {

    private record Spot(int x, int y, int z) {
    }

    private static final CellShape DOME = CellShape.dome();

    private static final Set<Spot> WALL = DOME.cells().stream().map(c -> new Spot(c.x(), c.y(), c.z()))
            .collect(Collectors.toSet());

    /** Lo que se alcanza desde quien lanza sin cruzar la pared ni bajar del suelo. */
    private static Set<Spot> reachable() {
        Set<Spot> seen = new HashSet<>(Set.of(new Spot(0, 0, 0)));
        Deque<Spot> pending = new ArrayDeque<>(seen);
        while (!pending.isEmpty()) {
            Spot at = pending.pop();
            for (Spot next : List.of(new Spot(at.x + 1, at.y, at.z), new Spot(at.x - 1, at.y, at.z), new Spot(at.x, at.y + 1, at.z),
                    new Spot(at.x, at.y - 1, at.z), new Spot(at.x, at.y, at.z + 1), new Spot(at.x, at.y, at.z - 1))) {
                boolean near = Math.abs(next.x) <= 6 && Math.abs(next.z) <= 6 && next.y >= 0 && next.y <= 8;
                if (near && !WALL.contains(next) && seen.add(next)) {
                    pending.push(next);
                }
            }
        }
        return seen;
    }

    @Test
    void mideNuevePorSeisPorNueve() {
        assertEquals(-4, DOME.cells().stream().mapToInt(CellShape.Cell::x).min().orElseThrow());
        assertEquals(4, DOME.cells().stream().mapToInt(CellShape.Cell::x).max().orElseThrow());
        assertEquals(-4, DOME.cells().stream().mapToInt(CellShape.Cell::z).min().orElseThrow());
        assertEquals(4, DOME.cells().stream().mapToInt(CellShape.Cell::z).max().orElseThrow());
        assertEquals(0, DOME.cells().stream().mapToInt(CellShape.Cell::y).min().orElseThrow());
        assertEquals(6, DOME.layers());
    }

    @Test
    void esLaDelBocetoAprobado() {
        assertEquals(50, DOME.cells().stream().filter(CellShape.Cell::plate).count());
        assertEquals(67, DOME.cells().stream().filter(c -> !c.plate()).count());
        assertEquals(DOME.cells().size(), WALL.size(), "dos celdas en la misma casilla");
        assertTrue(DOME.layer(0).stream().noneMatch(CellShape.Cell::plate), "la capa de abajo es toda marco");
    }

    @Test
    void elHuecoEsCerradoYMideSietePorCincoPorSiete() {
        Set<Spot> inside = reachable();
        assertTrue(inside.stream().allMatch(s -> Math.abs(s.x) <= 3 && Math.abs(s.z) <= 3 && s.y <= 4), "tiene un agujero");
        assertTrue(inside.containsAll(Set.of(new Spot(3, 0, 0), new Spot(-3, 0, 0), new Spot(0, 0, 3), new Spot(0, 0, -3),
                new Spot(0, 4, 0))));
    }

    @Test
    void quienLanzaNoRecibeBloque() {
        assertFalse(WALL.contains(new Spot(0, 0, 0)));
        assertFalse(WALL.contains(new Spot(0, 1, 0)));
    }

    @Test
    void subePorCapas() {
        assertEquals(List.of(2, 4, 6, 8, 10, 12),
                IntStream.range(0, DOME.layers()).mapToObj(y -> DOME.layerTick(y, 12)).toList());
        assertEquals(DOME.cells().size(), IntStream.range(0, DOME.layers()).map(y -> DOME.layer(y).size()).sum());
    }

    @Test
    void elPinchoTieneTreintaYSieteBloquesYUnaColumnaDeSiete() {
        CellShape spear = CellShape.spear();
        assertEquals(37, spear.cells().size());
        assertEquals(37, Set.copyOf(spear.cells()).size(), "celdas repetidas");
        assertEquals(7, spear.layers());
        assertTrue(IntStream.range(0, 7).allMatch(y -> spear.cells().contains(new CellShape.Cell(0, y, 0, false))));
        assertTrue(spear.cells().stream().allMatch(c -> Math.abs(c.x()) <= 2 && Math.abs(c.z()) <= 2));
        assertEquals(List.of(9, 9), List.of(spear.layer(0).size(), spear.layer(1).size()), "pies y cabeza rodeados");
    }

    private static StructureEffect.Params read(String jutsu) throws IOException {
        return read("ice", jutsu);
    }

    private static StructureEffect.Params read(String category, String jutsu) throws IOException {
        try (InputStream in = CellShapeTest.class.getResourceAsStream("/data/dojutsu/jutsu/" + category + "/" + jutsu + ".json")) {
            return StructureEffect.Params.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("effectParams"));
        }
    }

    @Test
    void laCupulaSeLeeDelJson() throws IOException {
        StructureEffect.Params read = read("ice_rock_dome");
        assertEquals("dojutsu:ice_rock_dome", read.block());
        assertEquals(0, read.forward());
        assertEquals(new CellStructure(DOME, Optional.of("dojutsu:ice_rock_dome_plate"), 12, 0.0D, false, Optional.empty(), 600), read.cells().orElseThrow());
        assertFalse(read.cells().orElseThrow().needsTarget());
    }

    @Test
    void elPinchoSeLeeDelJson() throws IOException {
        StructureEffect.Params read = read("ice_spear");
        assertEquals("dojutsu:ice_spear", read.block());
        assertEquals(new CellStructure(CellShape.spear(), Optional.empty(), 6, 10.0D, true,
                Optional.of(new CellModel(2.4F, 0.0F, List.of(2, 4, 6, 7), 3, 1)), 600), read.cells().orElseThrow());
        assertTrue(read.cells().orElseThrow().needsTarget());
    }

    @Test
    void laCupulaDeMaderaEsLaMismaFormaConSuBloque() throws IOException {
        StructureEffect.Params read = read("wood", "wood_dome");
        assertEquals("dojutsu:wood_dome", read.block());
        assertEquals(0, read.forward());
        assertEquals(new CellStructure(DOME, Optional.empty(), 10, 0.0D, false, Optional.empty(), 600), read.cells().orElseThrow());
        assertEquals("dojutsu:jutsu.wood", read.sfx().sound().orElseThrow().toString());
    }

    @Test
    void laLanzaDeRaicesSaleBajoAQuienSeMiraYLoEncierra() throws IOException {
        CellShape roots = CellShape.roots();
        assertEquals(35, Set.copyOf(roots.cells()).size());
        assertTrue(roots.cells().stream().allMatch(c -> Math.abs(c.x()) <= 1 && Math.abs(c.z()) <= 1), "3 x 7 x 3, como en el datapack");
        assertTrue(IntStream.range(0, 7).allMatch(y -> roots.cells().contains(new CellShape.Cell(0, y, 0, false))));
        StructureEffect.Params read = read("wood", "great_spear_tree");
        assertEquals("dojutsu:great_spear_tree", read.block());
        assertEquals(new CellStructure(roots, Optional.empty(), 8, 10.0D, true,
                Optional.of(new CellModel(2.4F, 0.0F, List.of(2, 4, 6, 7), 0, 2)), 600), read.cells().orElseThrow());
        assertEquals("dojutsu:jutsu.wood", read.sfx().sound().orElseThrow().toString());
    }

    @Test
    void sinCellsEsElMuroDeSiempreYUnaFormaDesconocidaFalla() {
        assertTrue(CellStructure.parse(new JsonObject()).isEmpty());
        JsonObject wrong = JsonParser.parseString("{\"cells\": {\"shape\": \"cubo\"}}").getAsJsonObject();
        assertThrows(IllegalArgumentException.class, () -> CellStructure.parse(wrong));
    }

    @Test
    void cadaCasillaDelHieloDeJutsuTieneSuTrozo() {
        Map.of("ice_spear", CellShape.spear(), "ice_rock_dome", CellShape.dome(), "wood_dome", CellShape.dome(),
                "great_spear_tree", CellShape.roots()).forEach((ice, shape) -> {
            int parts = shape.cells().size();
            assertTrue(parts <= com.zamu.dojutsu.world.JutsuIceBlock.MAX_PARTS, ice);
            String models = "/assets/dojutsu/models/block/" + ice + "/";
            assertNotNull(CellShapeTest.class.getResource(models + (parts - 1) + ".json"), ice);
            assertNull(CellShapeTest.class.getResource(models + parts + ".json"), ice);
        });
    }
}
