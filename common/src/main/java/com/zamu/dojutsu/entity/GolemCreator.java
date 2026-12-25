package com.zamu.dojutsu.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/** Quien creo un golem (F11/DJT-335). Se guarda con el. */
final class GolemCreator {

    private static final String KEY = "Creator";

    private UUID id; // null: uno puesto con /summon, salvaje

    void set(LivingEntity creator) {
        id = creator.getUUID();
    }

    boolean is(LivingEntity other) {
        return id != null && other != null && id.equals(other.getUUID());
    }

    void save(CompoundTag tag) {
        if (id != null) {
            tag.putUUID(KEY, id);
        }
    }

    void load(CompoundTag tag) {
        id = tag.hasUUID(KEY) ? tag.getUUID(KEY) : null;
    }
}
