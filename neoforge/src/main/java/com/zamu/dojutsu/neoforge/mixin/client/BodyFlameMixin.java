package com.zamu.dojutsu.neoforge.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zamu.dojutsu.client.render.BlackFlames;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Las llamas sobre el cuerpo de quien arde, negras si es fuego negro (DJT-376). Hay uno igual en cada loader. */
@Mixin(EntityRenderDispatcher.class)
public abstract class BodyFlameMixin {

    @ModifyExpressionValue(method = "renderFlame", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite dojutsu$firstFlame(TextureAtlasSprite vanilla, @Local(argsOnly = true) Entity entity) {
        return BlackFlames.of(entity, 0, vanilla);
    }

    @ModifyExpressionValue(method = "renderFlame", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite dojutsu$secondFlame(TextureAtlasSprite vanilla, @Local(argsOnly = true) Entity entity) {
        return BlackFlames.of(entity, 1, vanilla);
    }
}
