package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.registry.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Estar dentro de la bola de Chibaku Tensei (DJT-508): ni anda ni cae, y no usa objetos ni tecnicas; solo puede golpear la roca. Como
 * Tsukuyomi, lo lleva el servidor, se manda solo a la victima y caduca solo, asi que nadie se queda flotando si algo falla.
 */
public final class EntombedEffect extends MobEffect {

    private static final ResourceLocation HELD = DojutsuMod.id("effect.entombed");

    public EntombedEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A7A5C);
        hold(Attributes.MOVEMENT_SPEED);
        hold(Attributes.FLYING_SPEED);
        hold(Attributes.JUMP_STRENGTH);
        hold(Attributes.GRAVITY);
    }

    private void hold(Holder<Attribute> attribute) {
        addAttributeModifier(attribute, HELD, -1.0D, Operation.ADD_MULTIPLIED_TOTAL);
    }

    public static boolean isEntombed(LivingEntity entity) {
        return entity.hasEffect(ModEffects.entombed());
    }

    /** Si le tiene la velocidad a cero; al cliente le llega un tick despues que el final del estado. */
    public static boolean isSpeedHeld(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(HELD);
    }

    static void entomb(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(ModEffects.entombed(), ticks, 0, false, false, true));
        if (entity instanceof Player player) {
            player.stopFallFlying();
        }
        TsukuyomiLock.interrupt(entity);
    }

    static void release(LivingEntity entity) {
        entity.removeEffect(ModEffects.entombed());
    }
}
