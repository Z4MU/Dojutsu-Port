package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** El hueco de {@code tunnelling} (DJT-337). */
class TunnelShapeTest {

    private static final BlockPos FEET = new BlockPos(10, 64, 10);

    private static Set<BlockPos> dug(Direction heading, Direction facing, int depth) {
        return TunnelShape.cells(FEET, heading, facing, depth).stream().map(TunnelShape::pos).collect(Collectors.toSet());
    }

    @Test
    void miraMasDeCuarentaYCincoGradosParaCavarEnVertical() {
        assertEquals(Direction.EAST, TunnelShape.heading(45.0F, Direction.EAST));
        assertEquals(Direction.DOWN, TunnelShape.heading(46.0F, Direction.EAST));
        assertEquals(Direction.UP, TunnelShape.heading(-46.0F, Direction.EAST));
    }

    @Test
    void enHorizontalEmpiezaARasDeLosPies() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Set<BlockPos> dug = dug(facing, facing, 3);
            assertEquals(27, dug.size());
            assertTrue(dug.contains(FEET.relative(facing)));
            assertTrue(dug.contains(FEET.relative(facing, 3).above(2).relative(facing.getClockWise())));
            assertFalse(dug.contains(FEET.relative(facing).below()));
            assertFalse(dug.contains(FEET.relative(facing).above(3)));
        }
    }

    @Test
    void haciaAbajoNoQuitaElSueloDeQuienLanza() {
        Set<BlockPos> dug = dug(Direction.DOWN, Direction.SOUTH, 2);
        assertEquals(18, dug.size());
        assertFalse(dug.contains(FEET.below()));
        assertTrue(dug.contains(FEET.south().below()));
        assertTrue(dug.contains(FEET.south(3).below(2).east()));
    }

    @Test
    void haciaArribaCavaSobreLaCabeza() {
        Set<BlockPos> dug = dug(Direction.UP, Direction.SOUTH, 2);
        assertTrue(dug.contains(FEET.above(2)));
        assertTrue(dug.contains(FEET.above(3).north().west()));
        assertFalse(dug.contains(FEET.above()));
    }

    @Test
    void caeElCentroLuegoElBordeYLuegoLaCapaSiguiente() {
        List<TunnelShape> cells = TunnelShape.cells(FEET, Direction.SOUTH, Direction.SOUTH, 3);
        assertEquals(FEET.south().above(), cells.get(4).pos());
        assertEquals(9, cells.get(4).breakTick());
        assertEquals(11, cells.get(0).breakTick());
        assertEquals(13, cells.get(13).breakTick());
        assertEquals(19, cells.get(26).breakTick());
        assertEquals(19, TunnelShape.lastTick(3));
        assertEquals(0, cells.get(4).crackStage(0));
        assertEquals(8, cells.get(4).crackStage(8));
        assertEquals(-1, cells.get(4).crackStage(9));
        assertEquals(-1, cells.get(0).crackStage(1));
    }

    @Test
    void laProfundidadVaPorAfinidad() {
        TunnelEffect.Params params = TunnelEffect.Params.parse(JsonParser.parseString(
                "{\"tiers\":[{\"affinity\":0,\"depth\":2},{\"affinity\":200,\"depth\":3}]}").getAsJsonObject());
        assertEquals(2, params.depthFor(180));
        assertEquals(3, params.depthFor(200));
        assertEquals(3, params.depthFor(500));
    }
}
