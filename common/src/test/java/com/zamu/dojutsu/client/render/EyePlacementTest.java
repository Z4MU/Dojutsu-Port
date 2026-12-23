package com.zamu.dojutsu.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** El ojo cae sobre el iris de una skin estandar (F11/DJT-248). */
class EyePlacementTest {

    @Test
    void porDefectoTapaElPixelDelIris() {
        // cara de 8x8: iris en las columnas 2 y 5 de la fila 4. En el modelo, X = columna - 4 e Y = fila - 8.
        assertEquals(new EyePlacement.Quad(-2.0F, -4.0F, -1.0F, -3.0F), EyePlacement.DEFAULT.quad(true));
        assertEquals(new EyePlacement.Quad(1.0F, -4.0F, 2.0F, -3.0F), EyePlacement.DEFAULT.quad(false));
    }
}
