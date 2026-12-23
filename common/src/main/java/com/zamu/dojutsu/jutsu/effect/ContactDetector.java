package com.zamu.dojutsu.jutsu.effect;

import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Decide <b>cuando</b> un golpe que se descarga por contacto ha chocado con alguien (F11/DJT-300).
 *
 * <p>Esta aparte de {@link StrikeImpact}, que decide <b>que pasa</b>, a proposito. Minecraft tiene desde la 1.21.11 una
 * embestida propia, la de las lanzas (componente {@code kinetic_weapon}), que hace dano segun la velocidad relativa. Al
 * llevar el mod a una version que la tenga, bastara con otra implementacion de esta interfaz que escuche a vanilla; el
 * dano, el empuje y los efectos no cambian.
 */
interface ContactDetector {

    /**
     * Un choque.
     *
     * @param closingSpeed velocidad a la que se acercaban, en bloques por tick
     */
    record Contact(LivingEntity target, double closingSpeed) {
    }

    /** Se llama cada tick mientras el golpe esta armado. */
    Optional<Contact> poll(ServerPlayer attacker);
}
