package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * La textura de un ojo, con copias reducidas para verla de lejos (DJT-386). <b>Solo cliente.</b>
 *
 * <p>Un ojo ocupa 11 pixeles a 4 bloques y 6 a 8. Cogiendo un solo punto del dibujo por pixel, al moverse salian unos
 * puntos u otros y el ojo parpadeaba, sobre todo los aros del Rinnegan. De cerca se ve el dibujo tal cual.
 */
final class EyeTexture extends AbstractTexture {

    /** Retrasa el paso a las copias: a 2 bloques todavia se ve el dibujo entero. */
    private static final float LOD_BIAS = -0.5F;

    /** Lado de la copia en la que ya no quedan aros ni lineas finas que parpadeen. */
    private static final int SMOOTH = 8;

    private final ResourceLocation location;

    private EyeTexture(ResourceLocation location) {
        this.location = location;
    }

    /** Hace que esa textura se cargue con copias reducidas. Al recargar recursos, el gestor la vuelve a cargar solo. */
    static ResourceLocation prepare(ResourceLocation location) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (!(textures.getTexture(location, null) instanceof EyeTexture)) {
            textures.register(location, new EyeTexture(location));
        }
        return location;
    }

    @Override
    public void load(ResourceManager resources) throws IOException {
        NativeImage image;
        try (InputStream in = resources.open(location)) {
            image = NativeImage.read(in);
        }
        int count = 0;
        for (int w = image.getWidth(), h = image.getHeight(); w % 2 == 0 && h % 2 == 0 && Math.min(w, h) > 4; w /= 2, h /= 2) {
            count++;
        }
        NativeImage[] levels = MipmapGenerator.generateMipLevels(new NativeImage[] {image}, count);
        for (int i = 1; i < count; i++) {
            if (levels[i + 1].getWidth() == SMOOTH) {
                enlarge(levels[i + 1], levels[i]); // la de 16 aun tiene aros: lleva lo mismo que la de 8
            }
        }
        TextureUtil.prepareImage(getId(), count, image.getWidth(), image.getHeight());
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_LOD_BIAS, LOD_BIAS);
        for (int i = 0; i <= count; i++) {
            levels[i].upload(i, 0, 0, 0, 0, levels[i].getWidth(), levels[i].getHeight(), count > 0, true);
        }
    }

    private static void enlarge(NativeImage from, NativeImage to) {
        for (int y = 0; y < to.getHeight(); y++) {
            for (int x = 0; x < to.getWidth(); x++) {
                to.setPixelRGBA(x, y, from.getPixelRGBA(x / 2, y / 2));
            }
        }
    }

    /** El render del faro pide la textura sin copias; aqui se usan siempre, y nunca se difumina de cerca. */
    @Override
    public void setFilter(boolean blur, boolean mipmap) {
        super.setFilter(false, true);
    }
}
