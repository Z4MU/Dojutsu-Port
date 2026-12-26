package com.zamu.dojutsu.fabric;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.client.render.AttachedVisualLayer;
import com.zamu.dojutsu.client.render.EarthGolemRenderer;
import com.zamu.dojutsu.client.render.IceGolemRenderer;
import com.zamu.dojutsu.client.render.EyeOverlayLayer;
import com.zamu.dojutsu.client.render.JutsuSpikesRenderer;
import com.zamu.dojutsu.client.render.JutsuVisualRenderer;
import com.zamu.dojutsu.client.render.ShinobiRenderer;
import com.zamu.dojutsu.client.render.SusanooMeshes;
import com.zamu.dojutsu.client.render.TailedBeastRenderer;
import com.zamu.dojutsu.client.particle.CopiedSignParticle;
import com.zamu.dojutsu.registry.ModBlocks;
import com.zamu.dojutsu.registry.ModBlockEntities;
import com.zamu.dojutsu.registry.ModEntities;
import com.zamu.dojutsu.registry.ModParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.zamu.dojutsu.client.render.NinjaProjectileRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/**
 * Entrypoint {@code client} de Fabric. Fabric solo carga este entrypoint en el
 * entorno de cliente, por lo que el servidor dedicado nunca ejecuta
 * {@link DojutsuMod#initClient()} ni el registro de renderers.
 */
public final class DojutsuFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        DojutsuMod.initClient();
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BLACK_FIRE.get(), RenderType.cutout()); // en NeoForge lo dice el modelo
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), ModBlocks.ICE_SPEAR.get(), ModBlocks.ICE_ROCK_DOME.get(),
                ModBlocks.ICE_ROCK_DOME_PLATE.get());
        // Toda entidad registrada necesita un renderer (regla 5).
        // El proyectil ninja se dibuja como item lanzado (su display item, sin assets propios).
        EntityRendererRegistry.register(ModEntities.NINJA_PROJECTILE.get(), NinjaProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.JUTSU_VISUAL.get(), JutsuVisualRenderer::new);
        // Ancla y marcador son invisibles (logica de servidor).
        EntityRendererRegistry.register(ModEntities.ABILITY_ANCHOR.get(), NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.MARKER.get(), NoopRenderer::new);
        EntityRendererRegistry.register(ModEntities.ROCK_BALL.get(), NoopRenderer::new); // su dibujo es un JUTSU_VISUAL (DJT-508)
        // La bestia toma prestada la malla del ravager vanilla; modelos propios en F10 (F7/DJT-160).
        EntityRendererRegistry.register(ModEntities.TAILED_BEAST.get(), TailedBeastRenderer::new);
        // El shinobi toma prestado el humanoide del zombi; skins por aldea en F10 (F8/DJT-185).
        EntityRendererRegistry.register(ModEntities.SHINOBI.get(), ShinobiRenderer::new);
        EntityRendererRegistry.register(ModEntities.EARTH_GOLEM.get(), EarthGolemRenderer::new);
        EntityRendererRegistry.register(ModEntities.ICE_GOLEM.get(), IceGolemRenderer::new);
        // El sello explosivo colocado se dibuja como el papel que lleva encima (F10/DJT-225).
        BlockEntityRenderers.register(ModBlockEntities.JUTSU_SPIKES.get(), JutsuSpikesRenderer::new); // DJT-416
        EntityRendererRegistry.register(ModEntities.EXPLOSIVE_TAG.get(), ThrownItemRenderer::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.COPIED_SIGN.get(),
                CopiedSignParticle::provider); // DJT-360
        CoreShaderRegistrationCallback.EVENT.register(context -> context.register(SusanooMeshes.SHADER, DefaultVertexFormat.BLOCK,
                SusanooMeshes::setShader));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> SusanooMeshes.drawAll()); // DJT-527
        // El dojutsu sobre la cara (F11/DJT-248), en los dos modelos de jugador: brazos anchos y finos.
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer playerRenderer) {
                helper.register(new EyeOverlayLayer(playerRenderer));
                helper.register(new AttachedVisualLayer(playerRenderer)); // auras y golpes (F11/DJT-249)
            }
        });
    }
}
