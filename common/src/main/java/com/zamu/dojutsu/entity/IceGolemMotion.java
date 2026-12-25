package com.zamu.dojutsu.entity;

/** Los movimientos propios del golem de hielo (F11/DJT-410). Aparte de la entidad y del dibujo para poder probarlos sin Minecraft. */
public final class IceGolemMotion {

    /** Lo que tarda el brazo en subir y volver al tirar. */
    public static final int THROW_TICKS = 10;
    /** Lo que tarda en desaparecer una vez roto. */
    public static final int SHATTER_TICKS = 16;
    /** El brazo en alto, en radianes: casi vertical, algo por detras. */
    public static final float ARM_UP = 2.8F;

    private static final float RISE = 0.2F;
    private static final float GRAVITY = 0.35F;
    private static final int MELT_TICKS = 5;

    /** Lo que se ha movido una placa, en pixeles de modelo (y hacia abajo), lo girada que esta y su tamano. */
    public record Fall(float x, float y, float z, float turn, float size) {
    }

    private IceGolemMotion() {
    }

    /**
     * Cuanto esta levantado el brazo, de 0 a 1. La bola sale en el tick 0, asi que sube deprisa y baja despacio.
     *
     * @param ticks desde que tiro
     */
    public static float raise(float ticks) {
        float part = ticks / THROW_TICKS;
        if (part <= 0.0F || part >= 1.0F) {
            return 0.0F;
        }
        float raised = part < RISE ? part / RISE : (1.0F - part) / (1.0F - RISE);
        return raised * raised * (3.0F - 2.0F * raised);
    }

    /**
     * Cada placa salta hacia un lado y cae hasta el suelo, donde se queda y mengua.
     *
     * @param ground pixeles que tiene por debajo
     */
    public static Fall fall(int order, float ticks, float ground) {
        double way = order * 2.4D; // el angulo aureo: se reparten en todas direcciones
        float push = 0.5F + order % 5 * 0.2F;
        float lift = 0.6F + order % 3 * 0.5F;
        float floor = Math.max(0.0F, ground - 1.0F);
        float landing = (lift + (float) Math.sqrt(lift * lift + 2.0F * GRAVITY * floor)) / GRAVITY;
        float air = Math.min(Math.max(ticks, 0.0F), landing);
        float y = Math.min(floor, GRAVITY * air * air / 2.0F - lift * air);
        float size = Math.min(1.0F, Math.max(0.0F, (SHATTER_TICKS - ticks) / MELT_TICKS));
        return new Fall((float) Math.cos(way) * push * air, y, (float) Math.sin(way) * push * air, air * (order % 2 == 0 ? 0.12F : -0.12F), size);
    }
}
