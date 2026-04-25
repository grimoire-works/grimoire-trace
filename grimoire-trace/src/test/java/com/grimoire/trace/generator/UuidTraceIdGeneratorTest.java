package com.grimoire.trace.generator;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UuidTraceIdGeneratorTest {

    private final UuidTraceIdGenerator generator = new UuidTraceIdGenerator();

    @Test
    void generate_returns32CharHexString() {
        String id = generator.generate();
        assertNotNull(id);
        assertEquals(32, id.length());
        assertTrue(id.matches("[0-9a-f]{32}"), "Should be lowercase hex: " + id);
    }

    @Test
    void generate_returnsUniqueIds() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            ids.add(generator.generate());
        }
        assertEquals(1000, ids.size(), "All generated IDs should be unique");
    }
}
