package com.zamu.dojutsu.domain.eye;

/**
 * La llama negra pegada a una victima (DJT-369): cuanto le queda y cuando quema. Sin Minecraft, un tick cada vez.
 *
 * <p>Como {@code sasuke/hit} y {@code hit_run}: 300 ticks, primer golpe a los 10 y luego cada 20, o sea 15 golpes. El
 * datapack hacia 6 por golpe (90 en total); <b>1 es decision del usuario</b>.
 */
public final class BlackFlame {

    public static final int DURATION_TICKS = 300;
    public static final int FIRST_HIT_TICKS = 10;
    public static final int HIT_INTERVAL_TICKS = 20;
    public static final float DAMAGE = 1.0F;

    private int age;
    private int landed = -1;

    /** Pasa un tick. Al acabar, la llama ya esta apagada si {@link #isOut()}. */
    public void tick() {
        age++;
    }

    public boolean isOut() {
        return age >= DURATION_TICKS;
    }

    public int ticksLeft() {
        return Math.max(0, DURATION_TICKS - age);
    }

    /**
     * Si toca quemar. Sigue siendo que si hasta que se diga {@link #landed()}: el juego ignora un golpe pequeno justo
     * despues de otro, y asi se reintenta en vez de perderse. Lo que no entra en su segundo no se acumula.
     */
    public boolean hitDue() {
        return age >= FIRST_HIT_TICKS && hitIndex() > landed;
    }

    /** El golpe de ahora ya ha entrado. */
    public void landed() {
        landed = hitIndex();
    }

    private int hitIndex() {
        return (age - FIRST_HIT_TICKS) / HIT_INTERVAL_TICKS;
    }
}
