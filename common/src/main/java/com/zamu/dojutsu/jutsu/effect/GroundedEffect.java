package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.registry.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * No poder saltar (DJT-500). El datapack lo hace con {@code jump_boost 128}: en las versiones antiguas ese nivel llegaba al
 * cliente como negativo. En 1.21.1 ya no, y con el mismo numero se salta mas de 300 bloques. <b>Nunca se usa
 * {@code JUMP} para impedir saltar</b>; se usa esto, y desde JSON {@code dojutsu:grounded}.
 *
 * <p>Es un estado normal: lo pone el servidor, lo conoce tambien el cliente de la victima, caduca solo y se va al morir. El salto lo
 * anula el mixin {@code LivingEntityStillMixin}, aunque lleve encima un Salto de verdad. Nadar hacia arriba se puede, como
 * en el datapack: quien esta en el agua no se ahoga por esto.
 */
public final class GroundedEffect extends MobEffect {

    private static final int STOP = 128; // desde ahi la velocidad es cero

    public GroundedEffect() {
        super(MobEffectCategory.HARMFUL, 0x6B4A2E);
    }

    public static boolean isGrounded(LivingEntity entity) {
        return entity.hasEffect(ModEffects.grounded());
    }

    /** Solo le quita el salto. */
    public static void ground(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(ModEffects.grounded(), ticks, 0, false, false, true));
    }

    /** Lo clava en el sitio: ni anda ni salta ({@code slowness} + {@code jump_boost} del datapack). */
    public static void root(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, STOP, false, false, true));
        ground(entity, ticks);
    }

    /** Lo suelta antes de tiempo, o al cambiar de dimension o desconectarse. Lentitudes de otro origen se respetan. */
    public static void release(LivingEntity entity) {
        if (entity.removeEffect(ModEffects.grounded())) {
            drop(entity, MobEffects.MOVEMENT_SLOWDOWN);
            drop(entity, MobEffects.DIG_SLOWDOWN);
        }
    }

    private static void drop(LivingEntity entity, Holder<MobEffect> effect) {
        MobEffectInstance active = entity.getEffect(effect);
        if (active != null && active.getAmplifier() >= STOP) {
            entity.removeEffect(effect);
        }
    }
}
