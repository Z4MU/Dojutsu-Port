package com.zamu.dojutsu.client;

import com.mojang.logging.LogUtils;
import com.zamu.dojutsu.DojutsuMod;
import dev.architectury.platform.Platform;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import org.slf4j.Logger;

/**
 * Cuanto se ven en pantalla los genjutsus que uno sufre (DJT-388). <b>Sin imports de MC-cliente.</b>
 *
 * <p>Solo cambia lo que se pinta: la paralisis y el dano son del servidor y siguen igual. Vive en
 * {@code config/dojutsu-screen.properties}, como las demas preferencias de interfaz.
 */
public enum ScreenEffects {

    FULL(1.0F), REDUCED(0.35F), OFF(0.0F);

    public static final String FILE_NAME = "dojutsu-screen.properties";

    private static final String KEY = "effects";
    private static final Logger LOGGER = LogUtils.getLogger();

    private static ScreenEffects current = FULL;

    private final float strength;

    ScreenEffects(float strength) {
        this.strength = strength;
    }

    /** Parte del efecto que se pinta, de 0 a 1. */
    public float strength() {
        return strength;
    }

    public String translationKey() {
        return "screen.dojutsu.screen_effects." + name().toLowerCase(Locale.ROOT);
    }

    public static ScreenEffects current() {
        return current;
    }

    /** Pasa al siguiente modo y lo guarda. */
    public static void cycle() {
        current = values()[(current.ordinal() + 1) % values().length];
        save();
    }

    public static void load() {
        Path file = Platform.getConfigFolder().resolve(FILE_NAME);
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                properties.load(in);
            } catch (IOException | IllegalArgumentException e) {
                LOGGER.warn("[{}] No se pudo leer {}: efectos de pantalla completos.", DojutsuMod.MOD_NAME, FILE_NAME, e);
            }
        }
        current = parse(properties.getProperty(KEY));
    }

    private static void save() {
        Path file = Platform.getConfigFolder().resolve(FILE_NAME);
        Properties properties = new Properties();
        properties.setProperty(KEY, current.name().toLowerCase(Locale.ROOT));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "Efectos de los genjutsus en tu pantalla: full, reduced u off.");
            }
        } catch (IOException e) {
            LOGGER.warn("[{}] No se pudo guardar {}.", DojutsuMod.MOD_NAME, FILE_NAME, e);
        }
    }

    /** Lectura tolerante: lo que falte o este mal escrito es el efecto completo. */
    static ScreenEffects parse(String value) {
        for (ScreenEffects mode : values()) {
            if (value != null && mode.name().equalsIgnoreCase(value.trim())) {
                return mode;
            }
        }
        return FULL;
    }
}
