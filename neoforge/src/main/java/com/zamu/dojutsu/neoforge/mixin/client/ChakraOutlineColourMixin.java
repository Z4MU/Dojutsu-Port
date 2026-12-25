package com.zamu.dojutsu.neoforge.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zamu.dojutsu.client.ClientChakraVision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** El color de ese contorno (DJT-516). Hay uno igual en cada loader. */
@Mixin(LevelRenderer.class)
public abstract class ChakraOutlineColourMixin {

    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int dojutsu$chakraColour(int vanilla, @Local Entity entity) {
        return ClientChakraVision.colour(entity, Minecraft.getInstance().player, vanilla);
    }
}
