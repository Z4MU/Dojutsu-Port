package com.zamu.dojutsu.client.screen;

/**
 * Donde caen las cosas del menu Ninja segun lo que mida la ventana (DJT-393). <b>Sin imports de MC-cliente</b>, para poder
 * comprobar todos los tamanos en un test.
 */
final class MenuLayout {

    static final int LEFT = 0;
    static final int CENTER = 1;
    static final int RIGHT = 2;

    private static final int GAP = 4;
    private static final int MARGIN = 4;

    private MenuLayout() {
    }

    /** Ancho de cada uno de los tres botones de una fila: el que se pide, o lo que quepa. */
    static int threeWide(int screenWidth, int wanted) {
        return Math.max(20, Math.min(wanted, (screenWidth - 2 * MARGIN - 2 * GAP) / 3));
    }

    /** Borde izquierdo del boton {@code place} (izquierda, centro o derecha) de esa fila, centrada en la pantalla. */
    static int threeLeft(int screenWidth, int wanted, int place) {
        int each = threeWide(screenWidth, wanted);
        return (screenWidth - 3 * each - 2 * GAP) / 2 + place * (each + GAP);
    }

    /** Cuantas filas caben enteras entre dos alturas; al menos una. */
    static int rowsThatFit(int top, int bottom, int rowHeight) {
        return Math.max(1, (bottom - top) / rowHeight);
    }

    /** Primera fila que se ve, sin pasarse por arriba ni por abajo. */
    static int clampScroll(int scroll, int total, int visible) {
        return Math.max(0, Math.min(scroll, total - visible));
    }
}
