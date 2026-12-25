package com.zamu.dojutsu.entity;

import net.minecraft.nbt.CompoundTag;

/**
 * Como se ve una burbuja (DJT-501).
 *
 * @param rgb       color {@code 0xRRGGBB}
 * @param rim       lo opaco que es el borde, de 0 a 1
 * @param centre    lo opaco que es el centro
 * @param fadeTicks cuanto tarda en borrarse al final de su vida
 * @param blinks    cuantas veces se atenua antes de irse, en esos mismos ticks
 */
public record ShellLook(int rgb, float rim, float centre, int fadeTicks, int blinks) {

    /** Cuanto se nota a esa edad, de 0 a 1. */
    public float strength(float age, int lifetime) {
        float left = lifetime - age;
        if (left <= 0.0F) {
            return 0.0F;
        }
        if (fadeTicks <= 0 || left >= fadeTicks) {
            return 1.0F;
        }
        float part = left / fadeTicks;
        return blinks == 0 ? part : (float) (0.5D + 0.5D * Math.cos((1.0F - part) * blinks * 2.0D * Math.PI));
    }

    /** Lo opaco que es un punto segun lo de frente que se mire: 1 de cara, 0 de canto. */
    public float alpha(float facing) {
        float edge = 1.0F - Math.min(1.0F, Math.abs(facing));
        return centre + (rim - centre) * edge * edge;
    }

    void write(CompoundTag tag) {
        tag.putInt("shell", rgb);
        tag.putFloat("rim", rim);
        tag.putFloat("centre", centre);
        tag.putInt("fade", fadeTicks);
        tag.putInt("blinks", blinks);
    }

    static ShellLook read(CompoundTag tag) {
        return new ShellLook(tag.getInt("shell"), tag.getFloat("rim"), tag.getFloat("centre"), tag.getInt("fade"), tag.getInt("blinks"));
    }
}
