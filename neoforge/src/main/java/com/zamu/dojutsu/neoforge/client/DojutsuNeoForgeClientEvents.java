package com.zamu.dojutsu.neoforge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.client.particle.CopiedSignParticle;
import com.zamu.dojutsu.client.render.AttachedVisualLayer;
import com.zamu.dojutsu.client.render.EarthGolemRenderer;
import com.zamu.dojutsu.client.render.IceGolemRenderer;
import com.zamu.dojutsu.client.render.EyeOverlayLayer;
import com.zamu.dojutsu.client.render.JutsuSpikesRenderer;
import com.zamu.dojutsu.client.render.JutsuVisualRenderer;
import com.zamu.dojutsu.client.render.ShinobiRenderer;
import com.zamu.dojutsu.client.render.SusanooMeshes;
import com.zamu.dojutsu.client.render.TailedBeastRenderer;
import com.zamu.dojutsu.registry.ModBlockEntities;
import com.zamu.dojutsu.registry.ModEntities;
import com.zamu.dojutsu.registry.ModParticles;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import com.zamu.dojutsu.client.render.NinjaProjectileRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Eventos de cliente de NeoForge. Anotada con {@code value = Dist.CLIENT}, por lo que
 * NeoForge solo la carga en el entorno de cliente y nunca en el servidor dedicado.
 */
@EventBusSubscriber(modid = DojutsuMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DojutsuNeoForgeClientEvents {

    private DojutsuNeoForgeClientEvents() {
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent stage) -> { // no es del bus del mod: aqui no vale la anotacion
            if (stage.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                SusanooMeshes.drawAll(); // DJT-527
            }
        });
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Toda entidad registrada necesita un renderer (regla 5).
        // El proyectil ninja se dibuja como item lanzado (su display item, sin assets propios).
        event.registerEntityRenderer(ModEntities.NINJA_PROJECTILE.get(), NinjaProjectileRenderer::new);
        event.registerEntityRenderer(ModEntities.JUTSU_VISUAL.get(), JutsuVisualRenderer::new);
        // Ancla y marcador son invisibles (logica de servidor).
        event.registerEntityRenderer(ModEntities.ABILITY_ANCHOR.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.MARKER.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.ROCK_BALL.get(), NoopRenderer::new); // su dibujo es un JUTSU_VISUAL (DJT-508)
        // La bestia toma prestada la malla del ravager vanilla; modelos propios en F10 (F7/DJT-160).
        event.registerEntityRenderer(ModEntities.TAILED_BEAST.get(), TailedBeastRenderer::new);
        // El shinobi toma prestado el humanoide del zombi; skins por aldea en F10 (F8/DJT-185).
        event.registerEntityRenderer(ModEntities.SHINOBI.get(), ShinobiRenderer::new);
        event.registerEntityRenderer(ModEntities.EARTH_GOLEM.get(), EarthGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.ICE_GOLEM.get(), IceGolemRenderer::new);
        // El sello explosivo colocado se dibuja como el papel que lleva encima (F10/DJT-225).
        event.registerBlockEntityRenderer(ModBlockEntities.JUTSU_SPIKES.get(), JutsuSpikesRenderer::new); // DJT-416
        event.registerEntityRenderer(ModEntities.EXPLOSIVE_TAG.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), SusanooMeshes.SHADER, DefaultVertexFormat.BLOCK),
                SusanooMeshes::setShader); // DJT-527
    }

    @SubscribeEvent
    static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.COPIED_SIGN.get(), CopiedSignParticle::provider); // DJT-360
    }

    /** El dojutsu sobre la cara (F11/DJT-248), en los dos modelos de jugador: brazos anchos y finos. */
    @SubscribeEvent
    static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new EyeOverlayLayer(renderer));
                renderer.addLayer(new AttachedVisualLayer(renderer)); // auras y golpes (F11/DJT-249)
            }
        }
    }
}
