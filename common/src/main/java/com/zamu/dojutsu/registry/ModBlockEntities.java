package com.zamu.dojutsu.registry;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.platform.PlatformServices;
import com.zamu.dojutsu.platform.Registrar;
import com.zamu.dojutsu.platform.RegistryEntry;
import com.zamu.dojutsu.world.JutsuIceBlockEntity;
import com.zamu.dojutsu.world.JutsuSpikesBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Datos que guardan los bloques del mod. */
public final class ModBlockEntities {

    private static final Registrar<BlockEntityType<?>> BLOCK_ENTITIES = PlatformServices.REGISTRAR.create(Registries.BLOCK_ENTITY_TYPE);

    /** El hielo de los jutsus (DJT-414). */
    public static final RegistryEntry<BlockEntityType<JutsuIceBlockEntity>> JUTSU_ICE = BLOCK_ENTITIES.register(DojutsuMod.id("jutsu_ice"),
            () -> BlockEntityType.Builder.of(JutsuIceBlockEntity::new, ModBlocks.ICE_SPEAR.get(), ModBlocks.ICE_ROCK_DOME.get(),
                    ModBlocks.ICE_ROCK_DOME_PLATE.get(), ModBlocks.WOOD_DOME.get(), ModBlocks.GREAT_SPEAR_TREE.get()).build(null));

    /** Aparte, porque es el unico que hay que dibujar a mano (DJT-416). */
    public static final RegistryEntry<BlockEntityType<JutsuSpikesBlockEntity>> JUTSU_SPIKES = BLOCK_ENTITIES.register(DojutsuMod.id("jutsu_spikes"),
            () -> BlockEntityType.Builder.of(JutsuSpikesBlockEntity::new, ModBlocks.FROZEN_WASTE.get()).build(null));

    private ModBlockEntities() {
    }

    /** Confirma el registro. Llamar durante la inicializacion del mod, despues de los bloques. */
    public static void register() {
        BLOCK_ENTITIES.commit();
    }
}
