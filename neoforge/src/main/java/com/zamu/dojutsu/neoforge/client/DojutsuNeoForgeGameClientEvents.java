package com.zamu.dojutsu.neoforge.client;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.client.render.AttachedVisualRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** Eventos de cliente del bus de <b>juego</b> (los de registro van en {@link DojutsuNeoForgeClientEvents}). */
@EventBusSubscriber(modid = DojutsuMod.MOD_ID, value = Dist.CLIENT)
public final class DojutsuNeoForgeGameClientEvents {

    private DojutsuNeoForgeGameClientEvents() {
    }

    /** El Chidori en la propia mano, en primera persona (F11/DJT-249). En Fabric lo hace {@code HandRendererMixin}. */
    @SubscribeEvent
    static void onRenderHand(RenderHandEvent event) {
        AttachedVisualRenderer.renderFirstPerson(event.getHand(), event.getEquipProgress(), event.getPartialTick(),
                event.getPoseStack(), event.getMultiBufferSource());
    }
}
