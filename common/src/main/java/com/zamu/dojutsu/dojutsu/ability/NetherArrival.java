package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.domain.eye.SafeLanding;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Donde aterriza Amenominaka en el Nether (DJT-367), sin parar el servidor.
 *
 * <p>Buscar en chunks sin generar lo congelaba hasta un segundo. Por eso, si falta alguno de los 9 que mira
 * {@link SafeLanding}, se piden y el lanzamiento queda <b>en espera</b>: {@link #tick} lo repite cuando estan, por el
 * camino normal ({@code EyeAbilityService.cast}), que es quien valida y cobra. Todo en el hilo del servidor.
 */
public final class NetherArrival implements PlayerTickSystem {

    static final String NO_GROUND = "ability.dojutsu.amenominaka.no_ground";
    static final String OPENING = "ability.dojutsu.amenominaka.opening";
    static final String TOO_SLOW = "ability.dojutsu.amenominaka.too_slow";

    /** Ticks que se espera al terreno, y que se mantiene pedido. */
    private static final int WAIT_TICKS = 200;

    /** Los pies quedan al menos a estos bloques del tope del Nether: el techo de bedrock ocupa los 5 ultimos. */
    private static final int BEDROCK_ROOF = 8;

    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("dojutsu_nether_arrival", Comparator.comparingLong(ChunkPos::toLong), WAIT_TICKS);

    /** Lanzamiento en espera: desde cuando y para que chunk se pidio el terreno. */
    private record Pending(long since, ChunkPos center) {
    }

    private static final Map<ServerPlayer, Pending> PENDING = new WeakHashMap<>();

    @Override
    public TickPhase phase() {
        return TickPhase.DOJUTSU;
    }

    @Override
    public void tick(ServerPlayer player) {
        Pending pending = PENDING.get(player);
        if (pending == null) {
            return;
        }
        String ability = AmenominakaAbility.Destination.NETHER.abilityId();
        if (!player.isAlive() || player.level().dimension() == Level.NETHER
                || !NinjaData.get(player).eye().selectedAbility().filter(ability::equals).isPresent()) {
            PENDING.remove(player); // cambio de idea
        } else if (loaded(player.server.getLevel(Level.NETHER), player.chunkPosition())) {
            PENDING.remove(player);
            EyeAbilityService.cast(player);
        } else if (player.serverLevel().getGameTime() - pending.since() > WAIT_TICKS) {
            PENDING.remove(player);
            player.displayClientMessage(Component.translatable(TOO_SLOW).withStyle(ChatFormatting.RED), true);
        } else {
            request(player); // si se ha movido, el terreno que hace falta es otro
        }
    }

    /** Por que no se puede saltar ahora mismo. */
    static String reason(ServerPlayer caster) {
        return PENDING.containsKey(caster) ? OPENING : NO_GROUND;
    }

    /** Suelo firme cerca de las coordenadas del lanzador; vacio si no lo hay o si el terreno aun no esta. */
    static Optional<Vec3> find(ServerPlayer caster) {
        ServerLevel nether = caster.server.getLevel(Level.NETHER);
        if (nether == null) {
            return Optional.empty();
        }
        if (!loaded(nether, caster.chunkPosition())) {
            request(caster);
            return Optional.empty();
        }
        BlockPos from = caster.blockPosition();
        int bottom = nether.getMinBuildHeight() + 1;
        int roof = nether.getMinBuildHeight() + nether.dimensionType().logicalHeight() - BEDROCK_ROOF;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return SafeLanding.find((x, y, z) -> cell(nether, pos.set(x, y, z)),
                from.getX(), from.getY(), from.getZ(), bottom, roof)
                .map(spot -> new Vec3(spot.x() + 0.5D, spot.y(), spot.z() + 0.5D));
    }

    /** Pide los 9 chunks sin esperar por ellos. */
    private static void request(ServerPlayer caster) {
        ServerLevel nether = caster.server.getLevel(Level.NETHER);
        ChunkPos center = caster.chunkPosition();
        Pending before = PENDING.get(caster);
        if (nether == null || (before != null && before.center().equals(center))) {
            return;
        }
        nether.getChunkSource().addRegionTicket(TICKET, center, 1, center);
        PENDING.put(caster, new Pending(before != null ? before.since() : caster.serverLevel().getGameTime(), center));
    }

    /** Si estan los chunks que puede mirar la busqueda: su radio, mas uno por los vecinos, no pasa del chunk de al lado. */
    private static boolean loaded(ServerLevel nether, ChunkPos center) {
        if (nether == null) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (nether.getChunkSource().getChunkNow(center.x + dx, center.z + dz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static SafeLanding.Cell cell(ServerLevel level, BlockPos pos) {
        if (!level.getWorldBorder().isWithinBounds(pos)) {
            return SafeLanding.Cell.OTHER;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return SafeLanding.Cell.FREE;
        }
        if (state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES)
                || state.is(BlockTags.PORTALS) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.POWDER_SNOW)) {
            return SafeLanding.Cell.DANGER;
        }
        if (!state.getFluidState().isEmpty()) {
            return SafeLanding.Cell.OTHER;
        }
        if (state.getCollisionShape(level, pos).isEmpty()) {
            return SafeLanding.Cell.FREE;
        }
        return state.isFaceSturdy(level, pos, Direction.UP) ? SafeLanding.Cell.FLOOR : SafeLanding.Cell.OTHER;
    }
}
