package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Familia ESTRUCTURA (F4/DJT-076): coloca un muro de bloques delante del caster. Piloto:
 * {@code earth_wall} — muro de dirt de 3×4 a 2 bloques, orientado a la mirada horizontal,
 * con semantica {@code setblock ... destroy} (rompe y dropea lo que hubiera, incluida una
 * construccion del jugador — fiel al original; las variantes 5/7 de ancho del datapack se
 * parametrizan con {@code width} al portarlas).
 *
 * <p>Parametros: {@code block} (def. dirt) · {@code width} (impar, def. 3) · {@code height}
 * (def. 4) · {@code forward} (bloques por delante, def. 2) · {@code rise} (F11/DJT-332, sube columna a columna con su
 * modelo y su tamano depende de la afinidad; manda sobre {@code width} y {@code height}; ver {@link RisingStructure}) ·
 * {@code cells} (F11/DJT-401, una forma con techo que sube por capas y no rompe nada; ver {@link CellStructure}).
 */
public final class StructureEffect implements JutsuEffect {

    /** Parametros de la familia (puro y testeable). */
    public record Params(String block, int width, int height, int forward, EffectSfx sfx,
            Optional<RisingStructure> rise, Optional<CellStructure> cells) {

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsString(json, "block", "minecraft:dirt"),
                    GsonHelper.getAsInt(json, "width", 3),
                    GsonHelper.getAsInt(json, "height", 4),
                    GsonHelper.getAsInt(json, "forward", 2),
                    EffectSfx.parse(json), RisingStructure.parse(json), CellStructure.parse(json));
        }
    }

    @Override
    public boolean canApply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        return Params.parse(jutsu.effectParams().getAsJsonObject()).cells().filter(CellStructure::needsTarget)
                .map(cells -> NearestTarget.of(level, caster, cells.targetRange()).isPresent()).orElse(true);
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        // El crujido de la madera al levantarse. Solo tres de las nueve estructuras de madera lo tocaban
        // (four_pillar_house, four_pillar_prison, wood_dome), asi que va declarado por tecnica (F10/DJT-227).
        params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        Block block = blockOf(params.block(), Blocks.DIRT);

        Direction facing = caster.getDirection(); // mirada horizontal (el muro es vertical)
        Direction right = facing.getClockWise();
        BlockPos center = caster.blockPosition().relative(facing, params.forward());
        if (params.rise().isPresent()) {
            params.rise().get().raise(level, jutsu.id(), CasterAffinity.of(level, caster, jutsu).orElse(0), center,
                    facing, block);
            return;
        }
        if (params.cells().isPresent()) {
            CellStructure cells = params.cells().get();
            if (cells.needsTarget()) {
                NearestTarget.of(level, caster, cells.targetRange())
                        .ifPresent(victim -> cells.raiseUnder(level, jutsu.id(), victim, block));
            } else {
                cells.raise(level, jutsu.id(), CellStructure.feetOf(caster).relative(facing, params.forward()), block, null);
            }
            return;
        }
        int half = params.width() / 2;
        for (int w = -half; w <= half; w++) {
            for (int h = 1; h <= params.height(); h++) {
                place(level, center.relative(right, w).above(h), block);
            }
        }
    }

    static Block blockOf(String name, Block fallback) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        return id == null ? fallback : BuiltInRegistries.BLOCK.getOptional(id).orElse(fallback);
    }

    /** {@code setblock ... destroy}: rompe (y dropea) lo que hubiera, como el datapack. */
    static void place(ServerLevel level, BlockPos pos, Block block) {
        if (!level.getBlockState(pos).isAir()) {
            level.destroyBlock(pos, true);
        }
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }
}
