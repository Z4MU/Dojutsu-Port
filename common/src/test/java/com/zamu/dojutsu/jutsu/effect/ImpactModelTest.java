package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zamu.dojutsu.entity.ProjectileSpin;
import com.zamu.dojutsu.entity.WaveGrowth;
import org.junit.jupiter.api.Test;

/** El disco y la cupula del Rasenshuriken (F11/DJT-312). */
class ImpactModelTest {

    @Test
    void sinDeclararloNoHayNiCupulaNiDisco() {
        assertTrue(ImpactModel.parse(json("{}")).isEmpty());
        assertEquals(ProjectileSpin.DEFAULT, ProjectileSpin.parse(json("{}")));
    }

    @Test
    void leeLaCupulaQuietaPorDefecto() {
        ImpactModel model = ImpactModel.parse(json("{\"impactModel3d\": true, \"impactScale\": 4}")).orElseThrow();
        assertEquals(4.0F, model.scale());
        assertEquals(30, model.lifetimeTicks());
        assertEquals(0.0F, model.animation().spinDegreesPerTick());
    }

    @Test
    void susFotogramasVanDetrasDeLosDelVuelo() {
        assertEquals(1, ImpactModel.parse(json("{\"impactModel3d\": true}")).orElseThrow().firstFrame());
        assertEquals(6, ImpactModel.parse(json("{\"impactModel3d\": true, \"animation\": {\"frames\": 6}}")).orElseThrow().firstFrame());
        assertThrows(IllegalArgumentException.class, () -> ImpactModel.parse(
                json("{\"impactModel3d\": true, \"animation\": {\"frames\": 7}, \"impactAnimation\": {\"frames\": 4}}")));
    }

    @Test
    void seAbreSoloSiLoPide() { // DJT-408
        assertTrue(ImpactModel.parse(json("{\"impactModel3d\": true}")).orElseThrow().opening().isEmpty());
        assertEquals(new WaveGrowth(0.7F, 12), ImpactModel.parse(
                json("{\"impactModel3d\": true, \"impactLifetimeTicks\": 12, \"impactOpensFrom\": 0.7}")).orElseThrow().opening().orElseThrow());
    }

    @Test
    void leeElGiroDeDisco() {
        assertEquals(new ProjectileSpin(true, 15.0F),
                ProjectileSpin.parse(json("{\"animation\": {\"axis\": \"y\", \"tilt\": 15, \"spin\": -28}}")));
        assertThrows(IllegalArgumentException.class, () -> ProjectileSpin.parse(json("{\"animation\": {\"axis\": \"x\"}}")));
    }

    @Test
    void elArrastreEsOpcional() { // DJT-318
        assertTrue(ProjectileEffect.Params.parse(json("{}")).drag().isEmpty());
        assertEquals(new ProjectileDrag(3.0D, 5.0D),
                ProjectileEffect.Params.parse(json("{\"dragRadius\": 3, \"dragReach\": 5}")).drag().orElseThrow());
        assertEquals(new ProjectileDrag(3.0D, 3.0D),
                ProjectileEffect.Params.parse(json("{\"dragRadius\": 3}")).drag().orElseThrow());
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }
}
