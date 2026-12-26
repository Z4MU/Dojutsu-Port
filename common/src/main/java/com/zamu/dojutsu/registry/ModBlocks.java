package com.zamu.dojutsu.registry;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.platform.PlatformServices;
import com.zamu.dojutsu.platform.Registrar;
import com.zamu.dojutsu.platform.RegistryEntry;
import com.zamu.dojutsu.world.BlackFireBlock;
import com.zamu.dojutsu.world.JutsuIceBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Bloques del mod. Ninguno tiene objeto: no se cogen ni se colocan con la mano. */
public final class ModBlocks {

    private static final Registrar<Block> BLOCKS = PlatformServices.REGISTRAR.create(Registries.BLOCK);

    /** El fuego negro de Hinokagutsuchi (DJT-374). No da luz, pero se dibuja a plena luz para que se vea de noche. */
    public static final RegistryEntry<BlackFireBlock> BLACK_FIRE = BLOCKS.register(DojutsuMod.id("black_fire"),
            () -> new BlackFireBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FIRE)
                    .noLootTable()
                    .lightLevel(state -> 0)
                    .emissiveRendering((state, level, pos) -> true)));

    /** El hielo del abanico de Ice Spear (DJT-414). */
    public static final RegistryEntry<JutsuIceBlock> ICE_SPEAR = jutsuIce("ice_spear");

    /** Se comporta como el hielo compacto, pero se ve a traves de el. */
    private static RegistryEntry<JutsuIceBlock> jutsuIce(String id) {
        return BLOCKS.register(DojutsuMod.id(id), () -> new JutsuIceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.PACKED_ICE)
                .noLootTable()
                .noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)));
    }

    private ModBlocks() {
    }

    /** Confirma el registro. Llamar durante la inicializacion del mod. */
    public static void register() {
        BLOCKS.commit();
    }
}
