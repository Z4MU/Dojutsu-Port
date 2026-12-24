package com.zamu.dojutsu.domain.fire;

/**
 * De que color arde una criatura (DJT-376). Manda el ultimo fuego que la toco; si toca los dos a la vez, el negro.
 *
 * <p>Minecraft no dice quien prende a nadie, solo cuanto le queda. Ese tiempo baja solo; si entre dos ticks ha subido y no
 * ha sido el fuego negro, la ha vuelto a prender otra cosa.
 */
public final class BlackBurn {

    private boolean black;
    private boolean touched;
    private int left;

    /** La toca el fuego negro. */
    public void touch() {
        black = true;
        touched = true;
    }

    /** Al empezar el tick de la criatura, con lo que le queda de arder. */
    public void before(int fireTicks) {
        if (fireTicks <= 0 || !touched && fireTicks > left) {
            black = false;
        }
        touched = false;
        left = fireTicks;
    }

    /** Al acabarlo: por el medio el juego ya le ha quitado un tick, la ha apagado o la ha prendido la lava. */
    public void after(int fireTicks) {
        before(fireTicks);
    }

    /** Vuelve de lo guardado: el tiempo que traiga no cuenta como fuego nuevo. */
    public void restore(int fireTicks) {
        black = fireTicks > 0;
        touched = false;
        left = fireTicks;
    }

    /**
     * El color que pinta un cliente. Minecraft ensena alli las llamas en cuanto se roza un fuego, casi medio segundo antes de
     * que el servidor prenda a nadie: mientras lo toca decide lo que esta tocando, y si no, lo que diga el servidor.
     */
    public static boolean seen(boolean touchingFire, boolean touchingBlack, boolean fromServer) {
        return touchingFire ? touchingBlack : fromServer;
    }

    public boolean isBlack() {
        return black;
    }
}
