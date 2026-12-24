package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zamu.dojutsu.entity.IceGolemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SnowGolemRenderer;
import net.minecraft.world.entity.animal.SnowGolem;

/** El golem de Ice Golem (F11/DJT-405): el de nieve del juego, saliendo del suelo. <b>Solo cliente.</b> */
public final class IceGolemRenderer extends SnowGolemRenderer {

    public IceGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SnowGolem golem, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0F, -((IceGolemEntity) golem).sunkBlocks(partialTick), 0.0F);
        super.render(golem, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}
