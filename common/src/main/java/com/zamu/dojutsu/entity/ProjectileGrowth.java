package com.zamu.dojutsu.entity;

/**
 * Como crece un proyectil mientras avanza (F11/DJT-302): la Gran bola de fuego nace a la altura de quien la lanza y
 * acaba al doble. Crecen a la vez el modelo y la hitbox, asi que lo que se ve es lo que golpea. Pura.
 *
 * @param to    por cuanto acaba multiplicado su tamano (1 = no crece)
 * @param ticks cuanto tarda en llegar
 */
public record ProjectileGrowth(float to, int ticks) {

    /** No crece: el comportamiento de siempre. */
    public static final ProjectileGrowth NONE = new ProjectileGrowth(1.0F, 1);

    public static final float MAX = 4.0F;

    /** Empieza al acabar de formarse: antes esta junto a la cara de quien lanza, donde crecer taparia la vista. */
    static final float START_TICKS = 6.0F;

    public ProjectileGrowth {
        if (!(to >= 1.0F && to <= MAX)) {
            throw new IllegalArgumentException("growTo fuera de [1, " + MAX + "]: " + to);
        }
        if (ticks < 1) {
            throw new IllegalArgumentException("growTicks debe ser positivo: " + ticks);
        }
    }

    public boolean grows() {
        return to > 1.0F;
    }

    /** Por cuanto va multiplicado a esa edad. */
    public float at(float ageTicks) {
        return 1.0F + (to - 1.0F) * Math.clamp((ageTicks - START_TICKS) / ticks, 0.0F, 1.0F);
    }
}
