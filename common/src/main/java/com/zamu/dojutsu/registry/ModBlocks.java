package com.zamu.dojutsu.registry;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.platform.PlatformServices;
import com.zamu.dojutsu.platform.Registrar;
import com.zamu.dojutsu.platform.RegistryEntry;
import com.zamu.dojutsu.world.BlackFireBlock;
import com.zamu.dojutsu.world.JutsuIceBlock;
import com.zamu.dojutsu.world.JutsuSpikesBlock;
import com.zamu.dojutsu.world.JutsuWoodBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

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

    /** La cupula de Ice Rock Dome (DJT-415): el armazon, que aguanta como el hielo compacto, y las placas, como el cristal. */
    public static final RegistryEntry<JutsuIceBlock> ICE_ROCK_DOME = jutsuIce("ice_rock_dome");
    public static final RegistryEntry<JutsuIceBlock> ICE_ROCK_DOME_PLATE = BLOCKS.register(DojutsuMod.id("ice_rock_dome_plate"),
            () -> new JutsuIceBlock(iceLike(Blocks.GLASS)));

    /** Los picos de Frozen Waste (DJT-416). */
    public static final RegistryEntry<JutsuSpikesBlock> FROZEN_WASTE = BLOCKS.register(DojutsuMod.id("frozen_waste"),
            () -> new JutsuSpikesBlock(iceLike(Blocks.PACKED_ICE)));

    /** La cupula de Wood Dome (DJT-431). */
    public static final RegistryEntry<JutsuWoodBlock> WOOD_DOME = jutsuWood("wood_dome");

    /** Las raices trenzadas de Great Spear Tree (DJT-432). */
    public static final RegistryEntry<JutsuWoodBlock> GREAT_SPEAR_TREE = jutsuWood("great_spear_tree");

    /** Aguanta como el roble. No se copian sus propiedades: con ellas la lava le prenderia fuego. */
    private static RegistryEntry<JutsuWoodBlock> jutsuWood(String id) {
        return BLOCKS.register(DojutsuMod.id(id), () -> new JutsuWoodBlock(seeThrough(
                BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD))));
    }

    private static RegistryEntry<JutsuIceBlock> jutsuIce(String id) {
        return BLOCKS.register(DojutsuMod.id(id), () -> new JutsuIceBlock(iceLike(Blocks.PACKED_ICE)));
    }

    /** Se comporta como otro bloque, pero se ve a traves de el y no suelta nada. */
    private static BlockBehaviour.Properties iceLike(Block like) {
        return seeThrough(BlockBehaviour.Properties.ofFullCopy(like));
    }

    private static BlockBehaviour.Properties seeThrough(BlockBehaviour.Properties like) {
        return like.noLootTable()
                .noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    private ModBlocks() {
    }

    /** Confirma el registro. Llamar durante la inicializacion del mod. */
    public static void register() {
        BLOCKS.commit();
    }
}
