package com.zamu.dojutsu.neoforge.mixin.client;

import com.zamu.dojutsu.client.TrappedInput;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** En Tsukuyomi las teclas de moverse no hacen nada: tampoco volar, nadar ni conducir (DJT-389). Uno igual en cada loader. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void dojutsu$still(boolean slow, float factor, CallbackInfo info) {
        TrappedInput.still((Input) (Object) this);
    }
}
