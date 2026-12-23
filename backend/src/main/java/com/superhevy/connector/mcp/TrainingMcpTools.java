package com.superhevy.connector.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.superhevy.connector.service.TrainingDataService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

@Service
public class TrainingMcpTools {
    private final TrainingDataService data;
    private final ObjectMapper mapper;
    public TrainingMcpTools(TrainingDataService data, ObjectMapper mapper) { this.data = data; this.mapper = mapper; }

    @McpTool(description = "Devuelve las rutinas del usuario autenticado, con ejercicios y orden.")
    public String get_user_routines() { return data.readSnapshot().path("routines").toPrettyString(); }

    @McpTool(description = "Devuelve entrenamientos del usuario, opcionalmente filtrados por fecha ISO o epoch en milisegundos. Limita resultados a 100.")
    public String get_user_workouts(
        @McpToolParam(description = "Número máximo de sesiones, entre 1 y 100", required = false) Integer limit,
        @McpToolParam(description = "Fecha inicial inclusiva en epoch milisegundos; 0 para omitir", required = false) Long from_epoch_ms,
        @McpToolParam(description = "Fecha final exclusiva en epoch milisegundos; 0 para omitir", required = false) Long to_epoch_ms) {
        ArrayNode out = mapper.createArrayNode();
        List<JsonNode> workouts = new ArrayList<>();
        data.readSnapshot().path("workouts").forEach(workouts::add);
        workouts.stream().filter(w -> {
            long date = w.path("date_epoch_ms").asLong();
            return (from_epoch_ms == null || from_epoch_ms <= 0 || date >= from_epoch_ms)
                && (to_epoch_ms == null || to_epoch_ms <= 0 || date < to_epoch_ms);
        }).sorted(Comparator.comparingLong((JsonNode w) -> w.path("date_epoch_ms").asLong()).reversed())
          .limit(Math.max(1, Math.min(limit == null ? 30 : limit, 100))).forEach(out::add);
        return out.toPrettyString();
    }

    @McpTool(description = "Busca ejercicios de la biblioteca por nombre o grupo muscular.")
    public String search_exercises(@McpToolParam(description = "Texto de búsqueda", required = true) String query) {
        String q = TrainingDataService.normalized(query);
        ArrayNode out = mapper.createArrayNode();
        data.readSnapshot().path("exercises").forEach(e -> {
            if (TrainingDataService.normalized(e.path("name").asText()).contains(q)
                    || TrainingDataService.normalized(e.path("muscle_group").asText()).contains(q)) out.add(e);
        });
        return out.toPrettyString();
    }

    @McpTool(description = "Devuelve el historial de series completadas y efectivas de un ejercicio.")
    public String get_user_exercise_history(
        @McpToolParam(description = "Nombre exacto o parcial del ejercicio", required = true) String exercise,
        @McpToolParam(description = "Máximo de sesiones, entre 1 y 100", required = false) Integer limit) {
        String q = TrainingDataService.normalized(exercise);
        ArrayNode out = mapper.createArrayNode();
        List<JsonNode> sessions = new ArrayList<>(); data.readSnapshot().path("workouts").forEach(sessions::add);
        sessions.sort(Comparator.comparingLong((JsonNode w) -> w.path("date_epoch_ms").asLong()).reversed());
        int max = Math.max(1, Math.min(limit == null ? 30 : limit, 100));
        for (JsonNode workout : sessions) {
            ArrayNode sets = mapper.createArrayNode();
            workout.path("sets").forEach(s -> {
                boolean match = TrainingDataService.normalized(s.path("exercise").asText()).contains(q);
                if (match && !s.path("is_warmup").asBoolean(false) && s.path("completed").asBoolean(true)) sets.add(s);
            });
            if (!sets.isEmpty() && out.size() < max) {
                var row = mapper.createObjectNode().put("workout_id", workout.path("id").asLong())
                    .put("workout_name", workout.path("name").asText())
                    .put("date_epoch_ms", workout.path("date_epoch_ms").asLong());
                row.set("sets", sets); out.add(row);
            }
        }
        return out.toPrettyString();
    }

    @McpTool(description = "Calcula récords por ejercicio: peso máximo, repeticiones máximas y 1RM estimado Epley. Excluye calentamientos y series no completadas.")
    public String get_personal_records() {
        ArrayNode out = mapper.createArrayNode();
        var grouped = new java.util.TreeMap<String, double[]>();
        data.readSnapshot().path("workouts").forEach(w -> w.path("sets").forEach(s -> {
            if (s.path("is_warmup").asBoolean(false) || !s.path("completed").asBoolean(true)) return;
            String name = s.path("exercise").asText(); double weight = s.path("weight_kg").asDouble();
            int reps = s.path("reps").asInt(); double[] r = grouped.computeIfAbsent(name, k -> new double[]{0,0,0});
            r[0] = Math.max(r[0], weight); r[1] = Math.max(r[1], weight * (1.0 + reps / 30.0)); r[2] = Math.max(r[2], reps);
        }));
        grouped.forEach((name, r) -> out.add(mapper.createObjectNode().put("exercise", name)
            .put("max_weight_kg", r[0]).put("estimated_1rm_epley_kg", r[1]).put("max_reps", (int)r[2])));
        return out.toPrettyString();
    }

    @McpTool(description = "Resume frecuencia, volumen efectivo y duración por semana o mes.")
    public String get_training_stats(
        @McpToolParam(description = "Número de días del periodo, por ejemplo 7, 30 o 90", required = true) Integer days) {
        int period = Math.max(1, Math.min(days == null ? 30 : days, 365));
        long cutoff = System.currentTimeMillis() - period * 86_400_000L;
        int sessions = 0; double volume = 0; long duration = 0;
        for (JsonNode w : data.readSnapshot().path("workouts")) {
            if (w.path("date_epoch_ms").asLong() < cutoff) continue;
            sessions++; duration += w.path("duration_ms").asLong();
            for (JsonNode s : w.path("sets")) if (!s.path("is_warmup").asBoolean(false) && s.path("completed").asBoolean(true))
                volume += s.path("weight_kg").asDouble() * s.path("reps").asInt();
        }
        return mapper.createObjectNode().put("period_days", period).put("sessions", sessions)
            .put("effective_volume_kg", volume).put("duration_minutes", duration / 60000.0).toPrettyString();
    }

    @McpTool(description = "Sugiere progresión comparando las últimas dos sesiones de un ejercicio; informa de carga, repeticiones y cambio de 1RM estimado.")
    public String get_progression_suggestion(
        @McpToolParam(description = "Nombre del ejercicio", required = true) String exercise) {
        String q = TrainingDataService.normalized(exercise);
        List<JsonNode> sessions = new ArrayList<>(); data.readSnapshot().path("workouts").forEach(sessions::add);
        sessions.sort(Comparator.comparingLong((JsonNode w) -> w.path("date_epoch_ms").asLong()).reversed());
        List<double[]> best = new ArrayList<>();
        for (JsonNode w : sessions) {
            double maxWeight = 0; int maxReps = 0;
            for (JsonNode s : w.path("sets")) if (TrainingDataService.normalized(s.path("exercise").asText()).contains(q)
                    && !s.path("is_warmup").asBoolean(false) && s.path("completed").asBoolean(true)) {
                double weight = s.path("weight_kg").asDouble(); int reps = s.path("reps").asInt();
                if (weight > maxWeight || (weight == maxWeight && reps > maxReps)) { maxWeight = weight; maxReps = reps; }
            }
            if (maxWeight > 0) best.add(new double[]{maxWeight, maxReps});
            if (best.size() == 2) break;
        }
        if (best.isEmpty()) return "{\"message\":\"No hay sesiones completadas para este ejercicio.\"}";
        var result = mapper.createObjectNode().put("exercise", exercise).put("latest_weight_kg", best.get(0)[0])
            .put("latest_reps", (int)best.get(0)[1]).put("latest_estimated_1rm_kg", best.get(0)[0] * (1 + best.get(0)[1] / 30));
        if (best.size() > 1) {
            double previous = best.get(1)[0] * (1 + best.get(1)[1] / 30);
            result.put("previous_estimated_1rm_kg", previous).put("estimated_1rm_change_pct", previous == 0 ? 0 : (result.path("latest_estimated_1rm_kg").asDouble() / previous - 1) * 100);
            result.put("suggestion", best.get(0)[1] >= 12 ? "Considera subir ligeramente la carga y volver al rango objetivo." :
                best.get(0)[1] >= best.get(1)[1] ? "Mantén la carga e intenta añadir una repetición con técnica sólida." :
                "Mantén la carga y consolida las repeticiones antes de aumentarla.");
        } else result.put("suggestion", "Registra otra sesión para comparar la progresión.");
        return result.toPrettyString();
    }

    @McpTool(description = "Crea una rutina. El usuario debe revisar y confirmar el contenido antes de guardar; llama a esta herramienta solo después de esa confirmación.")
    public String create_routine(
        @McpToolParam(description = "Nombre de la nueva rutina", required = true) String name,
        @McpToolParam(description = "Lista ordenada de ejercicios como array JSON, cada elemento con exercise", required = true) String exercises_json) {
        try { return data.createRoutine(name, mapper.readTree(exercises_json)).toPrettyString(); }
        catch (Exception e) { throw new IllegalArgumentException("No se pudo crear la rutina: " + e.getMessage(), e); }
    }

    @McpTool(description = "Modifica nombre y/o ejercicios de una rutina existente. El usuario debe revisar y confirmar los cambios antes de ejecutar.")
    public String update_routine(
        @McpToolParam(description = "ID de la rutina", required = true) Long routine_id,
        @McpToolParam(description = "Nuevo nombre; omitir o dejar vacío para conservarlo", required = false) String name,
        @McpToolParam(description = "Lista ordenada de ejercicios en JSON; null o vacío conserva la lista actual", required = false) String exercises_json) {
        try { return data.updateRoutine(routine_id, name, exercises_json == null || exercises_json.isBlank() ? null : mapper.readTree(exercises_json)).toPrettyString(); }
        catch (Exception e) { throw new IllegalArgumentException("No se pudo actualizar la rutina: " + e.getMessage(), e); }
    }
}