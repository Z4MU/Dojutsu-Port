package com.zamu.dojutsu.client;

import com.mojang.logging.LogUtils;
import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.dojutsu.EyePlacement;
import com.zamu.dojutsu.network.EyePlacementPayload;
import com.zamu.dojutsu.platform.PlatformServices;
import dev.architectury.platform.Platform;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.slf4j.Logger;

/**
 * Donde lleva el ojo el jugador de este ordenador (F11/DJT-237). <b>Sin imports de MC-cliente.</b>
 *
 * <p>Vive en {@code config/dojutsu-eye.properties} y no en la partida: depende de la skin, que es la misma en todos los
 * mundos y servidores. Se ajusta una vez y vale en todas partes. Al entrar se le manda al servidor, que lo reparte.
 */
public final class EyeAlignment {

    public static final String FILE_NAME = "dojutsu-eye.properties";

    private static final Logger LOGGER = LogUtils.getLogger();

    private static EyePlacement current = EyePlacement.DEFAULT;
    private static boolean sent;
    private static String preview;

    private EyeAlignment() {
    }

    public static EyePlacement current() {
        return current;
    }

    /** Lo cambia en memoria; lo guarda y lo manda {@link #save()}. */
    public static void set(EyePlacement placement) {
        current = placement;
    }

    /** Ojo que se ensena en el editor a quien no lleva ninguno encendido, o {@code null}. */
    public static String preview() {
        return preview;
    }

    public static void setPreview(String texture) {
        preview = texture;
    }

    /**
     * Manda la posicion al servidor si no la conoce, una vez por conexion. Se llama al recibir el primer paquete propio y
     * no al entrar: en Fabric no se puede enviar hasta que el servidor anuncia que canales entiende.
     */
    public static void sendOnce(EyePlacement known) {
        if (!sent) {
            sent = true;
            if (!current.equals(known)) {
                send();
            }
        }
    }

    /** Al desconectar: el proximo servidor tampoco la conoce. */
    public static void forgetServer() {
        sent = false;
    }

    private static void send() {
        PlatformServices.NETWORK.sendToServer(new EyePlacementPayload(current));
    }

    public static void load() {
        Path file = Platform.getConfigFolder().resolve(FILE_NAME);
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                properties.load(in);
            } catch (IOException | IllegalArgumentException e) {
                LOGGER.warn("[{}] No se pudo leer {}: se usa la posicion de fabrica del ojo.", DojutsuMod.MOD_NAME,
                        FILE_NAME, e);
            }
        }
        current = fromProperties(properties);
    }

    /** Guarda en disco y manda al servidor. La llama el editor al cerrarse. */
    public static void save() {
        Path file = Platform.getConfigFolder().resolve(FILE_NAME);
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                toProperties(current).store(out, "Posicion del dojutsu en la cara, en pixeles de skin (la cara mide 8x8).");
            }
        } catch (IOException e) {
            LOGGER.warn("[{}] No se pudo guardar {}.", DojutsuMod.MOD_NAME, FILE_NAME, e);
        }
        send();
    }

    /** Lectura tolerante: lo que falte o este mal escrito toma el valor de fabrica. */
    static EyePlacement fromProperties(Properties properties) {
        return new EyePlacement(number(properties, "separation", EyePlacement.DEFAULT.offsetX()),
                number(properties, "height", EyePlacement.DEFAULT.centerY()),
                number(properties, "size", EyePlacement.DEFAULT.size()));
    }

    static Properties toProperties(EyePlacement placement) {
        Properties properties = new Properties();
        properties.setProperty("separation", Float.toString(placement.offsetX()));
        properties.setProperty("height", Float.toString(placement.centerY()));
        properties.setProperty("size", Float.toString(placement.size()));
        return properties;
    }

    private static float number(Properties properties, String key, float fallback) {
        try {
            return Float.parseFloat(properties.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
