package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.domain.eye.FlameFit;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Familia ATADURA (DJT-433): clava en el sitio a quien se mira, con un modelo que le sube por el cuerpo. No hace dano. Sin nadie en
 * la mira no se lanza ni cobra. Se suelta antes de tiempo si muere, se va o cambia de dimension el atado o quien lanza.
 *
 * <p>Parametros: {@code range} (def. 10) · {@code durationTicks} (def. 200) · {@code model} y {@code modelBeast} (para un cuerpo que no
 * va de pie; def. el mismo) · {@code riseFrames} (fotogramas de subida, def. 1; el siguiente es el que ensena al soltarse) ·
 * {@code riseTicks} (lo que tarda en subir, def. 20) · {@code debris} (bloque de los trozos al soltarse, def. tierra) · {@link EffectSfx}.
 */
public final class BindEffect implements JutsuEffect {

    /** Cada cuanto se renueva, y lo que dura cada vez: si el mundo se cierra a medias, se suelta sola en menos de un segundo. */
    private static final int RENEW_TICKS = 5;
    static final int HOLD_TICKS = 15;

    /** Lo que tarda en secarse y caer. */
    static final int FALL_TICKS = 12;

    /** La ultima atadura de cada victima. La nueva manda: la vieja no la suelta al acabar. */
    private static final Map<LivingEntity, Binding> BOUND = new WeakHashMap<>();

    /** Parametros de la familia (puro y testeable). */
    public record Params(double range, int durationTicks, String model, String modelBeast, int riseFrames, int riseTicks, String debris,
            EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            String model = GsonHelper.getAsString(json, "model");
            return new Params(GsonHelper.getAsDouble(json, "range", 10.0D), Math.max(1, GsonHelper.getAsInt(json, "durationTicks", 200)),
                    model, GsonHelper.getAsString(json, "modelBeast", model), Math.max(1, GsonHelper.getAsInt(json, "riseFrames", 1)),
                    Math.max(1, GsonHelper.getAsInt(json, "riseTicks", 20)), GsonHelper.getAsString(json, "debris", "minecraft:dirt"),
                    EffectSfx.parse(json));
        }

        String modelFor(float width, float height) {
            return FlameFit.isUpright(width, height) ? model : modelBeast;
        }
    }

    @Override
    public boolean canApply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        return AimedTarget.of(level, caster, Params.parse(jutsu.effectParams().getAsJsonObject()).range()).isPresent();
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        AimedTarget.of(level, caster, params.range()).ifPresent(victim -> {
            params.sfx().play(level, victim.getX(), victim.getY(), victim.getZ());
            JutsuVisual visual = JutsuVisual.create(level,
                    ProjectileEffect.worldModelStack(params.modelFor(victim.getBbWidth(), victim.getBbHeight()), "minecraft:air"), 1.0F,
                    new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, params.riseFrames(), Math.ceilDiv(params.riseTicks(), params.riseFrames())),
                    params.durationTicks() + FALL_TICKS, false, 0, 0, victim.position(), victim.getYRot(), victim);
            visual.follow(victim);
            visual.playOnce();
            visual.useWorldLight();
            visual.show();
            Binding binding = new Binding(level, caster, victim, params, visual);
            Binding before = BOUND.put(victim, binding);
            if (before != null) {
                before.visual.discard();
            }
            binding.step();
        });
    }

    private static final class Binding {

        private final ServerLevel level;
        private final LivingEntity caster;
        private final LivingEntity victim;
        private final Params params;
        private final JutsuVisual visual;
        private int age;

        private Binding(ServerLevel level, LivingEntity caster, LivingEntity victim, Params params, JutsuVisual visual) {
            this.level = level;
            this.caster = caster;
            this.victim = victim;
            this.params = params;
            this.visual = visual;
        }

        /** Un tick de atadura, y se cita para el siguiente. */
        private void step() {
            if (BOUND.get(victim) != this) {
                return;
            }
            if (age >= params.durationTicks() || !holds(caster) || !holds(victim)) {
                end();
                return;
            }
            if (age % RENEW_TICKS == 0) {
                victim.stopRiding();
                GroundedEffect.root(victim, Math.min(HOLD_TICKS, params.durationTicks() - age));
            }
            age++;
            ServerTickDispatcher.get().scheduler().schedule(1, this::step);
        }

        private boolean holds(LivingEntity one) {
            return one.isAlive() && !one.isRemoved() && one.level() == level;
        }

        private void end() {
            BOUND.remove(victim);
            GroundedEffect.release(victim);
            int grown = age * params.riseFrames() / params.riseTicks();
            visual.showFrame(Math.min(grown, params.riseFrames())); // a medio subir, cae como este
            visual.wither(FALL_TICKS);
            if (victim.level() != level) {
                return;
            }
            BlockState debris = StructureEffect.blockOf(params.debris(), Blocks.DIRT).defaultBlockState();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, debris), victim.getX(), victim.getY(0.4D), victim.getZ(), 24,
                    victim.getBbWidth() * 0.5D, victim.getBbHeight() * 0.2D, victim.getBbWidth() * 0.5D, 0.05D);
            level.playSound(null, victim.blockPosition(), debris.getSoundType().getBreakSound(), SoundSource.PLAYERS, 0.7F, 0.8F);
        }
    }
}
