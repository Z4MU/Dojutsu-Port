package com.zamu.dojutsu.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Quien esta en Tsukuyomi no se mueve por si mismo; una criatura tampoco hace nada (DJT-389). Uno igual en cada loader. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityStillMixin {

    @ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
    private boolean dojutsu$still(boolean immobile) {
        return immobile || TsukuyomiEffect.isTrapped((LivingEntity) (Object) this);
    }
}
