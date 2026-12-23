package com.superhevy.connector.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Strict, bounded validation for the v1 Android export contract. */
public final class SnapshotValidator {
    private static final Set<String> ROOT = Set.of("schema", "exported_at", "exercises", "routines", "workouts", "personal_records");
    private SnapshotValidator() {}

    public static void validate(JsonNode root) {
        object(root, "snapshot");
        exact(root, ROOT, "snapshot");
        text(root, "schema", 80);
        if (!TrainingDataService.SCHEMA.equals(root.path("schema").asText()))
            bad("Unsupported snapshot schema");
        integer(root, "exported_at", 0);
        array(root, "exercises", 10000);
        array(root, "routines", 1000);
        array(root, "workouts", 20000);
        array(root, "personal_records", 10000);

        for (JsonNode e : root.path("exercises")) {
            object(e, "exercise"); exact(e, Set.of("name", "muscle_group"), "exercise");
            text(e, "name", 160); text(e, "muscle_group", 100);
        }
        for (JsonNode r : root.path("routines")) {
            object(r, "routine"); exact(r, Set.of("id", "name", "exercises"), "routine");
            integer(r, "id", 0); text(r, "name", 160); array(r, "exercises", 300);
            for (JsonNode e : r.path("exercises")) {
                object(e, "routine exercise"); exact(e, Set.of("exercise", "position"), "routine exercise");
                text(e, "exercise", 160); integer(e, "position", 0);
            }
        }
        for (JsonNode w : root.path("workouts")) {
            object(w, "workout"); exact(w, Set.of("id", "name", "date_epoch_ms", "duration_ms", "sets"), "workout");
            integer(w, "id", 0); text(w, "name", 160); integer(w, "date_epoch_ms", 0);
            integer(w, "duration_ms", 0); array(w, "sets", 2000);
            for (JsonNode s : w.path("sets")) {
                object(s, "set"); exact(s, Set.of("exercise", "set_number", "reps", "weight_kg", "is_warmup", "completed", "rpe"), "set");
                text(s, "exercise", 160); integer(s, "set_number", 1); integer(s, "reps", 0);
                number(s, "weight_kg", 0, 10000);
                if (!s.path("is_warmup").isBoolean() || !s.path("completed").isBoolean()) bad("set flags must be boolean");
                JsonNode rpe = s.path("rpe");
                if (!rpe.isMissingNode() && !rpe.isNull() && (!rpe.isNumber() || rpe.asDouble() < 0 || rpe.asDouble() > 10)) bad("rpe must be null or between 0 and 10");
            }
        }
        for (JsonNode p : root.path("personal_records")) {
            object(p, "personal record"); exact(p, Set.of("exercise", "max_weight_kg", "estimated_1rm_epley_kg", "max_reps"), "personal record");
            text(p, "exercise", 160); number(p, "max_weight_kg", 0, 10000);
            number(p, "estimated_1rm_epley_kg", 0, 20000); integer(p, "max_reps", 0);
        }
    }

    private static void object(JsonNode n, String label) { if (n == null || !n.isObject()) bad(label + " must be an object"); }
    private static void exact(JsonNode n, Set<String> fields, String label) {
        n.fieldNames().forEachRemaining(k -> { if (!fields.contains(k)) bad("Unexpected field in " + label + ": " + k); });
    }
    private static void array(JsonNode n, String field, int max) {
        JsonNode a=n.path(field); if (!a.isArray() || a.size()>max) bad(field + " must be an array with at most " + max + " items");
    }
    private static void text(JsonNode n, String field, int max) {
        JsonNode v=n.path(field); if (!v.isTextual() || v.asText().isBlank() || v.asText().length()>max) bad(field + " must be non-empty text of at most " + max + " characters");
    }
    private static void integer(JsonNode n, String field, long min) {
        JsonNode v=n.path(field); if (!v.isIntegralNumber() || v.asLong()<min) bad(field + " must be an integer >= " + min);
    }
    private static void number(JsonNode n, String field, double min, double max) {
        JsonNode v=n.path(field); if (!v.isNumber() || !Double.isFinite(v.asDouble()) || v.asDouble()<min || v.asDouble()>max) bad(field + " is outside the permitted range");
    }
    private static void bad(String message) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
