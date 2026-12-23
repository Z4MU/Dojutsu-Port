package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.dojutsu.EyeAppearance;
import com.zamu.dojutsu.jutsu.JutsuEntry;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Familia GOLPE CARGADO (F4/DJT-085d, {@code [S06]}): al castear <b>arma</b> el golpe (no hace daño todavia); el
 * siguiente golpe cuerpo a cuerpo lo descarga ({@link PrimedStrikeManager}). Pilotos de rayo: lightning_bolt,
 * chidori, lightning_cutter, drilling_hand_of_sage_lightning ("Attack something to use Jutsu!").
 *
 * <p>Parametros ({@code effectParams}): {@code damage} (daño del golpe, def. 6) · {@code primingTicks} (ventana
 * para conectar el golpe en ticks, def. 30) · los de {@link EffectSfx} (F10/DJT-227) · {@code strike} (F11/DJT-300:
 * {@code punch}, {@code charge} o {@code lunge}, ver {@link StrikeStyle}) · {@code lunge} (fuerza del impulso, en bloques
 * por tick) · {@code casterEffects} (pociones al armar) · {@code sharinganEffects} (las que las sustituyen con un
 * Sharingan de tres tomoe o un Mangekyo) · los de {@link StrikeImpact}.
 *
 * <p><b>El sonido suena al armar</b>, no al conectar el golpe: el datapack lo pone en {@code ready.mcfunction}.
 * Cinco de las once tecnicas de esta familia lo declaran; las otras seis iban mudas en el original y siguen
 * igual.
 */
public final class PrimedStrikeEffect implements JutsuEffect {

    /** Parametros de la familia (puro y testeable). */
    public record Params(float damage, int primingTicks, StrikeStyle style, double lunge,
            List<MobEffectSpec> casterEffects, List<MobEffectSpec> sharinganEffects, EffectSfx sfx) {

        public static Params parse(JsonObject json) {
            return new Params(
                    GsonHelper.getAsFloat(json, "damage", 6.0F),
                    GsonHelper.getAsInt(json, "primingTicks", 30),
                    StrikeStyle.byName(GsonHelper.getAsString(json, "strike", "")),
                    GsonHelper.getAsDouble(json, "lunge", 1.0D),
                    MobEffectSpec.parseList(json, "casterEffects"),
                    json.has("sharinganEffects") ? MobEffectSpec.parseList(json, "sharinganEffects")
                            : MobEffectSpec.parseList(json, "casterEffects"),
                    EffectSfx.parse(json));
        }
    }

    @Override
    public void apply(ServerLevel level, LivingEntity caster, JutsuEntry jutsu) {
        if (!(caster instanceof ServerPlayer player)) {
            return; // el arma-y-golpea es de jugador; un caster IA lo tendra en F8
        }
        Params params = Params.parse(jutsu.effectParams().getAsJsonObject());
        // Ancla visual (F11/DJT-239): durante la carga no se veia NADA, asi que ni el jugador ni su rival
        // sabian que el golpe estaba armado. Radio corto: es un aura sobre uno mismo, no un area.
        // Desde DJT-249 va en la mano y dura lo que la ventana; al descargar el golpe se quita. Una sola clave para
        // todos los golpes: armar otro sustituye al anterior, y su visual tambien.
        VfxService.playAttached(level, jutsu, player, PrimedStrikeManager.VISUAL_KEY, VfxAttach.HAND,
                params.primingTicks());
        PrimedStrikeManager.arm(player, jutsu.id(),
                StrikeImpact.of(jutsu, params.damage(), params.style().strikesOnContact()), params.style(),
                params.primingTicks());
        (hasFastEye(player) ? params.sharinganEffects() : params.casterEffects()).forEach(e -> e.applyTo(player));
        if (params.style() == StrikeStyle.LUNGE) {
            lunge(player, params.lunge());
        }
        params.sfx().play(level, player.getX(), player.getY(), player.getZ());
        player.displayClientMessage(Component.translatable(
                params.style() == StrikeStyle.CHARGE ? "jutsu.dojutsu.primed.charge" : "jutsu.dojutsu.primed"), true);
    }

    /**
     * El {@code wearing_mangekyo} / {@code wearing_eye_4} del datapack: un Mangekyo o un Sharingan de tres tomoe,
     * encendido. Son los ojos que siguen la embestida, y por eso corren mas.
     */
    private static boolean hasFastEye(ServerPlayer player) {
        return EyeAppearance.textureKey(NinjaData.get(player).eye())
                .filter(key -> key.startsWith("sharingan_3") || key.startsWith("mangekyo_") || key.startsWith("naka"))
                .isPresent();
    }

    /** Lanza al jugador hacia donde mira, casi a ras de suelo: mirando al cielo no se usa para volar. */
    private static void lunge(ServerPlayer player, double strength) {
        Vec3 look = player.getLookAngle();
        Vec3 ahead = new Vec3(look.x, 0.0D, look.z).normalize().scale(strength);
        player.setDeltaMovement(ahead.x, 0.2D, ahead.z);
        player.hurtMarked = true; // el movimiento de un jugador lo lleva su cliente: hay que mandarselo
    }
}
