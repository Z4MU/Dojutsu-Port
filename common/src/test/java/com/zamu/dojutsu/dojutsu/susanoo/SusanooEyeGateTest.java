package com.zamu.dojutsu.dojutsu.susanoo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.dojutsu.EyeDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** El Susanoo se apaga sin su ojo (DJT-368, {@code check_deactivate}). Usa los ojos reales del mod. */
class SusanooEyeGateTest {

    private static Optional<EyeDefinition> eye(String id) {
        try {
            Path file = Path.of(SusanooEyeGateTest.class.getResource("/data/dojutsu/eyes/" + id + ".json").toURI());
            return EyeDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file))).result();
        } catch (Exception e) {
            throw new AssertionError(id, e);
        }
    }

    private static boolean sustains(EyeState state) {
        return SusanooService.sustains(state, SusanooEyeGateTest::eye);
    }

    @Test
    void loSostienenTodosLosMangekyoYElRinneSharingan() {
        for (String id : new String[] {"mangekyo_fugaku", "mangekyo_indra", "mangekyo_itachi", "mangekyo_madara",
                "mangekyo_obito", "mangekyo_sasuke", "mangekyo_shin", "mangekyo_shisui", "rinne_sharingan"}) {
            assertTrue(sustains(EyeState.DEFAULT.withActiveEye(id)), id);
        }
    }

    @Test
    void cambiarAUnOjoSinSusanooLoApaga() {
        for (String id : new String[] {"sharingan", "rinnegan", "byakugan", "tenseigan", "ketsuryugan"}) {
            assertFalse(sustains(EyeState.DEFAULT.withActiveEye("mangekyo_madara").withActiveEye(id)), id);
        }
    }

    @Test
    void quitarseElOjoOApagarloTambien() {
        EyeState madara = EyeState.DEFAULT.withActiveEye("mangekyo_madara");
        assertFalse(sustains(madara.withoutActiveEye()));
        assertFalse(sustains(madara.withEnabled(false)));
        assertFalse(sustains(EyeState.DEFAULT));
    }
}
