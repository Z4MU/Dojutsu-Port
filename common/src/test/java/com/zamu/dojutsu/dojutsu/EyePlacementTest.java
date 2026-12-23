package com.zamu.dojutsu.dojutsu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

/** Donde cae el ojo sobre la cara (F11/DJT-248) y sus limites (DJT-237). */
class EyePlacementTest {

    @Test
    void porDefectoTapaElPixelDelIris() {
        // cara de 8x8: iris en las columnas 2 y 5 de la fila 4. En el modelo, X = columna - 4 e Y = fila - 8.
        assertEquals(new EyePlacement.Quad(-2.0F, -4.0F, -1.0F, -3.0F), EyePlacement.DEFAULT.quad(true));
        assertEquals(new EyePlacement.Quad(1.0F, -4.0F, 2.0F, -3.0F), EyePlacement.DEFAULT.quad(false));
    }

    @Test
    void nuncaSaleDeLaCaraNiSeMontaUnOjoEnOtro() {
        assertEquals(new EyePlacement(2.5F, 6.5F, 3.0F), new EyePlacement(99.0F, 99.0F, 99.0F));
        assertEquals(new EyePlacement(0.25F, 0.25F, 0.5F), new EyePlacement(-99.0F, -99.0F, -99.0F));
    }

    @Test
    void losNumerosImposiblesVuelvenAlDeFabrica() {
        assertEquals(EyePlacement.DEFAULT,
                new EyePlacement(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY));
    }

    @Test
    void viajaPorLaRedSinCambiar() {
        ByteBuf buffer = Unpooled.buffer();
        EyePlacement placement = new EyePlacement(2.25F, 3.75F, 1.5F);
        EyePlacement.CODEC.encode(buffer, placement);
        assertEquals(placement, EyePlacement.CODEC.decode(buffer));
    }
}
