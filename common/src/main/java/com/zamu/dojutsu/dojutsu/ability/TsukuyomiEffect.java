package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.registry.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Estar atrapado en Tsukuyomi: paralizado del todo (DJT-389). Es un estado normal de Minecraft: lo lleva el servidor, se
 * manda solo a la victima, caduca solo y desaparece al morir. La pantalla de la victima se guia por el, asi que no puede
 * quedarse puesta sin la paralisis ni al reves.
 *
 * <p>El jugador no anda, no salta, no nada y no conduce, pero si gira la cabeza, como en el datapack. Las criaturas se
 * quedan ademas sin hacer nada (los mixins {@code LivingEntityStillMixin} y {@code KeyboardInputMixin}).
 */
public final class TsukuyomiEffect extends MobEffect {

    private static final ResourceLocation STILL = DojutsuMod.id("effect.tsukuyomi");

    public TsukuyomiEffect() {
        super(MobEffectCategory.HARMFUL, 0x8E4040);
        still(Attributes.MOVEMENT_SPEED);
        still(Attributes.FLYING_SPEED);
        still(Attributes.JUMP_STRENGTH);
    }

    private void still(Holder<Attribute> attribute) {
        addAttributeModifier(attribute, STILL, -1.0D, Operation.ADD_MULTIPLIED_TOTAL);
    }

    public static boolean isTrapped(LivingEntity entity) {
        return entity.hasEffect(ModEffects.tsukuyomi());
    }

    /**
     * Si el estado le tiene la velocidad a cero. No es lo mismo que {@link #isTrapped}: al cliente le llega el final del
     * estado un tick antes que el de la velocidad, y la vista daria un tiron.
     */
    public static boolean isSpeedHeld(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(STILL);
    }

    /** Atrapa a la victima y a su montura, que si no la seguiria llevando. */
    static void trap(LivingEntity victim, LivingEntity caster, int ticks) {
        hold(victim, ticks);
        Entity mount = victim.getRootVehicle();
        if (mount != victim && mount instanceof LivingEntity living && !mount.hasIndirectPassenger(caster)) {
            hold(living, ticks);
        }
    }

    private static void hold(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(ModEffects.tsukuyomi(), ticks, 0, false, false, true));
        if (entity instanceof Player player) {
            player.stopFallFlying(); // planeando no hace falta andar para moverse
        }
        entity.setDeltaMovement(0.0D, Math.min(entity.getDeltaMovement().y, 0.0D), 0.0D);
        entity.hurtMarked = true;
    }

    /** Al cambiar de dimension o desconectarse se acaba. */
    public static void release(LivingEntity entity) {
        entity.removeEffect(ModEffects.tsukuyomi());
    }
}
