package com.entrenalibre.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;

public class Db extends SQLiteOpenHelper {
    public Db(Context c) { super(c, "entrenalibre.db", null, 3); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE routines(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL)");
        d.execSQL("CREATE TABLE routine_exercises(id INTEGER PRIMARY KEY AUTOINCREMENT,routine_id INTEGER,exercise TEXT,position INTEGER)");
        d.execSQL("CREATE TABLE workouts(id INTEGER PRIMARY KEY AUTOINCREMENT,routine_name TEXT,date INTEGER,duration INTEGER)");
        d.execSQL("CREATE TABLE workout_sets(id INTEGER PRIMARY KEY AUTOINCREMENT,workout_id INTEGER,exercise TEXT,set_no INTEGER,reps INTEGER,weight REAL,is_warmup INTEGER NOT NULL DEFAULT 0,completed INTEGER NOT NULL DEFAULT 1,rpe REAL)");
        d.execSQL("CREATE TABLE custom_exercises(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT UNIQUE, muscle TEXT)");
        createIndexes(d);
        seedExercises(d);
    }

    private void createIndexes(SQLiteDatabase d) {
        d.execSQL("CREATE INDEX IF NOT EXISTS idx_workouts_date ON workouts(date)");
        d.execSQL("CREATE INDEX IF NOT EXISTS idx_sets_workout_exercise ON workout_sets(workout_id, exercise)");
        d.execSQL("CREATE INDEX IF NOT EXISTS idx_sets_exercise ON workout_sets(exercise)");
    }

    private void seedExercises(SQLiteDatabase d) {
        String[] ex={"Press banca","Press inclinado con mancuernas","Jalón al pecho","Remo sentado","Press militar","Elevaciones laterales","Curl de bíceps","Extensión de tríceps en polea","Sentadilla","Peso muerto rumano","Prensa de piernas","Curl femoral","Hip thrust","Gemelos de pie","Plancha","Crunch abdominal","Dominadas","Fondos"};
        for(String e:ex) { ContentValues v=new ContentValues(); v.put("name",e); v.put("muscle","General"); d.insertWithOnConflict("custom_exercises",null,v,SQLiteDatabase.CONFLICT_IGNORE); }
    }

    @Override public void onUpgrade(SQLiteDatabase d,int oldVersion,int newVersion) {
        if(oldVersion<3){
            d.execSQL("ALTER TABLE workout_sets ADD COLUMN is_warmup INTEGER NOT NULL DEFAULT 0");
            d.execSQL("ALTER TABLE workout_sets ADD COLUMN completed INTEGER NOT NULL DEFAULT 1");
            d.execSQL("ALTER TABLE workout_sets ADD COLUMN rpe REAL");
        }
        createIndexes(d);
    }

    public static class WorkoutSet {
        public long id; public int number,reps; public double weight,rpe; public boolean warmup,completed;
    }
    public ArrayList<WorkoutSet> workoutSets(long workout,String exercise){
        ArrayList<WorkoutSet> out=new ArrayList<>();
        Cursor c=getReadableDatabase().rawQuery("SELECT id,set_no,reps,weight,is_warmup,completed,COALESCE(rpe,0) FROM workout_sets WHERE workout_id=? AND exercise=? ORDER BY set_no",new String[]{String.valueOf(workout),exercise});
        while(c.moveToNext()){WorkoutSet x=new WorkoutSet();x.id=c.getLong(0);x.number=c.getInt(1);x.reps=c.getInt(2);x.weight=c.getDouble(3);x.warmup=c.getInt(4)==1;x.completed=c.getInt(5)==1;x.rpe=c.getDouble(6);out.add(x);}c.close();return out;
    }
    public void addSet(long workout,String exercise,int set,int reps,double weight,boolean warmup,double rpe){
        ContentValues v=new ContentValues();v.put("workout_id",workout);v.put("exercise",exercise);v.put("set_no",set);v.put("reps",reps);v.put("weight",weight);v.put("is_warmup",warmup?1:0);v.put("completed",1);if(rpe>0)v.put("rpe",rpe);getWritableDatabase().insert("workout_sets",null,v);
    }
    public void setCompleted(long id,boolean completed){ContentValues v=new ContentValues();v.put("completed",completed?1:0);getWritableDatabase().update("workout_sets",v,"id=?",new String[]{String.valueOf(id)});}
    public void deleteSet(long id){getWritableDatabase().delete("workout_sets","id=?",new String[]{String.valueOf(id)});}


    public long addRoutine(String name) { ContentValues v=new ContentValues();v.put("name",name);return getWritableDatabase().insert("routines",null,v); }
    public ArrayList<String[]> routines() { ArrayList<String[]> a=new ArrayList<>(); Cursor c=getReadableDatabase().rawQuery("SELECT id,name FROM routines ORDER BY name",null); while(c.moveToNext())a.add(new String[]{c.getString(0),c.getString(1)});c.close();return a; }
    public void deleteRoutine(long id) { getWritableDatabase().delete("routine_exercises","routine_id=?",new String[]{""+id});getWritableDatabase().delete("routines","id=?",new String[]{""+id}); }
    public void addToRoutine(long id,String exercise) { ContentValues v=new ContentValues();v.put("routine_id",id);v.put("exercise",exercise);v.put("position",System.currentTimeMillis());getWritableDatabase().insert("routine_exercises",null,v); }
    public ArrayList<String> routineExercises(long id) { ArrayList<String>a=new ArrayList<>();Cursor c=getReadableDatabase().rawQuery("SELECT exercise FROM routine_exercises WHERE routine_id=? ORDER BY position",new String[]{""+id});while(c.moveToNext())a.add(c.getString(0));c.close();return a; }
    public ArrayList<String> exercises() { ArrayList<String>a=new ArrayList<>();Cursor c=getReadableDatabase().rawQuery("SELECT name FROM custom_exercises ORDER BY name",null);while(c.moveToNext())a.add(c.getString(0));c.close();return a; }
    public void addExercise(String name) { ContentValues v=new ContentValues();v.put("name",name);v.put("muscle","Personalizado");getWritableDatabase().insertWithOnConflict("custom_exercises",null,v,SQLiteDatabase.CONFLICT_IGNORE); }
    public long startWorkout(String name) { ContentValues v=new ContentValues();v.put("routine_name",name);v.put("date",System.currentTimeMillis());return getWritableDatabase().insert("workouts",null,v); }
    public void addSet(long workout,String exercise,int set,int reps,double weight) { ContentValues v=new ContentValues();v.put("workout_id",workout);v.put("exercise",exercise);v.put("set_no",set);v.put("reps",reps);v.put("weight",weight);getWritableDatabase().insert("workout_sets",null,v); }
    public void deleteWorkout(long id) { getWritableDatabase().delete("workout_sets","workout_id=?",new String[]{""+id});getWritableDatabase().delete("workouts","id=?",new String[]{""+id}); }
    public void finishWorkout(long id,long duration) { ContentValues v=new ContentValues();v.put("duration",duration);getWritableDatabase().update("workouts",v,"id=?",new String[]{""+id}); }

    public ArrayList<String> history() {
        ArrayList<String>a=new ArrayList<>(); Cursor c=getReadableDatabase().rawQuery("SELECT w.id,w.routine_name,w.date,SUM(CASE WHEN s.completed=1 THEN 1 ELSE 0 END),w.duration FROM workouts w LEFT JOIN workout_sets s ON s.workout_id=w.id GROUP BY w.id ORDER BY w.date DESC LIMIT 60",null);
        SimpleDateFormat f=new SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault());
        while(c.moveToNext()){String duration=c.getLong(4)>0?" · "+Math.max(1,c.getLong(4)/60000)+" min":"";a.add(f.format(new Date(c.getLong(2)))+" · "+c.getString(1)+" · "+c.getInt(3)+" series"+duration);}c.close();return a;
    }

    public ArrayList<String> progressExercises() {
        ArrayList<String> a=new ArrayList<>();
        Cursor c=getReadableDatabase().rawQuery("SELECT DISTINCT exercise FROM workout_sets ORDER BY exercise",null);
        while(c.moveToNext()) a.add(c.getString(0));
        c.close(); return a;
    }

    // Each row: date, best load, estimated 1RM (Epley), session volume.
    public ArrayList<double[]> exerciseProgress(String exercise) {
        ArrayList<double[]> out=new ArrayList<>();
        Cursor c=getReadableDatabase().rawQuery("SELECT w.date, MAX(s.weight), MAX(s.weight*(1.0+s.reps/30.0)), SUM(s.weight*s.reps) FROM workouts w JOIN workout_sets s ON s.workout_id=w.id WHERE s.exercise=? AND s.is_warmup=0 AND s.completed=1 GROUP BY w.id ORDER BY w.date",new String[]{exercise});
        while(c.moveToNext()) out.add(new double[]{c.getLong(0),c.getDouble(1),c.getDouble(2),c.getDouble(3)});
        c.close(); return out;
    }

    // best weight, estimated 1RM, max reps
    public double[] personalRecords(String exercise) {
        Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(weight),0), COALESCE(MAX(weight*(1.0+reps/30.0)),0), COALESCE(MAX(reps),0) FROM workout_sets WHERE exercise=? AND is_warmup=0 AND completed=1",new String[]{exercise});
        double[] r={0,0,0}; if(c.moveToFirst()){r[0]=c.getDouble(0);r[1]=c.getDouble(1);r[2]=c.getDouble(2);} c.close();return r;
    }

    // Returns the last session's top weight and reps achieved at that load.
    public double[] lastPerformance(String exercise) {
        double[] r={0,0};
        Cursor c=getReadableDatabase().rawQuery("SELECT w.id FROM workouts w JOIN workout_sets s ON s.workout_id=w.id WHERE s.exercise=? AND s.is_warmup=0 AND s.completed=1 ORDER BY w.date DESC,w.id DESC LIMIT 1",new String[]{exercise});
        if(c.moveToFirst()) {
            long id=c.getLong(0); c.close();
            Cursor d=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(weight),0) FROM workout_sets WHERE workout_id=? AND exercise=? AND is_warmup=0 AND completed=1",new String[]{String.valueOf(id),exercise});
            if(d.moveToFirst())r[0]=d.getDouble(0);d.close();
            Cursor e=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(reps),0) FROM workout_sets WHERE workout_id=? AND exercise=? AND weight=? AND is_warmup=0 AND completed=1",new String[]{String.valueOf(id),exercise,String.valueOf(r[0])});
            if(e.moveToFirst())r[1]=e.getDouble(0);e.close();
        } else c.close();
        return r;
    }

    public double[] previousPerformance(String exercise,long excludeWorkout){
        double[] r={0,0};Cursor c=getReadableDatabase().rawQuery("SELECT w.id FROM workouts w JOIN workout_sets s ON s.workout_id=w.id WHERE s.exercise=? AND s.is_warmup=0 AND s.completed=1 AND w.id<>? ORDER BY w.date DESC,w.id DESC LIMIT 1",new String[]{exercise,String.valueOf(excludeWorkout)});
        if(c.moveToFirst()){long id=c.getLong(0);c.close();Cursor d=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(weight),0) FROM workout_sets WHERE workout_id=? AND exercise=? AND is_warmup=0 AND completed=1",new String[]{String.valueOf(id),exercise});if(d.moveToFirst())r[0]=d.getDouble(0);d.close();Cursor e=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(reps),0) FROM workout_sets WHERE workout_id=? AND exercise=? AND weight=? AND is_warmup=0 AND completed=1",new String[]{String.valueOf(id),exercise,String.valueOf(r[0])});if(e.moveToFirst())r[1]=e.getDouble(0);e.close();}else c.close();return r;
    }

    public Set<String> workoutDays(int year,int monthZeroBased) {
        Set<String> days=new HashSet<>();
        java.util.Calendar first=java.util.Calendar.getInstance();first.clear();first.set(year,monthZeroBased,1,0,0,0);
        java.util.Calendar last=(java.util.Calendar)first.clone();last.add(java.util.Calendar.MONTH,1);
        Cursor c=getReadableDatabase().rawQuery("SELECT date FROM workouts WHERE date>=? AND date<?",new String[]{String.valueOf(first.getTimeInMillis()),String.valueOf(last.getTimeInMillis())});
        SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);
        while(c.moveToNext()) days.add(f.format(new Date(c.getLong(0))));c.close();return days;
    }

    // sessions, tonnage kg, minutes
    public double[] stats(long from,long to) {
        double[] r={0,0,0};
        Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*),COALESCE(SUM(s.volume),0),COALESCE(SUM(w.duration),0) FROM workouts w LEFT JOIN (SELECT workout_id,SUM(CASE WHEN completed=1 THEN weight*reps ELSE 0 END) AS volume FROM workout_sets GROUP BY workout_id) s ON s.workout_id=w.id WHERE w.date>=? AND w.date<?",new String[]{String.valueOf(from),String.valueOf(to)});
        if(c.moveToFirst()){r[0]=c.getDouble(0);r[1]=c.getDouble(1);r[2]=c.getDouble(2)/60000.0;}c.close();return r;
    }


}
