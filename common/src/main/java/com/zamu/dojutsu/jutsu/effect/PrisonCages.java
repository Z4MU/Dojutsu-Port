package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Las jaulas con tiempo de una dimension y lo que habia debajo de cada una (F11/DJT-306).
 *
 * <p>Se guarda con el mundo: si se cierra con una jaula en pie, sus paredes son irrompibles y sin esto se quedarian para
 * siempre. Al volver a abrirlo sigue contando lo que le faltaba.
 */
public final class PrisonCages extends SavedData {

    private static final String FILE_ID = DojutsuMod.MOD_ID + "_prison_cages";

    /** Si al caducar su trozo de mundo no esta cargado, cada cuanto se vuelve a mirar. */
    private static final int RETRY_TICKS = 100;

    /** Un bloque puesto por la jaula y el que habia antes. */
    private record Cell(BlockState placed, BlockState original) {
    }

    private record Cage(long expiresAt, Map<BlockPos, Cell> cells) {
    }

    private final List<Cage> cages = new ArrayList<>();

    static PrisonCages of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(PrisonCages::new, PrisonCages::load, null), FILE_ID);
    }

    /** Al arrancar: vuelve a poner en hora las jaulas que se quedaron en pie. */
    public static void resume(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            PrisonCages book = of(level);
            for (Cage cage : book.cages) {
                book.schedule(level, cage, cage.expiresAt() - level.getGameTime());
            }
        }
    }

    /** Levanta una jaula, anotando lo que tapa. */
    void raise(ServerLevel level, Map<BlockPos, BlockState> box, int durationTicks) {
        Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        box.forEach((pos, placed) -> {
            // Si ahi ya hay otra jaula, lo que hay que devolver es lo de antes de ella, no su pared.
            Optional<BlockState> inherited = takeOver(level, pos);
            if (inherited.isPresent() || PrisonEffect.isReplaceable(level, pos)) {
                cells.put(pos.immutable(), new Cell(placed, inherited.orElseGet(() -> level.getBlockState(pos))));
                level.setBlock(pos, placed, PrisonEffect.QUIET);
            }
        });
        Cage cage = new Cage(level.getGameTime() + durationTicks, cells);
        cages.add(cage);
        setDirty();
        schedule(level, cage, durationTicks);
    }

    private Optional<BlockState> takeOver(ServerLevel level, BlockPos pos) {
        for (Cage cage : cages) {
            Cell cell = cage.cells().get(pos);
            if (cell != null && level.getBlockState(pos).is(cell.placed().getBlock())) {
                cage.cells().remove(pos);
                return Optional.of(cell.original());
            }
        }
        return Optional.empty();
    }

    private void schedule(ServerLevel level, Cage cage, long delay) {
        ServerTickDispatcher.get().scheduler().schedule(Math.max(1L, delay), () -> lower(level, cage));
    }

    private void lower(ServerLevel level, Cage cage) {
        if (!level.getServer().isRunning() || !cages.contains(cage)) {
            return; // tarea de una partida ya cerrada
        }
        if (!cage.cells().keySet().stream().allMatch(level::isLoaded)) {
            schedule(level, cage, RETRY_TICKS);
            return;
        }
        // Al reves de como se levanto: primero el interior, que si es agua no debe ver la pared abierta.
        List<Map.Entry<BlockPos, Cell>> cells = new ArrayList<>(cage.cells().entrySet());
        for (Map.Entry<BlockPos, Cell> entry : cells.reversed()) {
            // Lo que alguien haya cambiado dentro mientras tanto se respeta.
            if (level.getBlockState(entry.getKey()).is(entry.getValue().placed().getBlock())) {
                level.setBlock(entry.getKey(), entry.getValue().original(), PrisonEffect.QUIET);
            }
        }
        cages.remove(cage);
        setDirty();
    }

    private static PrisonCages load(CompoundTag tag, HolderLookup.Provider registries) {
        PrisonCages book = new PrisonCages();
        HolderGetter<Block> blocks = registries.lookupOrThrow(Registries.BLOCK);
        ListTag list = tag.getList("cages", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            Map<BlockPos, Cell> cells = new LinkedHashMap<>();
            ListTag saved = entry.getList("cells", Tag.TAG_COMPOUND);
            for (int c = 0; c < saved.size(); c++) {
                CompoundTag cell = saved.getCompound(c);
                cells.put(BlockPos.of(cell.getLong("pos")),
                        new Cell(NbtUtils.readBlockState(blocks, cell.getCompound("placed")),
                                NbtUtils.readBlockState(blocks, cell.getCompound("original"))));
            }
            book.cages.add(new Cage(entry.getLong("expiresAt"), cells));
        }
        return book;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Cage cage : cages) {
            ListTag saved = new ListTag();
            cage.cells().forEach((pos, cell) -> {
                CompoundTag entry = new CompoundTag();
                entry.putLong("pos", pos.asLong());
                entry.put("placed", NbtUtils.writeBlockState(cell.placed()));
                entry.put("original", NbtUtils.writeBlockState(cell.original()));
                saved.add(entry);
            });
            CompoundTag entry = new CompoundTag();
            entry.putLong("expiresAt", cage.expiresAt());
            entry.put("cells", saved);
            list.add(entry);
        }
        tag.put("cages", list);
        return tag;
    }
}
