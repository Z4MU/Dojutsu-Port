package com.zamu.dojutsu.entity;

import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import net.minecraft.nbt.CompoundTag;

/**
 * Como se ve el Susanoo de alguien (DJT-524). Lleva la hora a la que se encendio y no su edad, para que quien llega tarde lo vea
 * ya formado.
 *
 * @param rgb  color del hueso y de las llamas, {@code 0xRRGGBB}
 * @param rim  color del borde
 * @param born tick del mundo en el que se encendio
 * @param dies tick del mundo en el que se apago, o {@link #ALIVE}
 */
public record SusanooLook(int rgb, int rim, long born, long dies) {

    public static final long ALIVE = -1L;

    public SusanooLook coloured(int newRgb, int newRim) {
        return new SusanooLook(newRgb, newRim, born, dies);
    }

    public SusanooLook endingAt(long tick) {
        return new SusanooLook(rgb, rim, born, tick);
    }

    /** Que parte se ha formado. */
    public float grown(long gameTime, float partialTick) {
        return part(gameTime - born + partialTick);
    }

    /** Que parte se ha consumido. */
    public float gone(long gameTime, float partialTick) {
        return dies == ALIVE ? 0.0F : part(gameTime - dies + partialTick);
    }

    private static float part(float ticks) {
        return Math.clamp(ticks / SusanooReveal.TICKS, 0.0F, 1.0F);
    }

    void write(CompoundTag tag) {
        tag.putInt("susanoo", rgb);
        tag.putInt("susanooRim", rim);
        tag.putLong("born", born);
        tag.putLong("dies", dies);
    }

    static SusanooLook read(CompoundTag tag) {
        return new SusanooLook(tag.getInt("susanoo"), tag.getInt("susanooRim"), tag.getLong("born"), tag.getLong("dies"));
    }
}
