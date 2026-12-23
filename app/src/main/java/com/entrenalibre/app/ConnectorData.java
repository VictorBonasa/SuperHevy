package com.entrenalibre.app;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Versioned, provider-neutral export contract for the SuperHevy connector.
 * This class exports local training data only; it does not contact model providers.
 */
public final class ConnectorData {
    private static final String SCHEMA = "com.superhevy.training.v1";

    private ConnectorData() {}

    public static JSONObject exportSnapshot(Db db) throws Exception {
        SQLiteDatabase sql = db.getReadableDatabase();
        JSONObject root = new JSONObject();
        root.put("schema", SCHEMA);
        root.put("exported_at", System.currentTimeMillis());

        JSONArray exercises = new JSONArray();
        try (Cursor c = sql.rawQuery(
                "SELECT name,muscle FROM custom_exercises ORDER BY name", null)) {
            while (c.moveToNext()) {
                JSONObject item = new JSONObject();
                item.put("name", c.getString(0));
                item.put("muscle_group", c.getString(1));
                exercises.put(item);
            }
        }
        root.put("exercises", exercises);

        JSONArray routines = new JSONArray();
        try (Cursor c = sql.rawQuery("SELECT id,name FROM routines ORDER BY name", null)) {
            while (c.moveToNext()) {
                long routineId = c.getLong(0);
                JSONObject routine = new JSONObject();
                routine.put("id", routineId);
                routine.put("name", c.getString(1));
                JSONArray routineExercises = new JSONArray();
                try (Cursor e = sql.rawQuery(
                        "SELECT exercise,position FROM routine_exercises WHERE routine_id=? ORDER BY position",
                        new String[]{String.valueOf(routineId)})) {
                    while (e.moveToNext()) {
                        JSONObject entry = new JSONObject();
                        entry.put("exercise", e.getString(0));
                        entry.put("position", e.getLong(1));
                        routineExercises.put(entry);
                    }
                }
                routine.put("exercises", routineExercises);
                routines.put(routine);
            }
        }
        root.put("routines", routines);

        JSONArray workouts = new JSONArray();
        try (Cursor c = sql.rawQuery(
                "SELECT id,routine_name,date,duration FROM workouts ORDER BY date DESC,id DESC", null)) {
            while (c.moveToNext()) {
                long workoutId = c.getLong(0);
                JSONObject workout = new JSONObject();
                workout.put("id", workoutId);
                workout.put("name", c.getString(1));
                workout.put("date_epoch_ms", c.getLong(2));
                workout.put("duration_ms", c.getLong(3));

                JSONArray sets = new JSONArray();
                try (Cursor s = sql.rawQuery(
                        "SELECT exercise,set_no,reps,weight,is_warmup,completed,rpe " +
                        "FROM workout_sets WHERE workout_id=? ORDER BY exercise,set_no",
                        new String[]{String.valueOf(workoutId)})) {
                    while (s.moveToNext()) {
                        JSONObject set = new JSONObject();
                        set.put("exercise", s.getString(0));
                        set.put("set_number", s.getInt(1));
                        set.put("reps", s.getInt(2));
                        set.put("weight_kg", s.getDouble(3));
                        set.put("is_warmup", s.getInt(4) == 1);
                        set.put("completed", s.getInt(5) == 1);
                        if (s.isNull(6)) set.put("rpe", JSONObject.NULL);
                        else set.put("rpe", s.getDouble(6));
                        sets.put(set);
                    }
                }
                workout.put("sets", sets);
                workouts.put(workout);
            }
        }
        root.put("workouts", workouts);

        // Only completed working sets count towards personal records.
        JSONArray records = new JSONArray();
        try (Cursor c = sql.rawQuery(
                "SELECT exercise,MAX(weight),MAX(weight*(1.0+reps/30.0)),MAX(reps) " +
                "FROM workout_sets WHERE is_warmup=0 AND completed=1 " +
                "GROUP BY exercise ORDER BY exercise", null)) {
            while (c.moveToNext()) {
                JSONObject record = new JSONObject();
                record.put("exercise", c.getString(0));
                record.put("max_weight_kg", c.getDouble(1));
                record.put("estimated_1rm_epley_kg", c.getDouble(2));
                record.put("max_reps", c.getInt(3));
                records.put(record);
            }
        }
        root.put("personal_records", records);
        return root;
    }
}
