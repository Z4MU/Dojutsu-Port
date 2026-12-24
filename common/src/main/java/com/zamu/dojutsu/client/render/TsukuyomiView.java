package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zamu.dojutsu.client.ScreenEffects;
import com.zamu.dojutsu.client.ScreenFade;
import com.zamu.dojutsu.registry.ModEffects;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Lo que ve quien sufre Tsukuyomi (DJT-390): el mundo sin color, el cielo rojo y una luna roja. <b>Solo cliente.</b>
 *
 * <p>Se guia por el estado {@code TsukuyomiEffect} del propio jugador, que manda el servidor: nadie mas lo ve. Se pinta
 * antes que la interfaz, que queda con sus colores. El sombreador se carga al empezar y se suelta al acabar.
 */
public final class TsukuyomiView {

    /** La luna sale un poco a la derecha de donde miraba la victima, y se queda quieta en el cielo. */
    private static final float MOON_YAW = 24.0F;

    private static final ScreenFade FADE = new ScreenFade();

    private static final ScreenShader SHADER = new ScreenShader("tsukuyomi");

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
            SHADER.release();
            if (state == null) {
                return;
            }
            moonYaw = player.getYRot() + MOON_YAW;
        }
        FADE.tick(state == null ? 0 : state.getDuration());
    }

    /** Al salir del mundo. */
    public static void clear() {
        FADE.clear();
        SHADER.release();
    }

    /**
     * Pinta sobre el mundo ya dibujado. La mano va aparte porque Minecraft borra la profundidad antes de dibujarla, y sin ella
     * no se sabe que es cielo.
     */
    public static void paint(GameRenderer renderer, DeltaTracker delta, boolean hand) {
        float strength = FADE.at(delta.getGameTimeDeltaPartialTick(true)) * ScreenEffects.current().strength();
        if (strength <= 0.0F || !SHADER.prepare()) {
            return;
        }
        Camera camera = renderer.getMainCamera();
        SHADER.set("Strength", strength);
        SHADER.set("Hand", hand ? 1.0F : 0.0F);
        if (!hand) {
            SHADER.set("Yaw", (float) Math.toRadians(camera.getYRot() - moonYaw));
            SHADER.set("Pitch", (float) Math.toRadians(camera.getXRot()));
            SHADER.set("TanFov", 1.0F / RenderSystem.getProjectionMatrix().m11());
        }
        SHADER.run();
    }

    /** Cuanto se ve ahora mismo, de 0 a 1: los demas efectos le ceden el sitio (DJT-394). */
    static float strength(float partialTick) {
        return FADE.at(partialTick);
    }
}
