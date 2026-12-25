package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.entity.RockBallEntity;
import dev.architectury.event.events.common.EntityEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * Una bola de Chibaku Tensei en marcha y a quien lleva dentro (DJT-508). Todo en el servidor.
 *
 * <p>Medio segundo de manos juntas, dos segundos subiendo, en los que la victima aun puede defenderse, y cinco encerrada. Al acabar
 * revienta con dano. Si se rompe antes (12 golpes desde dentro, 60 de dano desde fuera, o si cae quien la lanzo) se abre <b>sin
 * dano</b> y todos bajan despacio.
 *
 * <p>Nadie puede quedarse arriba: el encierro es un estado que caduca, de donde salio cada uno se guarda con el mundo
 * ({@link ChibakuReturns}), y al soltarlo se mira que tenga suelo debajo ({@link ChibakuFall}).
 */
public final class ChibakuPrison {

    static final int RISE_AT = 12;
    static final int CLOSE_AT = 50;
    static final int CRACK_AT = 150;
    static final int BURST_AT = 160;
    /** Cada cuanto llegan mas losas, y cuando las primeras. */
    private static final int FIRST_SLABS = 18;
    private static final int SLAB_TICKS = 8;

    static final int HITS_TO_ESCAPE = 12;
    static final float DAMAGE_TO_BREAK = 60.0F;

    /** Si se aparta mas que esto mientras sube, es que se ha teletransportado: se libra. Dentro, si lo sacan. */
    private static final double SLIPPED = 5.0D;
    private static final double PULLED_OUT = 8.0D;
    private static final double DRIFT = 0.5D;
    /** Lo que se separan del centro cuando son varios. */
    private static final double SPREAD = 0.8D;

    private static final class Captive {
        private final LivingEntity entity;
        private final Vec3 origin;
        private final Vec3 slot;
        private int hits;
        private int lastSwing = Integer.MAX_VALUE;

        private Captive(LivingEntity entity, Vec3 slot) {
            this.entity = entity;
            this.origin = entity.position();
            this.slot = slot;
        }

        /** Por donde tiene que ir subiendo. */
        private Vec3 path(int age) {
            return origin.lerp(slot, climb((double) (age - RISE_AT) / (CLOSE_AT - RISE_AT)));
        }

        /** Si acaba de dar un golpe: cada uno pone el gesto otra vez a cero. */
        private boolean swung() {
            int now = entity.swinging ? entity.swingTime : Integer.MAX_VALUE;
            boolean fresh = now < lastSwing;
            lastSwing = now;
            return fresh;
        }
    }

    private static final List<ChibakuPrison> ACTIVE = new ArrayList<>();

    private final ServerPlayer caster;
    private final ServerLevel level;
    private final List<LivingEntity> giants;
    private final List<Captive> captives = new ArrayList<>();
    private final ChibakuFx fx;
    private final long start;
    private RockBallEntity ball;
    private float damage;
    private boolean broken;
    private long lastTick;

    private ChibakuPrison(ServerPlayer caster, ChibakuAim aim) {
        this.caster = caster;
        this.level = caster.serverLevel();
        this.giants = aim.giants();
        this.start = level.getGameTime();
        this.lastTick = start;
        LivingEntity first = aim.captives().isEmpty() ? aim.giants().getFirst() : aim.captives().getFirst();
        Vec3 centre = aim.centre() != null ? aim.centre() : first.position().add(0.0D, first.getBbHeight() + 3.0D, 0.0D);
        this.fx = new ChibakuFx(level, centre, first.position());
        int count = aim.captives().size();
        for (int i = 0; i < count; i++) {
            LivingEntity entity = aim.captives().get(i);
            Vec3 aside = count == 1 ? Vec3.ZERO : ShinraTenseiAbility.direction(Math.PI * 2.0D * i / count).scale(SPREAD);
            captives.add(new Captive(entity, centre.add(aside).add(0.0D, -entity.getBbHeight() / 2.0D, 0.0D)));
        }
    }

    /** Suscribe lo que devuelve al suelo a quien se quedo a medias. Llamar una vez al arrancar. */
    public static void register() {
        EntityEvent.ADD.register((entity, world) -> {
            if (entity instanceof LivingEntity living && world instanceof ServerLevel level) {
                ChibakuFall.comeBack(level, living);
            }
            return dev.architectury.event.EventResult.pass();
        });
    }

    static void begin(ServerPlayer caster, ChibakuAim aim) {
        ChibakuPrison prison = new ChibakuPrison(caster, aim);
        prison.fx.clasp(caster, CLOSE_AT + 4);
        ACTIVE.add(prison);
    }

    /** Si esta subiendo hacia una bola o dentro de ella. */
    static boolean holds(LivingEntity entity) {
        return prisonOf(entity) != null;
    }

    private static ChibakuPrison prisonOf(LivingEntity entity) {
        for (ChibakuPrison prison : ACTIVE) {
            for (Captive captive : prison.captives) {
                if (captive.entity == entity) {
                    return prison;
                }
            }
        }
        return null;
    }

    /** Un tick de servidor. */
    public static void tick(MinecraftServer server) {
        for (ChibakuPrison prison : new ArrayList<>(ACTIVE)) {
            long now = prison.level.getGameTime();
            if (now != prison.lastTick) { // con el tiempo parado no avanza
                prison.lastTick = now;
                prison.step((int) (now - prison.start));
            }
        }
        ChibakuFall.tick(server);
    }

    private void step(int age) {
        for (Captive captive : new ArrayList<>(captives)) {
            LivingEntity entity = captive.entity;
            if (entity.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
                captives.remove(captive); // al volver a cargarse, ChibakuReturns la baja
            } else if (!entity.isAlive() || entity.isRemoved() || entity.level() != level) {
                captives.remove(captive);
                EntombedEffect.release(entity);
                ChibakuFall.forget(level.getServer(), entity.getUUID());
            }
        }
        if (!casterStands() || broken) {
            open();
            return;
        }
        if (age == RISE_AT) {
            rise();
        }
        if (captives.isEmpty() && age >= RISE_AT) {
            open();
            return;
        }
        if (age > RISE_AT && age < CLOSE_AT) {
            captives.removeIf(captive -> !lift(captive, age));
            fx.tearGround(age);
            if (age >= FIRST_SLABS && (age - FIRST_SLABS) % SLAB_TICKS == 0) {
                fx.grow((age - FIRST_SLABS) / SLAB_TICKS, BURST_AT - age + 4);
            }
        } else if (age == CLOSE_AT) {
            close();
        } else if (age > CLOSE_AT && age < BURST_AT) {
            captives.removeIf(captive -> !keep(captive));
            if (age % 3 == 0) {
                fx.crumble();
            }
            if (age == CRACK_AT) {
                fx.crack();
            }
        } else if (age >= BURST_AT) {
            burst();
        }
    }

    private boolean casterStands() {
        return level.getServer().getPlayerList().getPlayer(caster.getUUID()) == caster && caster.isAlive() && caster.level() == level;
    }

    private void rise() {
        fx.rise(caster, CLOSE_AT - RISE_AT, BURST_AT - RISE_AT + 20);
        for (LivingEntity giant : giants) {
            if (giant.isAlive() && giant.level() == level) {
                ChibakuFall.strike(caster, giant); // no cabe: se lleva el golpe y sigue suelta
            }
        }
        for (Captive captive : captives) {
            captive.entity.stopRiding();
            captive.entity.ejectPassengers();
            if (captive.entity instanceof ServerPlayer player) {
                player.stopFallFlying();
            }
            ChibakuFall.remember(level, captive.entity, captive.origin);
        }
    }

    /** De 0 a 1, saliendo y llegando despacio. */
    static double climb(double part) {
        double t = Math.clamp(part, 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }

    /** Lo sube un poco mas. {@code false} si se ha escapado. */
    private boolean lift(Captive captive, int age) {
        LivingEntity entity = captive.entity;
        Vec3 now = captive.path(age);
        if (entity.position().distanceTo(now) > SLIPPED) {
            ChibakuFall.gentle(level, entity, captive.origin);
            return false;
        }
        entity.resetFallDistance();
        if (entity instanceof ServerPlayer) {
            // se mueve el mismo: se le da el paso que toca y una parte de lo que se ha desviado, que llega con retraso
            EyeAbilityEffects.impulse(entity, captive.path(age + 1).subtract(now).add(now.subtract(entity.position()).scale(0.2D)));
        } else {
            entity.setDeltaMovement(Vec3.ZERO);
            entity.move(MoverType.SELF, now.subtract(entity.position()));
        }
        return true;
    }

    private void close() {
        fx.close(BURST_AT - CLOSE_AT);
        for (Captive captive : captives) {
            captive.entity.stopRiding();
            EntombedEffect.entomb(captive.entity, BURST_AT - CLOSE_AT + 10);
            put(captive.entity, captive.slot);
            if (captive.entity instanceof ServerPlayer player) {
                captive.swung();
                tell(player, 0);
            }
        }
        ball = RockBallEntity.create(level, fx.centre(), BURST_AT - CLOSE_AT + 10, this::hurtFromOutside);
        level.addFreshEntity(ball);
    }

    /** Lo mantiene dentro y le cuenta los golpes. {@code false} si alguien lo ha sacado. */
    private boolean keep(Captive captive) {
        LivingEntity entity = captive.entity;
        double away = entity.position().distanceTo(captive.slot);
        if (away > PULLED_OUT) {
            EntombedEffect.release(entity);
            ChibakuFall.gentle(level, entity, captive.origin);
            return false;
        }
        if (!EntombedEffect.isEntombed(entity)) {
            EntombedEffect.entomb(entity, 20); // se lo han quitado
        }
        entity.resetFallDistance();
        if (away > DRIFT) {
            put(entity, captive.slot);
        } else if (!(entity instanceof ServerPlayer)) {
            entity.setDeltaMovement(Vec3.ZERO);
        }
        if (entity instanceof ServerPlayer player && captive.swung()) {
            captive.hits++;
            fx.knock(player.getEyePosition().add(player.getLookAngle().scale(1.4D)));
            tell(player, captive.hits);
            broken |= captive.hits >= HITS_TO_ESCAPE;
        }
        return true;
    }

    private static void tell(ServerPlayer player, int hits) {
        player.displayClientMessage(Component.translatable("ability.dojutsu.chibaku_tensei.inside", hits, HITS_TO_ESCAPE).withStyle(ChatFormatting.GOLD), true);
    }

    private void hurtFromOutside(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker == caster || attacker instanceof LivingEntity living && prisonOf(living) == this) {
            return; // la suya no la rompe, y los de dentro cuentan por golpes
        }
        damage += amount;
        Vec3 from = attacker == null ? fx.centre() : attacker.getEyePosition();
        Vec3 out = from.subtract(fx.centre());
        fx.knock(fx.centre().add(out.lengthSqr() < 0.01D ? Vec3.ZERO : out.normalize().scale(ChibakuFx.RADIUS)));
        broken |= damage >= DAMAGE_TO_BREAK;
    }

    static void put(LivingEntity entity, Vec3 at) {
        entity.teleportTo(at.x, at.y, at.z); // conserva hacia donde mira
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        entity.resetFallDistance();
    }

    /** Se rompe antes de tiempo: sin dano, y bajan despacio. */
    private void open() {
        finish();
        for (Captive captive : captives) {
            EntombedEffect.release(captive.entity);
            ChibakuFall.gentle(level, captive.entity, captive.origin);
        }
    }

    /** El final: el dano y la caida. */
    private void burst() {
        finish();
        for (Captive captive : captives) {
            EntombedEffect.release(captive.entity);
            ChibakuFall.drop(level, captive.entity, captive.origin);
            ChibakuFall.strike(caster, captive.entity);
        }
    }

    private void finish() {
        ACTIVE.remove(this);
        fx.burst();
        if (ball != null) {
            ball.discard();
        }
    }

    /** Se libra mientras sube, porque ha usado una tecnica que lo permite (Shinra Tensei, Kamui, Amenotejikara). */
    static void slipOut(ServerPlayer player) {
        ChibakuPrison prison = prisonOf(player);
        if (prison == null || EntombedEffect.isEntombed(player)) {
            return;
        }
        for (Captive captive : new ArrayList<>(prison.captives)) {
            if (captive.entity == player) {
                prison.captives.remove(captive);
                ChibakuFall.gentle(prison.level, player, captive.origin);
            }
        }
    }

    /**
     * Se desconecta. Si estaba dentro, vuelve al suelo y se lleva el golpe, para que salir del juego no sea una salida; si la lanzo el,
     * se abre. Se llama antes de guardar al jugador.
     */
    public static void quit(ServerPlayer player) {
        ChibakuPrison prison = prisonOf(player);
        if (prison != null) {
            for (Captive captive : new ArrayList<>(prison.captives)) {
                if (captive.entity == player) {
                    prison.captives.remove(captive);
                    EntombedEffect.release(player);
                    ChibakuFall.ground(prison.level, player, captive.origin);
                    if (!player.server.isSingleplayerOwner(player.getGameProfile())) { // si es su mundo, se esta cerrando: sin dano
                        ChibakuFall.strike(prison.caster, player);
                    }
                }
            }
        }
        openOf(player);
        ChibakuFall.quit(player);
        EntombedEffect.release(player);
    }

    /** Cambia de dimension: se libra, y si la lanzo el, se abre. */
    public static void changeDimension(ServerPlayer player) {
        ChibakuPrison prison = prisonOf(player);
        if (prison != null) {
            prison.captives.removeIf(captive -> captive.entity == player);
        }
        EntombedEffect.release(player);
        openOf(player);
        ChibakuFall.forget(player.server, player.getUUID());
    }

    private static void openOf(ServerPlayer caster) {
        UUID id = caster.getUUID();
        for (ChibakuPrison prison : new ArrayList<>(ACTIVE)) {
            if (prison.caster.getUUID().equals(id)) {
                prison.open();
            }
        }
    }

    /** Se cierra el mundo: todos al suelo antes de guardar, sin dano. */
    public static void closeAll(MinecraftServer server) {
        for (ChibakuPrison prison : new ArrayList<>(ACTIVE)) {
            prison.finish();
            for (Captive captive : prison.captives) {
                EntombedEffect.release(captive.entity);
                ChibakuFall.ground(prison.level, captive.entity, captive.origin);
            }
        }
        ACTIVE.clear();
        ChibakuFall.closeAll();
    }
}
