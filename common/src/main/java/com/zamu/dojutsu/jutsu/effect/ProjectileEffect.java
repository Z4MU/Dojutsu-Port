package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.RockBallEntity;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.ProjectileGrowth;
import com.zamu.dojutsu.entity.ProjectileSpin;
import com.zamu.dojutsu.entity.ProjectileTrail;
import com.zamu.dojutsu.entity.ProjectileTrailFx;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import com.zamu.dojutsu.registry.ModItems;
import com.zamu.dojutsu.items.JutsuModelData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Familia PROYECTIL (F4/DJT-076): lanza un {@link NinjaProjectile} en la direccion de la mirada.
 * Reproduce el patron de los jutsu-proyectil de fuego del datapack (fire_bullet/great_fireball):
 * el proyectil lleva un <b>aura durante el vuelo</b> que incendia lo cercano ({@code Fire:100} en
 * radio 3 <b>cada tick</b>) y prende el suelo bajo su trayectoria; impactar contra un bloque lo
 * detiene. El dano directo es opcional ({@code damage}) para las tecnicas que golpean al impacto.
 *
 * <p>Parametros ({@code effectParams}): {@code speed} (bloques/tick, def. 1.0) · {@code gravity}
 * (def. 0) · {@code lifetimeTicks} (def. 100) · {@code radius} (aura, def. 0 = sin aura) ·
 * {@code fireTicks} (fuego del aura/impacto, def. 0) · {@code igniteGround} (def. false) ·
 * {@code damage} (al impactar una entidad, def. 0) · {@code displayItem} (def. bola de nieve) ·
 * {@code displayModel3d} (F11/DJT-240, def. false) · {@code hitboxSize} (F11/DJT-241, lado en bloques, def. 0 =
 * la caja de 0.25 de siempre) · {@code trail} (F11/DJT-241, estela y estallido: {@code "fire"}, def. sin estela) ·
 * {@code casterEffects} (F11/DJT-241, pociones para quien lanza, como {@link MobEffectSpec}; def. ninguna) ·
 * {@code stopInWater} (F11/DJT-242, el agua lo detiene; def. false) · {@code animation} (F11/DJT-243, giro,
 * latido, estallido y fotogramas del modelo 3D; ver {@link ProjectileAnimationSpec}) · {@code followGround}
 * (F11/DJT-247, avanza a ras de suelo, como una ola; def. false) · {@code growTo}, {@code growTicks} y {@code growDelay} (F11/DJT-302,
 * crece al avanzar hasta multiplicar su tamano, modelo y hitbox; def. 1 = no crece, en 20 ticks) · {@code dragRadius}
 * ({@link ProjectileDrag}) · {@code launchGust} (F11/DJT-318, un soplo de aire al salir; def. false) ·
 * {@code damageRadius} (F11/DJT-331, atraviesa a la gente y hace {@code damage} a todos los que tenga a esos bloques mientras
 * pasa, cada medio segundo; def. 0 = golpea a uno y se para) · {@code lifetimeByAffinity} (DJT-331, dura mas cuanta mas
 * afinidad, hasta {@code lifetimeTicks}; def. false) · {@code impactGust} (DJT-331, un aro de aire al chocar; def. false) ·
 * {@code damageOnce} (DJT-403, con {@code damageRadius}: en cuanto alcanza a alguien hiere a la vez a todos los que tenga cerca y
 * se acaba; def. false) · {@code releaseCaster} (DJT-403, al acabar quita a quien lanza sus {@code casterEffects}; def. false) ·
 * {@code trailBlock} (DJT-404, con {@code followGround}: el bloque que va dejando en cada casilla, ver {@link BlockTrail}; def.
 * ninguno) · {@code trailModel} (DJT-409, con {@code trailBlock}: lo que brota en cada casilla antes que los bloques, ver
 * {@link TrailModel}; def. ninguno) · {@code victimEffects} (pociones para los
 * de {@code damageRadius}) · {@code instakill} (etiqueta de criaturas que mueren en el acto; def. ninguna) · {@code freezeWater}
 * (hiela el agua justo debajo de su paso; def. false) · {@code touch} (DJT-412, en vez de {@code damageRadius}: hiere solo a quien toca
 * lo que se ve; ver {@link TouchShape}).
 *
 * <p><b>Sonidos y agua (DJT-242).</b> Con {@code trail} el proyectil suena al salir, crepita en vuelo y se apaga con
 * un "fsss" al chocar con agua o al agotarse en el aire (ver {@link ProjectileTrailFx}).
 *
 * <p><b>Proteccion del lanzador (DJT-241).</b> Los cinco jutsus de fuego con proyectil hacian en su
 * {@code cast.mcfunction} {@code effect give @s fire_resistance 2 255 true}: el proyectil sale de la cara de quien
 * lo lanza y prende el suelo desde el primer tick. El port lo habia perdido, y al activar {@code igniteGround} el
 * lanzador ardia con su propio fuego. Lo recupera {@code casterEffects}.
 *
 * <p><b>Hitbox y estela (DJT-241).</b> Un modelo 3D de 0.8 bloques con la caja de una bola de nieve atravesaba a
 * los mobs sin tocarlos: {@code hitboxSize} la ajusta al diametro de la bola del modelo ({@code Jutsu3dFitTest}
 * comprueba que coincidan). {@code trail} recupera las particulas que el datapack soltaba en cada tick de vuelo, y
 * anade un estallido con sonido al impactar, que el original no tenia.
 *
 * <p><b>Modelo 3D en vuelo (DJT-240).</b> Con {@code displayModel3d: true} el proyectil se dibuja con el item del
 * mod {@code dojutsu:jutsu} y el {@code CustomModelData} 3D de la tecnica ({@link JutsuModelData#worldModelOf}),
 * en vez de con un item de vanilla. Lo dibuja {@code NinjaProjectileRenderer}, orientado segun el vuelo, con brillo
 * maximo y una animacion de giro y latido. Es opt-in por tecnica, porque
 * un numero 3D sin modelo detras mostraria el de otro jutsu (ver {@link JutsuModelData#worldModelOf}).
 */
public final class ProjectileEffect implements JutsuEffect {

    /** Tamano del estallido de una ola frente al de una bala. */
    private static final double WAVE_BURST = 2.5D;

    /** Parametros de la familia, parseados de {@code effectParams} (puro y testeable). */
    public record Params(double speed, double gravity, int lifetimeTicks, double radius,
            int fireTicks, boolean igniteGround, float damage, String displayItem, boolean displayModel3d,
            float hitboxSize, ProjectileTrail trail, List<MobEffectSpec> casterEffects,
            boolean stopInWater, ProjectileAnimationSpec animation, boolean followGround,
            ProjectileGrowth growth, EffectSfx sfx,
            ProjectileSpin spin, Optional<ImpactModel> impactModel, float trailRadius, float trailDensity,
            Optional<ProjectileDrag> drag, boolean launchGust,
            double damageRadius, boolean lifetimeByAffinity, boolean impactGust,
            boolean damageOnce, List<MobEffectSpec> victimEffects, Optional<ResourceLocation> instakill,
            boolean freezeWater, boolean releaseCaster, Optional<String> trailBlock,
            Optional<TrailModel> trailModel, Optional<TouchShape> touch) {

        /** Hiere al pasar, sin pararse en nadie. */
        boolean hurtsInPassing() {
            return damageRadius > 0 || touch.isPresent();
        }

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsDouble(json, "speed", 1.0D),
                    GsonHelper.getAsDouble(json, "gravity", 0.0D),
                    GsonHelper.getAsInt(json, "lifetimeTicks", NinjaProjectile.DEFAULT_LIFETIME_TICKS),
                    GsonHelper.getAsDouble(json, "radius", 0.0D),
                    GsonHelper.getAsInt(json, "fireTicks", 0),
                    GsonHelper.getAsBoolean(json, "igniteGround", false),
                    GsonHelper.getAsFloat(json, "damage", 0.0F),
                    GsonHelper.getAsString(json, "displayItem", "minecraft:snowball"),
                    GsonHelper.getAsBoolean(json, "displayModel3d", false),
                    GsonHelper.getAsFloat(json, "hitboxSize", 0.0F),
                    ProjectileTrail.byName(GsonHelper.getAsString(json, "trail", "")),
                    MobEffectSpec.parseList(json, "casterEffects"),
                    GsonHelper.getAsBoolean(json, "stopInWater", false),
                    ProjectileAnimationSpec.parse(json),
                    GsonHelper.getAsBoolean(json, "followGround", false),
                    new ProjectileGrowth(GsonHelper.getAsFloat(json, "growTo", ProjectileGrowth.NONE.to()),
                            GsonHelper.getAsInt(json, "growTicks", DEFAULT_GROW_TICKS),
                            GsonHelper.getAsInt(json, "growDelay", ProjectileGrowth.START_TICKS)),
                    EffectSfx.parse(json), ProjectileSpin.parse(json), ImpactModel.parse(json),
                    GsonHelper.getAsFloat(json, "trailRadius", 0.0F),
                    GsonHelper.getAsFloat(json, "trailDensity", 1.0F),
                    ProjectileDrag.parse(json), GsonHelper.getAsBoolean(json, "launchGust", false),
                    GsonHelper.getAsDouble(json, "damageRadius", 0.0D),
                    GsonHelper.getAsBoolean(json, "lifetimeByAffinity", false),
                    GsonHelper.getAsBoolean(json, "impactGust", false),
                    GsonHelper.getAsBoolean(json, "damageOnce", false), MobEffectSpec.parseList(json, "victimEffects"),
                    Optional.ofNullable(GsonHelper.getAsString(json, "instakill", null)).map(ResourceLocation::parse),
                    GsonHelper.getAsBoolean(json, "freezeWater", false),
                    GsonHelper.getAsBoolean(json, "releaseCaster", false),
                    Optional.ofNullable(GsonHelper.getAsString(json, "trailBlock", null)),
                    TrailModel.parse(json), TouchShape.parse(json));
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        // Suena al lanzar, no al impactar: el playsound del Rasenshuriken esta en throw.mcfunction, la primera
        // linea (F10/DJT-227). Es el unico proyectil con sonido propio en el datapack.
        params.sfx().play(level, caster.getX(), caster.getY(), caster.getZ());
        // Antes de lanzar: el proyectil prende el suelo desde el primer tick, junto a quien lo lanza.
        params.casterEffects().forEach(effect -> effect.applyTo(caster));
        OptionalInt affinity = params.lifetimeByAffinity() ? CasterAffinity.of(level, caster, jutsu) : OptionalInt.empty();
        int lifetime = affinity.isPresent()
                ? CasterAffinity.scaledTicks(params.lifetimeTicks(), affinity.getAsInt()) : params.lifetimeTicks();
        Optional<BlockTrail> blocks = params.trailBlock()
                .map(id -> new BlockTrail(level, StructureEffect.blockOf(id, Blocks.DIRT).defaultBlockState(),
                        params.trailModel(), jutsu.id(), caster.position(), lifetime));
        Runnable end = () -> {
            blocks.ifPresent(BlockTrail::finish);
            if (params.releaseCaster()) {
                params.casterEffects().forEach(effect -> effect.removeFrom(caster));
            }
        };
        List<TouchShape.Step> path = new ArrayList<>();
        Set<UUID> spent = new HashSet<>(); // a quien ya ha golpeado, con oncePerVictim
        Vec3 origin = caster.position();
        NinjaProjectile projectile = NinjaProjectile.create(level, caster)
                .withAbsorbable(jutsu.absorbable())
                .withGravity(params.gravity())
                .withLifetime(lifetime)
                .withDisplayItem(params.displayModel3d()
                        ? worldModelStack(jutsu.id(), params.displayItem())
                        : displayStack(params.displayItem()))
                .withTrail(params.trail())
                .withTrailRadius(params.trailRadius())
                .withTrailDensity(params.trailDensity())
                .withAnimation(params.animation())
                .withSpin(params.spin())
                .withGrowth(params.growth())
                .withStopInWater(params.stopInWater())
                .withThroughEntities(params.drag().isPresent() || params.hurtsInPassing())
                .withAbsorbedCallback(end)
                .withExpireCallback(p -> {
                    end.run();
                    Vec3 at = p.getBoundingBox().getCenter();
                    if (params.drag().isPresent()) { // suelta a quien lleva: revienta tambien en el aire (DJT-318)
                        params.impactModel().ifPresent(model -> model.spawn(level, jutsu.id(), at, p));
                        ProjectileTrailFx.burst(level, params.trail(), at, 1.0D);
                    } else {
                        if (params.damageOnce()) {
                            params.impactModel().ifPresent(model -> model.spawn(level, jutsu.id(), at, p));
                            hurtBurst(level, p.shooter(caster), p, params, at);
                        }
                        ProjectileTrailFx.fizzle(level, params.trail(), at, false);
                    }
                })
                .withFlightTick(p -> {
                    flightAura(level, p.shooter(caster), p, params);
                    blocks.ifPresent(trail -> trail.follow(p));
                    params.drag().ifPresent(drag -> drag.tick(level, caster, p));
                    if (params.freezeWater()) {
                        freezeBelow(level, BlockPos.containing(p.getBoundingBox().getCenter()).below());
                    }
                    params.touch().ifPresent(touch -> {
                        if (!touch.keepsPath()) {
                            path.clear();
                        }
                        path.add(stepOf(p, params, origin));
                    });
                    List<LivingEntity> hurt = hurtAround(level, p.shooter(caster), p, params, path, spent, origin);
                    if (!hurt.isEmpty() && params.damageOnce()) {
                        end.run();
                        Vec3 at = openingSpot(level, p, hurt);
                        List<LivingEntity> around = hurtBurst(level, p.shooter(caster), p, params, at, hurt);
                        params.impactModel().ifPresent(model -> model.spawn(level, jutsu.id(), at, p));
                        ProjectileTrailFx.burst(level, params.trail(), at, 1.0D);
                        Stream.concat(hurt.stream(), around.stream())
                                .forEach(target -> ProjectileTrailFx.frost(level, params.trail(), at, target));
                        p.discard();
                    }
                })
                .withImpactCallback((p, hit) -> {
                    end.run();
                    if (params.damageOnce()) {
                        hurtBurst(level, p.shooter(caster), p, params, hit.getLocation());
                    }
                    if (params.damage() > 0
                            && hit instanceof net.minecraft.world.phys.EntityHitResult entityHit) {
                        entityHit.getEntity().hurt(level.damageSources().indirectMagic(p, p.shooter(caster)), params.damage());
                    }
                    if (hit instanceof BlockHitResult blockHit
                            && level.getFluidState(blockHit.getBlockPos()).is(FluidTags.WATER)) {
                        if (params.damageOnce()) {
                            params.impactModel().ifPresent(model -> model.spawn(level, jutsu.id(), hit.getLocation(), p));
                        }
                        ProjectileTrailFx.fizzle(level, params.trail(), hit.getLocation(), true); // apagado, no estalla
                        return;
                    }
                    // Contra una entidad, el estallido va en la bola (justo delante del objetivo), no en sus pies.
                    Vec3 at = hit.getType() == HitResult.Type.ENTITY
                            ? p.getBoundingBox().getCenter() : hit.getLocation();
                    params.impactModel().ifPresent(model -> model.spawn(level, jutsu.id(), at, p));
                    if (params.impactGust()) {
                        level.sendParticles(ParticleTypes.GUST, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    }
                    if (params.followGround() && blocks.isEmpty()) {
                        // Una ola es mucho mas ancha y alta que su caja, y va sobre su propio fuego: a ras de suelo y
                        // con el tamano del de una bala, el estallido quedaba tapado (DJT-301).
                        ProjectileTrailFx.burst(level, params.trail(), at.add(0.0D, 0.8D, 0.0D), WAVE_BURST);
                    } else {
                        ProjectileTrailFx.burst(level, params.trail(), at, 1.0D);
                    }
                });
        if (params.hitboxSize() > 0) {
            projectile.withHitboxSize(params.hitboxSize());
        }
        if (params.trailModel().isPresent()) {
            projectile.withoutItem();
        }
        if (params.followGround()) {
            launchAlongGround(projectile, caster, (float) params.speed());
        } else {
            projectile.launch(caster.getLookAngle(), (float) params.speed());
        }
        level.addFreshEntity(projectile);
        ProjectileTrailFx.launch(level, params.trail(), caster.getEyePosition(), caster.getLookAngle(),
                params.followGround());
        if (params.launchGust()) {
            Vec3 ahead = caster.getEyePosition().add(caster.getLookAngle().scale(GUST_DISTANCE));
            level.sendParticles(ParticleTypes.GUST, ahead.x, ahead.y, ahead.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /** A que distancia de los ojos sale el soplo de {@code launchGust}: mas cerca taparia la vista (DJT-318). */
    private static final double GUST_DISTANCE = 2.5D;

    /**
     * El {@code instant_damage} que el datapack daba en cada tick a cinco bloques (DJT-331). Quien acaba de recibir un golpe es
     * inmune medio segundo, asi que se queda en uno cada diez ticks. Tampoco empujaba: se conserva el movimiento.
     *
     * @param path por donde ha pasado, con {@code touch}
     * @return a quienes ha alcanzado
     */
    private static List<LivingEntity> hurtAround(ServerLevel level, LivingEntity caster, NinjaProjectile projectile, Params params,
            List<TouchShape.Step> path, Set<UUID> spent, Vec3 origin) {
        if (params.touch().isPresent()) {
            TouchShape touch = params.touch().get();
            Vec3 shooter = caster.getEyePosition();
            Vec3 way = projectile.getDeltaMovement().normalize();
            AABB search = path.stream().map(step -> new AABB(step.at(), step.at()).inflate(touch.span()))
                    .reduce(AABB::minmax).orElseThrow();
            return hurt(level, caster, projectile, params, search, touch.oncePerVictim() ? spent : null,
                    e -> touch.damageAt(e.position().subtract(origin).horizontalDistance(), params.damage()),
                    e -> TouchShape.isAhead(shooter, way, e.getBoundingBox())
                    && path.stream().anyMatch(step -> touch.touches(step, e.getBoundingBox())
                            && inSight(level, touch.heart(step), e, projectile)));
        }
        double radius = params.damageRadius();
        if (radius <= 0) {
            return List.of();
        }
        Vec3 center = projectile.getBoundingBox().getCenter();
        return hurt(level, caster, projectile, params, AABB.ofSize(center, radius * 2.0D, radius * 2.0D, radius * 2.0D), null, e -> params.damage(),
                e -> e instanceof RockBallEntity || e.getBoundingBox().getCenter().distanceToSqr(center) <= radius * radius);
    }

    /** Al abrirse, lo que se ve alcanza mas que en vuelo (DJT-412). */
    private static List<LivingEntity> hurtBurst(ServerLevel level, LivingEntity caster, NinjaProjectile projectile, Params params, Vec3 at,
            List<LivingEntity> already) {
        if (params.touch().isEmpty()) {
            return List.of();
        }
        TouchShape touch = params.touch().get();
        Vec3 from = projectile.getBoundingBox().getCenter(); // y no "at", que puede estar en la pared
        Vec3 shooter = caster.getEyePosition();
        Vec3 way = projectile.getDeltaMovement().normalize();
        return hurt(level, caster, projectile, params, new AABB(at, at).inflate(touch.burstRadius() + touch.margin()), null, e -> params.damage(),
                e -> !already.contains(e) && touch.bursts(at, e.getBoundingBox())
                        && TouchShape.isAhead(shooter, way, e.getBoundingBox()) && inSight(level, from, e, projectile));
    }

    private static void hurtBurst(ServerLevel level, LivingEntity caster, NinjaProjectile projectile, Params params, Vec3 at) {
        hurtBurst(level, caster, projectile, params, at, List.of())
                .forEach(target -> ProjectileTrailFx.frost(level, params.trail(), at, target));
    }

    private static boolean inSight(ServerLevel level, Vec3 from, Entity target, Entity projectile) {
        Vec3 to = TouchShape.closest(target.getBoundingBox(), from);
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile))
                .getType() == HitResult.Type.MISS;
    }

    /** El sitio y el tamano que tiene ahora lo que se ve. */
    private static TouchShape.Step stepOf(NinjaProjectile projectile, Params params, Vec3 origin) {
        Vec3 way = projectile.getDeltaMovement().normalize();
        if (params.trailModel().isPresent()) {
            double distance = projectile.position().subtract(origin).horizontalDistance();
            return new TouchShape.Step(projectile.position(), way, params.trailModel().get().size(distance, 2, true), distance);
        }
        return new TouchShape.Step(params.followGround() ? projectile.position() : projectile.getBoundingBox().getCenter(), way,
                params.growth().at(projectile.tickCount) / params.growth().to(), projectile.position().distanceTo(origin));
    }

    /** @param spent quien ya ha recibido su golpe y no recibe mas, o null: uno cada medio segundo */
    private static List<LivingEntity> hurt(ServerLevel level, LivingEntity caster, NinjaProjectile projectile, Params params, AABB search,
            Set<UUID> spent, ToDoubleFunction<Entity> damage, Predicate<Entity> reached) {
        if (params.damage() <= 0) {
            return List.of();
        }
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != caster && e.isAlive() && e.isAffectedByPotions() && !e.isSpectator()
                        && !(params.damageOnce() && e.isPassengerOfSameVehicle(caster)) // la gastaria su propio caballo
                        && (spent == null || !spent.contains(e.getUUID())) && reached.test(e));
        for (LivingEntity target : targets) {
            Vec3 motion = target.getDeltaMovement();
            if (target.hurt(level.damageSources().indirectMagic(projectile, caster), (float) damage.applyAsDouble(target)) && spent != null) {
                spent.add(target.getUUID()); // si aun es inmune por otro golpe, se vuelve a intentar
            }
            target.setDeltaMovement(motion);
            params.victimEffects().forEach(effect -> effect.applyTo(target));
            if (target.isAlive() && params.instakill()
                    .filter(tag -> target.getType().is(TagKey.create(Registries.ENTITY_TYPE, tag))).isPresent()) {
                target.kill();
            }
        }
        for (RockBallEntity ball : level.getEntitiesOfClass(RockBallEntity.class, search, reached)) {
            if (ball.invulnerableTime == 0 && (spent == null || spent.add(ball.getUUID()))) { // a Chibaku Tensei se le puede romper la bola desde fuera (DJT-508)
                ball.invulnerableTime = 10;
                ball.hurt(level.damageSources().indirectMagic(projectile, caster), params.damage());
            }
        }
        return targets;
    }

    /** Cuanto se acerca a la victima mas cercana el dibujo de {@code damageOnce}. */
    private static final double OPENING_REACH = 2.5D;

    /**
     * Donde se abre al alcanzar a alguien (DJT-408): hacia la victima mas cercana y sin cruzar muros. Con ella a menos de cinco
     * bloques golpea nada mas salir, y alli mismo taparia la vista a quien lanza.
     */
    private static Vec3 openingSpot(ServerLevel level, NinjaProjectile projectile, List<LivingEntity> hurt) {
        Vec3 from = projectile.getBoundingBox().getCenter();
        Vec3 way = hurt.stream().map(target -> target.getBoundingBox().getCenter().subtract(from))
                .min(Comparator.comparingDouble(Vec3::lengthSqr)).orElse(Vec3.ZERO);
        Vec3 to = from.add(way.normalize().scale(Math.min(OPENING_REACH, way.length())));
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile)).getLocation();
    }

    /** El bloque y sus cuatro vecinos, como el datapack. Solo agua suelta y quieta, y nunca encima de nadie. */
    private static void freezeBelow(ServerLevel level, BlockPos below) {
        for (BlockPos pos : List.of(below, below.north(), below.south(), below.east(), below.west())) {
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().isSourceOfType(Fluids.WATER) && state.canBeReplaced()
                    && level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            }
        }
    }

    /**
     * El aura de vuelo del datapack: entidades cercanas arden ({@code Fire set value N} cada
     * tick) y el suelo inflamable bajo el proyectil prende (cruz de 1 bloque, como el original).
     */
    private static void flightAura(ServerLevel level, LivingEntity caster, NinjaProjectile projectile,
            Params params) {
        if (params.radius() <= 0) {
            return;
        }
        if (params.fireTicks() > 0) {
            for (Entity entity : level.getEntities(projectile,
                    projectile.getBoundingBox().inflate(params.radius()),
                    e -> e instanceof LivingEntity && e != caster)) {
                entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), params.fireTicks()));
            }
        }
        if (params.igniteGround() && farEnoughToIgnite(projectile.getBoundingBox().getCenter(),
                caster.getEyePosition(), params.followGround() ? MIN_WAVE_IGNITE_DISTANCE : MIN_IGNITE_DISTANCE)) {
            BlockPos base = params.followGround()
                    ? groundIgnitionOrigin(projectile.getBoundingBox())
                    : ignitionOrigin(projectile.getBoundingBox());
            igniteIfBurnable(level, base);
            igniteIfBurnable(level, base.north());
            igniteIfBurnable(level, base.south());
            igniteIfBurnable(level, base.east());
            igniteIfBurnable(level, base.west());
        }
    }

    /**
     * Bloque donde se prende el suelo: el del <b>centro</b> de la caja (F11/DJT-245), como el {@code setblock ~ ~0 ~}
     * del datapack, que corria en la posicion del marcador, a la altura de los ojos.
     *
     * <p>Antes se usaba {@code blockPosition()}, que es la <b>base</b> de la caja. Mientras la caja era la de 0.25 daba
     * igual, pero desde DJT-241 crece hacia abajo conservando el centro: con la Gran bola de fuego (1.94) la base cae
     * en la fila de los pies de quien lanza, y en el tick 0 se prendia su propio bloque y la cruz de alrededor.
     */
    /**
     * Distancia minima a los ojos de quien lanza para prender el suelo (F11/DJT-246). Pegado a un arbusto, a un
     * escalon o a un muro, el primer bloque prendido quedaba junto a su cara y la textura del fuego le tapaba media
     * pantalla. El datapack hacia lo mismo; aqui se renuncia al primer metro y medio de llamas a cambio de ver.
     * Por distancia y no por ticks: vale igual para una bala rapida que para una lenta.
     */
    static final double MIN_IGNITE_DISTANCE = 2.0D;

    /**
     * La de una ola a ras de suelo (F11/DJT-302). Deja el fuego en linea recta desde los pies de quien la lanza, y a dos
     * bloques las primeras llamas le tapaban la mitad baja de la pantalla.
     */
    static final double MIN_WAVE_IGNITE_DISTANCE = 5.0D;

    /** Lo que tarda en crecer si el jutsu no lo dice. */
    private static final int DEFAULT_GROW_TICKS = 20;

    /** Si la bala ya esta lo bastante lejos de quien la lanza como para prender el suelo (DJT-246). */
    static boolean farEnoughToIgnite(Vec3 projectileCenter, Vec3 casterEyes, double distance) {
        return projectileCenter.distanceToSqr(casterEyes) >= distance * distance;
    }

    /**
     * Coloca un proyectil a ras de suelo delante de quien lo lanza y lo lanza en horizontal (DJT-247): sale de los
     * pies, no de los ojos, en la direccion en que mira. Mirando al cielo o al suelo, cuenta solo el rumbo.
     */
    private static void launchAlongGround(NinjaProjectile projectile, LivingEntity caster, float speed) {
        Vec3 look = caster.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-6D) {
            flat = Vec3.directionFromRotation(0.0F, caster.getYRot());
        }
        flat = flat.normalize();
        double ahead = Math.max(1.0D, projectile.getBbWidth() / 2.0D + 0.6D);
        projectile.setPos(caster.getX() + flat.x * ahead, caster.getY(), caster.getZ() + flat.z * ahead);
        projectile.withFollowGround(true);
        projectile.launch(flat, speed);
    }

    /**
     * Para un proyectil a ras de suelo (DJT-247): el bloque de la fila de su base, que es el aire justo encima del
     * suelo. El centro de una ola alta quedaria en el aire, donde el fuego no aguanta.
     */
    static BlockPos groundIgnitionOrigin(AABB box) {
        Vec3 center = box.getCenter();
        return BlockPos.containing(center.x, box.minY + 0.01D, center.z);
    }

    static BlockPos ignitionOrigin(AABB box) {
        return BlockPos.containing(box.getCenter());
    }

    /** Prende un bloque de aire si el fuego puede sobrevivir ahi (el {@code burnable_void} del datapack). */
    private static void igniteIfBurnable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
        }
    }

    /**
     * El item del mod con el modelo 3D de la tecnica. Si la tecnica no tiene numero de modelo, cae al
     * {@code displayItem} de vanilla en vez de dibujar un pergamino generico volando.
     */
    static ItemStack worldModelStack(String jutsuId, String fallbackItem) {
        int modelData = JutsuModelData.worldModelOf(jutsuId);
        if (modelData == 0) {
            return displayStack(fallbackItem);
        }
        ItemStack stack = new ItemStack(ModItems.JUTSU.get());
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(modelData));
        return stack;
    }

    private static ItemStack displayStack(String itemId) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        Item item = id == null ? Items.SNOWBALL : BuiltInRegistries.ITEM.getOptional(id).orElse(Items.SNOWBALL);
        return new ItemStack(item);
    }
}
