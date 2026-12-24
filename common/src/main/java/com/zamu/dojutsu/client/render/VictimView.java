package com.zamu.dojutsu.client.render;

import com.zamu.dojutsu.client.ScreenEffects;
import com.zamu.dojutsu.client.ScreenFade;
import com.zamu.dojutsu.network.VictimViewPayload;
import com.zamu.dojutsu.registry.ModEffects;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Lo que ve quien sufre las demas tecnicas del ojo (DJT-394, 396 y 397): el Genjutsu, la luz de Beams of Light y el viaje de
 * Amenominaka. Tsukuyomi va aparte, en {@link TsukuyomiView}. <b>Solo cliente</b>, y se pinta antes que la interfaz.
 *
 * <p>Nunca se ven dos a la vez: si coinciden, manda el primero de esta lista (viaje, Tsukuyomi, Genjutsu, luz) y el otro asoma
 * poco a poco cuando ese se va. Uno igual que llega con el primero puesto lo alarga, no lo reinicia.
 */
public final class VictimView {

    /** Lo que dura el ojo del Genjutsu en el centro; el resto son solo los bordes. */
    private static final int EYE_TICKS = 20;

    private static final ScreenShader SHADER = new ScreenShader("victim");
    private static final ScreenFade GENJUTSU = new ScreenFade();
    private static final ScreenFade EYE = new ScreenFade(6, 10);
    private static final ScreenFade LIGHT = new ScreenFade(6, 14);
    private static final ScreenFade TRAVEL = new ScreenFade(1, 12);

    private static boolean inGenjutsu;
    private static int eyeLeft;
    private static int lightLeft;
    private static int travelLeft;

    private VictimView() {
    }

    public static void register() {
        ClientTickEvent.CLIENT_POST.register(VictimView::tick);
        ClientPlayerEvent.CLIENT_PLAYER_RESPAWN.register((before, after) -> lightLeft = 0); // renacer u otra dimension
    }

    /** Lo que manda el servidor para lo que no es un estado de la victima. */
    public static void start(VictimViewPayload.Kind kind) {
        switch (kind) {
            case LIGHT -> lightLeft = VictimViewPayload.LIGHT_TICKS;
            case TRAVEL -> {
                travelLeft = VictimViewPayload.TRAVEL_TICKS;
                TRAVEL.full(); // ya ha habido un corte: el paisaje es otro
            }
        }
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.isPaused() || minecraft.screen instanceof ReceivingLevelScreen) {
            return; // cargando el otro mundo no se ve nada: el tiempo no corre
        }
        LocalPlayer player = minecraft.player;
        MobEffectInstance state = player == null ? null : player.getEffect(ModEffects.genjutsu());
        if (state == null) {
            eyeLeft = 0;
        } else if (!inGenjutsu) {
            eyeLeft = EYE_TICKS;
        }
        inGenjutsu = state != null;
        if (player != null && player.isDeadOrDying()) {
            lightLeft = 0;
        }
        GENJUTSU.tick(state == null ? 0 : state.getDuration());
        EYE.tick(eyeLeft);
        LIGHT.tick(lightLeft);
        TRAVEL.tick(travelLeft);
        eyeLeft = Math.max(0, eyeLeft - 1);
        lightLeft = Math.max(0, lightLeft - 1);
        travelLeft = Math.max(0, travelLeft - 1);
        if (GENJUTSU.isIdle() && EYE.isIdle() && LIGHT.isIdle() && TRAVEL.isIdle()) {
            SHADER.release();
        }
    }

    /** Al salir del mundo. */
    public static void clear() {
        inGenjutsu = false;
        eyeLeft = 0;
        lightLeft = 0;
        travelLeft = 0;
        GENJUTSU.clear();
        EYE.clear();
        LIGHT.clear();
        TRAVEL.clear();
        SHADER.release();
    }

    /** Todos los efectos de pantalla. Se llama dos veces por cuadro: con el mundo dibujado y despues con la mano. */
    public static void paint(GameRenderer renderer, DeltaTracker delta, boolean hand) {
        TsukuyomiView.paint(renderer, delta, hand);
        if (hand) {
            paint(delta.getGameTimeDeltaPartialTick(true));
        }
    }

    private static void paint(float partialTick) {
        float shown = ScreenEffects.current().strength();
        float travel = TRAVEL.at(partialTick);
        float room = (1.0F - travel) * (1.0F - TsukuyomiView.strength(partialTick));
        float genjutsu = GENJUTSU.at(partialTick);
        float light = LIGHT.at(partialTick) * room * (1.0F - genjutsu);
        float edge = genjutsu * room;
        float eye = EYE.at(partialTick) * room;
        if (shown <= 0.0F || travel + edge + eye + light <= 0.0F || !SHADER.prepare()) {
            return;
        }
        SHADER.set("Edge", edge * shown);
        SHADER.set("Eye", eye * shown);
        SHADER.set("Light", light * shown);
        SHADER.set("Travel", travel * shown);
        SHADER.run();
    }
}
