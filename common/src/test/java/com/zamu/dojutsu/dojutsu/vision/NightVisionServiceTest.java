package com.zamu.dojutsu.dojutsu.vision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.domain.eye.EyeFamily;
import org.junit.jupiter.api.Test;

/** Que ojos dejan ver de noche (DJT-517). */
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
    void losDemasSiempreYLosDeOtraFamiliaNo() {
        for (String id : new String[] {"mangekyo_itachi", "mangekyo_shin", "rinnegan", "rinne_sharingan"}) {
            assertTrue(NightVisionService.sees(eye(id)), id);
            assertFalse(NightVisionService.sees(eye(id).withEnabled(false)), id + " apagado");
        }
        assertFalse(NightVisionService.sees(EyeState.DEFAULT));
        assertFalse(NightVisionService.sees(eye("byakugan")));
    }

    @Test
    void conLaFatigaAlLimiteSePierdeSalvoConElRinneSharingan() {
        for (int strain : new int[] {97, 98, 100}) {
            assertEquals(strain < 98, NightVisionService.sees(eye("mangekyo_itachi").withEyeStrain(strain)));
            assertTrue(NightVisionService.sees(eye("rinne_sharingan").withEyeStrain(strain)));
        }
    }
}
