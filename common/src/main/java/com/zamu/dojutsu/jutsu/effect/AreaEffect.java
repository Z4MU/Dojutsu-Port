package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;

/**
 * Familia AREA (F4/DJT-076): actua sobre todas las entidades vivas alrededor del caster.
 * Piloto: {@code vacuum_wave} (radio 10; cada objetivo es lanzado 8 bloques hacia arriba y
 * recibe slow_falling 6s nivel 8 — el "dano" del datapack era la caida).
 *
 * <p>Parametros: {@code radius} (def. 5) · {@code launchY} (teleport vertical, def. 0) ·
 * {@code damage} (dano directo, def. 0) · {@code effects} (lista de {@link MobEffectSpec}) ·
 * {@code skyBolts} (rayos del cielo sobre cada objetivo, def. 0) · {@code vfxOn} ({@code "caster"}, def., o
 * {@code "targets"}: un visual en cada victima, DJT-311) · {@code damageDelayTicks} (def. 0: cuando llega el dano, para
 * que caiga con la mordida del modelo) · {@code sound} y compania ({@link EffectSfx}, DJT-315): con {@code vfxOn: targets}
 * suena en cada victima a la vez que el dano; si no, una vez en quien lanza.
 * El caster nunca se incluye. Requiere al menos un objetivo ({@code canApply} — el
 * "Nothing nearby" del datapack se valida antes de cobrar).
 */
public final class AreaEffect implements JutsuEffect {

    /** Parametros de la familia (puro y testeable). */
    public record Params(double radius, double launchY, float damage, List<MobEffectSpec> effects,
            int skyBolts, boolean onTargets, int damageDelayTicks, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsDouble(json, "radius", 5.0D),
                    GsonHelper.getAsDouble(json, "launchY", 0.0D),
                    GsonHelper.getAsFloat(json, "damage", 0.0F),
                    MobEffectSpec.parseList(json, "effects"),
                    SkyBolts.count(json),
                    "targets".equals(GsonHelper.getAsString(json, "vfxOn", "caster")),
                    Math.max(0, GsonHelper.getAsInt(json, "damageDelayTicks", 0)),
                    EffectSfx.parse(json));
        }
    }

    /** La tecnica pide tormenta ({@code "requiresThunder"}, el Kirin) y no la hay (F11/DJT-305). */
    public static boolean lacksThunder(ServerLevel level, JutsuEntry jutsu) {
        return jutsu.effectParams().isJsonObject()
                && GsonHelper.getAsBoolean(jutsu.effectParams().getAsJsonObject(), "requiresThunder", false)
                && !level.isThundering();
    }

    @Override
    public boolean canApply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        if (lacksThunder(level, jutsu)) {
            return false;
        }
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        return !targets(level, caster, params).isEmpty();
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        // Ancla visual (F11/DJT-239). Hasta este ticket, las 54 tecnicas de area no dibujaban NADA: hacian
        // dano y no se veia. Se dibuja alrededor del caster y del tamano del radio real del efecto.
        if (!params.onTargets()) {
            VfxService.playAt(level, jutsu, caster, params.radius());
            params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        }
        for (LivingEntity target : targets(level, caster, params)) {
            if (params.onTargets()) {
                VfxService.playOn(level, jutsu, caster, target);
            }
            SkyBolts.strike(level, target, params.skyBolts(), caster);
            if (params.launchY() > 0) {
                target.teleportTo(target.getX(), target.getY() + params.launchY(), target.getZ());
            }
            bite(level, caster, target, params);
            for (MobEffectSpec spec : params.effects()) {
                spec.applyTo(target);
            }
        }
    }

    private static void bite(ServerLevel level, LivingEntity caster, LivingEntity target, Params params) {
        Runnable bite = () -> {
            if (!target.isAlive() || target.level() != level) {
                return;
            }
            if (params.onTargets()) {
                params.sfx().play(level, target.getX(), target.getY(), target.getZ());
            }
            if (params.damage() > 0) {
                target.hurt(level.damageSources().indirectMagic(caster, caster), params.damage());
            }
        };
        if (params.damageDelayTicks() == 0) {
            bite.run();
        } else {
            ServerTickDispatcher.get().scheduler().schedule(params.damageDelayTicks(), bite);
        }
    }

    private static List<LivingEntity> targets(ServerLevel level, LivingEntity caster, Params params) {
        return level.getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(params.radius()),
                // ArmorStand ES LivingEntity: el datapack los excluia via #dojutsu:ignore.
                e -> e != caster && e.isAlive() && !e.isSpectator()
                        && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand));
    }
}
