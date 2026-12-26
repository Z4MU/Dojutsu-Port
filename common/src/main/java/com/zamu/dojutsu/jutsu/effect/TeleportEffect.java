package com.zamu.dojutsu.jutsu.effect;

import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.BlockParticleOption;
import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Familia TELEPORT (F4/DJT-076). Piloto: {@code substitution} — poof de particulas,
 * invisibilidad 6s y reubicacion aleatoria a 5..10 bloques ({@code spreadplayers ~ ~ 5 10}).
 * En el origen queda un tronco dos segundos ({@link Decoy}).
 *
 * <p>Parametros: {@code minRange} (def. 5) · {@code maxRange} (def. 10) ·
 * {@code invisibilitySeconds} (def. 0) · los de {@link EffectSfx}. El destino se busca sobre la superficie
 * (heightmap, como hace spreadplayers); si tras varios intentos no hay destino valido, no se teletransporta
 * (pero el cast ya ocurrio, igual que spreadplayers podia dejarte cerca).
 *
 * <p>{@code arrivalDensity} (def. 6): particulas por punto del corro que ve quien llega. Las nubes del viento son
 * grandes y tapaban la vista, asi que declara 1. {@code flashCount} (def. 140): cuantas ven los demas, y quien lanza
 * en el origen; por lo mismo, el viento declara menos (DJT-343). {@code arrivalFlash} (def. true): si se nota donde llega; en la
 * Sustitucion no (DJT-419).
 *
 * <h2>Cada Cuerpo Parpadeante suena a su naturaleza</h2>
 * {@code internal/rng_tp_particles} da a cada una su par sonido+particula, todos a 0.8 y <b>tono 2</b> en 8
 * bloques: fuego {@code block.fire.extinguish}, viento {@code block.redstone_torch.burnout}, tierra
 * {@code jutsu.earth}, agua {@code entity.player.splash.high_speed}. El de <b>rayo</b> invocaba ahi un rayo de
 * verdad; aqui no (F11/DJT-308, decision del usuario): el rayo del cielo es del Kirin. En su lugar, chispas y un
 * chasquido, hasta que llegue su modelo. Van declarados por tecnica (F10/DJT-227).
 *
 * <p>Los cinco saltan hasta 60 bloques y comparten 30 s de espera ({@code "cooldownGroup"}), como en el datapack.
 */
public final class TeleportEffect implements JutsuEffect {

    private static final int ATTEMPTS = 24;

    /** Cuantos bloques hacia arriba y hacia abajo se busca hueco donde el mundo tiene techo. */
    private static final int CEILING_SEARCH = 24;

    /** El datapack soltaba 1200 de golpe; con estas se lee igual. */
    private static final int DEFAULT_FLASH = 140;

    /** El corro que ve en primera persona quien llega: en cuantos puntos y a que distancia de sus ojos. */
    private static final int RING = 24;
    private static final double RING_RADIUS = 1.8D;

    /** Hasta donde se busca suelo para el senuelo, en bloques. */
    private static final double DECOY_DROP = 6.0D;

    /** {@code "decoy"}: el modelo del jutsu se queda en el origen esos ticks y se va en una nube de tantas particulas (DJT-427). */
    record Decoy(int ticks, int endSmoke) {

        static Optional<Decoy> parse(JsonObject json) {
            if (!json.has("decoy")) {
                return Optional.empty();
            }
            JsonObject decoy = GsonHelper.getAsJsonObject(json, "decoy");
            return Optional.of(new Decoy(GsonHelper.getAsInt(decoy, "ticks"), GsonHelper.getAsInt(decoy, "endSmoke", 0)));
        }
    }

    /** Solo un dibujo: no es un bloque ni un objeto, no se guarda con el mundo y no se puede recoger. Cae al suelo de debajo. */
    private static void leaveDecoy(ServerLevel level, LivingEntity caster, JutsuEntry jutsu, Decoy decoy) {
        Vec3 feet = caster.position();
        Vec3 ground = level.clip(new ClipContext(feet.add(0.0D, 0.5D, 0.0D), feet.subtract(0.0D, DECOY_DROP, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, caster)).getLocation();
        JutsuVisual log = JutsuVisual.create(level, ProjectileEffect.worldModelStack(jutsu.id(), "minecraft:air"), 1.0F,
                ProjectileAnimationSpec.parse(jutsu.effectParams().getAsJsonObject()), decoy.ticks(), false, 0, 0,
                ground.add(0.0D, 1.0D, 0.0D), caster.getYRot(), null); // el suelo del modelo esta un bloque por debajo de su centro
        log.playOnce();
        log.useWorldLight();
        log.endInSmoke(decoy.endSmoke());
        log.show();
    }

    /** Parametros de la familia (puro y testeable). */
    public record Params(double minRange, double maxRange, int invisibilitySeconds, String block, int ringDensity,
            int flashCount, boolean arrivalFlash, Optional<Decoy> decoy, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsDouble(json, "minRange", 5.0D),
                    GsonHelper.getAsDouble(json, "maxRange", 10.0D),
                    GsonHelper.getAsInt(json, "invisibilitySeconds", 0),
                    GsonHelper.getAsString(json, "vfxBlock", ""),
                    GsonHelper.getAsInt(json, "arrivalDensity", 6),
                    Math.max(1, GsonHelper.getAsInt(json, "flashCount", DEFAULT_FLASH)),
                    GsonHelper.getAsBoolean(json, "arrivalFlash", true),
                    Decoy.parse(json),
                    EffectSfx.parse(json));
        }

        /** Trozos de un bloque ({@code vfxBlock}, el "block dirt" de la tierra) o la particula de siempre. */
        ParticleOptions particle(JutsuEntry jutsu) {
            if (!block.isEmpty()) {
                return new BlockParticleOption(ParticleTypes.BLOCK, BuiltInRegistries.BLOCK
                        .get(ResourceLocation.parse(block)).defaultBlockState());
            }
            return jutsu.definition().affinityRequirement().isEmpty() ? ParticleTypes.POOF
                    : EffectVfx.parse(jutsu.effectParams().getAsJsonObject()).particleFor(jutsu.definition());
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        flash(level, caster, jutsu, params, null); // en el ORIGEN, antes de irse
        params.decoy().ifPresent(decoy -> leaveDecoy(level, caster, jutsu, decoy));
        if (params.invisibilitySeconds() > 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,
                    params.invisibilitySeconds() * 20, 0, false, false)); // sin particulas, que lo delatarian
        }
        for (int i = 0; i < ATTEMPTS; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            // La raiz reparte por superficie: sin ella, la mayoria de los saltos se quedarian cerca.
            double distance = Math.sqrt(Mth.lerp(level.random.nextDouble(), params.minRange() * params.minRange(),
                    Math.max(params.minRange(), params.maxRange()) * Math.max(params.minRange(), params.maxRange())));
            Optional<BlockPos> landing = landing(level, caster,
                    Mth.floor(caster.getX() + Math.cos(angle) * distance),
                    Mth.floor(caster.getZ() + Math.sin(angle) * distance));
            if (landing.isPresent()) {
                BlockPos feet = landing.get();
                caster.teleportTo(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                if (params.arrivalFlash()) {
                    flash(level, caster, jutsu, params, caster); // y otra vez al llegar, como rng_tp_particles
                }
                return;
            }
        }
        // Sin destino valido tras N intentos: se queda (spreadplayers tambien podia fallar cerca).
    }

    /**
     * Donde caer en esa columna, o vacio si no es sitio: ni sobre liquidos, fuego o el vacio, ni fuera del borde del mundo
     * (F11/DJT-308). Con techo, como en el Nether, se busca hueco cerca de la altura de quien salta: la superficie seria
     * el tejado de piedra base.
     */
    private static Optional<BlockPos> landing(ServerLevel level, LivingEntity caster, int x, int z) {
        BlockPos column = new BlockPos(x, caster.getBlockY(), z);
        if (!level.getWorldBorder().isWithinBounds(column)) {
            return Optional.empty();
        }
        if (!level.dimensionType().hasCeiling()) {
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            return isStandable(level, surface) ? Optional.of(surface) : Optional.empty();
        }
        for (int step = 0; step <= CEILING_SEARCH; step++) {
            for (BlockPos feet : new BlockPos[] {column.above(step), column.below(step)}) {
                if (isStandable(level, feet)) {
                    return Optional.of(feet);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isStandable(ServerLevel level, BlockPos feet) {
        BlockState ground = level.getBlockState(feet.below());
        return ground.isFaceSturdy(level, feet.below(), Direction.UP) && !ground.is(Blocks.MAGMA_BLOCK)
                && level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir();
    }

    /**
     * El fogonazo de un extremo del viaje (F11/DJT-303): sonido, particulas y, si lo declara, el modelo. En el datapack
     * {@code rng_tp_particles} se llamaba dos veces, al salir y al llegar; el port solo soltaba un "puf" al salir.
     *
     * @param arriving quien acaba de llegar ahi, o {@code null} en el origen. A el no se le pone el modelo encima, y
     *                 las particulas le salen en corro: pegadas a los ojos le taparian la vista
     */
    private static void flash(ServerLevel level, LivingEntity caster, JutsuEntry jutsu, Params params,
            LivingEntity arriving) {
        Vec3 at = caster.position();
        params.sfx().play(level, at.x, at.y, at.z);
        ParticleOptions particle = params.particle(jutsu);
        for (ServerPlayer viewer : level.players()) {
            // Con "force", como el datapack: sin el, el cliente tira las que nacen a mas de 32 bloques de su camara, y al
            // llegar de un salto largo la camara aun esta en el origen (DJT-308).
            if (viewer != arriving) {
                level.sendParticles(viewer, particle, true, at.x, at.y + 1.0D, at.z, params.flashCount(),
                        0.45D, 0.8D, 0.45D, 0.02D);
                continue;
            }
            for (int i = 0; i < RING; i++) { // un corro alrededor: se ve al llegar y no tapa los ojos
                double angle = Math.PI * 2 * i / RING;
                level.sendParticles(viewer, particle, true, at.x + Math.cos(angle) * RING_RADIUS, at.y + 0.9D,
                        at.z + Math.sin(angle) * RING_RADIUS, params.ringDensity(), 0.15D, 0.5D, 0.15D, 0.02D);
            }
        }
        if (arriving == null) {
            VfxService.place(level, jutsu, at, caster.getYRot(), null);
        } else {
            VfxService.placeArrival(level, jutsu, at, caster.getYRot(), arriving);
        }
    }
}
