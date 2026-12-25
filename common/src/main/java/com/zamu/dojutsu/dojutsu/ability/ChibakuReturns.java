package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.DojutsuMod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * De donde salio cada encerrado en Chibaku Tensei (DJT-508), guardado con el mundo. Solo hace falta si el juego se cae de golpe, o si
 * se descarga el trozo de mundo de una criatura: al volver, se la deja en el suelo y no en el aire.
 */
final class ChibakuReturns extends SavedData {

    private static final String FILE_ID = DojutsuMod.MOD_ID + "_chibaku_returns";

    record Place(String dimension, Vec3 at) {
    }

    private final Map<UUID, Place> places = new HashMap<>();

    static ChibakuReturns of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ChibakuReturns::new, ChibakuReturns::load, null), FILE_ID);
    }

    void put(UUID id, Place place) {
        places.put(id, place);
        setDirty();
    }

    Place get(UUID id) {
        return places.get(id);
    }

    void remove(UUID id) {
        if (places.remove(id) != null) {
            setDirty();
        }
    }

    boolean isEmpty() {
        return places.isEmpty();
    }

    static ChibakuReturns load(CompoundTag tag, HolderLookup.Provider registries) {
        ChibakuReturns returns = new ChibakuReturns();
        for (Tag entry : tag.getList("places", Tag.TAG_COMPOUND)) {
            CompoundTag place = (CompoundTag) entry;
            returns.places.put(place.getUUID("id"),
                    new Place(place.getString("dimension"), new Vec3(place.getDouble("x"), place.getDouble("y"), place.getDouble("z"))));
        }
        return returns;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        places.forEach((id, place) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putString("dimension", place.dimension());
            entry.putDouble("x", place.at().x);
            entry.putDouble("y", place.at().y);
            entry.putDouble("z", place.at().z);
            list.add(entry);
        });
        tag.put("places", list);
        return tag;
    }
}
