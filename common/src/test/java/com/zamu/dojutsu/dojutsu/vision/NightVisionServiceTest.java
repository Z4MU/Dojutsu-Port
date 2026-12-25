package com.zamu.dojutsu.dojutsu.vision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.domain.eye.EyeFamily;
import org.junit.jupiter.api.Test;

/** Que ojos dejan ver de noche (DJT-517 y DJT-520). */
class NightVisionServiceTest {

    private static EyeState eye(String id) {
        return EyeState.DEFAULT.withActiveEye(id).withEnabled(true);
    }

    @Test
    void elSharinganDesdeDosTomoe() {
        assertFalse(NightVisionService.sees(eye("sharingan").withUseLevel(EyeFamily.SHARINGAN, 144000)));
        assertTrue(NightVisionService.sees(eye("sharingan").withUseLevel(EyeFamily.SHARINGAN, 144001)));
    }

    @Test
    void losDemasSoloEncendidosYSinOjoNo() {
        for (String id : new String[] {"mangekyo_itachi", "mangekyo_shin", "rinnegan", "rinne_sharingan", "byakugan", "ketsuryugan", "tenseigan"}) {
            assertTrue(NightVisionService.sees(eye(id)), id);
            assertFalse(NightVisionService.sees(eye(id).withEnabled(false)), id + " apagado");
        }
        assertFalse(NightVisionService.sees(EyeState.DEFAULT));
    }

    @Test
    void conLaFatigaAlLimiteSePierdeSalvoConElRinneSharingan() {
        for (int strain : new int[] {97, 98, 100}) {
            for (String id : new String[] {"mangekyo_itachi", "byakugan", "ketsuryugan", "tenseigan"}) {
                assertEquals(strain < 98, NightVisionService.sees(eye(id).withEyeStrain(strain)), id);
            }
            assertTrue(NightVisionService.sees(eye("rinne_sharingan").withEyeStrain(strain)));
        }
    }
}
