package com.zamu.dojutsu.client;

import com.zamu.dojutsu.dojutsu.ability.KamuiVfx;
import com.zamu.dojutsu.entity.JutsuVisual;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import org.joml.Vector3f;

/**
 * Las marcas de Kamui que este jugador puede ver (DJT-380). <b>Solo cliente.</b> Son entidades que solo existen aqui: el
 * servidor manda los sitios a quien toca, y nadie mas sabe que estan.
 */
public final class ClientKamuiMarks {

    /** Lejos de los numeros del servidor, que son positivos. */
    private static int nextId = -907_000;

    private static final Map<Vector3f, JutsuVisual> SHOWN = new HashMap<>();

    private ClientKamuiMarks() {
    }

    /** Deja a la vista exactamente esas. */
    public static void show(List<Vector3f> marks) {
        var level = Minecraft.getInstance().level;
        Set<Vector3f> wanted = new HashSet<>(marks);
        SHOWN.entrySet().removeIf(entry -> {
            boolean stays = entry.getValue().level() == level && wanted.contains(entry.getKey());
            if (!stays) {
                entry.getValue().discard();
            }
            return !stays;
        });
        if (level == null) {
            return;
        }
        for (Vector3f mark : wanted) {
            SHOWN.computeIfAbsent(mark, at -> {
                JutsuVisual visual = KamuiVfx.mark(level, at);
                visual.setId(nextId--);
                level.addEntity(visual);
                return visual;
            });
        }
    }

    /** Al salir de la partida. */
    public static void clear() {
        SHOWN.clear();
    }
}
