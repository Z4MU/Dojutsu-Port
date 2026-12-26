package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zamu.dojutsu.DojutsuMod;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Un Susanoo guardado como malla (DJT-529): tiene cajas giradas en varios ejes, y los modelos de Minecraft no las admiten. Lo saca del
 * {@code .bbmodel} {@code tools/modelos/susanoo_malla.py}, ya en bloques desde los pies y con sus colores. <b>Solo cliente.</b>
 *
 * @param top lo mas alto que llega, con las armas y las llamas
 */
record SusanooModel(Map<String, Part> parts, Vector4f shoulders, float top) {

    /** La misma para todos, con el cuerpo y las llamas: cambiar de textura entre pieza y pieza cuesta mas que sus cubos (DJT-530). */
    static final ResourceLocation TEXTURE = DojutsuMod.id("textures/susanoo/guardians.png");

    /** El cuerpo sin los brazos ni las llamas. */
    static final String BODY = "cuerpo";
    /** Con los brazos, que los mece el sombreador. */
    static final String WHOLE = "entero";
    private static final String FLAMES = "llamas";
    /** Lo que se anade al nombre del arma para sus dos modos; de brazos quietos, el arco. */
    static final String BOW = "_arco";
    static final String SHIELD = "_escudo";
    /** Lo que lleva suelto, sin sujetar a un brazo. */
    static final String FLOATING = "flotante";

    private static final int CORNERS = 4;
    private static final int NUMBERS = 6;

    /**
     * @param pivot   por donde se dobla
     * @param corners de cada esquina, donde esta, su sitio en la textura y cuanto se nota; cuatro por cara
     */
    record Part(Vector3f pivot, float[] corners) {

        void paint(VertexConsumer target) {
            for (int i = 0; i < corners.length; i += NUMBERS) {
                target.addVertex(corners[i], corners[i + 1], corners[i + 2]).setColor(255, 255, 255, Math.round(255.0F * corners[i + 5]))
                        .setUv(corners[i + 3], corners[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
            }
        }
    }

    static SusanooModel load(ResourceManager resources, String name) {
        try (DataInputStream in = new DataInputStream(resources.open(DojutsuMod.id("susanoo/" + name + ".mesh")))) {
            Map<String, Part> parts = new HashMap<>();
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                String part = in.readUTF();
                Vector3f pivot = new Vector3f(in.readFloat(), in.readFloat(), in.readFloat());
                float[] corners = new float[in.readInt() * CORNERS * NUMBERS];
                for (int j = 0; j < corners.length; j++) {
                    corners[j] = in.readFloat();
                }
                parts.put(part, new Part(pivot, corners));
            }
            return new SusanooModel(parts, shoulders(parts), top(parts));
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede leer el Susanoo " + name, e);
        }
    }

    private static float top(Map<String, Part> parts) {
        float top = 0.0F;
        for (Part part : parts.values()) {
            for (int i = 1; i < part.corners.length; i += NUMBERS) {
                top = Math.max(top, part.corners[i]);
            }
        }
        return top;
    }

    /** La y, z de los hombros de arriba y la de los de abajo. */
    private static Vector4f shoulders(Map<String, Part> parts) {
        Vector3f high = parts.get("brazo_sup_izq").pivot;
        Part low = parts.getOrDefault("brazo_inf_izq", parts.get("brazo_inf_der"));
        return low == null ? new Vector4f(high.y, high.z, 0.0F, 0.0F) : new Vector4f(high.y, high.z, low.pivot.y, low.pivot.z);
    }

    void paint(String name, SusanooBuffers target) {
        if (!name.equals(WHOLE)) {
            part(name).paint(target.getBuffer(null));
            return;
        }
        parts.forEach((each, part) -> {
            if (!each.equals(FLAMES) && !each.endsWith(SHIELD)) {
                float side = each.equals(BODY) || each.equals(FLOATING) ? 0.0F : each.contains("_izq") ? 1.0F : -1.0F;
                part.paint(target.ofArm(each.contains("_inf_") ? side / 2.0F : side).getBuffer(null));
            }
        });
    }

    /** {@code null} si es {@link #WHOLE} o si no lo tiene. */
    Part part(String name) {
        return parts.get(name);
    }
}
