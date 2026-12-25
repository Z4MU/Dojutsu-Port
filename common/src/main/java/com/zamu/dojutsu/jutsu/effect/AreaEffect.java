package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.dojutsu.ability.PretaBarrier;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.entity.WaveGrowth;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;

/**
 * Familia AREA (F4/DJT-076): actua sobre todas las entidades vivas alrededor del caster.
 * Piloto: {@code vacuum_wave} (radio 10; cada objetivo es lanzado 8 bloques hacia arriba y
 * recibe slow_falling 6s nivel 8 — el "dano" del datapack era la caida).
 *
 * <p>Parametros: {@code radius} (def. 5) · {@code launchY} (teleport vertical, def. 0; para bajo los techos, DJT-341) ·
 * {@code damage} (dano directo, def. 0) · {@code effects} (lista de {@link MobEffectSpec}) ·
 * {@code skyBolts} (rayos del cielo sobre cada objetivo, def. 0) · {@code vfxOn} ({@code "caster"}, def., o
 * {@code "targets"}: un visual en cada victima, DJT-311; {@code "nearest"}: uno solo, en la mas cercana, DJT-339) · {@code damageDelayTicks} (def. 0: cuando llega el dano, para
 * que caiga con la mordida del modelo; los rayos caen a la vez) · {@code boltStagger} (def. 0: ticks entre una victima y
 * la siguiente, empezando por la mas cercana, DJT-339) · {@code sound} y compania ({@link EffectSfx}, DJT-315): con {@code vfxOn: targets}
 * suena en cada victima a la vez que el dano; si no, una vez en quien lanza.
 * {@code vfxWave} ({@link WaveGrowth}, DJT-342): el modelo crece como una onda y a cada victima le pasa todo cuando le llega;
 * {@code vfxTarget} pone entonces otro modelo a sus pies, y el sonido suena en ella.
 * {@code aimed} (DJT-413, solo a quien se mira, a {@code radius} bloques, y a los que tenga a {@code aimedSpread}; def. false).
 * El caster nunca se incluye. Requiere al menos un objetivo ({@code canApply} — el
 * "Nothing nearby" del datapack se valida antes de cobrar).
 */
public final class AreaEffect implements JutsuEffect {

    /** Por muchas victimas que haya, la ultima no espera mas de esto. */
    private static final int MAX_STAGGER = 20;

    /** Donde sale el visual. */
    enum VfxOn {
        CASTER, TARGETS, NEAREST;

        static VfxOn byName(String name) {
            return switch (name) {
                case "targets" -> TARGETS;
                case "nearest" -> NEAREST;
                default -> CASTER;
            };
        }
    }

    /** Parametros de la familia (puro y testeable). */
    public record Params(double radius, double launchY, float damage, List<MobEffectSpec> effects,
            int skyBolts, VfxOn vfxOn, int damageDelayTicks, int boltStagger, Optional<WaveGrowth> wave, EffectSfx sfx,
            boolean aimed, double aimedSpread) {

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsDouble(json, "radius", 5.0D),
                    GsonHelper.getAsDouble(json, "launchY", 0.0D),
                    GsonHelper.getAsFloat(json, "damage", 0.0F),
                    MobEffectSpec.parseList(json, "effects"),
                    SkyBolts.count(json),
                    VfxOn.byName(GsonHelper.getAsString(json, "vfxOn", "caster")),
                    Math.max(0, GsonHelper.getAsInt(json, "damageDelayTicks", 0)),
                    Math.max(0, GsonHelper.getAsInt(json, "boltStagger", 0)),
                    WaveGrowth.parse(json),
                    EffectSfx.parse(json), GsonHelper.getAsBoolean(json, "aimed", false),
                    GsonHelper.getAsDouble(json, "aimedSpread", 0.0D));
        }

        /** Cuando le llega la onda a quien esta a esa distancia; 0 si no hay onda. */
        int waveDelay(double distance) {
            return wave.map(growth -> growth.ticksToReach(distance / radius)).orElse(0);
        }

        /** Cuando le toca a la victima numero {@code order}, contando desde la mas cercana. */
        int delayFor(int order) {
            return damageDelayTicks + Math.min(order * boltStagger, MAX_STAGGER);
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
        if (params.vfxOn() == VfxOn.CASTER) {
            VfxService.playAt(level, jutsu, caster, params.radius());
            if (params.wave().isEmpty()) {
                params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
            }
        }
        List<LivingEntity> targets = targets(level, caster, params);
        boolean paid = false;
        for (int order = 0; order < targets.size(); order++) {
            LivingEntity target = targets.get(order);
            if (jutsu.absorbable() && PretaBarrier.isActive(target)) {
                PretaBarrier.absorbArea((ServerPlayer) target, caster, !paid); // no le hace nada; el chakra, solo al mas cercano
                paid = true;
                continue;
            }
            if (params.vfxOn() == VfxOn.TARGETS) {
                VfxService.playOn(level, jutsu, caster, target);
            } else if (params.vfxOn() == VfxOn.NEAREST && order == 0) {
                VfxService.playOnce(level, jutsu, caster, target);
            }
            int place = order;
            int delay = params.waveDelay(caster.distanceTo(target));
            if (delay == 0) {
                strike(level, caster, target, jutsu, params, place);
            } else {
                ServerTickDispatcher.get().scheduler().schedule(delay, () -> {
                    if (target.isAlive() && target.level() == level) {
                        strike(level, caster, target, jutsu, params, place);
                    }
                });
            }
        }
    }

    /** Todo lo que le pasa a una victima. */
    private static void strike(ServerLevel level, LivingEntity caster, LivingEntity target, JutsuEntry jutsu,
            Params params, int order) {
        if (params.wave().isPresent()) {
            VfxService.placeOnTarget(level, jutsu, target);
        }
        if (params.launchY() > 0) {
            Lift.raise(target, params.launchY());
        }
        if (params.wave().isPresent()) {
            params.sfx().play(level, target.getX(), target.getY(), target.getZ());
        }
        bite(level, caster, target, params, order);
        for (MobEffectSpec spec : params.effects()) {
            spec.applyTo(target);
        }
    }

    private static void bite(ServerLevel level, LivingEntity caster, LivingEntity target, Params params, int order) {
        Runnable bite = () -> {
            if (!target.isAlive() || target.level() != level) {
                return;
            }
            if (params.vfxOn() == VfxOn.NEAREST && order == 0) {
                SkyBolts.strikeUnseen(level, target, params.skyBolts(), caster); // el modelo ya es su rayo
            } else {
                SkyBolts.strike(level, target, params.skyBolts(), caster);
            }
            if (params.vfxOn() == VfxOn.TARGETS || params.vfxOn() == VfxOn.NEAREST && order == 0) {
                params.sfx().play(level, target.getX(), target.getY(), target.getZ());
            }
            if (params.damage() > 0) {
                target.hurt(level.damageSources().indirectMagic(caster, caster), params.damage());
            }
        };
        if (params.delayFor(order) == 0) {
            bite.run();
        } else {
            ServerTickDispatcher.get().scheduler().schedule(params.delayFor(order), bite);
        }
    }

    /** Primero aquel sobre el que cae: el mas cercano o, con {@code aimed}, a quien se mira. */
    private static List<LivingEntity> targets(ServerLevel level, LivingEntity caster, Params params) {
        if (params.aimed()) {
            return AimedTarget.of(level, caster, params.radius())
                    .map(aimed -> around(level, caster, aimed, params.aimedSpread(), e -> e == aimed || e.distanceTo(aimed) <= params.aimedSpread()))
                    .orElse(List.of());
        }
        return around(level, caster, caster, params.radius(), e -> true);
    }

    private static List<LivingEntity> around(ServerLevel level, LivingEntity caster, LivingEntity center, double reach,
            Predicate<LivingEntity> filter) {
        List<LivingEntity> found = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                center.getBoundingBox().inflate(reach),
                // ArmorStand ES LivingEntity: el datapack los excluia via #dojutsu:ignore.
                e -> e != caster && e.isAlive() && !e.isSpectator()
                        && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && filter.test(e)));
        found.sort(Comparator.comparingDouble(center::distanceToSqr));
        return found;
    }
}
