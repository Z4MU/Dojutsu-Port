package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import java.util.Optional;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que ocupa a la vista un proyectil (F11/DJT-412): solo hiere a quien toca, asi que hay que apuntar. Se aparta del datapack, que
 * heria a todo lo que tuviera a cinco bloques, a peticion del usuario. Pura.
 *
 * <p>{@code "touch"}, en vez de {@code damageRadius}: {@code radius} (medio ancho del dibujo) · {@code ahead} y {@code behind} (lo que
 * sobresale de su centro hacia delante y hacia atras; def. el radio) · {@code height} (para lo que sale del suelo: lo que mide de alto) ·
 * {@code margin} (def. 0.3, lo que se perdona) · {@code burstRadius} (con {@code damageOnce}, a quien hiere al abrirse, alrededor de
 * donde golpea) · {@code keepsPath} (sigue hiriendo donde ya ha pasado; def. false) · {@code oncePerVictim} (DJT-413, un solo golpe a cada
 * uno, por mucho que tarde en pasar; def. false: uno cada medio segundo) · {@code nearDamage} y {@code nearWithin} (DJT-413, el dano a quien
 * esta a menos de esos bloques de donde se lanzo; def. el mismo). Entre un tick y el siguiente no puede avanzar mas de lo que mide.
 */
public record TouchShape(double radius, double ahead, double behind, double height, double margin, double burstRadius, boolean keepsPath,
        boolean oncePerVictim, float nearDamage, double nearWithin) {

    private static final double SAMPLE = 0.25D;

    /**
     * Un sitio por el que ha pasado.
     *
     * @param at    el centro, o los pies si sale del suelo
     * @param size  que parte de su tamano final tenia alli
     * @param flown lo que llevaba recorrido: su cola no empieza detras de quien lanza
     */
    public record Step(Vec3 at, Vec3 way, double size, double flown) {
    }

    static Optional<TouchShape> parse(JsonObject params) {
        if (!params.has("touch")) {
            return Optional.empty();
        }
        JsonObject json = GsonHelper.getAsJsonObject(params, "touch");
        double radius = GsonHelper.getAsDouble(json, "radius");
        return Optional.of(new TouchShape(radius, GsonHelper.getAsDouble(json, "ahead", radius), GsonHelper.getAsDouble(json, "behind", radius),
                GsonHelper.getAsDouble(json, "height", 0.0D), GsonHelper.getAsDouble(json, "margin", 0.3D),
                GsonHelper.getAsDouble(json, "burstRadius", 0.0D), GsonHelper.getAsBoolean(json, "keepsPath", false),
                GsonHelper.getAsBoolean(json, "oncePerVictim", false),
                GsonHelper.getAsFloat(json, "nearDamage", 0.0F), GsonHelper.getAsDouble(json, "nearWithin", 0.0D)));
    }

    /** El margen crece con el dibujo: recien salido, tocaria a quien esta al lado de quien lanza. */
    boolean touches(Step step, AABB target) {
        double reach = (radius + margin) * step.size();
        Vec3 at = step.at();
        if (height > 0.0D && (target.maxY < at.y - margin || target.minY > at.y + height * step.size() + margin)) {
            return false;
        }
        double tail = -Math.min(Math.max(0.0D, behind - radius) * step.size(), step.flown());
        double nose = Math.max(tail, (ahead - radius) * step.size());
        int samples = (int) Math.ceil((nose - tail) / SAMPLE);
        for (int i = 0; i <= samples; i++) {
            Vec3 point = at.add(step.way().scale(samples == 0 ? nose : tail + (nose - tail) * i / samples));
            Vec3 gap = closest(target, point).subtract(point);
            if ((height > 0.0D ? gap.horizontalDistanceSqr() : gap.lengthSqr()) <= reach * reach) {
                return true;
            }
        }
        return false;
    }

    /** El dano a quien esta a esa distancia de donde se lanzo. */
    float damageAt(double distance, float damage) {
        return distance < nearWithin ? nearDamage : damage;
    }

    boolean bursts(Vec3 at, AABB target) {
        double reach = burstRadius + margin;
        return burstRadius > 0.0D && closest(target, at).distanceToSqr(at) <= reach * reach;
    }

    /** Hasta donde llega desde su centro, como mucho. */
    double span() {
        return Math.max(radius, Math.max(ahead, behind)) + height + 1.0D;
    }

    /** Desde donde se mira si hay un muro por medio. */
    Vec3 heart(Step step) {
        return step.at().add(0.0D, height * step.size() * 0.5D, 0.0D);
    }

    /** Quien esta detras o justo al lado de quien lanza no cuenta. */
    static boolean isAhead(Vec3 shooter, Vec3 way, AABB target) {
        return target.getCenter().subtract(shooter).dot(way) > 0.0D;
    }

    static Vec3 closest(AABB box, Vec3 to) {
        return new Vec3(Math.clamp(to.x, box.minX, box.maxX), Math.clamp(to.y, box.minY, box.maxY), Math.clamp(to.z, box.minZ, box.maxZ));
    }
}
