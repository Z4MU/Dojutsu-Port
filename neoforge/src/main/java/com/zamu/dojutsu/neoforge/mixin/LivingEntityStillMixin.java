package com.zamu.dojutsu.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zamu.dojutsu.dojutsu.ability.EntombedEffect;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiEffect;
import com.zamu.dojutsu.jutsu.effect.GroundedEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Quien esta en Tsukuyomi no se mueve por si mismo; una criatura tampoco hace nada (DJT-389). Tampoco salta quien esta clavado (DJT-500). Uno igual en cada loader. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityStillMixin {

    @ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
    private boolean dojutsu$still(boolean immobile) {
        LivingEntity self = (LivingEntity) (Object) this;
        return immobile || TsukuyomiEffect.isTrapped(self) || !(self instanceof Player) && EntombedEffect.isEntombed(self);
    }

    /** Todos los saltos pasan por aqui, con el efecto de Salto ya sumado. */
    @ModifyReturnValue(method = "getJumpPower(F)F", at = @At("RETURN"))
    private float dojutsu$grounded(float power) {
        return GroundedEffect.isGrounded((LivingEntity) (Object) this) ? 0.0F : power;
    }
}
