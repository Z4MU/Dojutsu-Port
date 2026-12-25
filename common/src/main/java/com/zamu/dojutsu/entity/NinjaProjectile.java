package com.zamu.dojutsu.entity;

import com.mojang.logging.LogUtils;
import com.zamu.dojutsu.dojutsu.ability.PretaBarrier;
import com.zamu.dojutsu.core.identity.PlayerRef;
import com.zamu.dojutsu.registry.ModEntities;
import com.zamu.dojutsu.util.ProjectileMath;
import com.zamu.dojutsu.util.RaycastHelper;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;

/**
 * Proyectil ninja reutilizable (F4/DJT-070). Base compartida por los sistemas de tecnica
 * (jutsu F4, dojutsu F5, sage F6, throwing/bijuu F7+): reemplaza el patron de armor stands
 * teletransportados del datapack (S06-R5/S16-R1) por una entidad real con colision de verdad.
 *
 * <p>Contrato:
 * <ul>
 *   <li><b>Fisica configurable:</b> velocidad inicial ({@link #launch}), gravedad opcional y
 *       vida maxima ({@link #withGravity}, {@link #withLifetime}); la fisica pura vive en
 *       {@link ProjectileMath} (testeable sin Minecraft). Sin friccion: el proyectil mantiene
 *       su velocidad, fiel a los armor stands de velocidad constante del datapack (por eso
 *       {@link #tick()} implementa la fisica propia en vez de heredar la del throwable
 *       vanilla, que frena un 1% por tick y un 20% en agua).</li>
 *   <li><b>Impacto por raycast de segmento</b> ({@link RaycastHelper}): sin tunneling a alta
 *       velocidad; con dos entidades en la trayectoria gana la mas cercana; puede impactar en
 *       el mismo tick del spawn. Deteccion <b>solo en servidor</b>; el cliente solo interpola.</li>
 *   <li><b>Dueno por UUID</b> (DJT-020): nunca una referencia dura; el dueno puede ser un
 *       jugador o cualquier entidad (caster generico, S17-R3). Si el dueno se desconecta, el
 *       proyectil sigue su vuelo y el callback decide que hacer con un dueno irresoluble.
 *       El dueno nunca es golpeado por su propio proyectil (igual que en el datapack).</li>
 *   <li><b>Callback de impacto</b> ({@link #withImpactCallback}): las familias de efecto de F4
 *       (DJT-076) enchufan aqui su logica; el punto exacto es {@code hit.getLocation()}. Tras
 *       el callback el proyectil se descarta (un impacto, un efecto).</li>
 *   <li><b>Transitoria, no persistente:</b> {@link #shouldBeSaved()} es {@code false} — nunca
 *       se guarda con el chunk (recargar el mundo la elimina) y expira sola por vida maxima o
 *       al caer al vacio.</li>
 * </ul>
 *
 * <p>Base {@link ThrowableItemProjectile}: es la clase vanilla con constructor publico (el de
 * {@code Projectile} es package-private en el jar comun; NeoForge lo ensancha por AT, pero
 * {@code common} compila contra vanilla) y aporta el item de display sincronizado + el
 * contrato {@code ItemSupplier} del {@code ThrownItemRenderer}. {@link #withDisplayItem}
 * cambia el aspecto por proyectil (default: bola de nieve); los assets reales del resource
 * pack se portan por fase (ver handoff F3).
 *
 * <p>Limitacion documentada: al no ejecutar {@code Projectile.tick()} (sus flags
 * {@code hasBeenShot}/{@code leftOwner} son privados), no se emite el game event
 * {@code PROJECTILE_SHOOT} (sensores sculk). Se revisara si algun sistema lo necesita.
 */
public class NinjaProjectile extends ThrowableItemProjectile {

    /** Reaccion al impacto, enchufable por el sistema que dispara (server-side). */
    @FunctionalInterface
    public interface ImpactCallback {

        /**
         * Invocado en el servidor al primer impacto (bloque o entidad), antes del descarte.
         *
         * @param projectile el proyectil que impacto (posicion, dueno, nivel)
         * @param hit        resultado del raycast; el punto exacto es {@code hit.getLocation()}
         */
        void onImpact(NinjaProjectile projectile, HitResult hit);
    }

    /**
     * Logica por tick de vuelo (server-side), enchufable — p. ej. el aura de fuego del gran
     * fireball, que incendiaba lo cercano DURANTE el vuelo (F4/DJT-076). Mismo patron y misma
     * politica de aislamiento que el tick de {@code AbilityAnchor}: si lanza excepcion, el
     * proyectil se descarta (fallaria cada tick).
     */
    @FunctionalInterface
    public interface FlightTick {

        /** Invocado cada tick de servidor mientras el proyectil vuela (antes de moverse). */
        void onTick(NinjaProjectile projectile);
    }

    /** Vida maxima por defecto: 100 ticks (5 s), sobrescribible con {@link #withLifetime}. */
    public static final int DEFAULT_LIFETIME_TICKS = 100;

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Gravedad sincronizada: el cliente interpola con la misma fisica que el servidor, asi
     * que la gravedad debe viajar con la entidad (si fuese un campo solo-servidor, las
     * trayectorias curvas darian saltos visuales en cada sync).
     */
    private static final EntityDataAccessor<Float> DATA_GRAVITY =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);

    /**
     * Lado de la hitbox de este proyectil en bloques (F11/DJT-241); 0 = el de la {@code EntityType} (0.25).
     * Sincronizado para que el cliente vea la misma caja (F3+B) y centre el modelo en ella.
     */
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);

    /** Estela visual ({@link ProjectileTrail#id()}): cada cliente la pinta por su cuenta (F11/DJT-241). */
    private static final EntityDataAccessor<Byte> DATA_TRAIL =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.BYTE);

    /** Radio de la estela si no es el de la caja (DJT-315): un disco es mucho mas ancho que su bola. 0 = el de la caja. */
    private static final EntityDataAccessor<Float> DATA_TRAIL_RADIUS =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);

    /** Cuanta estela suelta, de 0 a 1 (F11/DJT-330): si es lenta, toda se amontona entre ella y quien lanza. */
    private static final EntityDataAccessor<Float> DATA_TRAIL_DENSITY =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);

    // Animacion del modelo 3D (F11/DJT-243). Sincronizada: el cliente no tiene los JSON de jutsu.
    private static final EntityDataAccessor<Float> DATA_SPIN =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PULSE_AMPLITUDE =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PULSE_RATE =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_OVERSHOOT =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_FRAMES =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FRAME_TICKS =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.BYTE);

    /** Avanza a ras de suelo (F11/DJT-247). Sincronizado: el cliente sigue el terreno con la misma logica. */
    private static final EntityDataAccessor<Boolean> DATA_FOLLOW_GROUND =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.BOOLEAN);

    // Crecimiento en vuelo (F11/DJT-302). Sincronizado: cliente y servidor calculan el mismo tamano a cada edad.
    private static final EntityDataAccessor<Float> DATA_GROW_TO =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GROW_TICKS =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GROW_DELAY =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.INT);

    /** Giro de disco y su inclinacion ({@link ProjectileSpin}, F11/DJT-312). */
    private static final EntityDataAccessor<Boolean> DATA_DISC =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_TILT =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.FLOAT);

    /** No se dibuja: lo pintan las particulas de su habilidad (DJT-359). */
    private static final EntityDataAccessor<Boolean> DATA_HIDDEN =
            SynchedEntityData.defineId(NinjaProjectile.class, EntityDataSerializers.BOOLEAN);

    /** Hitbox maxima admitida: por encima ya no es un proyectil, es un area. */
    public static final float MAX_HITBOX_SIZE = 4.0F;

    private int maxLifetimeTicks = DEFAULT_LIFETIME_TICKS;
    private ImpactCallback impactCallback;
    private FlightTick flightTick;
    private java.util.function.Consumer<NinjaProjectile> expireCallback;
    private boolean stopInWater;
    private boolean throughEntities;
    private boolean deflectable = true;
    private boolean absorbable;
    private Runnable absorbedCallback;
    private UUID ownerUuid;

    public NinjaProjectile(EntityType<? extends NinjaProjectile> type, Level level) {
        super(type, level);
    }

    /**
     * Crea un proyectil en la posicion de los ojos del dueno, listo para configurar
     * (withers) y lanzar ({@link #launch}). No lo anade al mundo: el llamador hace
     * {@code level.addFreshEntity(...)} tras configurarlo.
     */
    public static NinjaProjectile create(ServerLevel level, Entity owner) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(owner, "owner");
        NinjaProjectile projectile = new NinjaProjectile(ModEntities.NINJA_PROJECTILE.get(), level);
        projectile.setOwner(owner);
        Vec3 eye = owner.getEyePosition();
        projectile.setPos(eye.x, eye.y - 0.1D, eye.z);
        return projectile;
    }

    // ------------------------------------------------------------------
    // Configuracion fluida (server-side, antes de spawnear)
    // ------------------------------------------------------------------

    /** Gravedad como resta por tick sobre Y ({@code >= 0}; 0 = vuelo rectilineo, el default). */
    public NinjaProjectile withGravity(double gravityPerTick) {
        ProjectileMath.requireValidGravity(gravityPerTick);
        this.entityData.set(DATA_GRAVITY, (float) gravityPerTick);
        return this;
    }

    /** Vida maxima en ticks ({@code > 0}); al agotarse el proyectil expira sin impactar. */
    public NinjaProjectile withLifetime(int maxLifetimeTicks) {
        ProjectileMath.requireValidLifetime(maxLifetimeTicks);
        this.maxLifetimeTicks = maxLifetimeTicks;
        return this;
    }

    /** Reaccion al impacto (server-side). Sin callback, el impacto solo descarta el proyectil. */
    public NinjaProjectile withImpactCallback(ImpactCallback callback) {
        this.impactCallback = Objects.requireNonNull(callback, "callback");
        return this;
    }

    /** Logica por tick de vuelo (server-side), p. ej. un aura alrededor del proyectil. */
    public NinjaProjectile withFlightTick(FlightTick callback) {
        this.flightTick = Objects.requireNonNull(callback, "callback");
        return this;
    }

    /**
     * Lado de la hitbox en bloques (F11/DJT-241). Por defecto mide 0.25, como una bola de nieve; un modelo 3D
     * grande necesita una caja de su tamano o atraviesa a los mobs sin tocarlos. Conserva el <b>centro</b>: el
     * proyectil sigue saliendo de los ojos del dueno aunque la caja crezca.
     */
    public NinjaProjectile withHitboxSize(float size) {
        if (!(size > 0.0F) || size > MAX_HITBOX_SIZE) {
            throw new IllegalArgumentException("hitbox fuera de (0, " + MAX_HITBOX_SIZE + "]: " + size);
        }
        Vec3 center = this.getBoundingBox().getCenter();
        this.entityData.set(DATA_SIZE, size);
        this.refreshDimensions();
        this.setPos(center.x, center.y - size / 2.0D, center.z);
        return this;
    }

    /**
     * Se detiene al tocar agua (F11/DJT-242), como 19 de los 23 proyectiles del datapack, cuyo {@code move}
     * marcaba impacto si el bloque de delante era {@code #dojutsu:waters}. El impacto llega al callback como un
     * {@code BlockHitResult} sobre el bloque de agua. Por defecto lo atraviesa (un kunai cruza el agua).
     */
    public NinjaProjectile withStopInWater(boolean stop) {
        this.stopInWater = stop;
        return this;
    }

    /** Atraviesa a las entidades sin golpearlas; solo choca con bloques (F11/DJT-318). */
    public NinjaProjectile withThroughEntities(boolean through) {
        this.throughEntities = through;
        return this;
    }

    /** Si Shinra Tensei lo puede desviar (DJT-502); los que no se ven son guias de su habilidad, no proyectiles. */
    public NinjaProjectile withDeflectable(boolean deflectable) {
        this.deflectable = deflectable;
        return this;
    }

    public boolean deflectable() {
        return this.deflectable && !this.hidden();
    }

    /** Si Preta se lo traga (DJT-504). Hay que decirlo: un kunai usa este mismo proyectil. */
    public NinjaProjectile withAbsorbable(boolean absorbable) {
        this.absorbable = absorbable;
        return this;
    }

    /** De quien es ahora: quien lo lanzo, o quien lo desvio con Shinra Tensei (DJT-502). */
    public LivingEntity shooter(LivingEntity thrower) {
        return this.getOwner() instanceof LivingEntity owner ? owner : thrower;
    }

    /** Lo mismo, para lo que solo lanzan jugadores. */
    public ServerPlayer shooter(ServerPlayer thrower) {
        return this.getOwner() instanceof ServerPlayer owner ? owner : thrower;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !this.throughEntities && super.canHitEntity(target);
    }

    /** Reaccion al agotarse la vida en vuelo, sin impactar (server-side), justo antes del descarte (F11/DJT-242). */
    public NinjaProjectile withExpireCallback(java.util.function.Consumer<NinjaProjectile> callback) {
        this.expireCallback = Objects.requireNonNull(callback, "callback");
        return this;
    }

    /** Lo que hay que soltar si Preta se lo traga (server-side): entonces ni golpea ni se agota (DJT-411). */
    public NinjaProjectile withAbsorbedCallback(Runnable callback) {
        this.absorbedCallback = Objects.requireNonNull(callback, "callback");
        return this;
    }

    /** Estela visual en vuelo y estallido al impactar (F11/DJT-241). */
    public NinjaProjectile withTrail(ProjectileTrail trail) {
        this.entityData.set(DATA_TRAIL, Objects.requireNonNull(trail, "trail").id());
        return this;
    }

    /**
     * Avanza a ras de suelo en vez de volar (F11/DJT-247): sigue el terreno, sube escalones de un bloque, baja
     * desniveles y choca con muros de dos o mas ({@link GroundFollow}). Sin gravedad propia: la altura la da el
     * suelo. Quien lo lanza debe colocarlo a ras de suelo y lanzarlo en horizontal.
     */
    public NinjaProjectile withFollowGround(boolean follow) {
        this.entityData.set(DATA_FOLLOW_GROUND, follow);
        return this;
    }

    /** Si avanza a ras de suelo (sincronizado). */
    public boolean followsGround() {
        return this.entityData.get(DATA_FOLLOW_GROUND);
    }

    /** Crece mientras avanza, modelo y hitbox a la vez (F11/DJT-302). La hitbox se queda en {@link #MAX_HITBOX_SIZE}. */
    public NinjaProjectile withGrowth(ProjectileGrowth growth) {
        this.entityData.set(DATA_GROW_TO, growth.to());
        this.entityData.set(DATA_GROW_TICKS, growth.ticks());
        this.entityData.set(DATA_GROW_DELAY, growth.delay());
        return this;
    }

    /** Como crece (sincronizado). */
    public ProjectileGrowth growth() {
        return new ProjectileGrowth(this.entityData.get(DATA_GROW_TO), this.entityData.get(DATA_GROW_TICKS),
                this.entityData.get(DATA_GROW_DELAY));
    }

    /**
     * Ajusta la caja al tamano de esta edad. Al volar conserva el <b>centro</b>, para no desviarse; a ras de suelo
     * conserva los pies, para crecer hacia arriba y no enterrarse.
     */
    private void grow() {
        if (this.entityData.get(DATA_GROW_TO) <= 1.0F) {
            return;
        }
        Vec3 center = this.getBoundingBox().getCenter();
        this.refreshDimensions();
        if (!this.followsGround()) {
            this.setPos(center.x, center.y - this.getBbHeight() / 2.0D, center.z);
        }
    }

    /** Como se anima el modelo 3D en vuelo (F11/DJT-243); sin llamarlo, la animacion de siempre. */
    public NinjaProjectile withAnimation(ProjectileAnimationSpec animation) {
        Objects.requireNonNull(animation, "animation");
        this.entityData.set(DATA_SPIN, animation.spinDegreesPerTick());
        this.entityData.set(DATA_PULSE_AMPLITUDE, animation.pulseAmplitude());
        this.entityData.set(DATA_PULSE_RATE, animation.pulseRate());
        this.entityData.set(DATA_OVERSHOOT, animation.overshoot());
        this.entityData.set(DATA_FRAMES, (byte) animation.frames());
        this.entityData.set(DATA_FRAME_TICKS, (byte) animation.frameTicks());
        return this;
    }

    /** La animacion del modelo 3D (sincronizada, la lee el renderer del cliente). */
    public ProjectileAnimationSpec animation() {
        return new ProjectileAnimationSpec(this.entityData.get(DATA_SPIN),
                this.entityData.get(DATA_PULSE_AMPLITUDE), this.entityData.get(DATA_PULSE_RATE),
                this.entityData.get(DATA_OVERSHOOT), this.entityData.get(DATA_FRAMES),
                this.entityData.get(DATA_FRAME_TICKS));
    }

    /** Sobre que eje gira (F11/DJT-312); sin llamarlo, sobre el de vuelo. */
    public NinjaProjectile withSpin(ProjectileSpin spin) {
        this.entityData.set(DATA_DISC, spin.disc());
        this.entityData.set(DATA_TILT, spin.tilt());
        return this;
    }

    public ProjectileSpin spin() {
        return new ProjectileSpin(this.entityData.get(DATA_DISC), this.entityData.get(DATA_TILT));
    }

    public NinjaProjectile withTrailRadius(float blocks) {
        this.entityData.set(DATA_TRAIL_RADIUS, blocks);
        return this;
    }

    public NinjaProjectile withTrailDensity(float density) {
        this.entityData.set(DATA_TRAIL_DENSITY, Math.clamp(density, 0.0F, 1.0F));
        return this;
    }

    private double trailRadius() {
        float own = this.entityData.get(DATA_TRAIL_RADIUS);
        return own > 0.0F ? own : this.getBbWidth() / 2.0D;
    }

    /** La estela de este proyectil (sincronizada, la lee tambien el cliente). */
    public ProjectileTrail trail() {
        return ProjectileTrail.fromId(this.entityData.get(DATA_TRAIL));
    }

    /** Item con el que se renderiza el proyectil (default: bola de nieve). */
    public NinjaProjectile withDisplayItem(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("el item de display no puede estar vacio");
        }
        this.setItem(stack.copyWithCount(1));
        return this;
    }

    /** Sin dibujo propio: solo se ven sus particulas (DJT-359). */
    public NinjaProjectile withoutItem() {
        this.entityData.set(DATA_HIDDEN, true);
        return this;
    }

    /** Si no hay que dibujarlo (sincronizado, lo lee el renderer). */
    public boolean hidden() {
        return this.entityData.get(DATA_HIDDEN);
    }

    /** Lanza el proyectil en una direccion con la velocidad dada (bloques/tick), sin dispersion. */
    public void launch(Vec3 direction, float speed) {
        Objects.requireNonNull(direction, "direction");
        this.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
    }

    // ------------------------------------------------------------------
    // Dueno por UUID
    // ------------------------------------------------------------------

    @Override
    public void setOwner(Entity owner) {
        super.setOwner(owner);
        this.ownerUuid = owner != null ? owner.getUUID() : null;
    }

    /** UUID del dueno (jugador o entidad), disponible aunque este offline/descargado. */
    public Optional<UUID> ownerUuid() {
        return Optional.ofNullable(this.ownerUuid);
    }

    /** El dueno como referencia de jugador, para resolverlo con seguridad si esta online. */
    public Optional<PlayerRef> ownerRef() {
        return ownerUuid().map(PlayerRef::of);
    }

    // ------------------------------------------------------------------
    // Ciclo de vida
    // ------------------------------------------------------------------

    /**
     * Fisica propia (sin friccion) + raycast + expiracion. Reemplaza por completo el tick del
     * throwable vanilla: {@code baseTick} conserva el mantenimiento del {@code Entity}
     * (vacio, fuego, portales); la deteccion de impacto y la expiracion corren solo en
     * servidor; el avance corre en ambos lados para que el cliente interpole suave.
     */
    @Override
    public void tick() {
        this.baseTick();
        if (this.isRemoved()) {
            return;
        }

        this.grow();

        // Deteccion y expiracion: solo con autoridad de servidor.
        if (!this.level().isClientSide) {
            if (ProjectileMath.isExpired(this.tickCount, this.maxLifetimeTicks)) {
                if (this.expireCallback != null) {
                    try {
                        this.expireCallback.accept(this);
                    } catch (RuntimeException e) {
                        LOGGER.error("[Dojutsu] Fallo el callback de expiracion del proyectil {}", this.getId(), e);
                    }
                }
                this.discard();
                return;
            }
            if (this.absorbable && PretaBarrier.absorb(this)) {
                if (this.absorbedCallback != null) {
                    this.absorbedCallback.run();
                }
                return; // antes que su aura y que el golpe
            }
            if (this.flightTick != null) {
                try {
                    this.flightTick.onTick(this);
                } catch (RuntimeException e) {
                    // Aislamiento de fallos (politica de EP-ENTITY): un aura rota no debe fallar cada tick.
                    LOGGER.error("[Dojutsu] Fallo el tick de vuelo del proyectil {}; se descarta", this.getId(), e);
                    this.discard();
                    return;
                }
                if (this.isRemoved()) {
                    return; // el aura puede decidir descartar
                }
            }
            // Con hitbox propia el rayo sale del centro de la caja y engorda a los objetivos con su medio lado
            // (F11/DJT-241). Sin ella, la colision de siempre: no cambia nada para el resto de proyectiles.
            // El agua (DJT-242) tambien necesita el rayo propio: el de vanilla no mira fluidos.
            // A ras de suelo (DJT-247) los impactos se deciden dentro de moveAlongGround: el rayo recto chocaria con
            // cada escalon que la ola tiene que subir.
            if (!this.followsGround()) {
                HitResult hit = this.entityData.get(DATA_SIZE) > 0.0F || this.stopInWater
                        ? RaycastHelper.firstHitAlongMotion(this, this::canHitEntity, this.getBbWidth() / 2.0D,
                                this.stopInWater)
                        : RaycastHelper.firstHitAlongMotion(this, this::canHitEntity);
                if (hit.getType() != HitResult.Type.MISS) {
                    this.onHit(hit);
                    return; // onHit descarta; no avanzar tras impactar
                }
            }
        }

        // Avance + gravedad en ambos lados: el cliente interpola entre syncs con la misma fisica.
        Vec3 centerBefore = this.getBoundingBox().getCenter();
        if (this.followsGround()) {
            if (!this.moveAlongGround()) {
                return; // impacto (servidor) o muro (el cliente se queda quieto; el servidor ya la descarta)
            }
        } else {
            Vec3 next = ProjectileMath.advance(this.position(), this.getDeltaMovement());
            this.setPos(next.x, next.y, next.z);
        }
        // Estela (F11/DJT-241): solo pinta en el cliente. Los dos primeros ticks el proyectil esta en la cara de
        // quien lo lanza; ahi las particulas solo taparian la vista.
        if (this.level().isClientSide && this.tickCount >= 2) {
            ProjectileTrailFx.emitTrail(this.level(), this.trail(), centerBefore,
                    this.getBoundingBox().getCenter(), this.trailRadius(),
                    this.entityData.get(DATA_TRAIL_DENSITY), this.random);
        }
        if (this.level().isClientSide && ProjectileTrail.flightSoundDue(this.tickCount)) {
            ProjectileTrailFx.flightSound(this.level(), this.trail(), this, this.random);
        }
        if (!this.followsGround()) { // a ras de suelo la altura la pone el terreno, no la gravedad
            this.setDeltaMovement(ProjectileMath.applyGravity(
                    this.getDeltaMovement(), this.entityData.get(DATA_GRAVITY)));
        }
        // Rumbo y cabeceo siguen a la velocidad (F11/DJT-240). Este tick sustituye entero al de vanilla y se
        // habia quedado sin esta linea, asi que los angulos solo se fijaban una vez, al lanzar. Sin ella, un
        // modelo 3D orientado por NinjaProjectileRenderer llevaria la nariz rigida mientras cae en arco.
        this.updateRotation();
        this.checkInsideBlocks();
    }

    /**
     * Un paso a ras de suelo (DJT-247), en servidor y cliente. En el servidor decide tambien los impactos: muro,
     * entidad en el tramo y agua (si {@code stopInWater}). Devuelve {@code false} si no hay que seguir este tick.
     */
    private boolean moveAlongGround() {
        Vec3 motion = this.getDeltaMovement();
        double nextX = this.getX() + motion.x;
        double nextZ = this.getZ() + motion.z;
        GroundFollow.Step step = GroundFollow.next(this.terrain(), nextX, nextZ, this.getY());
        Vec3 from = this.getBoundingBox().getCenter();
        Vec3 to = new Vec3(nextX, step.feetY() + this.getBbHeight() / 2.0D, nextZ);
        if (!this.level().isClientSide) {
            if (step.kind() == GroundFollow.Kind.WALL) {
                BlockPos wall = BlockPos.containing(nextX, this.getY() + GroundFollow.STEP_UP, nextZ);
                // El impacto se da donde esta ahora la ola, no en nextX/nextZ: eso ya es dentro del muro, y las
                // particulas del estallido nacian enterradas (DJT-301).
                this.onHit(new BlockHitResult(from,
                        Direction.getNearest(-motion.x, 0.0D, -motion.z), wall, false));
                return false;
            }
            EntityHitResult entityHit = RaycastHelper.firstEntityAlongSegment(this, this::canHitEntity, from, to,
                    this.getBbWidth() / 2.0D);
            if (entityHit != null) {
                this.onHit(entityHit);
                return false;
            }
            BlockPos feet = BlockPos.containing(nextX, step.feetY() + 0.1D, nextZ);
            if (this.stopInWater && this.level().getFluidState(feet).is(FluidTags.WATER)) {
                this.onHit(new BlockHitResult(new Vec3(nextX, step.feetY() + 0.1D, nextZ), Direction.UP, feet, false));
                return false;
            }
        } else if (step.kind() == GroundFollow.Kind.WALL) {
            return false;
        }
        this.setPos(nextX, step.feetY(), nextZ);
        return true;
    }

    /** El terreno visto por {@link GroundFollow}: bloques con colision, sin fluidos (el agua la mira aparte). */
    private GroundFollow.Terrain terrain() {
        Level level = this.level();
        return new GroundFollow.Terrain() {
            @Override
            public boolean isSolid(double x, double y, double z) {
                BlockPos pos = BlockPos.containing(x, y, z);
                VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
                return !shape.isEmpty() && y - pos.getY() < shape.max(Direction.Axis.Y);
            }

            @Override
            public OptionalDouble groundTop(double x, double fromY, double toY, double z) {
                BlockHitResult hit = level.clip(new ClipContext(new Vec3(x, fromY, z), new Vec3(x, toY, z),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, NinjaProjectile.this));
                return hit.getType() == HitResult.Type.MISS ? OptionalDouble.empty()
                        : OptionalDouble.of(hit.getLocation().y);
            }
        };
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result); // despacha onHitEntity/onHitBlock (interacciones vanilla del bloque)
        if (this.impactCallback != null) {
            try {
                this.impactCallback.onImpact(this, result);
            } catch (RuntimeException e) {
                // Aislamiento de fallos (mismo principio que DomainEventBus): un callback roto
                // no debe impedir el descarte, o el proyectil re-impactaria cada tick.
                LOGGER.error("[Dojutsu] Fallo el callback de impacto del proyectil {}", this.getId(), e);
            }
        }
        this.discard();
    }

    /**
     * Posicion que manda el servidor cada 10 ticks (solo cliente). Vanilla la aplica tal cual, y como los dos relojes no
     * van a la par, llega un tick adelantada o atrasada: el proyectil se paraba un instante o saltaba dos bloques aunque
     * fuera por su sitio. Si solo es ese desfase, se ignora; si de verdad se ha desviado, se corrige (DJT-301).
     */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!ProjectileMath.isClockSkew(this.position(), new Vec3(x, y, z), this.getDeltaMovement(),
                this.followsGround())) {
            super.lerpTo(x, y, z, yaw, pitch, steps);
        }
    }

    /** Transitoria: nunca se persiste con el chunk (DoD de la ficha: desaparece al recargar). */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    // ------------------------------------------------------------------
    // Sync / render
    // ------------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder); // el item de display del throwable vanilla
        builder.define(DATA_GRAVITY, 0.0F);
        builder.define(DATA_SIZE, 0.0F);
        builder.define(DATA_GROW_TO, ProjectileGrowth.NONE.to());
        builder.define(DATA_GROW_TICKS, ProjectileGrowth.NONE.ticks());
        builder.define(DATA_GROW_DELAY, ProjectileGrowth.NONE.delay());
        builder.define(DATA_TRAIL, ProjectileTrail.NONE.id());
        builder.define(DATA_TRAIL_RADIUS, 0.0F);
        builder.define(DATA_TRAIL_DENSITY, 1.0F);
        builder.define(DATA_FOLLOW_GROUND, false);
        builder.define(DATA_DISC, false);
        builder.define(DATA_TILT, 0.0F);
        builder.define(DATA_HIDDEN, false);
        ProjectileAnimationSpec base = ProjectileAnimationSpec.DEFAULT;
        builder.define(DATA_SPIN, base.spinDegreesPerTick());
        builder.define(DATA_PULSE_AMPLITUDE, base.pulseAmplitude());
        builder.define(DATA_PULSE_RATE, base.pulseRate());
        builder.define(DATA_OVERSHOOT, base.overshoot());
        builder.define(DATA_FRAMES, (byte) base.frames());
        builder.define(DATA_FRAME_TICKS, (byte) base.frameTicks());
    }

    /** La caja de {@link #withHitboxSize}, o la de la {@code EntityType} si no se fijo ninguna. */
    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // entityData es null si vanilla pregunta durante el constructor de Entity
        float size = this.entityData == null ? 0.0F : this.entityData.get(DATA_SIZE);
        if (size <= 0.0F) {
            return super.getDimensions(pose);
        }
        float grown = Math.min(size * this.growth().at(this.tickCount), MAX_HITBOX_SIZE);
        return EntityDimensions.fixed(grown, grown);
    }

    /** El cliente recibe el tamano despues de crear la entidad: hay que recalcular la caja al llegar. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SIZE.equals(key)) {
            this.refreshDimensions();
        }
    }

    /** Item mostrado por el {@code ThrownItemRenderer} si nadie configura otro. */
    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }
}
