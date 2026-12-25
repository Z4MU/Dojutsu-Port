package com.zamu.dojutsu.neoforge.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zamu.dojutsu.client.ClientChakraVision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** El contorno de la chakra vision, solo para quien lleva el ojo (DJT-516). Hay uno igual en cada loader. */
@Mixin(Minecraft.class)
public abstract class ChakraOutlineMixin {

    @Shadow
    public LocalPlayer player;

    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean dojutsu$chakraOutline(boolean glowing, Entity entity) {
        return glowing || ClientChakraVision.highlights(entity, player);
    }
}
