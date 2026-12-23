package com.zamu.dojutsu.entity;

/**
 * Como crece un proyectil mientras avanza (F11/DJT-302): la Gran bola de fuego nace a la altura de quien la lanza y
 * acaba al doble. Crecen a la vez el modelo y la hitbox, asi que lo que se ve es lo que golpea. Pura.
 *
 * @param to    por cuanto acaba multiplicado su tamano (1 = no crece)
 * @param ticks cuanto tarda en llegar
 * @param delay {@code growDelay}: a que edad empieza (DJT-310). Creciendo a la vez que se aleja, desde los ojos de quien
 *              lanza el tamano aparente no cambia y el proyectil parece parado
 */
public record ProjectileGrowth(float to, int ticks, int delay) {

    /** No crece: el comportamiento de siempre. */
    public static final ProjectileGrowth NONE = new ProjectileGrowth(1.0F, 1);

    public static final float MAX = 4.0F;

    /** Empieza al acabar de formarse: antes esta junto a la cara de quien lanza, donde crecer taparia la vista. */
    public static final int START_TICKS = 6;

    public ProjectileGrowth(float to, int ticks) {
        this(to, ticks, START_TICKS);
    }

    public ProjectileGrowth {
        if (!(to >= 1.0F && to <= MAX)) {
            throw new IllegalArgumentException("growTo fuera de [1, " + MAX + "]: " + to);
        }
        if (ticks < 1) {
            throw new IllegalArgumentException("growTicks debe ser positivo: " + ticks);
        }
        if (delay < 0) {
            throw new IllegalArgumentException("growDelay no puede ser negativo: " + delay);
        }
    }

    public boolean grows() {
        return to > 1.0F;
    }

    /** Por cuanto va multiplicado a esa edad. */
    public float at(float ageTicks) {
        return 1.0F + (to - 1.0F) * Math.clamp((ageTicks - delay) / ticks, 0.0F, 1.0F);
    }
}
