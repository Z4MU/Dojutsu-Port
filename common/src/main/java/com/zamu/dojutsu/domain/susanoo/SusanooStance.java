package com.zamu.dojutsu.domain.susanoo;

/**
 * La postura del Susanoo (DJT-526): lo que se adapta a quien lo lleva y al sitio en el que esta. Dominio puro, solo para el dibujo.
 * Cada cosa va de 0, nada, a 1, del todo, y se acerca poco a poco a lo que toca, para que nada cambie de golpe.
 *
 * @param crossed brazos cruzados por delante, al agacharse
 * @param tucked  brazos pegados al cuerpo, al nadar y al planear
 * @param left    brazo izquierdo recogido, por una pared
 * @param right   lo mismo, el derecho
 * @param shrunk  encogido bajo un techo, o entre paredes
 * @param riding  subido a la cintura, al montar
 * @param low     con un techo donde no cabe la espada en alto
 */
public record SusanooStance(float crossed, float tucked, float left, float right, float shrunk, float riding, float low) {

    /** Lo mas pequeno que se hace. */
    public static final float SMALLEST = 0.6F;

    /** Que parte de lo que falta se hace en cada tick, y al volver a crecer, que va mas despacio. */
    private static final float PACE = 0.25F;
    private static final float GROW_PACE = 0.12F;
    private static final float CLOSE_ENOUGH = 0.004F;

    /** Por que parte del gesto de agacharse va el cambio del arco al escudo. */
    private static final float BOW_FOLDED = 0.42F;
    private static final float SHIELD_OPEN = 0.88F;

    /** Cuanto encoge algo de esa altura para caber bajo ese techo. */
    public static float shrunkBy(float ceiling, float height) {
        return Math.clamp((1.0F - ceiling / height) / (1.0F - SMALLEST), 0.0F, 1.0F);
    }

    /** Si ese brazo cuelga como siempre. */
    public boolean isResting(boolean isLeft) {
        return crossed == 0.0F && tucked == 0.0F && (isLeft ? left : right) == 0.0F;
    }

    /** Cuanto queda del arma de esa mano: donde no cabe, se desvanece. */
    public float holding(SusanooGuardian guardian, boolean isLeft) {
        return 1.0F - Math.max(tucked, Math.max(shrunk, Math.max(isLeft ? left : right, guardian.isSwordAt(isLeft) ? low : 0.0F)));
    }

    /** Cuanto queda de lo que lleva suelto: se desvanece si un brazo se recoge y, si sube por encima de el, bajo un techo. */
    public float floating(SusanooGuardian guardian) {
        return guardian.hasWeapons() ? Math.min(holding(guardian, true), holding(guardian, false)) : 1.0F - Math.max(tucked, Math.max(left, right));
    }

    /** Cuanto queda del arco: al agacharse se pliega en el puno, y despues se abre el escudo. Nunca se ven los dos a la vez. */
    public float bow() {
        return Math.clamp(1.0F - crossed / BOW_FOLDED, 0.0F, 1.0F);
    }

    /** Cuanto se ha abierto el escudo. */
    public float shield() {
        return Math.clamp((crossed - BOW_FOLDED) / (SHIELD_OPEN - BOW_FOLDED), 0.0F, 1.0F);
    }

    public float size() {
        return 1.0F - (1.0F - SMALLEST) * shrunk;
    }

    /** Un tick mas cerca de {@code goal}. */
    public SusanooStance toward(SusanooStance goal) {
        return new SusanooStance(step(crossed, goal.crossed, PACE), step(tucked, goal.tucked, PACE), step(left, goal.left, PACE),
                step(right, goal.right, PACE), step(shrunk, goal.shrunk, goal.shrunk < shrunk ? GROW_PACE : PACE), step(riding, goal.riding, PACE),
                step(low, goal.low, PACE));
    }

    /** Entre esta y la del tick siguiente. */
    public SusanooStance mix(SusanooStance next, float part) {
        return new SusanooStance(mix(crossed, next.crossed, part), mix(tucked, next.tucked, part), mix(left, next.left, part),
                mix(right, next.right, part), mix(shrunk, next.shrunk, part), mix(riding, next.riding, part), mix(low, next.low, part));
    }

    private static float step(float now, float goal, float pace) {
        return Math.abs(goal - now) < CLOSE_ENOUGH ? goal : now + (goal - now) * pace;
    }

    private static float mix(float from, float to, float part) {
        return from + (to - from) * part;
    }
}
