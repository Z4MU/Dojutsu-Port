package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.entity.IceGolemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** El golem de Ice Golem, con cuerpo propio (F11/DJT-410): sale del suelo y al morir se rompe en placas. <b>Solo cliente.</b> */
public final class IceGolemRenderer extends MobRenderer<IceGolemEntity, IceGolemModel> {

    private static final ResourceLocation TEXTURE = DojutsuMod.id("textures/entity/ice_golem.png");

    public IceGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new IceGolemModel(), 0.6F);
    }

    @Override
    public void render(IceGolemEntity golem, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (golem.deathTime > 0) {
            renderShattered(golem, partialTick, pose, buffers, light);
            return;
        }
        pose.pushPose();
        pose.translate(0.0F, -golem.sunkBlocks(partialTick), 0.0F);
        super.render(golem, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    /** Aparte: el dibujo normal de un muerto lo tumba y lo tine de rojo. */
    private void renderShattered(IceGolemEntity golem, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - golem.yBodyRot));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        model.shatter(golem.deathTime - 1 + partialTick);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(IceGolemEntity golem) {
        return TEXTURE;
    }
}
