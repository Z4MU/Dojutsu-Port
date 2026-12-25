package com.zamu.dojutsu.neoforge.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zamu.dojutsu.dojutsu.ability.EntombedEffect;
import com.zamu.dojutsu.dojutsu.ability.GenjutsuEffect;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiEffect;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Con velocidad cero Minecraft acerca la vista; en Tsukuyomi y en el Genjutsu se queda como estaba (DJT-389). Uno igual en cada loader. */
@Mixin(AbstractClientPlayer.class)
public abstract class FieldOfViewMixin {

    @ModifyExpressionValue(method = "getFieldOfViewModifier", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double dojutsu$steadyView(double speed) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        return TsukuyomiEffect.isSpeedHeld(self) || EntombedEffect.isSpeedHeld(self) || GenjutsuEffect.isHeld(self) ? self.getAbilities().getWalkingSpeed() : speed;
    }
}
