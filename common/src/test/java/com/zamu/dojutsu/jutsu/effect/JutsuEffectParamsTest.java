package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Tests del parseo de parametros de las familias (F4/DJT-076), contra los JSON <b>reales</b>
 * del classpath — los valores son los auditados en los {@code .mcfunction} del datapack.
 */
class JutsuEffectParamsTest {

    private static final Gson GSON = new Gson();

    /** Carga los effectParams reales de {@code data/dojutsu/jutsu/<subruta>.json}. */
    private static JsonObject effectParams(String subpath) {
        String path = "/data/dojutsu/jutsu/" + subpath + ".json";
        try (InputStream in = JutsuEffectParamsTest.class.getResourceAsStream(path)) {
            JsonObject json = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
            return json.has("effectParams") ? json.getAsJsonObject("effectParams") : new JsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("no se pudo cargar " + path, e);
        }
    }

    @Test
    void elDragonDeTierraMuerdeATodosLosQueTieneCerca() {
        AreaEffect.Params p = AreaEffect.Params.parse(effectParams("earth/earth_dragon_blast"));
        assertEquals(10.0D, p.radius());
        assertEquals(AreaEffect.VfxOn.TARGETS, p.vfxOn());
        assertEquals(8, p.damageDelayTicks()); // cuando se cierran las fauces
        assertEquals(List.of(new MobEffectSpec("minecraft:slowness", 1, 255)), p.effects());
        assertEquals(AreaEffect.VfxOn.CASTER, AreaEffect.Params.parse(effectParams("wind/vacuum_wave")).vfxOn());
    }

    @Test
    void laVentiscaGolpeaUnaVezYSeAcaba() {
        // DJT-403: blizzard/hit.mcfunction marca d.hit en la propia rafaga
        ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams("ice/blizzard"));
        assertEquals(0.36D, p.speed());
        assertEquals(30, p.lifetimeTicks());
        assertEquals(12.0F, p.damage());
        assertEquals(new TouchShape(1.3D, 1.3D, 2.1D, 0.0D, 0.3D, 2.4D, false, false, 0.0F, 0.0D), p.touch().orElseThrow());
        assertTrue(p.damageOnce());
        assertTrue(p.releaseCaster());
        assertTrue(p.stopInWater());
        assertTrue(p.freezeWater());
        assertEquals("dojutsu:ice_instakill", p.instakill().orElseThrow().toString());
        // Nada de 128 o mas ni jump_boost: en 1.21.1 matan de un salto.
        assertEquals(List.of(new MobEffectSpec("minecraft:slowness", 1, 6), new MobEffectSpec("minecraft:mining_fatigue", 1, 3),
                new MobEffectSpec("dojutsu:grounded", 1, 0)), p.victimEffects());
        assertEquals(List.of(new MobEffectSpec("minecraft:slowness", 1, 6)), p.casterEffects());
    }

    @Test
    void frozenWasteAvanzaCuatroBloquesPorElSueloYDejaHielo() {
        // DJT-404: doce pasos, porque en el datapack el tiempo se resta dos veces y los tres primeros ticks no se mueve
        ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams("ice/frozen_waste"));
        assertTrue(p.followGround());
        assertEquals(4.32D, p.speed() * (p.lifetimeTicks() - 1), 1.0E-6D);
        assertEquals(24.0F, p.damage());
        assertEquals(new TouchShape(1.0D, 1.0D, 1.0D, 2.0D, 0.3D, 0.0D, true, true, 0.0F, 0.0D), p.touch().orElseThrow());
        assertFalse(p.damageOnce());
        assertTrue(p.stopInWater());
        assertEquals("dojutsu:frozen_waste", p.trailBlock().orElseThrow());
        assertTrue(p.victimEffects().isEmpty());
        assertEquals(List.of(new MobEffectSpec("minecraft:slowness", 1, 6)), p.casterEffects());
        assertTrue(p.releaseCaster());
    }

    /** Lo medido en el juego antes de poder apuntar, golpes sumados (DJT-413): cada uno llega ahora de una vez. */
    @Test
    void elTotalDeUnTiroAcertadoEsElDeAntes() {
        String[] ids = {"ice/blizzard", "ice/frozen_waste", "wind/wind_torpedo", "water/rising_water_slicer", "water/water_severing_wave", "earth/rock_gun"};
        float[][] nearAndFar = {{12, 12}, {24, 24}, {12, 18}, {12, 18}, {6, 6}, {6, 6}};
        for (int i = 0; i < ids.length; i++) {
            ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams(ids[i]));
            assertEquals(nearAndFar[i][0], p.touch().orElseThrow().damageAt(1.0D, p.damage()), ids[i]);
            assertEquals(nearAndFar[i][1], p.touch().orElseThrow().damageAt(6.0D, p.damage()), ids[i]);
        }
    }

    @Test
    void elKirinCaeSobreQuienSeMira() {
        AreaEffect.Params p = AreaEffect.Params.parse(effectParams("lightning/kirin"));
        assertTrue(p.aimed());
        assertEquals(5.0D, p.aimedSpread());
        assertEquals(20.0D, p.radius());
        assertEquals(24.0F, p.damage());
        assertEquals(20, p.damageDelayTicks());
        assertFalse(AreaEffect.Params.parse(effectParams("lightning/lightning_net")).aimed());
    }

    @Test
    void losGolemsSalenADosBloquesYPidenSuelo() {
        for (String id : List.of("earth/earth_golem", "ice/ice_golem")) {
            SummonEffect.Params p = SummonEffect.Params.parse(effectParams(id));
            assertEquals("dojutsu:" + id.substring(id.indexOf('/') + 1), p.entity());
            assertEquals(2.0D, p.forward(), id);
            assertTrue(effectParams(id).get("needsGround").getAsBoolean(), id);
        }
    }

    @Test
    void losDemasProyectilesNoCambian() {
        for (String id : List.of("wind/wind_torpedo", "wind/drilling_air_bullet", "water/water_severing_wave",
                "water/rising_water_slicer", "earth/rock_gun")) {
            ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams(id));
            // hieren solo a quien tocan, menos la bala, que choca con uno y se para
            assertEquals(!id.equals("wind/drilling_air_bullet"), p.touch().filter(TouchShape::oncePerVictim).isPresent(), id);
            assertEquals(0.0D, p.damageRadius(), id);
            assertFalse(p.damageOnce(), id);
            assertFalse(p.freezeWater(), id);
            assertFalse(p.releaseCaster(), id);
            assertTrue(p.trailBlock().isEmpty(), id);
            assertTrue(p.victimEffects().isEmpty() && p.instakill().isEmpty(), id);
        }
    }

    @Test
    void proyectilDelGranFireballCoincideConElDatapack() {
        ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams("fire/great_fireball"));
        assertEquals(1.0, p.speed());
        assertEquals(100, p.lifetimeTicks());
        assertEquals(3.0, p.radius());
        assertEquals(100, p.fireTicks()); // Fire set value 100 (5 s)
        assertTrue(p.igniteGround());
        assertEquals("minecraft:fire_charge", p.displayItem());
    }

    @Test
    void elAuraDuraLoQueElEfectoMasLargo() {
        assertEquals(200, BuffEffect.Params.parse(effectParams("fire/fireproof")).durationTicks()); // DJT-256
        assertEquals(140, BuffEffect.Params.parse(effectParams("wind/wind_mode")).durationTicks()); // DJT-265
        assertEquals(0, BuffEffect.Params.parse(new JsonObject()).durationTicks());
    }

    @Test
    void dondeVaPegadoLoDiceElJsonOLaFamilia() {
        assertEquals(VfxAttach.HAND, VfxAttach.byName("", VfxAttach.HAND));
        assertEquals(VfxAttach.NONE, VfxAttach.byName("none", VfxAttach.BODY));
        assertEquals(VfxAttach.BODY, VfxAttach.byName("body", VfxAttach.HAND));
        assertEquals(VfxAttach.HAND, VfxAttach.byName("no_existe", VfxAttach.HAND));
    }

    @Test
    void proyectilConDefaults() {
        ProjectileEffect.Params p = ProjectileEffect.Params.parse(new JsonObject());
        assertEquals(1.0, p.speed());
        assertEquals(0.0, p.gravity());
        assertEquals(0.0, p.radius()); // sin aura por defecto
        assertFalse(p.igniteGround());
        assertEquals(0.0F, p.damage());
        assertEquals("minecraft:snowball", p.displayItem());
        assertEquals(0.0F, p.hitboxSize()); // la caja de 0.25 de siempre
        assertEquals(com.zamu.dojutsu.entity.ProjectileTrail.NONE, p.trail());
        assertTrue(p.casterEffects().isEmpty());
        assertFalse(p.stopInWater()); // un kunai cruza el agua
        assertEquals(com.zamu.dojutsu.entity.ProjectileAnimationSpec.DEFAULT, p.animation()); // DJT-243
        assertFalse(p.followGround()); // DJT-247: vuela, como siempre
    }

    @Test
    void losProyectilesQueElDatapackParabaEnElAguaSeParan() {
        // F11/DJT-242. Sale de grep sobre los move/run del datapack: los que marcan d.hit si el bloque de delante es
        // #dojutsu:waters. Los otros tres proyectiles del port (Honoikazuchi, Rasenshuriken y
        // C1) no tienen esa linea y siguen cruzando el agua.
        String[] stop = {"boil/boiling_mist_dragon", "crystal/crystal_needles", "dark/judgment", "earth/rock_gun",
                "fire/exploding_dragon_strike", "fire/fire_bullet", "fire/fire_dragon_flame_bullet",
                "fire/great_fireball", "fire/great_fire_annihilation", "lava/lava_snake_bullet",
                "magnet/iron_sand_wave", "scorch/great_steaming_explosive_blast", "steel/steel_projectile",
                "storm/laser_circus", "water/rising_water_slicer", "water/water_severing_wave",
                "wind/drilling_air_bullet", "wind/wind_torpedo", "yin_yang/truth_seeking_scorched_earth"};
        for (String id : stop) {
            assertTrue(ProjectileEffect.Params.parse(effectParams(id)).stopInWater(), id);
        }
        for (String id : new String[] {"blaze/honoikazuchi", "wind/rasenshuriken", "explosion/c1"}) {
            assertFalse(ProjectileEffect.Params.parse(effectParams(id)).stopInWater(), id);
        }
    }

    @Test
    void laBalaDeFuegoPrendeElSueloYLlevaEstela() {
        // F11/DJT-241. fire_bullet/run.mcfunction hacia "setblock ~ ~0 ~ fire" en cada tick de vuelo; el port no
        // lo tenia activado y en partida el suelo no ardia.
        ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams("fire/fire_bullet"));
        assertTrue(p.igniteGround());
        assertEquals(3.0, p.radius());     // distance=0..3
        assertEquals(100, p.fireTicks());  // Fire set value 100
        assertEquals(0.8F, p.hitboxSize(), 1.0e-6F);
        assertEquals(com.zamu.dojutsu.entity.ProjectileTrail.FIRE, p.trail());
    }

    @Test
    void losJutsusDeFuegoConProyectilProtegenAQuienLanza() {
        // Los cinco cast.mcfunction hacen "effect give @s fire_resistance 2 255 true". El port lo habia perdido y,
        // con el suelo ardiendo desde el primer tick, el lanzador se quemaba con su propio fuego (DJT-241).
        for (String id : new String[] {"fire_bullet", "great_fireball", "fire_dragon_flame_bullet",
                "great_fire_annihilation", "exploding_dragon_strike"}) {
            ProjectileEffect.Params p = ProjectileEffect.Params.parse(effectParams("fire/" + id));
            assertEquals(java.util.List.of(new MobEffectSpec("minecraft:fire_resistance", 2, 255)),
                    p.casterEffects(), id);
        }
    }

    @Test
    void areaDeVacuumWaveCoincideConElDatapack() {
        AreaEffect.Params p = AreaEffect.Params.parse(effectParams("wind/vacuum_wave"));
        assertEquals(10.0, p.radius());   // distance=0..10
        assertEquals(8.0, p.launchY());   // tp @s ~ ~8 ~
        assertEquals(1, p.effects().size());
        assertEquals("minecraft:slow_falling", p.effects().get(0).id());
        assertEquals(6, p.effects().get(0).seconds());
        assertEquals(8, p.effects().get(0).amplifier());
    }

    @Test
    void propellingWindsCoincideConElDatapack() {
        BuffEffect.Params p = BuffEffect.Params.parse(effectParams("wind/propelling_winds"));
        assertEquals(10.0D, p.riseBlocks());   // tp @s ~ ~10 ~
        assertEquals(List.of(new MobEffectSpec("minecraft:slow_falling", 3, 0)), p.effects());
        assertTrue(p.untilLanding()); // el datapack la deja en 3 s; hasta el suelo por decision del usuario (DJT-344)
    }

    /** La onda golpea cuando el filo llega: dibujo y radio tienen que acabar en el mismo sitio (DJT-267). */
    @Test
    void elFiloDeVacuumWaveAcabaEnElBordeDelArea() throws IOException {
        JsonObject json = effectParams("wind/vacuum_wave");
        try (InputStream in = getClass().getResourceAsStream("/assets/dojutsu/models/item/jutsu_3d/vacuum_wave.json")) {
            double reach = 0.0D;
            for (JsonElement piece : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("elements")) {
                if (piece.getAsJsonObject().get("name").getAsString().startsWith("canto")) {
                    reach = Math.max(reach, piece.getAsJsonObject().getAsJsonArray("to").get(2).getAsDouble() - 8.0D);
                }
            }
            assertEquals(json.get("radius").getAsDouble(), reach / 16.0D * json.get("vfxModelScale").getAsDouble(), 0.25D);
        }
        int own = json.getAsJsonObject("animation").get("frames").getAsInt();
        int onTarget = json.getAsJsonObject("vfxTarget").get("frames").getAsInt();
        assertTrue(own + onTarget <= com.zamu.dojutsu.entity.ProjectileAnimationSpec.MAX_FRAMES);
    }

    @Test
    void buffDeFireproofDuraDiezSegundos() {
        BuffEffect.Params p = BuffEffect.Params.parse(effectParams("fire/fireproof"));
        assertEquals(1, p.effects().size());
        assertEquals("minecraft:fire_resistance", p.effects().get(0).id());
        assertEquals(10, p.effects().get(0).seconds()); // el datapack da 1; 10 por decision del usuario (DJT-256)
        assertEquals(0, p.effects().get(0).amplifier());
    }

    @Test
    void teleportDeSubstitutionCoincideConElDatapack() {
        TeleportEffect.Params p = TeleportEffect.Params.parse(effectParams("universal/substitution"));
        assertEquals(5.0, p.minRange());  // spreadplayers ~ ~ 5 10
        assertEquals(10.0, p.maxRange());
        assertEquals(6, p.invisibilitySeconds()); // invisibility 6 0 true
        assertEquals(new TeleportEffect.Decoy(40, 80), p.decoy().orElseThrow()); // d.sub_timer 40 y el segundo poof
        assertFalse(p.arrivalFlash()); // summon.mcfunction solo echa humo en el origen
        assertTrue(TeleportEffect.Params.parse(effectParams("fire/fire_transport")).arrivalFlash());
    }

    @Test
    void estructuraDeEarthWallCoincideConElDatapack() {
        StructureEffect.Params p = StructureEffect.Params.parse(effectParams("earth/earth_wall"));
        assertEquals("minecraft:dirt", p.block());
        assertEquals(3, p.width());   // ^-1..^1
        assertEquals(4, p.height());  // ^1..^4
        assertEquals(2, p.forward()); // ^ ^ ^2
    }

    @Test
    void cadaJutsuMedicoCuraAQuienElDatapack() {
        assertEquals(HealEffect.Who.AIMED, HealEffect.Params.parse(effectParams("universal/healing")).who()); // desvio, DJT-420
        assertEquals(HealEffect.Who.AIMED, HealEffect.Params.parse(effectParams("medical/mystical_palm")).who());

        assertEquals(new HealEffect.Pulse(10, 1.0F), HealEffect.Params.parse(effectParams("medical/mystical_palm")).pulse().orElseThrow());
        assertTrue(HealEffect.Params.parse(effectParams("universal/healing")).pulse().isEmpty());

        HealEffect.Params regenerative = HealEffect.Params.parse(effectParams("medical/regenerative_healing"));
        assertEquals(HealEffect.Who.SELF, regenerative.who());
        assertEquals(List.of(new MobEffectSpec("minecraft:regeneration", 4, 2)), regenerative.effects());

        HealEffect.Params wide = HealEffect.Params.parse(effectParams("medical/wide_healing"));
        assertEquals(HealEffect.Who.GROUP, wide.who());
        assertEquals(8.0D, wide.radius());
        assertEquals(8.0D, wide.soundRange());
        assertEquals(List.of(new MobEffectSpec("minecraft:regeneration", 2, 20)), wide.effects());

        HealEffect.Params rebirth = HealEffect.Params.parse(effectParams("medical/creation_rebirth"));
        assertEquals(HealEffect.Who.SELF, rebirth.who());
        assertEquals(7, rebirth.clears().size());
        assertEquals(List.of(new MobEffectSpec("minecraft:regeneration", 1, 10)), rebirth.effects()); // ni absorcion ni debilidad
    }

    /** Lo que se pega a alguien dura poco, salvo la luz de la mano, que la apaga {@link HealChannel} (DJT-424). */
    @Test
    void lasCapasDeLasCurasTienenModeloYSeApagan() {
        for (String path : List.of("universal/healing", "medical/mystical_palm", "medical/regenerative_healing",
                "medical/creation_rebirth", "medical/wide_healing")) {
            HealEffect.Params params = HealEffect.Params.parse(effectParams(path));
            assertFalse(params.layers().isEmpty(), path);
            for (HealVisuals.Layer layer : params.layers()) {
                assertTrue(com.zamu.dojutsu.items.JutsuModelData.worldModelOf(layer.of()) > 0, path + " " + layer.of());
                boolean stopped = params.pulse().isPresent() && layer.on() == HealVisuals.On.HAND;
                assertTrue(stopped || layer.ticks() <= 80, path + " " + layer.of());
            }
        }
    }

    @Test
    void curacionDeHealingCoincideConElDatapack() {
        HealEffect.Params p = HealEffect.Params.parse(effectParams("universal/healing"));
        assertEquals(3.0, p.radius()); // distance=0..3, sort=nearest
        assertEquals("minecraft:regeneration", p.effects().get(0).id()); // regeneration 2 20 true
        assertEquals(2, p.effects().get(0).seconds());
        assertEquals(20, p.effects().get(0).amplifier());
    }

    @Test
    void losParametrosVaciosNoRompenNingunaFamilia() {
        JsonObject empty = new JsonObject();
        AreaEffect.Params.parse(empty);
        BuffEffect.Params.parse(empty);
        TeleportEffect.Params.parse(empty);
        StructureEffect.Params.parse(empty);
        HealEffect.Params.parse(empty);
        // Radio 0 / listas vacias: casos borde de la ficha — parsear nunca lanza.
        assertTrue(BuffEffect.Params.parse(empty).effects().isEmpty());
        assertEquals(0.0, ProjectileEffect.Params.parse(empty).radius());
    }

    @Test
    void lasVictimasCaenDeUnaEnUnaSinPasarseDeUnSegundo() {
        AreaEffect.Params p = AreaEffect.Params.parse(com.google.gson.JsonParser.parseString(
                "{\"vfxOn\": \"nearest\", \"damageDelayTicks\": 20, \"boltStagger\": 1}").getAsJsonObject());
        assertEquals(AreaEffect.VfxOn.NEAREST, p.vfxOn());
        assertEquals(20, p.delayFor(0));
        assertEquals(23, p.delayFor(3));
        assertEquals(40, p.delayFor(200));
    }
}
