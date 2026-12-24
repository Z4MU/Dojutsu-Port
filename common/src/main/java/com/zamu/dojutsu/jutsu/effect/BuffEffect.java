package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.AbilityAnchor;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;

/**
 * Familia BUFF (F4/DJT-076): efectos de pocion temporales sobre el <b>caster</b>. Piloto:
 * {@code fireproof} (fire_resistance 10 s; el datapack da 1 s, y se alargo por decision del usuario en DJT-256).
 *
 * <p>Parametros: {@code effects} — lista de {@link MobEffectSpec} · {@code sound} y compania ({@link EffectSfx}) ·
 * {@code vfxRepeatUnderwater} (F11/DJT-319): en vez de llevar el modelo puesto, lo suelta al lanzar y cada tantos ticks
 * mientras dure el efecto y tenga la cabeza bajo el agua. Quien lo lanza no lo ve en primera persona ·
 * {@code riseBlocks} (def. 0, DJT-341): sube de golpe tantos bloques, parando bajo el primer techo. Con
 * {@code "vfxAttach": "none"} el modelo se queda en el punto de salida ·
 * {@code effectsUntilLanding} (def. false, DJT-344): los efectos se renuevan hasta tocar suelo, y al tocarlo se quitan.
 * El datapack daba 3 s de caida lenta y encadenar impulsos mataba (decision del usuario).
 */
public final class BuffEffect implements JutsuEffect {

    /** Tope de la renovacion hasta tocar suelo, por si alguien no aterriza nunca: 5 minutos. */
    private static final int MAX_AIR_TICKS = 6000;

    /** Cada cuanto se renuevan; menos que cualquier duracion, que va en segundos enteros. */
    private static final int RENEW_TICKS = 10;

    /** Recien subido desde el agua, el juego aun lo da por mojado (o caminando sobre ella): se espera a que se entere. */
    private static final int TAKEOFF_TICKS = 5;

    /** Parametros de la familia (puro y testeable). */
    public record Params(List<MobEffectSpec> effects, int repeatUnderwater, double riseBlocks,
            boolean untilLanding, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(MobEffectSpec.parseList(json, "effects"),
                    Math.max(0, GsonHelper.getAsInt(json, "vfxRepeatUnderwater", 0)),
                    Math.max(0.0D, GsonHelper.getAsDouble(json, "riseBlocks", 0.0D)),
                    GsonHelper.getAsBoolean(json, "effectsUntilLanding", false), EffectSfx.parse(json));
        }

        /** Lo que dura el efecto mas largo, en ticks. */
        int durationTicks() {
            return effects.stream().mapToInt(MobEffectSpec::seconds).max().orElse(0) * 20;
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        // Ancla visual (F11/DJT-239): antes solo se veia el icono del efecto de pocion, que no dice que
        // acabas de lanzar una tecnica. Radio corto: es un buff sobre uno mismo.
        // Desde DJT-249 acompana al jugador lo que dure el efecto mas largo, y relanzarlo lo renueva.
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        if (params.repeatUnderwater() > 0) {
            VfxService.playOver(level, jutsu, caster);
            anchor(level, caster, jutsu, params.durationTicks(), own -> breathe(level, own, caster, jutsu, params.repeatUnderwater()));
        } else {
            VfxService.playAttached(level, jutsu, caster, jutsu.id(), VfxAttach.BODY, params.durationTicks());
        }
        if (params.untilLanding()) { // antes de subir: asi encuentra el ancla del impulso anterior
            anchor(level, caster, jutsu, MAX_AIR_TICKS, own -> holdUntilLanding(level, own, caster, params.effects()));
        }
        if (params.riseBlocks() > 0) {
            Lift.raise(caster, params.riseBlocks()); // despues del visual, que se queda abajo
        }
        params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        for (MobEffectSpec spec : params.effects()) {
            spec.applyTo(caster);
        }
    }

    private static String anchorTag(LivingEntity caster, JutsuEntry jutsu) {
        return "dojutsu." + jutsu.id() + "." + caster.getUUID();
    }

    /** Un ancla y no el planificador: relanzarlo quita la anterior y no se juntan dos. */
    private static void anchor(ServerLevel level, LivingEntity caster, JutsuEntry jutsu, int ticks, AbilityAnchor.AnchorTick tick) {
        level.getEntitiesOfClass(AbilityAnchor.class, caster.getBoundingBox().inflate(4.0D),
                old -> old.getTags().contains(anchorTag(caster, jutsu))).forEach(AbilityAnchor::discard);
        AbilityAnchor anchor = AbilityAnchor.create(level, caster, ticks).withTickCallback(tick);
        anchor.addTag(anchorTag(caster, jutsu));
        level.addFreshEntity(anchor);
    }

    /** El ancla va con quien lanzo, y se acaba si muere, se va o cambia de mundo. */
    private static boolean follow(ServerLevel level, AbilityAnchor anchor, LivingEntity caster) {
        if (caster.isRemoved() || !caster.isAlive() || caster.level() != level) {
            anchor.discard();
            return false;
        }
        anchor.setPos(caster.getX(), caster.getY(), caster.getZ());
        return true;
    }

    /** Renueva los efectos en el aire; al llegar a suelo, agua, montura o elitros, los quita y se acaba. */
    private static void holdUntilLanding(ServerLevel level, AbilityAnchor anchor, LivingEntity caster, List<MobEffectSpec> effects) {
        if (!follow(level, anchor, caster)) {
            return;
        }
        if (anchor.tickCount > TAKEOFF_TICKS && Lift.landed(caster)) {
            caster.resetFallDistance();
            effects.forEach(spec -> spec.removeFrom(caster));
            anchor.discard();
        } else if (anchor.tickCount % RENEW_TICKS == 0) {
            effects.forEach(spec -> spec.applyTo(caster));
        }
    }

    private static void breathe(ServerLevel level, AbilityAnchor anchor, LivingEntity caster, JutsuEntry jutsu, int every) {
        if (!follow(level, anchor, caster)) {
            return;
        }
        if (anchor.tickCount % every == 0 && caster.isUnderWater()) {
            VfxService.placeOver(level, jutsu, caster);
        }
    }
}
