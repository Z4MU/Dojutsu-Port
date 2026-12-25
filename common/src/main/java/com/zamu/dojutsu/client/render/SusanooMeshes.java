package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Las piezas del Susanoo ya formado, guardadas en la tarjeta grafica (DJT-527). Cada una se pinta una vez por color y lado desde el
 * que se mira; luego, en cada cuadro, solo se dice donde va. Recalcular cada cara costaba con diez a la vez mas de cinco milisegundos.
 *
 * <p>Se apuntan mientras se dibujan las criaturas y se pintan todas juntas al acabar ({@link #drawAll}): si no, taparian a quien va
 * dentro. <b>Solo cliente.</b>
 */
public final class SusanooMeshes {

    /** Las caras translucidas se ordenan de lejos a cerca; se guarda un orden por cada lado, no uno por cuadro. */
    private static final int SIDES = 8;
    private static final float TURN = 2.0F * (float) Math.PI;
    private static final float FAR = 40.0F;
    private static final float EYES = 1.6F;
    private static final int BUFFER_BYTES = 1 << 18;

    private static final Map<Piece, VertexBuffer[]> MESHES = new HashMap<>();
    private static final List<Shot> SHOTS = new ArrayList<>();
    private static ShaderInstance insideShader;

    /** En {@code shaders/core}. */
    public static final ResourceLocation INSIDE_SHADER = DojutsuMod.id("susanoo_inside");

    private SusanooMeshes() {
    }

    /** Pinta la pieza en su propio sitio, sin moverla. */
    interface Painter {
        void paint(PoseStack poseStack, MultiBufferSource buffers);
    }

    enum Kind {
        /** Tapa lo que tenga detras y se dibuje despues. */
        BONE,
        FLAME,
        /** El propio, desde dentro: lo que se nota cada punto depende de adonde se mira, y lo calcula el sombreador. */
        INSIDE
    }

    /** @param variant lo que distingue dos piezas con el mismo nombre, como el fotograma */
    record Piece(String name, int variant, int rgb, int rim) {
    }

    private record Shot(Piece piece, Matrix4f pose, Kind kind, float distance, Painter painter) {
    }

    /**
     * Apunta una pieza para este cuadro.
     *
     * @param centre por donde cae la pieza, para ordenarlas de lejos a cerca
     */
    static void add(Piece piece, Matrix4f pose, Kind kind, Vector3f centre, Painter painter) {
        SHOTS.add(new Shot(piece, new Matrix4f(pose), kind, pose.transformPosition(centre).lengthSquared(), painter));
    }

    /** Lo llama cada loader al acabar de dibujar las criaturas. */
    public static void drawAll() {
        if (SHOTS.isEmpty()) {
            return;
        }
        SHOTS.sort(Comparator.comparingDouble(Shot::distance).reversed());
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix());
        List<VertexBuffer> meshes = new ArrayList<>(SHOTS.size());
        for (Shot shot : SHOTS) {
            meshes.add(mesh(shot));
        }
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        ShaderInstance shader = null;
        boolean isShared = false;
        Matrix4f place = new Matrix4f();
        for (int i = 0; i < SHOTS.size(); i++) {
            Shot shot = SHOTS.get(i);
            // Los dos van sin luces ni sombras, pero con niebla.
            ShaderInstance needed = shot.kind == Kind.INSIDE ? insideShader : GameRenderer.getRendertypeBeaconBeamShader();
            if (needed != shader) {
                if (isShared) {
                    shader.clear();
                }
                shader = needed;
                isShared = begin(needed, view);
            }
            RenderSystem.depthMask(shot.kind == Kind.BONE);
            VertexBuffer mesh = meshes.get(i);
            mesh.bind();
            view.mul(shot.pose, place);
            if (isShared) { // preparar el sombreador en cada pieza cuesta mas que dibujarla: solo cambia donde va
                shader.MODEL_VIEW_MATRIX.set(place);
                shader.MODEL_VIEW_MATRIX.upload();
                mesh.draw();
            } else {
                mesh.drawWithShader(place, RenderSystem.getProjectionMatrix(), shader);
            }
        }
        if (isShared) {
            shader.clear();
        }
        VertexBuffer.unbind();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        SHOTS.clear();
    }

    /** Deja el sombreador listo para todas las piezas seguidas que lo usen; falso si hay que prepararlo en cada una. */
    private static boolean begin(ShaderInstance shader, Matrix4f view) {
        RenderSystem.setShader(() -> shader);
        if (shader.MODEL_VIEW_MATRIX == null) { // un mod de sombreadores puede poner otro sin ella
            return false;
        }
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, view, RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
        shader.apply();
        return true;
    }

    /** Lo da cada loader al cargar los recursos. */
    public static void setInsideShader(ShaderInstance shader) {
        shader.safeGetUniform("Clear").set(SusanooReveal.CLEAR_DEGREES, SusanooReveal.SHOWN_DEGREES, SusanooReveal.LOW_FROM_DEGREES, SusanooReveal.LOW_TO_DEGREES);
        shader.safeGetUniform("Strength").set(SusanooReveal.OWN, SusanooReveal.OWN_LOW);
        insideShader = shader;
    }

    /** Si no se pudo cargar, el propio se calcula cara a cara, que cuesta mas. */
    static boolean canDrawInside() {
        return insideShader != null;
    }

    /** Al recargar los recursos cambian los modelos y las texturas. */
    static void forget() {
        for (VertexBuffer[] sides : MESHES.values()) {
            for (VertexBuffer mesh : sides) {
                if (mesh != null) {
                    mesh.close();
                }
            }
        }
        MESHES.clear();
        SHOTS.clear();
    }

    private static VertexBuffer mesh(Shot shot) {
        if (shot.kind == Kind.INSIDE) { // la camara va siempre en el mismo sitio de dentro
            VertexBuffer[] only = MESHES.computeIfAbsent(shot.piece, piece -> new VertexBuffer[1]);
            if (only[0] == null) {
                only[0] = bake(shot.painter, new Matrix4f(shot.pose).invert().transformPosition(new Vector3f()));
            }
            return only[0];
        }
        Matrix4f pose = shot.pose; // la camara esta en el origen: hacia donde le cae a la pieza
        float x = -(pose.m00() * pose.m30() + pose.m01() * pose.m31() + pose.m02() * pose.m32());
        float z = -(pose.m20() * pose.m30() + pose.m21() * pose.m31() + pose.m22() * pose.m32());
        int side = Math.floorMod(Math.round((float) Math.atan2(x, z) * SIDES / TURN), SIDES);
        VertexBuffer[] sides = MESHES.computeIfAbsent(shot.piece, piece -> new VertexBuffer[SIDES]);
        if (sides[side] == null) {
            sides[side] = bake(shot.painter, new Vector3f(FAR * Mth.sin(side * TURN / SIDES), EYES, FAR * Mth.cos(side * TURN / SIDES)));
        }
        return sides[side];
    }

    private static VertexBuffer bake(Painter painter, Vector3f camera) {
        try (ByteBufferBuilder vertices = new ByteBufferBuilder(BUFFER_BYTES); ByteBufferBuilder order = new ByteBufferBuilder(BUFFER_BYTES)) {
            BufferBuilder builder = new BufferBuilder(vertices, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
            painter.paint(new PoseStack(), type -> builder);
            MeshData mesh = builder.buildOrThrow();
            mesh.sortQuads(order, VertexSorting.byDistance(camera));
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh);
            VertexBuffer.unbind();
            return buffer;
        }
    }
}
