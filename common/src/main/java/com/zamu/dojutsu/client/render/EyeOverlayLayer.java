package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.client.ClientEyeLooks;
import com.zamu.dojutsu.client.EyeAlignment;
import com.zamu.dojutsu.dojutsu.EyeAppearance;
import com.zamu.dojutsu.dojutsu.EyePlacement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Dibuja el dojutsu encendido sobre la cara del jugador (F11/DJT-248). <b>Solo cliente.</b>
 *
 * <p>No toca la skin: son dos cuadrados pegados a la cara que siguen a la cabeza. Van por debajo de la capa
 * exterior de la skin, de los cascos y de las mascaras, que los tapan como taparian unos ojos. Brillan: se ven igual
 * de noche.
 *
 * <p>Se usa el render del rayo del faro y no {@code eyes} (el de la arana y el enderman) porque ese suma luz, y sumando
 * el negro no se ve: el Sharingan perderia los tomoe. El del faro ademas no sombrea las caras, asi que el color es el de
 * la textura tambien en el inventario (DJT-301).
 */
public final class EyeOverlayLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Justo por delante de la cara (en -4) y por detras de la capa exterior de la skin (en -4.5). */
    private static final float FACE_Z = -4.05F;

    /** El modelo trabaja en dieciseisavos de bloque. */
    private static final float UNIT = 1.0F / 16.0F;

    /**
     * Tipo de render por clave, vacio si no hay textura (un ojo de otro mod sin arte no se dibuja, en vez de verse
     * morado y negro). Al recargar recursos Minecraft vuelve a crear las capas, y con ellas esta cache.
     */
    private final Map<String, Optional<RenderType>> renderTypes = new HashMap<>();

    public EyeOverlayLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch) {
        ClientEyeLooks.Look shown = ClientEyeLooks.get(player.getUUID());
        boolean own = player == Minecraft.getInstance().player;
        String look = shown != null ? shown.texture() : own ? EyeAlignment.preview() : null;
        if (look == null || player.isInvisible() || !getParentModel().head.visible) {
            return;
        }
        // El propio sale de este ordenador: en el editor se mueve al instante, sin esperar al servidor (DJT-237).
        EyePlacement placement = own ? EyeAlignment.current() : shown.placement();
        Optional<RenderType> type = renderTypes.computeIfAbsent(look,
                key -> textureOf(key).map(texture -> RenderType.beaconBeam(EyeTexture.prepare(texture), true)));
        if (type.isEmpty()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        VertexConsumer consumer = buffers.getBuffer(type.get());
        drawEye(poseStack.last(), consumer, placement.quad(true), overlay);
        drawEye(poseStack.last(), consumer, placement.quad(false), overlay);
        poseStack.popPose();
    }

    private static void drawEye(PoseStack.Pose pose, VertexConsumer consumer, EyePlacement.Quad quad, int overlay) {
        // La X del modelo crece hacia la derecha de quien mira la cara y la Y hacia abajo, igual que la textura.
        vertex(pose, consumer, quad.minX(), quad.maxY(), 0.0F, 1.0F, overlay);
        vertex(pose, consumer, quad.maxX(), quad.maxY(), 1.0F, 1.0F, overlay);
        vertex(pose, consumer, quad.maxX(), quad.minY(), 1.0F, 0.0F, overlay);
        vertex(pose, consumer, quad.minX(), quad.minY(), 0.0F, 0.0F, overlay);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float u, float v,
            int overlay) {
        consumer.addVertex(pose, x * UNIT, y * UNIT, FACE_Z * UNIT)
                .setColor(-1)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, -1.0F);
    }

    /** La textura del aspecto y, si no existe en forma eterna, la normal del mismo ojo. */
    public static Optional<ResourceLocation> textureOf(String look) {
        return existing(look).or(() -> existing(EyeAppearance.withoutEternal(look)));
    }

    private static Optional<ResourceLocation> existing(String look) {
        ResourceLocation texture = ResourceLocation.tryBuild(DojutsuMod.MOD_ID, "textures/eye/" + look + ".png");
        if (texture == null || Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(texture);
    }
}
