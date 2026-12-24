package com.zamu.dojutsu.jutsu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Nadie usa el Salto (ni la levitacion) con nivel 128 o mas (DJT-500). El datapack lo hace mas de 40 veces para impedir saltar; en
 * 1.21.1 lanza por los aires. Para eso esta {@code GroundedEffect}.
 */
class JumpAmplifierTest {

    private static final int LIMIT = 128;
    private static final Pattern NEW = Pattern.compile("new\\s+MobEffectInstance\\(\\s*MobEffects\\.(?:JUMP|LEVITATION)\\s*,([^,;]+),([^,;)]+)");
    private static final Pattern JSON = Pattern.compile("\\{[^{}]*\"(?:minecraft:)?(?:jump_boost|levitation)\"[^{}]*}");
    private static final Pattern JSON_AMPLIFIER = Pattern.compile("\"amplifier\"\\s*:\\s*(\\d+)");
    private static final Pattern COMMAND = Pattern.compile("effect give \\S+ (?:minecraft:)?(?:jump_boost|levitation) \\S+ (\\d+)");

    @Test
    void niElCodigoNiLosDatosUsanElSaltoComoFreno() throws IOException {
        List<String> bad = new java.util.ArrayList<>();
        int seen = 0;
        for (Path file : files(".java", "common/src/main/java", "neoforge/src/main/java", "fabric/src/main/java")) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            Matcher use = NEW.matcher(source);
            while (use.find()) {
                seen++;
                if (amplifier(source, use.group(2).trim()) >= LIMIT) {
                    bad.add(file.getFileName() + ": " + use.group());
                }
            }
        }
        for (Path file : files(".json", "common/src/main/resources/data")) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            Matcher use = JSON.matcher(source);
            while (use.find()) {
                seen++;
                Matcher level = JSON_AMPLIFIER.matcher(use.group());
                if (level.find() && Integer.parseInt(level.group(1)) >= LIMIT) {
                    bad.add(file.getFileName() + ": " + use.group());
                }
            }
        }
        for (Path file : files(".mcfunction", "common/src/main/resources/data")) {
            Matcher use = COMMAND.matcher(Files.readString(file, StandardCharsets.UTF_8));
            while (use.find()) {
                if (Integer.parseInt(use.group(1)) >= LIMIT) {
                    bad.add(file.getFileName() + ": " + use.group());
                }
            }
        }
        assertTrue(seen >= 7, "solo ha visto " + seen + " usos: la busqueda esta mal");
        assertEquals(List.of(), bad, "usa GroundedEffect");
    }

    @Test
    void reconoceUnaConstanteAunqueEsteEnOtraClase() throws IOException {
        assertEquals(255, amplifier("static final int ROOT = 255;", "ROOT"));
        assertEquals(128, amplifier("", "128"));
        assertEquals(0, amplifier("", "WaterWalkTable.HOVER_AMPLIFIER"));
    }

    /** El numero que vale esa expresion; 0 si se calcula al jugar (las formas y puertas, que salen de tablas con su test). */
    private static int amplifier(String source, String expression) throws IOException {
        if (expression.matches("\\d+")) {
            return Integer.parseInt(expression);
        }
        int dot = expression.indexOf('.');
        if (dot > 0) {
            for (Path file : files(expression.substring(0, dot) + ".java", "common/src/main/java")) {
                return amplifier(Files.readString(file, StandardCharsets.UTF_8), expression.substring(dot + 1));
            }
        }
        Matcher constant = Pattern.compile("\\b" + Pattern.quote(expression) + "\\s*=\\s*(\\d+)").matcher(source);
        return constant.find() ? Integer.parseInt(constant.group(1)) : 0;
    }

    private static Iterable<Path> files(String ending, String... roots) throws IOException {
        TreeSet<Path> found = new TreeSet<>();
        Path project = Path.of("").toAbsolutePath();
        while (!Files.exists(project.resolve("settings.gradle"))) {
            project = project.getParent();
        }
        for (String root : roots) {
            Path dir = project.resolve(root);
            if (Files.isDirectory(dir)) {
                try (Stream<Path> walk = Files.walk(dir)) {
                    walk.filter(p -> p.toString().endsWith(ending)).forEach(found::add);
                }
            }
        }
        return found;
    }
}
