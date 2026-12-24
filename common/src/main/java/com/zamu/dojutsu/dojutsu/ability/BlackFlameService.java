package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.domain.eye.BlackFlame;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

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

    /** {@code dust 0.05 0.05 0.05 0.9} y {@code dust 0.02 0.03 0.03 0.5} de {@code hit_particles}. */
    private static final DustParticleOptions CORE = EyeFx.dust(0x0D0D0D, 0.9F);
    private static final DustParticleOptions HALO = EyeFx.dust(0x050808, 0.5F);

    private static final class Burn {
        private final UUID caster;
        private final boolean player;
        private final BlackFlame flame = new BlackFlame();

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
        return BURNING.remove(victim.getUUID()) != null;
    }

    /** Un tick de servidor. */
    public static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Burn>> it = BURNING.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Burn> entry = it.next();
            LivingEntity victim = find(server, entry.getKey());
            if (victim == null) {
                if (!entry.getValue().player) {
                    it.remove(); // una criatura que ya no esta cargada
                }
                continue; // un jugador desconectado: se queda en pausa
            }
            if (!victim.isAlive() || !burn(server, victim, entry.getValue())) {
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
        draw(victim);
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

    private static void draw(LivingEntity victim) {
        ServerLevel level = (ServerLevel) victim.level();
        double wide = victim.getBbWidth() * 0.6D;
        double high = victim.getBbHeight();
        for (int i = 0; i < 6; i++) {
            EyeFx.show(level, CORE, EyeFx.near(level, victim.position().add(0.0D, high * 0.35D, 0.0D), wide, high * 0.3D));
        }
        for (int i = 0; i < 3; i++) {
            EyeFx.show(level, HALO, EyeFx.near(level, victim.position().add(0.0D, high * 0.65D, 0.0D), wide, high * 0.3D));
        }
    }
}
