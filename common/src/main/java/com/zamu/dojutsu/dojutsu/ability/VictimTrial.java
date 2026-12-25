package com.zamu.dojutsu.dojutsu.ability;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sufrir uno mismo cada tecnica del ojo, para poder verla jugando solo (DJT-399). Llama a <b>lo mismo</b> que la habilidad
 * cuando acierta, con el jugador de victima y de lanzador: solo se salta el apuntar, el chakra y la espera.
 */
public final class VictimTrial {

    private static final Map<String, Consumer<ServerPlayer>> TRIALS = new LinkedHashMap<>();

    static {
        TRIALS.put("tsukuyomi", p -> TsukuyomiAbility.trap(p.serverLevel(), p, p));
        TRIALS.put("genjutsu", p -> GenjutsuStunAbility.stun(p.serverLevel(), p));
        TRIALS.put("kotoamatsukami", p -> KotoamatsukamiAbility.begin(p.serverLevel(), p, p));
        TRIALS.put("beams_of_light", p -> BeamsOfLightAbility.strike(p.serverLevel(), p, p));
        TRIALS.put("chibaku_tensei", p -> {
            ChibakuAim aim = ChibakuAim.at(p);
            if (aim.hasRoom() && !ChibakuPrison.holds(p)) {
                ChibakuPrison.begin(p, aim);
            }
        });
        // el mismo viaje, pero al sitio donde ya esta: a otra dimension se va lanzando Amenominaka, que tambien arrastra a quien la lanza
        TRIALS.put("amenominaka", p -> AmenominakaAbility.shift(p.serverLevel(), p, p.serverLevel(), p.position()));
    }

    private VictimTrial() {
    }

    public static Iterable<String> names() {
        return TRIALS.keySet();
    }

    /** {@code false} si no existe. */
    public static boolean suffer(ServerPlayer player, String name) {
        Consumer<ServerPlayer> trial = TRIALS.get(name);
        if (trial != null) {
            trial.accept(player);
        }
        return trial != null;
    }
}
