package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.PlayerNinjaData;
import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.items.JutsuItem;
import com.zamu.dojutsu.jutsu.LastCastRegistry;
import com.zamu.dojutsu.registry.ModParticles;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Copy Jutsu (Sharingan): el ojo que <b>copia la técnica que acaba de ver</b>. Es la habilidad más singular del
 * catálogo: no produce un efecto de combate, sino que <b>aprende un jutsu</b> — el único puente entre el sistema
 * de ojos (F5) y el de técnicas (F4). {@code [S05]}, {@code sharingan/copy_jutsu}.
 *
 * <p><b>No cuesta chakra ni fatiga</b> (verificado: {@code copy_jutsu.mcfunction} no cobra nada; el
 * {@code sharingan/cost} es el goteo pasivo del ojo). Su puerta real es <b>haber visto</b> un cast reciente y
 * tener la <b>mano vacía</b> ({@code unless entity @s[nbt={SelectedItem:{}}]} → si no, "Hand not empty").
 *
 * <p>El "haber visto" lo aporta {@link LastCastRegistry} (F4/DJT-079), construido precisamente como base de esta
 * copia: casts vivos, en la dimensión del observador y dentro del radio (el datapack usaba <b>20</b>). Eso
 * <b>corrige S06-R6</b>: el datapack marcaba {@code d.sharingan_seen} sin caducidad —el jutsu visto se recordaba
 * para siempre—; aquí el registro expira. Copiar entrega el jutsu como en {@code give/jutsu/<id>}: lo añade a los
 * conocidos y da su item.
 */
public final class CopyJutsuAbility implements EyeAbility {

    private static final int CHAKRA_COST = 0;
    private static final int STRAIN_COST = 0;      // el Sharingan base no añade eye_strain
    private static final int COOLDOWN_TICKS = 200; // sin cd propio en el datapack; acota el spam de la consulta
    private static final double SIGHT_RADIUS = 20.0;

    /** Ticks soltando letras. Cada una tarda ocho en llegar: en total, algo mas de medio segundo. */
    private static final int READ_TICKS = 5;
    private static final int SIGNS_PER_TICK = 7;

    @Override
    public int chakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public int strainCost() {
        return STRAIN_COST;
    }

    @Override
    public int cooldownTicks() {
        return COOLDOWN_TICKS;
    }

    @Override
    public void execute(EyeAbilityContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        if (!caster.getMainHandItem().isEmpty()) {
            caster.sendSystemMessage(Component.translatable("ability.dojutsu.copy_jutsu.hand_not_empty"));
            return;
        }
        Optional<LastCastRegistry.CastRecord> seen = nearestCopyableJutsu(caster, level);
        if (seen.isEmpty()) {
            caster.sendSystemMessage(Component.translatable("ability.dojutsu.copy_jutsu.nothing_seen"));
            return;
        }
        copy(caster, level, seen.get());
    }

    /** El jutsu del cast copiable más cercano al observador (vivo, en su dimensión, radio 20), o vacío. */
    private static Optional<LastCastRegistry.CastRecord> nearestCopyableJutsu(ServerPlayer caster, ServerLevel level) {
        Vec3 pos = caster.position();
        return LastCastRegistry.recentCastsNear(level, pos, SIGHT_RADIUS, caster.getUUID()).stream()
                .min(Comparator.comparingDouble(record -> record.position().distanceToSqr(pos)));
    }

    private static void copy(ServerPlayer caster, ServerLevel level, LastCastRegistry.CastRecord seen) {
        String jutsuId = seen.jutsuId();
        PlayerNinjaData data = NinjaData.get(caster);
        Component jutsuName = Component.translatable("jutsu.dojutsu." + jutsuId);
        if (data.jutsu().knows(jutsuId)) {
            caster.sendSystemMessage(Component.translatable("ability.dojutsu.copy_jutsu.already_known", jutsuName));
            return;
        }
        data.setJutsu(data.jutsu().withKnown(jutsuId));
        ItemStack stack = JutsuItem.createStack(jutsuId); // equivale a give/jutsu/<id>
        if (!caster.getInventory().add(stack)) {
            caster.drop(stack, false);
        }
        caster.sendSystemMessage(Component.translatable("ability.dojutsu.copy_jutsu.copied", jutsuName));
        EyeFx.overTicks(level, caster, READ_TICKS, tick -> drawReading(level, caster, seen));
    }

    /**
     * Las letras salen en rojo del ninja copiado y llegan a los ojos de quien copia (DJT-360), para que se vea de quien
     * era el jutsu. Si ya no esta, salen de donde lo lanzo. <b>El copiado no las ve</b>: nadie le avisa.
     */
    private static void drawReading(ServerLevel level, ServerPlayer caster, LastCastRegistry.CastRecord seen) {
        Entity copied = level.getEntity(seen.caster());
        Vec3 from = copied != null ? copied.getBoundingBox().getCenter() : seen.position().add(0.0D, 1.0D, 0.0D);
        Vec3 eyes = caster.getEyePosition();
        Vec3 end = eyes.add(from.subtract(eyes).normalize().scale(0.7D)); // no se le echan encima
        for (int i = 0; i < SIGNS_PER_TICK; i++) {
            Vec3 start = EyeFx.near(level, from, 0.5D, 0.7D);
            EyeFx.show(level, ModParticles.COPIED_SIGN.get(), start, EyeFx.near(level, end, 0.15D, 0.1D).subtract(start),
                    viewer -> !viewer.getUUID().equals(seen.caster()));
        }
    }
}
