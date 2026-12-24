package com.zamu.dojutsu.data.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamu.dojutsu.domain.eye.EyeFamily;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** Tests del sub-estado de ojos (DJT-113): defaults, withers, clamp de strain, tolerancia y round-trip NBT. */
class EyeStateTest {

    private static EyeState decode(Tag tag) {
        return EyeState.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    private static Tag encode(EyeState state) {
        return EyeState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
    }

    private static EyeState roundTrip(EyeState state) {
        return decode(encode(state));
    }

    @Test
    void defaultEstaVacio() {
        EyeState d = EyeState.DEFAULT;
        assertTrue(d.activeEye().isEmpty());
        assertFalse(d.eternal());
        assertTrue(d.useLevels().isEmpty());
        assertTrue(d.awakened().isEmpty());
        assertEquals(0, d.eyeStrain());
        assertTrue(d.selectedAbility().isEmpty());
    }

    @Test
    void withersRoundTripPorNbt() {
        EyeState state = EyeState.DEFAULT
                .withActiveEye("mangekyo_itachi")
                .withEternal(true)
                .withUseLevel(EyeFamily.SHARINGAN, 360000)
                .withAwakened(EyeFamily.SHARINGAN)
                .withTimer("shar_waketime", 42)
                .withEyeStrain(75)
                .withSelectedAbility("amaterasu");

        EyeState back = roundTrip(state);

        assertEquals(state, back);
        assertEquals("mangekyo_itachi", back.activeEye().orElseThrow());
        assertTrue(back.eternal());
        assertEquals(360000, back.useLevel(EyeFamily.SHARINGAN));
        assertTrue(back.isAwakened(EyeFamily.SHARINGAN));
        assertEquals(42, back.timer("shar_waketime"));
        assertEquals(75, back.eyeStrain());
        assertEquals("amaterasu", back.selectedAbility().orElseThrow());
    }

    @Test
    void strainSeClampaAlRango() {
        assertEquals(100, EyeState.DEFAULT.withEyeStrain(150).eyeStrain());
        assertEquals(0, EyeState.DEFAULT.withEyeStrain(-5).eyeStrain());
        // el clamp tambien se aplica al reconstruir desde NBT (dato corrupto/manipulado)
        CompoundTag tag = new CompoundTag();
        tag.putInt("eyeStrain", 999);
        assertEquals(100, decode(tag).eyeStrain());
    }

    @Test
    void desactivarLimpiaEternalYSeleccion() {
        EyeState activo = EyeState.DEFAULT
                .withActiveEye("mangekyo_itachi").withEternal(true).withSelectedAbility("amaterasu")
                .withUseLevel(EyeFamily.SHARINGAN, 360000);

        EyeState off = activo.withoutActiveEye();

        assertTrue(off.activeEye().isEmpty());
        assertFalse(off.eternal());
        assertTrue(off.selectedAbility().isEmpty());
        // el uso acumulado NO se pierde al desactivar (el datapack conserva d.<eye>_use)
        assertEquals(360000, off.useLevel(EyeFamily.SHARINGAN));
    }

    @Test
    void withersSonIdempotentes() {
        EyeState state = EyeState.DEFAULT.withActiveEye("sharingan").withAwakened(EyeFamily.SHARINGAN);
        assertSame(state, state.withActiveEye("sharingan"));
        assertSame(state, state.withAwakened(EyeFamily.SHARINGAN));
        assertSame(state, state.withEternal(false));
        assertSame(EyeState.DEFAULT, EyeState.DEFAULT.withoutActiveEye());
        assertSame(EyeState.DEFAULT, EyeState.DEFAULT.withoutSelectedAbility());
    }

    @Test
    void toleraFamiliasDesconocidasEnElNbt() {
        // Un NBT de una version futura con una familia que este build no conoce no debe romper la carga:
        // se descarta la clave desconocida y se conserva el resto (codec tolerante de data.state).
        CompoundTag tag = new CompoundTag();
        CompoundTag useLevels = new CompoundTag();
        useLevels.putInt("sharingan", 100000);
        useLevels.putInt("ojo_del_futuro", 50000);
        tag.put("useLevels", useLevels);
        ListTag awakened = new ListTag();
        awakened.add(StringTag.valueOf("sharingan"));
        awakened.add(StringTag.valueOf("ojo_del_futuro"));
        tag.put("awakened", awakened);

        EyeState state = decode(tag);

        assertEquals(100000, state.useLevel(EyeFamily.SHARINGAN));
        assertEquals(1, state.useLevels().size());
        assertTrue(state.isAwakened(EyeFamily.SHARINGAN));
        assertEquals(1, state.awakened().size());
    }

    // ------------------------------------------------------------------
    // Origen del Amenominaka (F10/DJT-226)
    // ------------------------------------------------------------------

    @Test
    void unNinjaNuevoNoTieneOrigenDeAmenominaka() {
        assertTrue(EyeState.DEFAULT.amenominakaOrigin().isEmpty());
    }

    @Test
    void elOrigenDelAmenominakaSobreviveAlRoundTrip() {
        GlobalPos origin = GlobalPos.of(Level.OVERWORLD, new BlockPos(120, 64, -340));
        EyeState state = roundTrip(EyeState.DEFAULT.withAmenominakaOrigin(origin));

        assertEquals(Optional.of(origin), state.amenominakaOrigin());
    }

    @Test
    void olvidarElOrigenEsIdempotenteYNoTocaLoDemas() {
        assertSame(EyeState.DEFAULT, EyeState.DEFAULT.withoutAmenominakaOrigin());

        EyeState conOjo = EyeState.DEFAULT.withActiveEye("rinne_sharingan")
                .withAmenominakaOrigin(GlobalPos.of(Level.NETHER, BlockPos.ZERO));
        EyeState sinOrigen = conOjo.withoutAmenominakaOrigin();

        assertTrue(sinOrigen.amenominakaOrigin().isEmpty());
        assertEquals(conOjo.activeEye(), sinOrigen.activeEye()); // el resto del estado no se toca
    }

    @Test
    void losWithersDeSiempreConservanElOrigen() {
        // el campo nuevo se enhebra por todos los withers: si alguno lo perdiera, volver a casa se rompe en
        // silencio y solo se notaria al intentar regresar
        GlobalPos origin = GlobalPos.of(Level.END, new BlockPos(1, 2, 3));
        EyeState base = EyeState.DEFAULT.withAmenominakaOrigin(origin);

        assertEquals(Optional.of(origin), base.withEyeStrain(50).amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withEternal(true).amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withActiveEye("rinnegan").amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withoutActiveEye().amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withSelectedAbility("shinra_tensei").amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withTimer("t", 5).amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withUseLevel(EyeFamily.RINNEGAN, 10).amenominakaOrigin());
        assertEquals(Optional.of(origin), base.withAwakened(EyeFamily.RINNEGAN).amenominakaOrigin());
    }

    // ---------------------------------------------------------------------------------------------------
    // F11/DJT-230: encendido/apagado del dojutsu. Tener el ojo y tenerlo encendido son cosas distintas.
    // ---------------------------------------------------------------------------------------------------

    @Test
    void unOjoNaceEncendido() {
        // despertar o equipar deja el ojo listo para usar: si naciera apagado, el jugador creeria que no le
        // desperto nada
        EyeState conOjo = EyeState.DEFAULT.withActiveEye("sharingan");

        assertTrue(conOjo.enabled());
        assertEquals(Optional.of("sharingan"), conOjo.poweredEye());
    }

    @Test
    void apagarConservaElOjoYSuFormaEterna() {
        // este es el fondo del bug que arreglo DJT-230: el apagado forzado por fatiga borraba el ojo entero,
        // y no habia forma de recuperarlo en partida (no se re-despierta una familia ya despertada)
        EyeState eterno = EyeState.DEFAULT.withActiveEye("mangekyo_itachi").withEternal(true);

        EyeState apagado = eterno.withEnabled(false);

        assertEquals(Optional.of("mangekyo_itachi"), apagado.activeEye()); // lo sigue teniendo
        assertTrue(apagado.eternal());                                     // y sigue siendo eterno
        assertFalse(apagado.enabled());
        assertTrue(apagado.poweredEye().isEmpty());                        // pero no funciona
    }

    @Test
    void apagarYVolverAEncenderDevuelveElMismoOjo() {
        EyeState base = EyeState.DEFAULT.withActiveEye("byakugan");

        EyeState reencendido = base.withEnabled(false).withEnabled(true);

        assertEquals(Optional.of("byakugan"), reencendido.poweredEye());
    }

    @Test
    void apagarSueltaLaHabilidadSeleccionada() {
        // el menu ocular no aplica con el ojo apagado; dejar la seleccion puesta haria que al encender se
        // lanzara sola la ultima habilidad elegida
        EyeState conAbility = EyeState.DEFAULT.withActiveEye("rinnegan").withSelectedAbility("shinra_tensei");

        assertTrue(conAbility.withEnabled(false).selectedAbility().isEmpty());
    }

    @Test
    void sinOjoNoHayOjoEncendido() {
        assertTrue(EyeState.DEFAULT.poweredEye().isEmpty());
        assertTrue(EyeState.DEFAULT.withEnabled(true).poweredEye().isEmpty());
    }

    @Test
    void elToggleEsIdempotente() {
        EyeState base = EyeState.DEFAULT.withActiveEye("sharingan");

        assertSame(base, base.withEnabled(true));
    }

    @Test
    void equiparUnOjoNuevoLoEnciende() {
        // si te apagan el ojo por fatiga y luego evolucionas, el ojo nuevo no puede heredar el apagado
        EyeState apagado = EyeState.DEFAULT.withActiveEye("sharingan").withEnabled(false);

        EyeState evolucionado = apagado.withActiveEye("mangekyo_itachi");

        assertTrue(evolucionado.enabled());
        assertEquals(Optional.of("mangekyo_itachi"), evolucionado.poweredEye());
    }

    @Test
    void unaPartidaAnteriorCargaConElOjoEncendido() {
        // compatibilidad hacia atras: el NBT guardado antes de DJT-230 no tiene el campo, y quien tenia un
        // Sharingan funcionando debe seguir teniendolo funcionando tras actualizar
        CompoundTag viejo = new CompoundTag();
        viejo.putString("activeEye", "sharingan");
        viejo.putBoolean("eternal", true);

        EyeState cargado = decode(viejo);

        assertTrue(cargado.enabled());
        assertEquals(Optional.of("sharingan"), cargado.poweredEye());
        assertTrue(cargado.eternal());
    }

    @Test
    void elApagadoSobreviveAlGuardado() {
        EyeState apagado = EyeState.DEFAULT.withActiveEye("byakugan").withEnabled(false);

        EyeState recargado = roundTrip(apagado);

        assertFalse(recargado.enabled());
        assertEquals(Optional.of("byakugan"), recargado.activeEye());
        assertTrue(recargado.poweredEye().isEmpty());
    }

    @Test
    void losWithersConservanElEncendido() {
        // mismo riesgo que el origen del Amenominaka: si un wither perdiera el flag, el ojo se encenderia solo
        EyeState apagado = EyeState.DEFAULT.withActiveEye("rinnegan").withEnabled(false);

        assertFalse(apagado.withEyeStrain(50).enabled());
        assertFalse(apagado.withEternal(true).enabled());
        assertFalse(apagado.withTimer("t", 5).enabled());
        assertFalse(apagado.withUseLevel(EyeFamily.RINNEGAN, 10).enabled());
        assertFalse(apagado.withAwakened(EyeFamily.RINNEGAN).enabled());
        assertFalse(apagado.withoutSelectedAbility().enabled());
    }

    private static KamuiMark mark(String dimension) {
        return new KamuiMark(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.ResourceLocation.parse(dimension)), new net.minecraft.world.phys.Vec3(1.5, 64, -7.25), 90, 10);
    }

    @Test
    void laMarcaDeKamuiSeGuardaYLaNuevaSustituyeALaVieja() {
        EyeState dos = EyeState.DEFAULT.withKamuiMark(mark("minecraft:overworld")).withKamuiMark(mark("minecraft:the_nether"));

        assertEquals(Optional.of(mark("minecraft:the_nether")), roundTrip(dos).kamuiMark());
    }

    @Test
    void unaPartidaSinMarcaDeKamuiCargaIgual() {
        CompoundTag viejo = new CompoundTag();
        viejo.putString("activeEye", "mangekyo_obito");
        viejo.putString("selectedAbility", "kamui");

        assertTrue(decode(viejo).kamuiMark().isEmpty());
        assertEquals(Optional.of("kamui"), decode(viejo).selectedAbility());
    }

    @Test
    void unaMarcaEnUnMundoQueYaNoExisteSeConserva() {
        assertEquals(Optional.of(mark("otromod:sitio")), roundTrip(EyeState.DEFAULT.withKamuiMark(mark("otromod:sitio"))).kamuiMark());
    }

    @Test
    void unaMarcaRotaNoSeLlevaElOjoPorDelante() {
        CompoundTag tag = (CompoundTag) encode(EyeState.DEFAULT.withActiveEye("mangekyo_obito").withKamuiMark(mark("minecraft:overworld")));
        tag.getCompound("kamuiMark").putString("pos", "nada");

        assertTrue(decode(tag).kamuiMark().isEmpty());
        assertEquals(Optional.of("mangekyo_obito"), decode(tag).activeEye());
    }

    @Test
    void losWithersConservanLaMarcaDeKamui() {
        EyeState marcado = EyeState.DEFAULT.withKamuiMark(mark("minecraft:overworld"));
        GlobalPos origen = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);

        for (EyeState otro : new EyeState[] {marcado.withActiveEye("rinnegan"), marcado.withActiveEye("rinnegan").withoutActiveEye(),
                marcado.withEnabled(false), marcado.withEternal(true), marcado.withUseLevel(EyeFamily.RINNEGAN, 1),
                marcado.withAwakened(EyeFamily.RINNEGAN), marcado.withAwakenedEye(EyeFamily.RINNEGAN, "rinnegan"),
                marcado.withTimer("t", 1), marcado.withEyeStrain(5), marcado.withSelectedAbility("kamui"),
                marcado.withSelectedAbility("kamui").withoutSelectedAbility(), marcado.withAmenominakaOrigin(origen),
                marcado.withAmenominakaOrigin(origen).withoutAmenominakaOrigin()}) {
            assertEquals(marcado.kamuiMark(), otro.kamuiMark());
        }
    }
}
