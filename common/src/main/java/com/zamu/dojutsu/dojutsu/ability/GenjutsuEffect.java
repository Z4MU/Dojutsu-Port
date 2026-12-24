package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.DojutsuMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Estar en el Genjutsu del Sharingan (DJT-394). Por si solo no hace nada: lo que frena son los estados de Minecraft que lo
 * acompanan, como en el datapack. Sirve para que la victima lo vea en su pantalla y los demas vean los tomoe.
 */
public final class GenjutsuEffect extends MobEffect {

    private static final ResourceLocation MARK = DojutsuMod.id("effect.genjutsu");

    public GenjutsuEffect() {
        super(MobEffectCategory.HARMFUL, 0x0A3E42);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, MARK, 0.0D, Operation.ADD_VALUE); // no cambia nada: es la senal de isHeld
    }

    /** Si aun le dura en la velocidad, que al cliente le llega un tick despues que el estado: la vista daria un tiron. */
    public static boolean isHeld(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(MARK);
    }
}
