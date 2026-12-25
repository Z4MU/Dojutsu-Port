package com.zamu.dojutsu.neoforge.mixin.client;

import com.zamu.dojutsu.client.TrappedInput;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * En Tsukuyomi los clics no hacen ni el gesto (DJT-391). Es solo para que se vea bien: quien lo impide es el servidor
 * ({@code TsukuyomiLock}). Uno igual en cada loader.
 */
@Mixin(Minecraft.class)
public abstract class HandsMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void dojutsu$attack(CallbackInfoReturnable<Boolean> info) {
        if (TrappedInput.isTrapped()) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void dojutsu$use(CallbackInfo info) {
        if (TrappedInput.cannotUse()) {
            info.cancel();
        }
    }

    @ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
    private boolean dojutsu$mine(boolean holding) {
        return holding && !TrappedInput.isTrapped(); // como soltar el boton: deja el bloque a medias
    }
}
