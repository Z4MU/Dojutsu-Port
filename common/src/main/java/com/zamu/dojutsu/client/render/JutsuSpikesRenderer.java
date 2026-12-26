package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.world.JutsuSpikesBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Los picos de Frozen Waste que se quedan (F11/DJT-416), iguales que los que brotan. <b>Solo cliente.</b> */
public final class JutsuSpikesRenderer implements BlockEntityRenderer<JutsuSpikesBlockEntity> {

    private final ItemRenderer items;
    private final ItemStack model = EyeModels.of("frozen_waste");
    private final JutsuModelFrames frames = new JutsuModelFrames();

    public JutsuSpikesRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(JutsuSpikesBlockEntity spikes, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-spikes.yaw()));
        poseStack.scale(spikes.scale(), spikes.scale(), spikes.scale());
        items.renderStatic(frames.frame(model, spikes.frame()), ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, poseStack,
                new UnshadedBuffers(buffers), spikes.getLevel(), 0);
        poseStack.popPose();
    }

    /** NeoForge deja de dibujar lo que no esta en pantalla, y por defecto cuenta un bloque; los picos miden dos. En Fabric no se usa. */
    public AABB getRenderBoundingBox(BlockEntity spikes) {
        return new AABB(spikes.getBlockPos()).inflate(1.0D, 1.5D, 1.0D);
    }
}
