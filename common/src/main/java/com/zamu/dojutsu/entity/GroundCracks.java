package com.zamu.dojutsu.entity;

import java.util.ArrayList;
import java.util.List;

/** Las grietas que se dibujan en el suelo bajo Chibaku Tensei (DJT-507): rayas quebradas que salen del centro. No tocan el terreno. */
public final class GroundCracks {

    private static final int ARMS = 9;
    /** Tramos cortos, para que sigan los escalones del terreno. */
    private static final float STEP = 0.5F;

    /** Un tramo: de donde a donde, lo ancho que es al empezar y al acabar, y a que parte del recorrido esta. */
    public record Piece(float x0, float z0, float x1, float z1, float wide0, float wide1, float part) {
    }

    private GroundCracks() {
    }

    public static List<Piece> of(int seed, float radius) {
        List<Piece> pieces = new ArrayList<>();
        for (int arm = 0; arm < ARMS; arm++) {
            double angle = Math.PI * 2.0D * arm / ARMS + (RockSwarm.noise(seed, arm, 20) - 0.5D) * 0.5D;
            float reach = radius * (0.65F + 0.35F * RockSwarm.noise(seed, arm, 21));
            crawl(pieces, seed, arm, 0.0F, 0.0F, angle, 0.0F, reach, reach, 0.22F);
        }
        return pieces;
    }

    private static void crawl(List<Piece> pieces, int seed, int arm, float x, float z, double angle, float from, float to, float reach, float wide) {
        boolean main = from == 0.0F;
        int step = 0;
        for (float at = from; at < to; at += STEP, step++) {
            if (step % 3 == 0) {
                angle += (RockSwarm.noise(seed, arm * 31 + step, main ? 22 : 23) - 0.5D) * 1.1D;
            }
            float nx = x + (float) Math.cos(angle) * STEP;
            float nz = z + (float) Math.sin(angle) * STEP;
            pieces.add(new Piece(x, z, nx, nz, wide * (1.0F - at / to), wide * Math.max(0.0F, 1.0F - (at + STEP) / to), at / reach));
            if (main && step == 4 + arm % 3) {
                crawl(pieces, seed, arm + 50, nx, nz, angle + (arm % 2 == 0 ? 0.8D : -0.8D), at, Math.min(to, at + reach * 0.35F), reach, wide * 0.5F);
            }
            x = nx;
            z = nz;
        }
    }
}
