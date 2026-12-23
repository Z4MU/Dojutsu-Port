package com.zamu.dojutsu.entity;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * Sobre que eje gira el modelo de un proyectil (F11/DJT-312). Por defecto, sobre el de vuelo, como una bala; con
 * {@code "axis": "y"}, tumbado, como un shuriken. Se declara en {@code effectParams.animation}, junto a {@code spin}, que
 * en un disco es horario visto desde arriba si es negativo. Pura.
 *
 * @param disc si gira tumbado
 * @param tilt {@code tilt}: grados que levanta el borde de delante, para que quien lanza vea la cara de arriba. No gira
 */
public record ProjectileSpin(boolean disc, float tilt) {

    public static final ProjectileSpin DEFAULT = new ProjectileSpin(false, 0.0F);

    public static ProjectileSpin parse(JsonObject effectParams) {
        JsonObject json = GsonHelper.getAsJsonObject(effectParams, "animation", new JsonObject());
        String axis = GsonHelper.getAsString(json, "axis", "z");
        if (!axis.equals("z") && !axis.equals("y")) {
            throw new IllegalArgumentException("axis debe ser z o y: " + axis);
        }
        return new ProjectileSpin(axis.equals("y"), GsonHelper.getAsFloat(json, "tilt", 0.0F));
    }
}
