package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.entity.EarthGolemEntity;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * El golem de rocas (F11/DJT-333): cuerpo propio (DJT-273) con los movimientos del de hierro, sin sus grietas ni su flor.
 * <b>Solo cliente.</b> La malla se hornea aqui mismo, asi que no hay que registrar una capa en cada loader.
 */
public final class EarthGolemRenderer extends MobRenderer<EarthGolemEntity, IronGolemModel<EarthGolemEntity>> {

    private static final ResourceLocation TEXTURE = DojutsuMod.id("textures/entity/earth_golem.png");

    public EarthGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new IronGolemModel<>(createBodyLayer().bakeRoot()), 0.8F);
    }

    @Override
    public void render(EarthGolemEntity golem, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        pose.pushPose();
        pose.translate(0.0F, -golem.sunkBlocks(partialTick), 0.0F);
        super.render(golem, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    /** El balanceo al andar de {@code IronGolemRenderer}. */
    @Override
    protected void setupRotations(EarthGolemEntity golem, PoseStack pose, float bob, float bodyYaw, float partialTick,
            float scale) {
        super.setupRotations(golem, pose, bob, bodyYaw, partialTick, scale);
        if (golem.walkAnimation.speed() >= 0.01F) {
            float step = golem.walkAnimation.position(partialTick) + 6.0F;
            pose.mulPose(Axis.ZP.rotationDegrees(6.5F * (Math.abs(step % 13.0F - 6.5F) - 3.25F) / 3.25F));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(EarthGolemEntity golem) {
        return TEXTURE;
    }

    /** Generado por {@code tools/modelos/earth_golem_modelo.py}. */
    private static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-6.0F, -11.0F, -11.0F, 12.0F, 7.0F, 10.0F) // craneo
                .texOffs(28, 81).addBox(-5.0F, -12.0F, -10.0F, 10.0F, 2.0F, 8.0F) // ceja
                .texOffs(120, 67).addBox(-5.0F, -5.0F, -8.0F, 10.0F, 7.0F, 6.0F) // boca
                .texOffs(200, 50).addBox(-7.0F, 1.0F, -13.0F, 14.0F, 4.0F, 10.0F) // mandibula
                .texOffs(0, 67).addBox(5.0F, -5.0F, -12.0F, 2.0F, 6.0F, 8.0F) // carrillo_i
                .texOffs(20, 67).addBox(-7.0F, -5.0F, -12.0F, 2.0F, 6.0F, 8.0F) // carrillo_d
                , PartPose.offset(0.0F, -7.0F, -2.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -3.0F, -7.0F, 22.0F, 16.0F, 14.0F) // torso
                .texOffs(156, 0).addBox(-9.0F, -8.0F, -3.0F, 19.0F, 9.0F, 11.0F) // joroba
                .texOffs(168, 30).addBox(-8.0F, 12.0F, -5.0F, 16.0F, 7.0F, 10.0F) // vientre
                .texOffs(152, 67).addBox(-10.0F, -1.0F, -9.0F, 10.0F, 9.0F, 3.0F) // placa_1
                .texOffs(178, 67).addBox(1.0F, 2.0F, -9.0F, 9.0F, 9.0F, 3.0F) // placa_2
                .texOffs(172, 50).addBox(-7.0F, 0.0F, 5.0F, 10.0F, 10.0F, 4.0F) // roca_espalda
                , PartPose.offset(0.0F, -7.0F, 0.0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(114, 0).addBox(-19.0F, -6.0F, -6.0F, 9.0F, 11.0F, 12.0F) // hombro_d
                .texOffs(226, 67).addBox(-17.0F, -9.0F, -4.0F, 5.0F, 4.0F, 7.0F) // hombro_canto_d
                .texOffs(0, 30).addBox(-18.0F, 4.0F, -4.0F, 6.0F, 12.0F, 8.0F) // antebrazo_d
                .texOffs(68, 30).addBox(-20.0F, 14.0F, -6.0F, 9.0F, 8.0F, 11.0F) // palma_d
                .texOffs(60, 67).addBox(-13.0F, 22.0F, -5.0F, 2.0F, 6.0F, 8.0F) // dedo_1_d
                .texOffs(150, 50).addBox(-17.0F, 22.0F, -5.0F, 3.0F, 7.0F, 8.0F) // dedo_2_d
                .texOffs(100, 67).addBox(-20.0F, 22.0F, -5.0F, 2.0F, 6.0F, 8.0F) // dedo_3_d
                .texOffs(14, 81).addBox(-12.0F, 18.0F, -7.0F, 3.0F, 7.0F, 4.0F) // pulgar_d
                , PartPose.offset(0.0F, -7.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(72, 0).addBox(10.0F, -6.0F, -6.0F, 9.0F, 11.0F, 12.0F) // hombro_i
                .texOffs(202, 67).addBox(12.0F, -9.0F, -4.0F, 5.0F, 4.0F, 7.0F) // hombro_canto_i
                .texOffs(216, 0).addBox(12.0F, 4.0F, -4.0F, 6.0F, 12.0F, 8.0F) // antebrazo_i
                .texOffs(28, 30).addBox(11.0F, 14.0F, -6.0F, 9.0F, 8.0F, 11.0F) // palma_i
                .texOffs(40, 67).addBox(11.0F, 22.0F, -5.0F, 2.0F, 6.0F, 8.0F) // dedo_1_i
                .texOffs(128, 50).addBox(14.0F, 22.0F, -5.0F, 3.0F, 7.0F, 8.0F) // dedo_2_i
                .texOffs(80, 67).addBox(18.0F, 22.0F, -5.0F, 2.0F, 6.0F, 8.0F) // dedo_3_i
                .texOffs(0, 81).addBox(9.0F, 18.0F, -7.0F, 3.0F, 7.0F, 4.0F) // pulgar_i
                , PartPose.offset(0.0F, -7.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(138, 30).addBox(-4.0F, -1.0F, -4.0F, 7.0F, 11.0F, 8.0F) // pierna_d
                .texOffs(86, 50).addBox(-5.0F, 8.0F, -7.0F, 9.0F, 5.0F, 12.0F) // pie_d
                , PartPose.offset(-5.0F, 11.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(108, 30).addBox(-3.0F, -1.0F, -4.0F, 7.0F, 11.0F, 8.0F) // pierna_i
                .texOffs(44, 50).addBox(-4.0F, 8.0F, -7.0F, 9.0F, 5.0F, 12.0F) // pie_i
                , PartPose.offset(5.0F, 11.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
