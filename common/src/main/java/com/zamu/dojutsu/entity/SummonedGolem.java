package com.zamu.dojutsu.entity;

import net.minecraft.world.entity.LivingEntity;

/** Un golem que invoca un jutsu (F11/DJT-405): sale del suelo y no ataca a quien lo creo. */
public interface SummonedGolem {

    void setCreator(LivingEntity creator);

    /** Empieza a salir del suelo. Es solo el dibujo: la entidad ya esta en su sitio. No se guarda con el mundo. */
    void startRising();
}
