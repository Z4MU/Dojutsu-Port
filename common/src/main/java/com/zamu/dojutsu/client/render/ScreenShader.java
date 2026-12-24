package com.zamu.dojutsu.client.render;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.zamu.dojutsu.DojutsuMod;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import org.slf4j.Logger;

/**
 * Un sombreador de pantalla que se carga al usarlo y se suelta al acabar (DJT-394). <b>Solo cliente.</b> Si no se puede cargar
 * lo dice una vez en el registro y no se pinta nada: el juego sigue.
 */
final class ScreenShader {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final String name;
    private PostChain chain;
    private int width;
    private int height;
    private boolean broken;

    /** @param name fichero de {@code shaders/post}, sin extension */
    ScreenShader(String name) {
        this.name = name;
    }

    /** Lo suelta; la proxima vez se vuelve a intentar cargar. */
    void release() {
        broken = false;
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }

    /** Lo deja listo para este cuadro; {@code false} si no se puede usar. */
    boolean prepare() {
        if (broken) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget main = minecraft.getMainRenderTarget();
        try {
            if (chain == null) {
                chain = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), main,
                        DojutsuMod.id("shaders/post/" + name + ".json"));
                width = 0;
            }
        } catch (IOException | JsonSyntaxException e) {
            LOGGER.warn("[{}] No se pudo cargar el efecto de pantalla {}: no se vera nada.", DojutsuMod.MOD_NAME, name, e);
            broken = true;
            return false;
        }
        if (width != main.width || height != main.height) {
            width = main.width;
            height = main.height;
            chain.resize(width, height);
        }
        return true;
    }

    void set(String uniform, float value) {
        chain.setUniform(uniform, value);
    }

    /** Lo pasa por encima de lo ya dibujado. */
    void run() {
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        chain.process(0.0F);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        RenderSystem.enableDepthTest();
    }
}
