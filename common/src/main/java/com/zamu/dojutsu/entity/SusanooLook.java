package com.zamu.dojutsu.entity;

import com.zamu.dojutsu.domain.susanoo.SusanooGuardian;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import net.minecraft.nbt.CompoundTag;

/**
 * Como se ve el Susanoo de alguien (DJT-524). Lleva las horas a las que cambio y no su edad, para que quien llega tarde lo vea ya
 * formado.
 *
 * @param rgb      color del hueso y de las llamas, {@code 0xRRGGBB}
 * @param rim      color del borde
 * @param stage    etapa, de 1 a 6
 * @param guardian el que se ve en lugar del esqueleto
 * @param former   el que habia antes de ese, que se va por donde el nuevo llega; {@code NONE} si no lo habia
 * @param born     tick del mundo en el que se encendio
 * @param raised   tick en el que empezo a salir el esqueleto, o {@link #NEVER}
 * @param guarded  tick en el que empezo a salir el guardian, o {@link #NEVER}
 * @param dies     tick en el que se apago, o {@link #NEVER}
 */
public record SusanooLook(int rgb, int rim, int stage, SusanooGuardian guardian, SusanooGuardian former, long born, long raised, long guarded,
        long dies) {

    public static final long NEVER = Long.MIN_VALUE;

    /** Desde que etapa es un esqueleto; antes, solo costillas. */
    public static final int SKELETON = 2;

    /** Uno que empieza en ese tick, directamente en esa etapa. */
    public static SusanooLook starting(int rgb, int rim, int stage, SusanooGuardian guardian, long tick) {
        return new SusanooLook(rgb, rim, stage, guardian, SusanooGuardian.NONE, tick, NEVER, NEVER, NEVER).at(rgb, rim, stage, guardian, tick);
    }

    /** Con el color y la etapa de ahora; si acaba de llegar al esqueleto o al guardian, empieza a salir. */
    public SusanooLook at(int newRgb, int newRim, int newStage, SusanooGuardian newGuardian, long tick) {
        long skeleton = newStage < SKELETON ? NEVER : raised == NEVER ? tick : raised;
        long guard = newGuardian == SusanooGuardian.NONE ? NEVER : guarded == NEVER || newGuardian != guardian ? tick : guarded;
        SusanooGuardian before = newGuardian == guardian ? former : guardian;
        return new SusanooLook(newRgb, newRim, newStage, newGuardian, before, born, skeleton, guard, dies);
    }

    public SusanooLook endingAt(long tick) {
        return new SusanooLook(rgb, rim, stage, guardian, former, born, raised, guarded, tick);
    }

    /** Que parte de las costillas se ha formado. */
    public float grown(long gameTime, float partialTick) {
        return part(born, gameTime, partialTick, SusanooReveal.TICKS);
    }

    /** Que parte del esqueleto se ha formado; 0 si solo tiene costillas. */
    public float skeleton(long gameTime, float partialTick) {
        return part(raised, gameTime, partialTick, SusanooReveal.SKELETON_TICKS);
    }

    /** Que parte del guardian se ha formado; 0 si no lo hay. */
    public float guarded(long gameTime, float partialTick) {
        return part(guarded, gameTime, partialTick, SusanooReveal.SKELETON_TICKS);
    }

    /** Que parte se ha consumido. */
    public float gone(long gameTime, float partialTick) {
        return part(dies, gameTime, partialTick, SusanooReveal.TICKS);
    }

    private static float part(long since, long gameTime, float partialTick, int ticks) {
        return since == NEVER ? 0.0F : Math.clamp((gameTime - since + partialTick) / ticks, 0.0F, 1.0F);
    }

    void write(CompoundTag tag) {
        tag.putInt("susanoo", rgb);
        tag.putInt("susanooRim", rim);
        tag.putInt("stage", stage);
        tag.putByte("guardian", (byte) guardian.ordinal());
        tag.putByte("former", (byte) former.ordinal());
        tag.putLong("born", born);
        tag.putLong("raised", raised);
        tag.putLong("guarded", guarded);
        tag.putLong("dies", dies);
    }

    static SusanooLook read(CompoundTag tag) {
        return new SusanooLook(tag.getInt("susanoo"), tag.getInt("susanooRim"), tag.getInt("stage"), SusanooGuardian.values()[tag.getByte("guardian")],
                SusanooGuardian.values()[tag.getByte("former")], tag.getLong("born"), tag.getLong("raised"), tag.getLong("guarded"), tag.getLong("dies"));
    }
}
