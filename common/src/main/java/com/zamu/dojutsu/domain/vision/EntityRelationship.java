package com.zamu.dojutsu.domain.vision;

/**
 * Relacion de una entidad con el observador para la <b>chakra vision</b> {@code [S25]} (DJT-125): el color con
 * el que el ojo la resalta. Son las cuatro categorias del datapack ({@code tags/entity_types/chakra_highlights/
 * *.json}), traducidas a una decision de dominio.
 *
 * <p>Dominio puro. El contorno lo dibuja Minecraft, no un renderer propio ni particulas por tick (RB-3), y solo en la
 * pantalla de quien lleva el ojo (DJT-516).
 */
public enum EntityRelationship {

    /** Aliados util(es): aldeanos, lobos, golems… El datapack los pinta de naranja. */
    SPECIAL(0xFF9933),
    /** Pasivos inofensivos: gallinas, vacas, ovejas… Verde. */
    FRIENDLY(0x4DFF21),
    /** Neutrales (atacan si se les provoca): endermen, aranas, pandas… Amarillo. */
    NEUTRAL(0xFFFF4D),
    /** Hostiles: zombis, esqueletos, creepers… Rojo. */
    HOSTILE(0xFF0000);

    private final int rgb;

    EntityRelationship(int rgb) {
        this.rgb = rgb;
    }

    /** El color de su contorno: el del {@code particle dust} del datapack. */
    public int rgb() {
        return rgb;
    }
}
