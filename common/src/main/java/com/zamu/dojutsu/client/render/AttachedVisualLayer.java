package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.client.ClientAttachedVisuals;
import com.zamu.dojutsu.jutsu.effect.AttachedVisual;
import com.zamu.dojutsu.jutsu.effect.AttachmentBook;
import com.zamu.dojutsu.jutsu.effect.VfxAttach;
import com.zamu.dojutsu.jutsu.effect.VfxPlacement;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Dibuja en tercera persona los modelos pegados a un jugador (F11/DJT-249): en la mano, siguiendo al brazo, o en el
 * cuerpo. <b>Solo cliente.</b> La primera persona no pasa por aqui: ver
 * {@link AttachedVisualRenderer#renderFirstPerson}.
 */
public final class AttachedVisualLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Del hombro a justo debajo de la mano, en el espacio del brazo. */
    private static final float PALM = 12.0F / 16.0F;

    /**
     * Del cuello al centro del jugador (la mitad de sus 32 pixeles, cabeza incluida), en el espacio del torso. En un
     * modelo de Blockbench pegado al cuerpo: pies en Y -8, cadera en 4, cuello en 16 y coronilla en 24.
     */
    private static final float BODY_CENTER = 8.0F / 16.0F;

    /** Del cuello al centro de la cabeza. */
    private static final float HEAD_CENTER = 4.0F / 16.0F;

    public AttachedVisualLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch) {
        if (ClientAttachedVisuals.isEmpty() || player.isInvisible() || player.isSpectator()) {
            return;
        }
        for (AttachmentBook.Entry<AttachedVisual> entry : ClientAttachedVisuals.of(player.getUUID())) {
            poseStack.pushPose();
            if (entry.value().attach() == VfxAttach.HAND) {
                getParentModel().translateToHand(player.getMainArm(), poseStack);
                VfxPlacement placement = entry.value().placement();
                // En el espacio del brazo, el lado derecho del jugador es -X y delante es -Z.
                poseStack.translate(-AttachedVisualRenderer.side(player) * placement.outward(), PALM, -placement.ahead());
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F)); // +Y del brazo es hacia la mano: la nariz sale de la palma
            } else if (entry.value().attach() == VfxAttach.FACE) {
                getParentModel().head.translateAndRotate(poseStack);
                poseStack.translate(0.0F, -HEAD_CENTER, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            } else {
                getParentModel().body.translateAndRotate(poseStack);
                poseStack.translate(0.0F, BODY_CENTER, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(180.0F)); // el modelo del jugador tiene la Y hacia abajo
            }
            AttachedVisualRenderer.drawModel(entry, player, partialTick, poseStack, buffers);
            poseStack.popPose();
        }
    }
}
