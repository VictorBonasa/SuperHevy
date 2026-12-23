package com.superhevy.connector.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.superhevy.connector.data.TrainingSnapshot;
import com.superhevy.connector.data.TrainingSnapshotRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TrainingDataService {
    public static final String SCHEMA = "com.superhevy.training.v1";
    private final TrainingSnapshotRepository repository;
    private final ObjectMapper mapper;

    public TrainingDataService(TrainingSnapshotRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public String currentUserId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt && jwt.getToken().getSubject() != null
                && !jwt.getToken().getSubject().isBlank()) return jwt.getToken().getSubject();
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A valid user JWT is required");
    }

    public JsonNode readSnapshot() {
        return repository.findById(currentUserId())
            .map(s -> parse(s.getSnapshotJson()))
            .orElseGet(this::emptySnapshot);
    }

    @Transactional
    public JsonNode saveSnapshot(JsonNode input) {
        validateSnapshot(input);
        String userId = currentUserId();
        try {
            String json = mapper.writeValueAsString(input);
            TrainingSnapshot snapshot = repository.findById(userId)
                .orElseGet(() -> new TrainingSnapshot(userId, json));
            snapshot.replaceSnapshot(json);
            repository.save(snapshot);
            return mapper.readTree(json);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid snapshot JSON", e);
        }
    }

    @Transactional
    public JsonNode createRoutine(String name, JsonNode exercises) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Routine name is required");
        if (exercises == null || !exercises.isArray()) throw new IllegalArgumentException("exercises must be an array");
        ObjectNode root = (ObjectNode) readSnapshot();
        ArrayNode routines = (ArrayNode) root.withArray("routines");
        long id = routines.findValuesAsText("id").stream().mapToLong(v -> {
            try { return Long.parseLong(v); } catch (Exception ignored) { return 0L; }
        }).max().orElse(0L) + 1L;
        ObjectNode routine = mapper.createObjectNode().put("id", id).put("name", name.trim());
        ArrayNode entries = mapper.createArrayNode();
        int position = 0;
        for (JsonNode exercise : exercises) {
            String exerciseName = exercise.isTextual() ? exercise.asText() : exercise.path("exercise").asText("");
            if (exerciseName.isBlank()) throw new IllegalArgumentException("Each routine exercise needs a name");
            entries.add(mapper.createObjectNode().put("exercise", exerciseName.trim()).put("position", position++));
        }
        routine.set("exercises", entries);
        routines.add(routine);
        persist(root);
        return routine;
    }

    @Transactional
    public JsonNode updateRoutine(long id, String name, JsonNode exercises) {
        ObjectNode root = (ObjectNode) readSnapshot();
        ArrayNode routines = (ArrayNode) root.withArray("routines");
        for (JsonNode item : routines) {
            if (item.path("id").asLong(-1) == id) {
                ObjectNode routine = (ObjectNode) item;
                if (name != null && !name.isBlank()) routine.put("name", name.trim());
                if (exercises != null) {
                    if (!exercises.isArray()) throw new IllegalArgumentException("exercises must be an array");
                    ArrayNode entries = mapper.createArrayNode();
                    int position = 0;
                    for (JsonNode exercise : exercises) {
                        String n = exercise.isTextual() ? exercise.asText() : exercise.path("exercise").asText("");
                        if (n.isBlank()) throw new IllegalArgumentException("Each routine exercise needs a name");
                        entries.add(mapper.createObjectNode().put("exercise", n.trim()).put("position", position++));
                    }
                    routine.set("exercises", entries);
                }
                persist(root);
                return routine;
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Routine not found");
    }

    private void persist(JsonNode root) {
        try {
            String json = mapper.writeValueAsString(root);
            String userId = currentUserId();
            TrainingSnapshot entity = repository.findById(userId)
                .orElseGet(() -> new TrainingSnapshot(userId, json));
            entity.replaceSnapshot(json);
            repository.save(entity);
        } catch (Exception e) {
            throw new IllegalStateException("Could not persist routine", e);
        }
    }

    private void validateSnapshot(JsonNode root) {
        if (root == null || !SCHEMA.equals(root.path("schema").asText()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported snapshot schema");
        for (String field : new String[]{"exercises", "routines", "workouts", "personal_records"}) {
            if (!root.path(field).isArray())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be an array");
        }
    }

    private JsonNode parse(String json) {
        try { return mapper.readTree(json); }
        catch (Exception e) { throw new IllegalStateException("Stored snapshot is invalid", e); }
    }

    private ObjectNode emptySnapshot() {
        ObjectNode root = mapper.createObjectNode().put("schema", SCHEMA).put("exported_at", System.currentTimeMillis());
        root.set("exercises", mapper.createArrayNode());
        root.set("routines", mapper.createArrayNode());
        root.set("workouts", mapper.createArrayNode());
        root.set("personal_records", mapper.createArrayNode());
        return root;
    }

    public static String normalized(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
}