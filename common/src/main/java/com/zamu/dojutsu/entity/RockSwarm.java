package com.zamu.dojutsu.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/**
 * Las rocas sueltas de Chibaku Tensei (DJT-507): van todas en un solo dibujo, y cada cliente calcula donde esta cada una. Son
 * decorado: ni chocan, ni caen al suelo, ni quitan bloques.
 *
 * @param rises  suben del suelo a la bola; si no, salen de la bola y caen
 * @param count  cuantas
 * @param radius desde donde salen del suelo, o el radio de la bola que revienta
 * @param height cuanto suben, o cuanto pueden caer
 * @param ticks  cuanto dura el vuelo de todas
 */
public record RockSwarm(boolean rises, int count, float radius, float height, int ticks) {

    /** Que parte del tiempo pasa entre que sale la primera y la ultima. */
    private static final float SPREAD = 0.55F;
    private static final float GRAVITY = 0.045F;

    /** Donde esta una roca, respecto del dibujo, y su tamano en bloques. */
    public record Rock(Vec3 at, float size, float turn, int shape) {
    }

    /** {@code null} si aun no ha salido o ya ha llegado. */
    public Rock rock(int index, int seed, float age) {
        double angle = Math.PI * 2.0D * index / count + noise(seed, index, 0) * 0.6D;
        int shape = (int) (noise(seed, index, 1) * 3.0F) % 3;
        float turn = noise(seed, index, 2) * 360.0F;
        return rises ? rising(index, seed, age, angle, shape, turn) : bursting(index, seed, age, angle, shape, turn);
    }

    private Rock rising(int index, int seed, float age, double angle, int shape, float turn) {
        float flight = ticks * (1.0F - SPREAD);
        float part = (age - noise(seed, index, 3) * ticks * SPREAD) / flight;
        if (part <= 0.0F || part >= 1.0F) {
            return null;
        }
        float up = part * part * (3.0F - 2.0F * part);
        double from = radius * Math.sqrt(0.08D + 0.92D * noise(seed, index, 4));
        double out = from + (Math.min(from, 2.4D) - from) * up;
        float size = (0.55F + 1.0F * noise(seed, index, 5)) * Math.min(1.0F, part * 6.0F);
        return new Rock(new Vec3(Math.cos(angle) * out, height * up, Math.sin(angle) * out), size, turn + age * 4.0F, shape);
    }

    private Rock bursting(int index, int seed, float age, double angle, int shape, float turn) {
        if (age >= ticks) {
            return null;
        }
        double rise = noise(seed, index, 3) * 2.0D - 1.0D;
        double flat = Math.sqrt(1.0D - rise * rise);
        double out = radius * 0.8D + (0.12D + 0.2D * noise(seed, index, 4)) * age;
        double y = rise * radius * 0.8D + (0.10D * rise + 0.12D) * age - GRAVITY / 2.0D * age * age;
        if (y < -height) {
            return null; // ya esta en el suelo
        }
        float size = (1.1F + 1.3F * noise(seed, index, 5)) * Math.min(1.0F, (ticks - age) / 8.0F);
        return new Rock(new Vec3(Math.cos(angle) * flat * out, y, Math.sin(angle) * flat * out), size, turn + age * 9.0F, shape);
    }

    /** Un numero de 0 a 1 que depende solo de la roca: asi todos ven lo mismo. */
    static float noise(int seed, int index, int salt) {
        int n = seed * 374761393 + index * 668265263 + salt * 1274126177;
        n = (n ^ (n >>> 13)) * 1103515245;
        return ((n ^ (n >>> 16)) & 0xFFFF) / 65536.0F;
    }

    void write(CompoundTag tag) {
        tag.putBoolean("rocksRise", rises);
        tag.putInt("rocks", count);
        tag.putFloat("rockRadius", radius);
        tag.putFloat("rockHeight", height);
        tag.putInt("rockTicks", ticks);
    }

    static RockSwarm read(CompoundTag tag) {
        return new RockSwarm(tag.getBoolean("rocksRise"), tag.getInt("rocks"), tag.getFloat("rockRadius"), tag.getFloat("rockHeight"),
                tag.getInt("rockTicks"));
    }
}
