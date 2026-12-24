package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.domain.eye.BlackFlame;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Quien arde con la llama negra del Amaterasu (DJT-369), la etiqueta {@code d.amat_hit} del datapack. Todo en el servidor.
 *
 * <p>No es un efecto de pocion ni fuego: ni la leche ni el agua la quitan. La victima se busca por su identificador en
 * cada tick, asi que la llama la sigue entre dimensiones. Un jugador que se desconecta la encuentra al volver, con lo que
 * le quedaba, como en el datapack; se olvida al cerrar el mundo.
 */
public final class BlackFlameService {

    private static final ResourceKey<DamageType> DAMAGE_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, DojutsuMod.id("black_flame"));

    private static final DustParticleOptions EMBER = EyeFx.dust(0x0A0A0B, 0.7F);
    private static final DustParticleOptions ASH = EyeFx.dust(0x8A918C, 0.6F);

    /** El dibujo (DJT-370): brota en medio segundo, mengua en los dos ultimos y, si se la quitan, en poco menos de uno. */
    private static final ProjectileAnimationSpec FLICKER = new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 4, 3);
    private static final int SPROUT_TICKS = 10;
    private static final int LAST_TICKS = 40;
    private static final int OBEY_TICKS = 18;
    private static final int DEATH_TICKS = 10;

    private static final class Burn {
        private final UUID caster;
        private final boolean player;
        private final BlackFlame flame = new BlackFlame();
        private JutsuVisual visual;

        private Burn(UUID caster, boolean player) {
            this.caster = caster;
            this.player = player;
        }
    }

    private static final Map<UUID, Burn> BURNING = new HashMap<>();

    private BlackFlameService() {
    }

    public static boolean isBurning(Entity entity) {
        return BURNING.containsKey(entity.getUUID());
    }

    /** Le prende la llama, si no ardia ya. */
    static void ignite(ServerPlayer caster, LivingEntity victim) {
        BURNING.putIfAbsent(victim.getUUID(), new Burn(caster.getUUID(), victim instanceof ServerPlayer));
    }

    /** Se la quita; dice si la tenia. */
    static boolean extinguish(LivingEntity victim) {
        Burn burn = BURNING.remove(victim.getUUID());
        if (burn == null) {
            return false;
        }
        if (burn.visual != null) {
            burn.visual.wither(OBEY_TICKS);
        }
        steam((ServerLevel) victim.level(), victim);
        return true;
    }

    /** Un tick de servidor. */
    public static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Burn>> it = BURNING.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Burn> entry = it.next();
            LivingEntity victim = find(server, entry.getKey());
            Burn burn = entry.getValue();
            if (victim == null) {
                hide(burn);
                if (!burn.player) {
                    it.remove(); // una criatura que ya no esta cargada
                }
                continue; // un jugador desconectado: se queda en pausa
            }
            if (!victim.isAlive() || !burn(server, victim, burn)) {
                if (burn.visual != null) {
                    burn.visual.wither(DEATH_TICKS); // si llego a su fin ya estaba menguando
                }
                it.remove();
            }
        }
    }

    /** Olvida todo al cerrar el mundo. */
    public static void clear() {
        BURNING.clear();
    }

    /** Un tick de una victima; {@code false} si se ha acabado. */
    private static boolean burn(MinecraftServer server, LivingEntity victim, Burn burn) {
        BlackFlame flame = burn.flame;
        flame.tick();
        if (flame.hitDue() && victim.hurt(source(server, victim, burn.caster), BlackFlame.DAMAGE)) {
            flame.landed();
        }
        if (flame.isOut() || !victim.isAlive()) {
            return false;
        }
        draw(victim, burn);
        return true;
    }

    /**
     * Magico: se salta la armadura, no empuja y no cuenta como golpe con la mano (por eso no hay atacante directo, o
     * descargaria un Chidori armado). La muerte se apunta a quien la lanzo.
     */
    private static DamageSource source(MinecraftServer server, LivingEntity victim, UUID caster) {
        return new DamageSource(victim.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DAMAGE_TYPE), null, server.getPlayerList().getPlayer(caster));
    }

    private static LivingEntity find(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) {
            return player;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    /** Mantiene el modelo sobre la victima y suelta algo de ceniza. */
    private static void draw(LivingEntity victim, Burn burn) {
        ServerLevel level = (ServerLevel) victim.level();
        if (burn.visual == null || burn.visual.isRemoved() || burn.visual.level() != level) {
            hide(burn); // cambio de dimension, o vuelve de desconectarse
            burn.visual = JutsuVisual.create(level, EyeModels.of("black_flame"), 1.0F, FLICKER, burn.flame.ticksLeft() + 1,
                    false, 0, 0, victim.position(), 0.0F, null);
            burn.visual.follow(victim);
            burn.visual.sprout(SPROUT_TICKS);
            burn.visual.show();
        }
        burn.visual.setPos(victim.position());
        boolean ending = burn.flame.ticksLeft() <= LAST_TICKS;
        if (ending) {
            burn.visual.wither(LAST_TICKS);
        }
        if (level.random.nextInt(ending ? 1 : 3) == 0) {
            EyeFx.show(level, ending ? ASH : EMBER, inside(level, victim, 0.75D), new Vec3(0.0D, 0.04D, 0.0D));
        }
    }

    private static void hide(Burn burn) {
        if (burn.visual != null) {
            burn.visual.discard();
            burn.visual = null;
        }
    }

    /** Al obedecer suelta un poco de vapor blanco. */
    private static void steam(ServerLevel level, LivingEntity victim) {
        for (int i = 0; i < 10; i++) {
            EyeFx.show(level, ParticleTypes.CLOUD, inside(level, victim, 0.8D), new Vec3(0.0D, 0.05D, 0.0D));
        }
    }

    private static Vec3 inside(ServerLevel level, LivingEntity victim, double part) {
        double high = victim.getBbHeight() * part;
        return EyeFx.near(level, victim.position().add(0.0D, high / 2.0D, 0.0D), victim.getBbWidth() * 0.7D, high / 2.0D);
    }
}
