package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** Tests de la animacion declarada por jutsu (F11/DJT-243). */
class ProjectileAnimationSpecTest {

    private static ProjectileAnimationSpec parse(String effectParams) {
        return ProjectileAnimationSpec.parse(JsonParser.parseString(effectParams).getAsJsonObject());
    }

    @Test
    void sinBloqueEsLaAnimacionDeSiempre() {
        // la Bala de fuego y cualquier jutsu que no declare nada no cambian
        assertEquals(ProjectileAnimationSpec.DEFAULT, parse("{ \"speed\": 1.0 }"));
    }

    @Test
    void laAnimacionDeSiempreEsLaDeDjt241() {
        ProjectileAnimationSpec base = ProjectileAnimationSpec.DEFAULT;
        assertEquals(9.0F, base.spinDegreesPerTick());
        assertEquals(0.06F, base.pulseAmplitude());
        assertEquals(0.9F, base.pulseRate());
        assertEquals(0.0F, base.overshoot());
        assertEquals(1, base.frames());
    }

    @Test
    void cadaCampoQueFaltaTomaSuValorDeSiempre() {
        ProjectileAnimationSpec spec = parse("{ \"animation\": { \"spin\": 14, \"overshoot\": 0.3 } }");
        assertEquals(14.0F, spec.spinDegreesPerTick());
        assertEquals(0.3F, spec.overshoot());
        assertEquals(ProjectileAnimationSpec.DEFAULT.pulseAmplitude(), spec.pulseAmplitude());
        assertEquals(ProjectileAnimationSpec.DEFAULT.frames(), spec.frames());
    }

    @Test
    void seLeenTodosLosCampos() {
        ProjectileAnimationSpec spec = parse("{ \"animation\": { \"spin\": -6, \"pulseAmplitude\": 0.1, "
                + "\"pulseRate\": 1.2, \"overshoot\": 0.25, \"frames\": 3, \"frameTicks\": 2 } }");
        assertEquals(new ProjectileAnimationSpec(-6.0F, 0.1F, 1.2F, 0.25F, 3, 2), spec);
    }

    @Test
    void unValorAbsurdoNoCargaElJutsu() {
        assertThrows(IllegalArgumentException.class, () -> parse("{ \"animation\": { \"frames\": 0 } }"));
        assertThrows(IllegalArgumentException.class, () -> parse("{ \"animation\": { \"frames\": 11 } }"));
        assertThrows(IllegalArgumentException.class, () -> parse("{ \"animation\": { \"frameTicks\": 0 } }"));
        assertThrows(IllegalArgumentException.class, () -> parse("{ \"animation\": { \"overshoot\": -0.1 } }"));
        assertThrows(IllegalArgumentException.class, () -> parse("{ \"animation\": { \"overshoot\": 2 } }"));
        assertThrows(IllegalArgumentException.class,
                () -> parse("{ \"animation\": { \"pulseAmplitude\": 0.8 } }"));
    }
}
