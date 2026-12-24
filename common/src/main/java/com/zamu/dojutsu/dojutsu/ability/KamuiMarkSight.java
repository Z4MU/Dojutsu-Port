package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.client.ClientKamuiMarks;
import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.data.state.KamuiMark;
import com.zamu.dojutsu.domain.eye.EyeFamily;
import com.zamu.dojutsu.network.KamuiMarksPayload;
import com.zamu.dojutsu.platform.NetworkService;
import com.zamu.dojutsu.platform.PlatformServices;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Quien ve las marcas de Kamui (DJT-380). {@code [S05]}, {@code abilities_main}: {@code particle dust 0 0 0 0.5 ~ ~1.5 ~}
 * solo para {@code @a[distance=0..8]} con el Mangekyō de Obito, su forma eterna, o el Rinne-Sharingan de quien lo
 * desperto. (Falta el Jōgan, que el mod aun no tiene.)
 *
 * <p>A los demas no se les manda nada: ni un cliente modificado podria descubrirlas. Se ven las de los jugadores conectados;
 * las de quien se ha ido vuelven con el.
 */
public final class KamuiMarkSight implements PlayerTickSystem {

    static final double RANGE = 8.0D;
    private static final String OBITO = "mangekyo_obito";
    private static final int EVERY_TICKS = 5;
    private static final double HEIGHT = 1.5D;

    /** Lo ultimo que se le mando a cada uno, y en que mundo estaba: al cambiar de mundo su cliente lo olvida todo. */
    private record Sent(ResourceKey<Level> level, List<Vector3f> marks) {
    }

    private static final Map<ServerPlayer, Sent> SENT = new WeakHashMap<>();

    /** Registra el payload. Llamar en la inicializacion del mod. */
    public static void register() {
        PlatformServices.NETWORK.register(NetworkService.Side.S2C, KamuiMarksPayload.TYPE, KamuiMarksPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientKamuiMarks.show(payload.marks())));
    }

    @Override
    public TickPhase phase() {
        return TickPhase.DOJUTSU;
    }

    @Override
    public void tick(ServerPlayer player) {
        if ((player.server.getTickCount() + player.getId()) % EVERY_TICKS != 0) {
            return;
        }
        List<Vector3f> marks = visibleTo(player);
        ResourceKey<Level> level = player.level().dimension();
        Sent before = SENT.get(player);
        // sin nada previo (recien entrado o renacido) se manda siempre: su cliente puede guardar una de antes
        boolean same = before != null && (before.level().equals(level) ? before.marks().equals(marks) : marks.isEmpty());
        if (!same) {
            PlatformServices.NETWORK.sendToPlayer(player, new KamuiMarksPayload(marks));
        }
        SENT.put(player, new Sent(level, marks));
    }

    private static List<Vector3f> visibleTo(ServerPlayer viewer) {
        if (!sees(NinjaData.get(viewer).eye())) {
            return List.of();
        }
        List<Vector3f> marks = new ArrayList<>();
        for (ServerPlayer owner : viewer.server.getPlayerList().getPlayers()) {
            KamuiMark mark = NinjaData.get(owner).eye().kamuiMark().orElse(null);
            if (mark != null && mark.dimension() == viewer.level().dimension()
                    && mark.pos().distanceToSqr(viewer.position()) <= RANGE * RANGE) {
                marks.add(mark.pos().add(0.0D, HEIGHT, 0.0D).toVector3f());
            }
        }
        return marks;
    }

    /** Si con ese ojo encendido se ven las marcas. */
    static boolean sees(EyeState eye) {
        String powered = eye.poweredEye().orElse("");
        return powered.equals(OBITO) || powered.equals("rinne_sharingan")
                && eye.awakenedEye(EyeFamily.MANGEKYO).filter(OBITO::equals).isPresent();
    }
}
