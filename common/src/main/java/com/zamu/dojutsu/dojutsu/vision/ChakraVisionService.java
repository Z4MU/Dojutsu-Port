package com.zamu.dojutsu.dojutsu.vision;

import com.zamu.dojutsu.chakra.ChakraService;
import com.zamu.dojutsu.client.ClientChakraVision;
import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.PlayerNinjaData;
import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.dojutsu.EyeDefinition;
import com.zamu.dojutsu.dojutsu.EyeRegistry;
import com.zamu.dojutsu.dojutsu.ability.TsukuyomiLock;
import com.zamu.dojutsu.network.ChakraVisionPayload;
import com.zamu.dojutsu.network.ToggleVisionPayload;
import com.zamu.dojutsu.platform.NetworkService;
import com.zamu.dojutsu.platform.PlatformServices;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * La chakra vision {@code [S25]} (DJT-125): quien lleva un ojo que la da ve el contorno de las criaturas cercanas, del color de
 * su relacion con los ninjas.
 *
 * <p><b>Solo la ve el dueno del ojo</b> (DJT-516), como las particulas {@code force @s} del datapack. El servidor decide quien
 * la tiene y se lo dice solo a el; el contorno lo pone su propio cliente ({@link com.zamu.dojutsu.client.ClientChakraVision}).
 * Antes era el efecto brillante de Minecraft con equipos del marcador, y delataba a las criaturas ante todo el mundo.
 *
 * <p><b>Encendida por defecto, se apaga a voluntad</b> (fiel a {@code d.no_cv}): quien lleva un ojo que da vision
 * la tiene activa; la tecla la silencia ({@link #toggle}). Un ojo que no la da (Ketsuryugan; Sharingan base) no
 * la enciende — {@link EyeDefinition#grantsChakraVision(int)}.
 */
public final class ChakraVisionService implements PlayerTickSystem {

    /** Cada cuantos ticks se mira si alguien la ha ganado o perdido. */
    static final int REFRESH_INTERVAL_TICKS = 10;

    /** Los equipos del marcador que usaba la version anterior; pueden seguir en los mundos guardados. */
    private static final String OLD_TEAMS = "dojutsu.cv.";

    /** Lo ultimo que se le dijo a cada uno. Al renacer es otro jugador, y se le repite. */
    private static final Map<ServerPlayer, Boolean> TOLD = new WeakHashMap<>();

    @Override
    public TickPhase phase() {
        return TickPhase.DOJUTSU;
    }

    @Override
    public void tick(ServerPlayer player) {
        if ((player.server.getTickCount() + player.getId()) % REFRESH_INTERVAL_TICKS != 0) {
            return;
        }
        boolean active = hasVisionActive(NinjaData.get(player));
        Boolean before = TOLD.put(player, active);
        if (before == null || before != active) {
            PlatformServices.NETWORK.sendToPlayer(player, new ChakraVisionPayload(active));
        }
    }

    /** Decision pura: la vision resalta si el ojo la da con su uso actual, no esta silenciada y hay chakra. */
    static boolean shouldHighlight(boolean grantsVision, boolean visionOff, boolean hasChakra) {
        return grantsVision && !visionOff && hasChakra;
    }

    private static boolean hasVisionActive(PlayerNinjaData data) {
        EyeState eye = data.eye();
        boolean grants = eye.poweredEye() // F11/DJT-230: apagado = sin vision
                .flatMap(EyeRegistry::get)
                .map(def -> def.grantsChakraVision(eye.useLevel(def.family())))
                .orElse(false);
        return shouldHighlight(grants, data.vision().chakraVisionOff(), ChakraService.has(data, 1));
    }

    /**
     * Alterna la chakra vision de un jugador (lo llama el handler de {@link ToggleVisionPayload}) y le avisa por
     * chat, como el {@code toggle_chakra_highlights} del datapack.
     */
    public static void toggle(ServerPlayer player) {
        PlayerNinjaData data = NinjaData.get(player);
        data.setVision(data.vision().toggledChakraVision());
        boolean off = data.vision().chakraVisionOff();
        player.sendSystemMessage(Component.translatable(
                off ? "vision.dojutsu.chakra_vision.off" : "vision.dojutsu.chakra_vision.on"));
    }

    /** Registra los payloads. Llamar en la inicializacion del mod. */
    public static void register() {
        PlatformServices.NETWORK.register(NetworkService.Side.S2C, ChakraVisionPayload.TYPE, ChakraVisionPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientChakraVision.set(payload.active())));
        PlatformServices.NETWORK.register(NetworkService.Side.C2S, ToggleVisionPayload.TYPE,
                ToggleVisionPayload.CODEC, ChakraVisionService::onToggle);
    }

    private static void onToggle(ToggleVisionPayload payload, NetworkService.Context context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && TsukuyomiLock.canUseTechniques(player)) {
                toggle(player);
            }
        });
    }

    /** Quita de un mundo guardado los equipos de la version anterior (al arrancar el servidor). */
    public static void removeOldTeams(MinecraftServer server) {
        Scoreboard scoreboard = server.getScoreboard();
        for (PlayerTeam team : List.copyOf(scoreboard.getPlayerTeams())) {
            if (team.getName().startsWith(OLD_TEAMS)) {
                scoreboard.removePlayerTeam(team);
            }
        }
    }
}
