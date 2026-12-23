package com.zamu.dojutsu.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.zamu.dojutsu.dojutsu.EyePlacement;
import java.util.Properties;
import org.junit.jupiter.api.Test;

/** El archivo con la posicion del ojo (F11/DJT-237). */
class EyeAlignmentTest {

    @Test
    void loGuardadoSeLeeIgual() {
        EyePlacement placement = new EyePlacement(2.25F, 3.75F, 1.5F);
        assertEquals(placement, EyeAlignment.fromProperties(EyeAlignment.toProperties(placement)));
    }

    @Test
    void sinArchivoOMalEscritoUsaElDeFabrica() {
        assertEquals(EyePlacement.DEFAULT, EyeAlignment.fromProperties(new Properties()));
        Properties broken = new Properties();
        broken.setProperty("size", "grande");
        broken.setProperty("height", "3");
        assertEquals(new EyePlacement(1.5F, 3.0F, 1.0F), EyeAlignment.fromProperties(broken));
    }
}
