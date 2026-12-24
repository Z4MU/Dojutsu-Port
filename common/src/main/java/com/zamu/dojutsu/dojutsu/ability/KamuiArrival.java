package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.state.KamuiMark;
import com.zamu.dojutsu.domain.eye.SafeLanding;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * La llegada al sitio marcado con Kamui (DJT-378).
 *
 * <p>El datapack dejaba el chunk de la marca cargado para siempre ({@code forceload}). Aqui no: si el terreno no esta, se
 * pide sin parar el servidor y {@link #tick} repite el lanzamiento en cuanto llega, por el camino normal, que es quien
 * valida y cobra.
 *
 * <p>Tampoco miraba que habia alli. Quien vuelve aparece en la marca si se cabe y no quema; si no, en el sitio firme mas
 * cercano; y si no lo hay, no viaja ni paga. A los demas se los manda al punto exacto, como el datapack.
 */
public final class KamuiArrival implements PlayerTickSystem {

    private static final String TOO_SLOW = "ability.dojutsu.kamui.too_slow";

    /** Bloques bajo la marca en los que tiene que haber algo donde caer. */
    private static final int MAX_DROP = 3;

    /** Lanzamiento en espera de terreno. */
    private record Pending(long since, String ability, KamuiMark mark) {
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
        var eye = NinjaData.get(player).eye();
        if (!player.isAlive() || !eye.selectedAbility().filter(pending.ability()::equals).isPresent()
                || !eye.kamuiMark().filter(pending.mark()::equals).isPresent()) {
            PENDING.remove(player); // cambio de idea
        } else if (loaded(player, pending.mark())) {
            PENDING.remove(player);
            EyeAbilityService.cast(player);
        } else if (player.server.getTickCount() - pending.since() > ArrivalTerrain.WAIT_TICKS) {
            PENDING.remove(player);
            player.displayClientMessage(Component.translatable(TOO_SLOW).withStyle(ChatFormatting.RED), true);
        }
    }

    /** Si el terreno de la marca esta listo. Si no, lo pide y deja el lanzamiento en espera. */
    static boolean ready(ServerPlayer caster, KamuiMark mark, String abilityId) {
        if (loaded(caster, mark)) {
            return true;
        }
        Pending before = PENDING.get(caster);
        if (before == null || !before.mark().equals(mark) || !before.ability().equals(abilityId)) {
            ArrivalTerrain.request(level(caster, mark), chunk(mark));
            PENDING.put(caster, new Pending(caster.server.getTickCount(), abilityId, mark));
        }
        return false;
    }

    /** Donde aparece quien vuelve, con el terreno ya cargado; vacio si no hay ningun sitio. */
    static Optional<Vec3> landing(ServerPlayer caster, KamuiMark mark) {
        ServerLevel level = level(caster, mark);
        AABB body = caster.getDimensions(Pose.CROUCHING).makeBoundingBox(mark.pos());
        boolean fits = fits(level, body);
        if (fits && holds(level, body)) {
            return Optional.of(mark.pos());
        }
        BlockPos at = BlockPos.containing(mark.pos());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bottom = Math.max(level.getMinBuildHeight() + 1, at.getY() - SafeLanding.RADIUS);
        int top = Math.min(level.getMaxBuildHeight() - 2, at.getY() + SafeLanding.RADIUS);
        Optional<Vec3> near = bottom > top ? Optional.empty()
                : SafeLanding.find((x, y, z) -> ArrivalTerrain.cell(level, pos.set(x, y, z)),
                        at.getX(), at.getY(), at.getZ(), bottom, top)
                .map(spot -> new Vec3(spot.x() + 0.5D, spot.y(), spot.z() + 0.5D));
        // sin suelo cerca pero con el hueco libre, la marca se puso en el aire: alla tu
        return near.isPresent() || !fits || burnsBelow(level, body) ? near : Optional.of(mark.pos());
    }

    /** Se cabe, dentro del borde del mundo, y nada de lo que se toca quema. */
    private static boolean fits(ServerLevel level, AABB body) {
        return level.getWorldBorder().isWithinBounds(body) && !solid(level, body) && !burns(level, body);
    }

    /** Hay algo donde apoyarse, o agua, sin caer mucho ni caer en algo que queme. */
    private static boolean holds(ServerLevel level, AABB body) {
        for (int down = 0; down <= MAX_DROP; down++) {
            AABB below = body.move(0.0D, -down, 0.0D);
            AABB step = new AABB(below.minX, below.minY - 1.0D, below.minZ, below.maxX, below.minY, below.maxZ);
            if (burns(level, step)) {
                return false;
            }
            if (solid(level, step) || BlockPos.betweenClosedStream(step.expandTowards(0.0D, 0.5D, 0.0D))
                    .anyMatch(pos -> level.getFluidState(pos).is(FluidTags.WATER))) {
                return true;
            }
        }
        return false;
    }

    private static boolean burnsBelow(ServerLevel level, AABB body) {
        return burns(level, body.expandTowards(0.0D, -SafeLanding.RADIUS, 0.0D));
    }

    private static boolean solid(ServerLevel level, AABB box) {
        return level.getBlockCollisions(null, box.deflate(1.0E-4D)).iterator().hasNext();
    }

    private static boolean burns(ServerLevel level, AABB box) {
        return BlockPos.betweenClosedStream(box.deflate(1.0E-4D))
                .anyMatch(pos -> ArrivalTerrain.cell(level, pos) == SafeLanding.Cell.DANGER);
    }

    private static boolean loaded(ServerPlayer caster, KamuiMark mark) {
        return ArrivalTerrain.loaded(level(caster, mark), chunk(mark));
    }

    private static ServerLevel level(ServerPlayer caster, KamuiMark mark) {
        return caster.server.getLevel(mark.dimension());
    }

    private static ChunkPos chunk(KamuiMark mark) {
        return new ChunkPos(BlockPos.containing(mark.pos()));
    }
}
