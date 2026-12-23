package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/**
 * Familia BUFF (F4/DJT-076): efectos de pocion temporales sobre el <b>caster</b>. Piloto:
 * {@code fireproof} (fire_resistance 1s — literal del datapack: {@code effect give @s
 * fire_resistance 1 0 true}).
 *
 * <p>Parametros: {@code effects} — lista de {@link MobEffectSpec}.
 */
public final class BuffEffect implements JutsuEffect {

    /** Parametros de la familia (puro y testeable). */
    public record Params(List<MobEffectSpec> effects) {

        public static Params parse(JsonObject json) {
            return new Params(MobEffectSpec.parseList(json, "effects"));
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
        VfxService.playAttached(level, jutsu, caster, jutsu.id(), VfxAttach.BODY, params.durationTicks());
        for (MobEffectSpec spec : params.effects()) {
            spec.applyTo(caster);
        }
    }
}
