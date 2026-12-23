package com.superhevy.connector.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class SnapshotValidatorTest {
    private final ObjectMapper mapper = new ObjectMapper();

    private String valid() {
        return """
            {
              "schema":"com.superhevy.training.v1","exported_at":1760000000000,
              "exercises":[{"name":"Press banca","muscle_group":"Pecho"}],
              "routines":[{"id":1,"name":"Torso","exercises":[{"exercise":"Press banca","position":0}]}],
              "workouts":[{"id":1,"name":"Torso","date_epoch_ms":1760000000000,"duration_ms":3600000,
                "sets":[{"exercise":"Press banca","set_number":1,"reps":8,"weight_kg":60,
                         "is_warmup":false,"completed":true,"rpe":8}]}],
              "personal_records":[{"exercise":"Press banca","max_weight_kg":60,
                "estimated_1rm_epley_kg":76,"max_reps":8}]
            }
            """;
    }

    @Test void acceptsValidV1Snapshot() throws Exception {
        assertDoesNotThrow(() -> SnapshotValidator.validate(mapper.readTree(valid())));
    }

    @Test void rejectsUnsupportedSchema() throws Exception {
        ObjectNode node = (ObjectNode) mapper.readTree(valid());
        node.put("schema", "com.other.training.v1");
        assertThrows(ResponseStatusException.class, () -> SnapshotValidator.validate(node));
    }

    @Test void rejectsUnexpectedFields() throws Exception {
        ObjectNode node = (ObjectNode) mapper.readTree(valid());
        node.put("user_id", "someone-else");
        assertThrows(ResponseStatusException.class, () -> SnapshotValidator.validate(node));
    }

    @Test void rejectsInvalidSetFlagsAndRpe() throws Exception {
        ObjectNode invalidFlag = (ObjectNode) mapper.readTree(valid());
        ((ObjectNode) invalidFlag.at("/workouts/0/sets/0")).put("completed", "yes");
        assertThrows(ResponseStatusException.class, () -> SnapshotValidator.validate(invalidFlag));

        ObjectNode invalidRpe = (ObjectNode) mapper.readTree(valid());
        ((ObjectNode) invalidRpe.at("/workouts/0/sets/0")).put("rpe", 11);
        assertThrows(ResponseStatusException.class, () -> SnapshotValidator.validate(invalidRpe));
    }

    @Test void rejectsOversizedCollections() throws Exception {
        ObjectNode node = (ObjectNode) mapper.readTree(valid());
        var exercises = node.putArray("exercises");
        for (int i = 0; i < 10001; i++) {
            exercises.addObject().put("name", "Exercise " + i).put("muscle_group", "General");
        }
        assertThrows(ResponseStatusException.class, () -> SnapshotValidator.validate(node));
    }
}
