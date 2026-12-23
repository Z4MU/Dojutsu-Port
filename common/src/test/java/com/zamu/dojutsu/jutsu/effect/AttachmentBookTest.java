package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Los visuales pegados a un jugador (F11/DJT-249). */
class AttachmentBookTest {

    private static final UUID ANA = new UUID(0, 1);
    private static final UUID BEA = new UUID(0, 2);
    private final AttachmentBook<String> book = new AttachmentBook<>();

    @Test
    void relanzarRenuevaYNoApila() {
        // Fireproof: un segundo de duracion y sin enfriamiento
        for (int tick = 0; tick <= 50; tick += 10) {
            book.put(ANA, "fireproof", "llamas", tick, 20);
        }
        assertEquals(1, book.of(ANA).size());
        assertEquals(70, book.of(ANA).get(0).expiresAt());
        assertEquals(0, book.of(ANA).get(0).startedAt()); // la animacion sigue: no da un tiron en cada relanzamiento
    }

    @Test
    void siYaHabiaVencidoEmpiezaDeCero() {
        book.put(ANA, "fireproof", "llamas", 0, 20);
        book.put(ANA, "fireproof", "llamas", 20, 20);
        assertEquals(20, book.of(ANA).get(0).startedAt());
    }

    @Test
    void venceSoloYSinMolestarALosDemas() {
        book.put(ANA, "a", "corto", 0, 10);
        book.put(ANA, "b", "largo", 0, 30);
        book.put(BEA, "a", "largo", 0, 30);
        book.expire(9);
        assertEquals(2, book.of(ANA).size());
        book.expire(10);
        assertEquals(List.of("largo"), book.of(ANA).stream().map(AttachmentBook.Entry::value).toList());
        assertEquals(1, book.of(BEA).size());
        book.expire(30);
        assertTrue(book.isEmpty());
    }

    @Test
    void sePuedeQuitarAntesDeTiempo() {
        book.put(ANA, "golpe", "chidori", 0, 60);
        assertTrue(book.remove(ANA, "golpe"));
        assertFalse(book.remove(ANA, "golpe"));
        assertTrue(book.isEmpty());
    }

    @Test
    void lleveLoQueLleveSeQuitaTodoAlMorir() {
        book.put(ANA, "a", "x", 0, 60);
        book.put(ANA, "b", "y", 0, 60);
        assertEquals(List.of("a", "b"), book.removeAll(ANA).stream().sorted().toList());
        assertTrue(book.removeAll(ANA).isEmpty());
    }
}
