package com.zamu.dojutsu.client.render;

import com.zamu.dojutsu.entity.IceGolemEntity;
import com.zamu.dojutsu.entity.IceGolemMotion;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** El cuerpo del golem de hielo (F11/DJT-410). Cada placa es una pieza suelta de su parte, para que se separen al romperse. */
final class IceGolemModel extends HierarchicalModel<IceGolemEntity> {

    /** Una placa, la parte de la que cuelga y su numero, del que sale hacia donde cae. */
    private record Plate(ModelPart part, ModelPart limb, int order) {
    }

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final List<Plate> plates = new ArrayList<>();

    IceGolemModel() {
        root = createBodyLayer().bakeRoot();
        head = root.getChild("head");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        for (ModelPart limb : List.of(head, root.getChild("body"), rightArm, leftArm, rightLeg, leftLeg)) {
            limb.getAllParts().filter(part -> part != limb).forEach(part -> plates.add(new Plate(part, limb, plates.size())));
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(IceGolemEntity golem, float walk, float walkAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.6F; // entera, el casco se hundiria en el pecho
        float swing = Mth.cos(walk * 0.6662F) * Math.min(walkAmount, 1.0F);
        rightLeg.xRot = swing * 0.9F;
        leftLeg.xRot = -swing * 0.9F;
        float partial = age - golem.tickCount;
        float raised = golem.armRaise(partial);
        rightArm.xRot = Mth.lerp(raised, -swing * 0.7F, -IceGolemMotion.ARM_UP);
        leftArm.xRot = swing * 0.7F;
    }

    /** Las placas, rotas y cayendo desde hace tantos ticks. */
    void shatter(float ticks) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (Plate plate : plates) {
            ModelPart part = plate.part();
            IceGolemMotion.Fall fall = IceGolemMotion.fall(plate.order(), ticks, 24.0F - plate.limb().y - part.y);
            part.x += fall.x();
            part.y += fall.y();
            part.z += fall.z();
            part.xRot += fall.turn();
            part.zRot += fall.turn() * 0.6F;
            part.xScale = part.yScale = part.zScale = fall.size();
        }
    }

    /** Generado por {@code tools/modelos/ice_golem_modelo.py} a partir de la pestana de Blockbench. */
    private static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition cuerpo = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 11.0F, 0.0F));
        cuerpo.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6.5F, -5.0F, -4.0F, 13.0F, 10.0F, 8.0F), PartPose.offset(0.0F, -5.5F, 0.0F));
        cuerpo.addOrReplaceChild("cadera", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-4.5F, -2.5F, -3.0F, 9.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 1.0F, 0.0F));
        cuerpo.addOrReplaceChild("peto_d", CubeListBuilder.create().texOffs(0, 43)
                .addBox(-3.0F, -3.5F, -1.0F, 6.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(-3.1F, -6.7F, -4.4F, 0.0F, 0.0F, -0.087F));
        cuerpo.addOrReplaceChild("peto_i", CubeListBuilder.create().texOffs(62, 32)
                .addBox(-2.5F, -4.0F, -1.0F, 5.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(3.2F, -6.0F, -4.5F, 0.0F, 0.0F, 0.105F));
        cuerpo.addOrReplaceChild("cinto", CubeListBuilder.create().texOffs(48, 52)
                .addBox(-3.5F, -2.0F, -1.0F, 7.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 0.2F, -3.4F));
        cuerpo.addOrReplaceChild("espalda_d", CubeListBuilder.create().texOffs(16, 43)
                .addBox(-3.5F, -3.5F, -1.0F, 7.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(-2.4F, -6.5F, 4.5F, 0.0F, 0.0F, 0.087F));
        cuerpo.addOrReplaceChild("espalda_i", CubeListBuilder.create().texOffs(58, 43)
                .addBox(-2.0F, -3.0F, -1.0F, 4.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(3.6F, -4.6F, 4.3F, 0.0F, 0.0F, -0.14F));
        cuerpo.addOrReplaceChild("hombro_d", CubeListBuilder.create().texOffs(94, 0)
                .addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 8.0F), PartPose.offsetAndRotation(-8.0F, -8.6F, 0.0F, 0.0F, 0.0F, -0.175F));
        cuerpo.addOrReplaceChild("hombro_canto_d", CubeListBuilder.create().texOffs(70, 43)
                .addBox(-2.0F, -1.0F, -3.0F, 4.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-8.4F, -11.6F, 0.2F, 0.0F, 0.0F, -0.175F));
        cuerpo.addOrReplaceChild("pua_alta_d_base", CubeListBuilder.create().texOffs(90, 43)
                .addBox(-1.5F, -2.5F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(-7.96F, -13.44F, 0.8F, -0.14F, 0.0F, -0.244F));
        cuerpo.addOrReplaceChild("pua_alta_d_punta", CubeListBuilder.create().texOffs(78, 52)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-8.91F, -17.19F, 1.33F, -0.14F, 0.0F, -0.244F));
        cuerpo.addOrReplaceChild("pua_fuera_d_base", CubeListBuilder.create().texOffs(86, 52)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-10.33F, -11.85F, -0.6F, 0.0F, 0.0F, -0.559F));
        cuerpo.addOrReplaceChild("pua_fuera_d_punta", CubeListBuilder.create().texOffs(54, 60)
                .addBox(-0.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-11.87F, -14.31F, -0.6F, 0.0F, 0.0F, -0.559F));
        cuerpo.addOrReplaceChild("pua_atras_d_base", CubeListBuilder.create().texOffs(94, 52)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-8.08F, -11.4F, 3.54F, -0.593F, 0.0F, -0.279F));
        cuerpo.addOrReplaceChild("pua_atras_d_punta", CubeListBuilder.create().texOffs(58, 60)
                .addBox(-0.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-8.87F, -13.71F, 5.1F, -0.593F, 0.0F, -0.279F));
        cuerpo.addOrReplaceChild("hombro_i", CubeListBuilder.create().texOffs(20, 18)
                .addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 8.0F), PartPose.offsetAndRotation(8.0F, -8.6F, 0.0F, 0.0F, 0.0F, 0.175F));
        cuerpo.addOrReplaceChild("hombro_canto_i", CubeListBuilder.create().texOffs(102, 43)
                .addBox(-2.0F, -1.0F, -3.0F, 4.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(8.4F, -11.6F, 0.2F, 0.0F, 0.0F, 0.175F));
        cuerpo.addOrReplaceChild("pua_alta_i_base", CubeListBuilder.create().texOffs(0, 52)
                .addBox(-1.5F, -2.5F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(7.96F, -13.44F, 0.8F, -0.14F, 0.0F, 0.244F));
        cuerpo.addOrReplaceChild("pua_alta_i_punta", CubeListBuilder.create().texOffs(112, 52)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(8.91F, -17.19F, 1.33F, -0.14F, 0.0F, 0.244F));
        cuerpo.addOrReplaceChild("pua_fuera_i_base", CubeListBuilder.create().texOffs(120, 52)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(10.33F, -11.85F, -0.6F, 0.0F, 0.0F, 0.559F));
        cuerpo.addOrReplaceChild("pua_fuera_i_punta", CubeListBuilder.create().texOffs(62, 60)
                .addBox(-0.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(11.87F, -14.31F, -0.6F, 0.0F, 0.0F, 0.559F));
        cuerpo.addOrReplaceChild("pua_atras_i_base", CubeListBuilder.create().texOffs(0, 60)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(8.08F, -11.4F, 3.54F, -0.593F, 0.0F, 0.279F));
        cuerpo.addOrReplaceChild("pua_atras_i_punta", CubeListBuilder.create().texOffs(66, 60)
                .addBox(-0.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(8.87F, -13.71F, 5.1F, -0.593F, 0.0F, 0.279F));
        PartDefinition cabeza = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, 1.0F, 0.0F));
        cabeza.addOrReplaceChild("cara", CubeListBuilder.create().texOffs(68, 18)
                .addBox(-3.5F, -3.0F, -3.0F, 7.0F, 6.0F, 6.0F), PartPose.offset(0.0F, -2.5F, -1.0F));
        cabeza.addOrReplaceChild("casco", CubeListBuilder.create().texOffs(30, 32)
                .addBox(-4.0F, -1.5F, -4.0F, 8.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -0.8F, 0.0F, 0.0F, -0.052F));
        cabeza.addOrReplaceChild("ceja", CubeListBuilder.create().texOffs(104, 60)
                .addBox(-3.5F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F), PartPose.offset(0.0F, -3.6F, -4.4F));
        cabeza.addOrReplaceChild("menton", CubeListBuilder.create().texOffs(70, 60)
                .addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.4F, -0.3F, -4.0F, 0.0F, 0.0F, 0.07F));
        cabeza.addOrReplaceChild("cresta_1_base", CubeListBuilder.create().texOffs(66, 52)
                .addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-0.47F, -6.89F, 0.09F, -0.175F, 0.0F, -0.14F));
        cabeza.addOrReplaceChild("cresta_1_punta", CubeListBuilder.create().texOffs(38, 60)
                .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-0.73F, -8.74F, 0.41F, -0.175F, 0.0F, -0.14F));
        cabeza.addOrReplaceChild("cresta_2_base", CubeListBuilder.create().texOffs(46, 60)
                .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(2.2F, -6.2F, 0.8F, -0.244F, 0.0F, 0.279F));
        cabeza.addOrReplaceChild("cresta_2_punta", CubeListBuilder.create().texOffs(80, 60)
                .addBox(-0.5F, -1.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(2.59F, -7.51F, 1.13F, -0.244F, 0.0F, 0.279F));
        PartDefinition brazo_d = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-8.0F, 4.0F, 0.0F));
        brazo_d.addOrReplaceChild("brazo_alto_d", CubeListBuilder.create().texOffs(94, 18)
                .addBox(-2.0F, -4.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(-0.6F, 3.6F, 0.0F));
        brazo_d.addOrReplaceChild("guante_d", CubeListBuilder.create().texOffs(42, 0)
                .addBox(-3.0F, -4.0F, -3.5F, 6.0F, 8.0F, 7.0F), PartPose.offset(-1.0F, 10.6F, -0.2F));
        brazo_d.addOrReplaceChild("guante_placa_d", CubeListBuilder.create().texOffs(102, 52)
                .addBox(-2.0F, -2.5F, -0.5F, 4.0F, 5.0F, 1.0F), PartPose.offset(-1.4F, 10.2F, -3.8F));
        brazo_d.addOrReplaceChild("guante_canto_d", CubeListBuilder.create().texOffs(34, 43)
                .addBox(-0.5F, -2.0F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(-3.9F, 9.0F, 0.2F, 0.0F, 0.0F, -0.105F));
        brazo_d.addOrReplaceChild("puno_d", CubeListBuilder.create().texOffs(12, 52)
                .addBox(-2.0F, -1.0F, -2.5F, 4.0F, 2.0F, 5.0F), PartPose.offset(-0.8F, 15.2F, -0.2F));
        PartDefinition brazo_i = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(8.0F, 4.0F, 0.0F));
        brazo_i.addOrReplaceChild("brazo_alto_i", CubeListBuilder.create().texOffs(110, 18)
                .addBox(-2.0F, -4.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(0.6F, 3.6F, 0.0F));
        brazo_i.addOrReplaceChild("guante_i", CubeListBuilder.create().texOffs(68, 0)
                .addBox(-3.0F, -4.0F, -3.5F, 6.0F, 8.0F, 7.0F), PartPose.offset(1.0F, 10.6F, -0.2F));
        brazo_i.addOrReplaceChild("guante_placa_i", CubeListBuilder.create().texOffs(8, 60)
                .addBox(-2.0F, -2.5F, -0.5F, 4.0F, 5.0F, 1.0F), PartPose.offset(1.4F, 10.2F, -3.8F));
        brazo_i.addOrReplaceChild("guante_canto_i", CubeListBuilder.create().texOffs(46, 43)
                .addBox(-0.5F, -2.0F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(3.9F, 9.0F, 0.2F, 0.0F, 0.0F, 0.105F));
        brazo_i.addOrReplaceChild("puno_i", CubeListBuilder.create().texOffs(30, 52)
                .addBox(-2.0F, -1.0F, -2.5F, 4.0F, 2.0F, 5.0F), PartPose.offset(0.8F, 15.2F, -0.2F));
        PartDefinition pierna_d = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-3.75F, 13.0F, 0.0F));
        pierna_d.addOrReplaceChild("pierna_d", CubeListBuilder.create().texOffs(0, 18)
                .addBox(-2.5F, -4.5F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(0.05F, 4.0F, 0.0F));
        pierna_d.addOrReplaceChild("rodillera_d", CubeListBuilder.create().texOffs(18, 60)
                .addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 1.0F), PartPose.offset(-0.05F, 4.0F, -2.8F));
        pierna_d.addOrReplaceChild("pie_d", CubeListBuilder.create().texOffs(76, 32)
                .addBox(-3.0F, -1.5F, -3.5F, 6.0F, 3.0F, 7.0F), PartPose.offset(-0.15F, 9.5F, -0.6F));
        pierna_d.addOrReplaceChild("pie_punta_d", CubeListBuilder.create().texOffs(84, 60)
                .addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F), PartPose.offset(-0.15F, 10.0F, -4.4F));
        PartDefinition pierna_i = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(3.75F, 13.0F, 0.0F));
        pierna_i.addOrReplaceChild("pierna_i", CubeListBuilder.create().texOffs(48, 18)
                .addBox(-2.5F, -4.5F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(-0.05F, 4.0F, 0.0F));
        pierna_i.addOrReplaceChild("rodillera_i", CubeListBuilder.create().texOffs(28, 60)
                .addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 1.0F), PartPose.offset(0.05F, 4.0F, -2.8F));
        pierna_i.addOrReplaceChild("pie_i", CubeListBuilder.create().texOffs(102, 32)
                .addBox(-3.0F, -1.5F, -3.5F, 6.0F, 3.0F, 7.0F), PartPose.offset(0.15F, 9.5F, -0.6F));
        pierna_i.addOrReplaceChild("pie_punta_i", CubeListBuilder.create().texOffs(94, 60)
                .addBox(-2.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F), PartPose.offset(0.15F, 10.0F, -4.4F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
