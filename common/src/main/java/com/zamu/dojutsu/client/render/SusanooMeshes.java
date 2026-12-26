package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.shaders.Uniform;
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
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL13;

/**
 * Las piezas del Susanoo, guardadas en la tarjeta grafica (DJT-527). Cada una se pinta una vez por color y lado desde el
 * que se mira; luego, en cada cuadro, solo se dice donde va. Recalcular cada cara costaba con diez a la vez mas de cinco milisegundos.
 * Por donde va al formarse o consumirse lo calcula el sombreador (DJT-528).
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
    private static ShaderInstance ownShader;
    private static AbstractUniform upward;
    private static AbstractUniform front;
    private static AbstractUniform arms;
    private static AbstractUniform shoulders;
    private static AbstractUniform flames;
    private static AbstractUniform flare;

    /** En {@code shaders/core}. */
    public static final ResourceLocation SHADER = DojutsuMod.id("susanoo");

    /** El borde por donde va apareciendo. */
    private static final Vector3f LIT = new Vector3f(1.0F, 226.0F / 255.0F, 122.0F / 255.0F);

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

    /**
     * Por donde va lo que se esta formando o consumiendo.
     *
     * @param heights  da la altura de un punto del mundo sobre los pies de quien lo lleva, con el tamano del Susanoo
     * @param arms     lo que se balancean el brazo izquierdo y el derecho, y los de abajo, en radianes, en las piezas que los llevan puestos
     * @param shoulders la y, z de los hombros de arriba y la de los de abajo, en esas piezas
     * @param flames   lo que miden las llamas, o {@code null} en lo demas
     * @param formed   hasta que altura se ha formado
     * @param consumed hasta que altura se ha consumido
     * @param isClear  si es el propio con la camara detras y hay que ver a traves de el
     */
    record Forming(Vector4f heights, Vector4f arms, Vector4f shoulders, FlameSize flames, float formed, float consumed, boolean isClear) {

        Forming(Vector4f heights, Vector4f arms, Vector4f shoulders, FlameSize flames, float formed, float consumed) {
            this(heights, arms, shoulders, flames, formed, consumed, false);
        }
    }

    /**
     * @param more       lo que crece cada capa
     * @param flareForce cuanto se nota la llamarada de los pies
     */
    record FlameSize(float wide, float tall, float more, float flareWide, float flareTall, float flareForce) {
    }

    /** @param forming {@code null} si ya esta formado */
    private record Shot(Piece piece, Matrix4f pose, Kind kind, Forming forming, float distance, ResourceLocation texture, Painter painter) {
        private boolean needsOwnShader() {
            return kind == Kind.INSIDE || forming != null;
        }
    }

    /**
     * Apunta una pieza para este cuadro.
     *
     * @param forming por donde va, o {@code null} si ya esta formada
     * @param centre  por donde cae la pieza, para ordenarlas de lejos a cerca
     * @param texture la de los modelos de objeto o una propia
     */
    static void add(Piece piece, Matrix4f pose, Kind kind, Forming forming, Vector3f centre, ResourceLocation texture, Painter painter) {
        SHOTS.add(new Shot(piece, new Matrix4f(pose), kind, forming, pose.transformPosition(centre, new Vector3f()).lengthSquared(), texture, painter));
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
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        ShaderInstance shader = null;
        ResourceLocation texture = null;
        boolean isShared = false;
        Matrix4f fromView = new Matrix4f(view).invert();
        Forming last = null;
        Matrix4f place = new Matrix4f();
        for (int i = 0; i < SHOTS.size(); i++) {
            Shot shot = SHOTS.get(i);
            // Los dos van sin luces ni sombras, pero con niebla.
            ShaderInstance needed = shot.needsOwnShader() ? ownShader : GameRenderer.getRendertypeBeaconBeamShader();
            if (!shot.texture.equals(texture)) {
                texture = shot.texture;
                RenderSystem.setShaderTexture(0, texture);
                if (isShared && needed == shader) { // volver a preparar el sombreador por esto cuesta mucho mas
                    RenderSystem.activeTexture(GL13.GL_TEXTURE0);
                    RenderSystem.bindTexture(RenderSystem.getShaderTexture(0));
                }
            }
            if (needed != shader) {
                if (isShared) {
                    shader.clear();
                }
                shader = needed;
                last = null;
                isShared = begin(needed, view);
            }
            RenderSystem.depthMask(shot.kind == Kind.BONE);
            VertexBuffer mesh = meshes.get(i);
            mesh.bind();
            view.mul(shot.pose, place);
            if (shot.needsOwnShader()) {
                setForming(shot, fromView, last, isShared);
                last = shot.forming;
            }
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

    /** @param last el de la pieza anterior: lo que no cambia de una a otra no se vuelve a mandar */
    private static void setForming(Shot shot, Matrix4f fromView, Forming last, boolean isInUse) {
        Forming forming = shot.forming;
        float inside = shot.kind == Kind.INSIDE ? 1.0F : 0.0F;
        if (forming == null) {
            front.set(SusanooReveal.FAR, -SusanooReveal.FAR, inside, 0.0F);
            send(front, isInUse);
            return;
        }
        if (last == null || last.heights != forming.heights) { // otro Susanoo
            upward.set(new Vector4f(forming.heights).mulTranspose(fromView));
            send(upward, isInUse);
        }
        if (last == null || last.arms != forming.arms) {
            arms.set(forming.arms);
            send(arms, isInUse);
        }
        if (last == null || last.shoulders != forming.shoulders) { // otro cuerpo
            shoulders.set(forming.shoulders);
            send(shoulders, isInUse);
        }
        if (last != forming) {
            front.set(forming.formed, forming.consumed, inside, forming.isClear ? 1.0F : 0.0F);
            send(front, isInUse);
            if (forming.flames != null) {
                flames.set(forming.flames.wide, forming.flames.tall, forming.flames.more);
                flare.set(forming.flames.flareWide, forming.flames.flareTall, forming.flames.flareForce);
                send(flames, isInUse);
                send(flare, isInUse);
            }
        }
    }

    /** Si el sombreador aun no esta puesto, se mandan todos al ponerlo. */
    private static void send(AbstractUniform value, boolean isInUse) {
        if (isInUse && value instanceof Uniform known) {
            known.upload();
        }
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
    public static void setShader(ShaderInstance shader) {
        shader.safeGetUniform("Clear").set(SusanooReveal.CLEAR_DEGREES, SusanooReveal.SHOWN_DEGREES, SusanooReveal.LOW_FROM_DEGREES, SusanooReveal.LOW_TO_DEGREES);
        shader.safeGetUniform("Strength").set(SusanooReveal.OWN, SusanooReveal.OWN_LOW);
        shader.safeGetUniform("Behind").set(SusanooReveal.BEHIND, SusanooReveal.BEHIND_EDGE, SusanooReveal.BEHIND_FROM, SusanooReveal.BEHIND_TO);
        shader.safeGetUniform("Edge").set(SusanooReveal.SOFT, SusanooReveal.GLOW);
        shader.safeGetUniform("Lit").set(LIT);
        upward = shader.safeGetUniform("Upward");
        front = shader.safeGetUniform("Front");
        arms = shader.safeGetUniform("Arms");
        shoulders = shader.safeGetUniform("Shoulders");
        flames = shader.safeGetUniform("Flames");
        flare = shader.safeGetUniform("Flare");
        ownShader = shader;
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
