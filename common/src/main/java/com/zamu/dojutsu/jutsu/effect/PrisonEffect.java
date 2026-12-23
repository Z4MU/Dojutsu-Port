package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.core.ServerTickDispatcher;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Familia PRISION (F11/DJT-306): encierra al ser vivo mas cercano en una caja de bloques, como {@code earth_prison} y
 * {@code water_prison} en el datapack. Sin nadie a mano no se lanza ni cobra.
 *
 * <p>Parametros: {@code range} (def. 10) · {@code shell} (bloque de las paredes) · {@code fill} (que hay dentro, def. aire)
 * · {@code radius} (1 = 3 de ancho, 2 = 5) · {@code height} (alto total) · {@code durationTicks} (0 = se queda hasta que
 * alguien la rompa) · {@code closeTicks} (def. 0, F11/DJT-311: lo que tarda en cerrarse; hasta entonces solo se ve el
 * modelo y la victima no puede andar) · {@code close} (F11/DJT-316, opcional: lo que pasa en el instante de cerrarse, con
 * las claves de {@link EffectSfx} para el sonido y {@code dust}, cuantos trozos de pared saltan a ras de suelo).
 *
 * <p>Dos cosas se apartan del original, aprobadas por el usuario: al acabar se <b>devuelve el terreno</b>
 * ({@link PrisonCages}), y cada jaula lleva su tiempo (alli, el reloj de un jugador retiraba las de todos). Los cofres y
 * demas bloques con contenido, y los irrompibles, no se tocan nunca.
 */
public final class PrisonEffect implements JutsuEffect {

    /** Sin avisar a los vecinos ni soltar objetos: lo que se quita vuelve luego tal cual. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Parametros de la familia (puro y testeable). */
    public record Params(double range, String shell, String fill, int radius, int height, int durationTicks,
            int closeTicks, EffectSfx sfx, EffectSfx closeSfx, int closeDust, boolean opens) {

        public static Params parse(JsonObject json) {
            JsonObject close = GsonHelper.getAsJsonObject(json, "close", new JsonObject());
            return new Params(
                    GsonHelper.getAsDouble(json, "range", 10.0D),
                    GsonHelper.getAsString(json, "shell", "minecraft:granite"),
                    GsonHelper.getAsString(json, "fill", "minecraft:air"),
                    Math.clamp(GsonHelper.getAsInt(json, "radius", 1), 1, 4),
                    Math.clamp(GsonHelper.getAsInt(json, "height", 4), 3, 9),
                    Math.max(0, GsonHelper.getAsInt(json, "durationTicks", 0)),
                    Math.clamp(GsonHelper.getAsInt(json, "closeTicks", 0), 0, 60),
                    EffectSfx.parse(json), EffectSfx.parse(close),
                    Math.clamp(GsonHelper.getAsInt(close, "dust", 0), 0, 200),
                    GsonHelper.getAsInt(json, "vfxIntroFrames", 0) > 0);
        }

        /**
         * Cuanto dura el modelo; 0, lo que declare la tecnica. Si tiene fotogramas de entrada ({@code vfxIntroFrames}) se
         * deshace al reves al final, y eso va <b>despues</b> de retirar los bloques, o taparian la animacion (DJT-316).
         */
        int modelTicks() {
            return durationTicks == 0 ? 0 : closeTicks + durationTicks + (opens ? closeTicks : 0);
        }
    }

    /** Las posiciones de la caja apoyada en {@code floor}: primero las paredes y despues el interior. */
    static List<BlockPos> cells(BlockPos floor, int radius, int height, boolean walls) {
        List<BlockPos> cells = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    boolean wall = y == 0 || y == height - 1 || Math.abs(x) == radius || Math.abs(z) == radius;
                    if (wall == walls) {
                        cells.add(floor.offset(x, y, z));
                    }
                }
            }
        }
        return cells;
    }

    @Override
    public boolean canApply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        return target(level, caster, Params.parse(jutsu.effectParams().getAsJsonObject()).range()).isPresent();
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        LivingEntity target = target(level, caster, params.range()).orElse(null);
        if (target == null) {
            return;
        }
        // +0.2: de pie sobre tierra de cultivo o arena de almas, los pies quedan un poco por debajo del bloque.
        BlockPos floor = BlockPos.containing(target.getX(), target.getY() + 0.2D, target.getZ());
        Vec3 at = Vec3.atBottomCenterOf(floor);
        params.sfx().play(level, at.x, at.y, at.z);
        VfxService.playFor(level, jutsu, at, params.radius(),
                params.modelTicks());
        target.stopRiding();
        if (params.closeTicks() == 0) {
            close(level, params, floor, target);
            return;
        }
        target.teleportTo(at.x, target.getY(), at.z);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, params.closeTicks(), 255, true, false));
        ServerTickDispatcher.get().scheduler().schedule(params.closeTicks(), () -> close(level, params, floor, target));
    }

    /** Levanta la caja. Quien se haya escapado mientras se cerraba (un teletransporte) se queda fuera. */
    private static void close(ServerLevel level, Params params, BlockPos floor, LivingEntity target) {
        if (!level.getServer().isRunning() || !level.isLoaded(floor)) {
            return;
        }
        Map<BlockPos, BlockState> box = new LinkedHashMap<>();
        BlockState shell = block(params.shell(), Blocks.GRANITE);
        BlockState fill = block(params.fill(), Blocks.AIR);
        cells(floor, params.radius(), params.height(), true).forEach(pos -> box.put(pos, shell));
        cells(floor, params.radius(), params.height(), false).forEach(pos -> box.put(pos, fill));

        if (params.durationTicks() > 0) {
            PrisonCages.of(level).raise(level, box, params.durationTicks());
        } else {
            box.forEach((pos, state) -> {
                if (isReplaceable(level, pos)) {
                    level.setBlock(pos, state, Block.UPDATE_ALL);
                }
            });
        }
        slam(level, params, floor, shell);
        // El suelo de la caja ocupa el bloque de los pies: se le sube a el, o quedaria metido en la pared.
        if (target.isAlive() && target.level() == level
                && target.distanceToSqr(Vec3.atBottomCenterOf(floor)) <= Mth.square(params.radius() + 1.0D)) {
            target.teleportTo(floor.getX() + 0.5D, floor.getY() + 1.0D, floor.getZ() + 0.5D);
        }
    }

    /** El golpe de las paredes al juntarse: sonido y cascotes por fuera de la caja, a ras de suelo. */
    private static void slam(ServerLevel level, Params params, BlockPos floor, BlockState shell) {
        Vec3 at = Vec3.atBottomCenterOf(floor);
        params.closeSfx().play(level, at.x, at.y, at.z);
        double half = params.radius() + 0.7D;
        for (int i = 0; i < params.closeDust(); i++) {
            double along = (level.random.nextDouble() * 2.0D - 1.0D) * half;
            double side = level.random.nextBoolean() ? half : -half;
            boolean onX = level.random.nextBoolean();
            // Dos de cada tres son el polvo que levanta la maza: los trozos sueltos caen enseguida y no se ven.
            level.sendParticles(new BlockParticleOption(i % 3 == 0 ? ParticleTypes.BLOCK : ParticleTypes.DUST_PILLAR,
                    shell), at.x + (onX ? side : along), at.y + 0.2D,
                    at.z + (onX ? along : side), 1, 0.05D, 0.1D, 0.05D, 0.1D);
        }
    }

    /** Ni bloques con contenido (vaciarian su inventario) ni irrompibles. */
    static boolean isReplaceable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !level.isOutsideBuildHeight(pos) && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    private static BlockState block(String id, Block fallback) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return (key == null ? fallback : BuiltInRegistries.BLOCK.getOptional(key).orElse(fallback)).defaultBlockState();
    }

    private static Optional<LivingEntity> target(ServerLevel level, LivingEntity caster, double range) {
        return level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range),
                e -> e != caster && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && e.distanceToSqr(caster) <= range * range)
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
    }
}
