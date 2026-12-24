package com.zamu.dojutsu.client.render;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.client.ScreenEffects;
import com.zamu.dojutsu.client.ScreenFade;
import com.zamu.dojutsu.registry.ModEffects;
import dev.architectury.event.events.client.ClientTickEvent;
import java.io.IOException;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.effect.MobEffectInstance;
import org.slf4j.Logger;

/**
 * Lo que ve quien sufre Tsukuyomi (DJT-390): el mundo sin color, el cielo rojo y una luna roja. <b>Solo cliente.</b>
 *
 * <p>Se guia por el estado {@code TsukuyomiEffect} del propio jugador, que manda el servidor: nadie mas lo ve. Se pinta
 * antes que la interfaz, que queda con sus colores. El sombreador se carga al empezar y se suelta al acabar.
 */
public final class TsukuyomiView {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** La luna sale un poco a la derecha de donde miraba la victima, y se queda quieta en el cielo. */
    private static final float MOON_YAW = 24.0F;

    private static final ScreenFade FADE = new ScreenFade();

    private static PostChain chain;
    private static int width;
    private static int height;
    private static boolean broken;
    private static float moonYaw;

    private TsukuyomiView() {
    }

    public static void register() {
        ClientTickEvent.CLIENT_POST.register(TsukuyomiView::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.isPaused()) {
            return;
        }
        LocalPlayer player = minecraft.player;
        MobEffectInstance state = player == null ? null : player.getEffect(ModEffects.tsukuyomi());
        if (FADE.isIdle()) {
            release();
            if (state == null) {
                return;
            }
            broken = false;
            moonYaw = player.getYRot() + MOON_YAW;
        }
        FADE.tick(state == null ? 0 : state.getDuration());
    }

    /** Al salir del mundo. */
    public static void clear() {
        FADE.clear();
        release();
    }

    private static void release() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }

    /**
     * Pinta sobre el mundo ya dibujado. La mano va aparte porque Minecraft borra la profundidad antes de dibujarla, y sin ella
     * no se sabe que es cielo.
     */
    public static void paint(GameRenderer renderer, DeltaTracker delta, boolean hand) {
        float strength = FADE.at(delta.getGameTimeDeltaPartialTick(true)) * ScreenEffects.current().strength();
        if (strength <= 0.0F || broken || !prepare()) {
            return;
        }
        Camera camera = renderer.getMainCamera();
        chain.setUniform("Strength", strength);
        chain.setUniform("Hand", hand ? 1.0F : 0.0F);
        if (!hand) {
            chain.setUniform("Yaw", (float) Math.toRadians(camera.getYRot() - moonYaw));
            chain.setUniform("Pitch", (float) Math.toRadians(camera.getXRot()));
            chain.setUniform("TanFov", 1.0F / RenderSystem.getProjectionMatrix().m11());
        }
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        chain.process(0.0F);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        RenderSystem.enableDepthTest();
    }

    private static boolean prepare() {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget main = minecraft.getMainRenderTarget();
        try {
            if (chain == null) {
                chain = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), main,
                        DojutsuMod.id("shaders/post/tsukuyomi.json"));
                width = 0;
            }
        } catch (IOException | JsonSyntaxException e) {
            LOGGER.warn("[{}] No se pudo cargar el efecto de Tsukuyomi: no se vera nada en pantalla.", DojutsuMod.MOD_NAME, e);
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
}
