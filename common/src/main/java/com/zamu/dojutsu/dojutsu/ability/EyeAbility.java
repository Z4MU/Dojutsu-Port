package com.zamu.dojutsu.dojutsu.ability;

/**
 * Contrato de una <b>habilidad ocular</b> (dojutsu ability) del datapack {@code [S05]} (DJT-118, abre
 * `EP-EYE-ABILITIES`). Es la plantilla que clona el resto del catalogo (Kamui, Shinra Tensei, Tsukuyomi…):
 * declara su coste de chakra y de fatiga ocular, y ejecuta su efecto sobre un {@link EyeAbilityContext}.
 *
 * <p><b>El pipeline de cast</b> ({@code EyeAbilityService}) valida ojo activo + seleccion + chakra, consume
 * chakra y fatiga, y solo entonces llama a {@link #execute}. La habilidad concreta <b>no</b> valida recursos ni
 * toca la red: solo produce su efecto (RA-3: las anclas son {@code AbilityAnchor}, nunca armor stands).
 */
public interface EyeAbility {

    /** Chakra que cuesta lanzarla ({@code d.chakra}); el pipeline lo consume todo-o-nada. */
    int chakraCost();

    /** Lo mismo segun el ojo que la lanza: casi siempre cuesta igual (DJT-502). */
    default int chakraCost(String eyeId) {
        return chakraCost();
    }

    /** Fatiga ocular que anade al lanzarla ({@code d.eye_strain}); el pipeline la aplica (0 si el ojo es eterno). */
    int strainCost();

    /**
     * Ticks de reutilizacion tras lanzarla ({@code d.<ability>_cd} del datapack). 0 = sin cooldown: la habilidad
     * se autolimita por su coste de chakra, que es el caso de la mayoria del catalogo.
     *
     * <p>Existe porque hay habilidades que el datapack gatea <b>solo</b> por cooldown y no cobran chakra
     * (el {@code genjutsu_stun} del Sharingan: {@code scoreboard players set @s d.sharstun_cd 200}). Sin esto,
     * una habilidad de coste 0 seria spameable.
     */
    default int cooldownTicks() {
        return 0;
    }

    /** Espera propia segun el ojo que la lanza: casi siempre es la misma. */
    default int cooldownTicks(String eyeId) {
        return cooldownTicks();
    }

    /**
     * Pausa comun, como la del Rinnegan ({@code d.rin_timer}, DJT-351): ticks que esta habilidad deja sin poder lanzar
     * <b>ninguna</b> de las que declaran pausa en su mismo {@link #sharedCooldownGroup() grupo}. 0 = no participa: ni la provoca ni la respeta.
     */
    default int sharedCooldownTicks(String eyeId) {
        return 0;
    }

    /** Entre quienes se reparte esa pausa. Por defecto, las del Rinnegan; los dos Kamui tienen la suya (DJT-377). */
    default String sharedCooldownGroup() {
        return "#rinnegan";
    }

    /**
     * Precondicion de "hay algo que hacer": {@code false} aborta el cast <b>sin cobrar</b> chakra ni fatiga
     * ("Nothing nearby"). Por defecto {@code true} (AoE, auto-buff, proyectil y punto de mira siempre aplican).
     *
     * <p>Fiel al {@code no_cast_nby} del datapack: se comprueba <b>antes</b> del cobro, solo en las habilidades
     * de objetivo unico que pueden fallar (Ketsuryugan {@code blood_eruption}/{@code exploding_human}, Sharingan
     * {@code genjutsu_stun}). El pipeline la evalua tras el cooldown y antes de {@link #chakraCost()}.
     */
    default boolean canApply(EyeAbilityContext context) {
        return true;
    }

    /**
     * Si se paga <b>al acertar</b> y no al lanzarla (DJT-369): el pipeline solo comprueba que haya chakra, y es la propia
     * habilidad la que llama a {@link EyeAbilityService#charge} cuando da en algo. Si falla, sale gratis y solo espera
     * {@link #MISS_COOLDOWN_TICKS}.
     */
    default boolean paysOnHit() {
        return false;
    }

    /** {@code d.mangekyo_time 10} de los {@code summon} del datapack. */
    int MISS_COOLDOWN_TICKS = 10;

    /** Texto que explica por que {@link #canApply} dijo que no. Casi siempre, que no hay nadie cerca. */
    default String cannotApplyKey(EyeAbilityContext context) {
        return "ability.dojutsu.no_target";
    }

    /** Produce el efecto de la habilidad (server-side). El chakra/fatiga ya fueron cobrados por el pipeline. */
    void execute(EyeAbilityContext context);
}
