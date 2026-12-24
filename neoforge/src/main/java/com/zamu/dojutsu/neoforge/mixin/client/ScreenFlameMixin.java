package com.zamu.dojutsu.neoforge.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zamu.dojutsu.client.render.BlackFlames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Las llamas en la pantalla de quien arde, negras si es fuego negro (DJT-376). Hay uno igual en cada loader. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenFlameMixin {

    @ModifyExpressionValue(method = "renderFire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private static TextureAtlasSprite dojutsu$screenFlame(TextureAtlasSprite vanilla, @Local(argsOnly = true) Minecraft minecraft) {
        return BlackFlames.of(minecraft.player, 1, vanilla);
    }
}
