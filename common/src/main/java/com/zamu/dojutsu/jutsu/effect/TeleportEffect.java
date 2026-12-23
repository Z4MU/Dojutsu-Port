package com.zamu.dojutsu.jutsu.effect;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.BlockParticleOption;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Familia TELEPORT (F4/DJT-076). Piloto: {@code substitution} — poof de particulas,
 * invisibilidad 6s y reubicacion aleatoria a 5..10 bloques ({@code spreadplayers ~ ~ 5 10}).
 * El "tronco senuelo" del original (armor stand con oak_log) es cosmetico y queda para el
 * porte de assets (anotado).
 *
 * <p>Parametros: {@code minRange} (def. 5) · {@code maxRange} (def. 10) ·
 * {@code invisibilitySeconds} (def. 0) · los de {@link EffectSfx}. El destino se busca sobre la superficie
 * (heightmap, como hace spreadplayers); si tras varios intentos no hay destino valido, no se teletransporta
 * (pero el cast ya ocurrio, igual que spreadplayers podia dejarte cerca).
 *
 * <h2>Cada Cuerpo Parpadeante suena a su naturaleza</h2>
 * {@code internal/rng_tp_particles} da a cada una su par sonido+particula, todos a 0.8 y <b>tono 2</b> en 8
 * bloques: fuego {@code block.fire.extinguish}, viento {@code block.redstone_torch.burnout}, tierra
 * {@code jutsu.earth}, agua {@code entity.player.splash.high_speed}. El de <b>rayo no tiene sonido</b> — invoca
 * un rayo de verdad, que ya trae el suyo. Van declarados por tecnica (F10/DJT-227).
 */
public final class TeleportEffect implements JutsuEffect {

    private static final int ATTEMPTS = 10;

    /** El datapack soltaba 1200 de golpe; con estas se lee igual. */
    private static final int PARTICLES = 140;

    /** Parametros de la familia (puro y testeable). */
    public record Params(double minRange, double maxRange, int invisibilitySeconds, String block, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsDouble(json, "minRange", 5.0D),
                    GsonHelper.getAsDouble(json, "maxRange", 10.0D),
                    GsonHelper.getAsInt(json, "invisibilitySeconds", 0),
                    GsonHelper.getAsString(json, "vfxBlock", ""),
                    EffectSfx.parse(json));
        }

        /** Trozos de un bloque ({@code vfxBlock}, el "block dirt" de la tierra) o la particula de siempre. */
        ParticleOptions particle(JutsuEntry jutsu) {
            if (!block.isEmpty()) {
                return new BlockParticleOption(ParticleTypes.BLOCK, BuiltInRegistries.BLOCK
                        .get(ResourceLocation.parse(block)).defaultBlockState());
            }
            return jutsu.definition().affinityRequirement().isEmpty() ? ParticleTypes.POOF
                    : EffectVfx.parse(jutsu.effectParams().getAsJsonObject()).particleFor(jutsu.definition());
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        flash(level, caster, jutsu, params, null); // en el ORIGEN, antes de irse
        if (params.invisibilitySeconds() > 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,
                    params.invisibilitySeconds() * 20, 0, true, true));
        }
        for (int i = 0; i < ATTEMPTS; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance = params.minRange()
                    + level.random.nextDouble() * Math.max(0, params.maxRange() - params.minRange());
            int x = (int) Math.round(caster.getX() + Math.cos(angle) * distance);
            int z = (int) Math.round(caster.getZ() + Math.sin(angle) * distance);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos(x, 0, z));
            if (level.getBlockState(surface).isAir() && level.getBlockState(surface.above()).isAir()) {
                caster.teleportTo(x + 0.5D, surface.getY(), z + 0.5D);
                flash(level, caster, jutsu, params, caster); // y otra vez al llegar, como rng_tp_particles
                return;
            }
        }
        // Sin destino valido tras N intentos: se queda (spreadplayers tambien podia fallar cerca).
    }

    /**
     * El fogonazo de un extremo del viaje (F11/DJT-303): sonido, particulas y, si lo declara, el modelo. En el datapack
     * {@code rng_tp_particles} se llamaba dos veces, al salir y al llegar; el port solo soltaba un "puf" al salir.
     *
     * @param arriving quien acaba de llegar ahi, o {@code null} en el origen. En su primera persona no se le ponen el
     *                 modelo ni las particulas a la altura de los ojos: aparecen encima de el y le taparian la vista
     */
    private static void flash(ServerLevel level, LivingEntity caster, JutsuEntry jutsu, Params params,
            LivingEntity arriving) {
        Vec3 at = caster.position();
        params.sfx().play(level, at.x, at.y, at.z);
        if ("lightning".equals(jutsu.definition().category())) { // instantaneous_movement tambien pide rayo, pero no lo invoca
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level); // "summon lightning_bolt": un rayo de verdad
            if (bolt != null) {
                bolt.moveTo(at);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        ParticleOptions particle = params.particle(jutsu);
        for (ServerPlayer viewer : level.players()) {
            boolean own = viewer == arriving;
            level.sendParticles(viewer, particle, false, at.x, at.y + (own ? 0.3D : 1.0D), at.z,
                    own ? 20 : PARTICLES, 0.45D, own ? 0.15D : 0.8D, 0.45D, 0.02D);
        }
        VfxService.place(level, jutsu, at, caster.getYRot(), arriving);
    }
}
