package com.zamu.dojutsu.client.render;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.world.BlackBurning;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.entity.Entity;

/** Las llamas que Minecraft dibuja sobre quien arde y en su pantalla, en negro si lo prendio el fuego negro (DJT-376). */
public final class BlackFlames {

    private static final Material[] FLAMES = {flame(0), flame(1)};

    private BlackFlames() {
    }

    /** La textura que le toca, en vez de {@code vanilla}. Es la del bloque: tapa algo menos que la normal. */
    public static TextureAtlasSprite of(Entity entity, int index, TextureAtlasSprite vanilla) {
        return entity != null && BlackBurning.isBlack(entity) ? FLAMES[index].sprite() : vanilla;
    }

    private static Material flame(int index) {
        return new Material(TextureAtlas.LOCATION_BLOCKS, DojutsuMod.id("block/black_fire_" + index));
    }
}
