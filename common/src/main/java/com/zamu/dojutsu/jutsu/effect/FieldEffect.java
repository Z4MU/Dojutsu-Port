package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.AbilityAnchor;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Familia CAMPO (F11/DJT-319): algo que se queda en un sitio un rato y afecta a quien este dentro, como la niebla de
 * {@code hidden_mist}. {@link AreaEffect} es un golpe y se acabo; esto es un {@link AbilityAnchor} donde se lanzo.
 *
 * <p>Parametros: {@code radius} · {@code durationTicks} · {@code effects} (a quien no es jugador ni quien lanza, renovados
 * mientras siga dentro) · {@code veil} (a los jugadores no se les da la pocion: se les nubla la vista con particulas, como
 * {@code hidden_mist/run}; a quien lanza tambien, pero menos). El modelo dura lo mismo que el campo.
 */
public final class FieldEffect implements JutsuEffect {

    /** Cada cuanto se renuevan las pociones: antes de que se gaste la mas corta, de un segundo. */
    private static final int RENEW_TICKS = 10;

    /** Particulas por tick y jugador, las del datapack. */
    private static final int VEIL_COUNT = 20;

    /** Parametros de la familia (puro y testeable). */
    public record Params(double radius, int durationTicks, List<MobEffectSpec> effects, boolean veil, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(GsonHelper.getAsDouble(json, "radius", 5.0D),
                    Math.max(1, GsonHelper.getAsInt(json, "durationTicks", 200)),
                    MobEffectSpec.parseList(json, "effects"),
                    GsonHelper.getAsBoolean(json, "veil", false), EffectSfx.parse(json));
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        VfxService.playFor(level, jutsu, caster.position(), params.radius(), params.durationTicks());
        UUID casterId = caster.getUUID();
        level.addFreshEntity(AbilityAnchor.create(level, caster, params.durationTicks())
                .withTickCallback(anchor -> tick(level, anchor, casterId, params)));
    }

    private static void tick(ServerLevel level, AbilityAnchor anchor, UUID casterId, Params params) {
        Vec3 center = anchor.position();
        double reach = params.radius() * params.radius();
        if (params.veil()) {
            for (ServerPlayer player : level.players()) {
                if (player.position().distanceToSqr(center) <= reach) {
                    veil(level, player, !player.getUUID().equals(casterId));
                }
            }
        }
        if (params.effects().isEmpty() || anchor.tickCount % RENEW_TICKS != 1) {
            return;
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(center, params.radius() * 2.0D, params.radius() * 2.0D, params.radius() * 2.0D),
                e -> !(e instanceof Player) && !(e instanceof ArmorStand) && e.isAlive()
                        && !e.getUUID().equals(casterId) && e.position().distanceToSqr(center) <= reach)) {
            params.effects().forEach(effect -> effect.applyTo(target));
        }
    }

    /** Solo se lo manda a ese jugador: la niebla que ve desde fuera es el modelo. */
    private static void veil(ServerLevel level, ServerPlayer player, boolean thick) {
        level.sendParticles(player, ParticleTypes.POOF, true, player.getX(), player.getY() + 2.0D, player.getZ(),
                VEIL_COUNT, 5.0D, 5.0D, 5.0D, 0.0D);
        if (thick) {
            level.sendParticles(player, ParticleTypes.POOF, true, player.getX(), player.getY() + 1.5D, player.getZ(),
                    VEIL_COUNT, 0.2D, 0.2D, 0.2D, 0.0D);
        }
    }
}
