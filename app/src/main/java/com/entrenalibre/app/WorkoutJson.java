package com.entrenalibre.app;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class WorkoutJson {
    private static final String EXPORT_FORMAT="superhevy.workouts", IMPORT_FORMAT="superhevy.workout";
    private static final int VERSION=1;
    private WorkoutJson() {}

    public static final class WorkoutSummary {
        public final long id; public final String label;
        WorkoutSummary(long id,String label){this.id=id;this.label=label;}
    }

    public static ArrayList<WorkoutSummary> listWorkouts(Db db){
        ArrayList<WorkoutSummary> items=new ArrayList<>();
        SimpleDateFormat fmt=new SimpleDateFormat("dd/MM/yyyy HH:mm",new Locale("es","ES"));
        Cursor c=db.getReadableDatabase().rawQuery("SELECT w.id,w.routine_name,w.date,COUNT(s.id) FROM workouts w JOIN workout_sets s ON s.workout_id=w.id GROUP BY w.id ORDER BY w.date DESC,w.id DESC",null);
        try{while(c.moveToNext()){
            String name=c.isNull(1)?"Entrenamiento":c.getString(1);
            items.add(new WorkoutSummary(c.getLong(0),fmt.format(new Date(c.getLong(2)))+" · "+name+" · "+c.getInt(3)+" series"));
        }}finally{c.close();}
        return items;
    }

    public static JSONObject exportSelected(Db db,List<Long> ids)throws Exception{
        if(ids==null||ids.isEmpty())throw new IllegalArgumentException("No hay sesiones seleccionadas.");
        SQLiteDatabase sql=db.getReadableDatabase();JSONArray workouts=new JSONArray();
        for(Long id:ids){
            if(id==null||id<=0)throw new IllegalArgumentException("Identificador de sesión no válido.");
            Cursor c=sql.rawQuery("SELECT routine_name,date,duration FROM workouts WHERE id=?",new String[]{String.valueOf(id)});
            try{
                if(!c.moveToFirst())continue;
                JSONObject workout=new JSONObject();workout.put("name",c.isNull(0)?"Entrenamiento":c.getString(0));workout.put("date_epoch_ms",c.getLong(1));workout.put("duration_ms",c.getLong(2));
                JSONArray exercises=new JSONArray();
                Cursor ex=sql.rawQuery("SELECT exercise FROM workout_sets WHERE workout_id=? GROUP BY exercise ORDER BY MIN(id)",new String[]{String.valueOf(id)});
                try{while(ex.moveToNext()){
                    String name=ex.getString(0);JSONObject exercise=new JSONObject();exercise.put("name",name);JSONArray sets=new JSONArray();
                    Cursor s=sql.rawQuery("SELECT set_no,reps,weight,is_warmup,completed,rpe FROM workout_sets WHERE workout_id=? AND exercise=? ORDER BY set_no,id",new String[]{String.valueOf(id),name});
                    try{while(s.moveToNext()){
                        JSONObject set=new JSONObject();set.put("set_number",s.getInt(0));set.put("reps",s.getInt(1));set.put("weight_kg",s.getDouble(2));
                        set.put("warmup",s.getInt(3)==1);set.put("completed",s.getInt(4)==1);set.put("rpe",s.isNull(5)?JSONObject.NULL:s.getDouble(5));sets.put(set);
                    }}finally{s.close();}
                    exercise.put("sets",sets);exercises.put(exercise);
                }}finally{ex.close();}
                workout.put("exercises",exercises);workouts.put(workout);
            }finally{c.close();}
        }
        if(workouts.length()==0)throw new IllegalArgumentException("Las sesiones seleccionadas ya no están disponibles.");
        JSONObject root=new JSONObject();root.put("format",EXPORT_FORMAT);root.put("version",VERSION);root.put("exported_at_epoch_ms",System.currentTimeMillis());root.put("workouts",workouts);return root;
    }

    public static JSONObject parseSingle(String json)throws Exception{
        JSONObject root=new JSONObject(json);String format=root.optString("format","");
        if(!EXPORT_FORMAT.equals(format)&&!IMPORT_FORMAT.equals(format))throw new IllegalArgumentException("Formato no compatible. Usa superhevy.workout o superhevy.workouts.");
        if(root.optInt("version",VERSION)!=VERSION)throw new IllegalArgumentException("Versión JSON no compatible.");
        JSONObject src;
        if(root.has("workouts")){
            JSONArray many=root.optJSONArray("workouts");
            if(many==null||many.length()!=1)throw new IllegalArgumentException("Para importar debe haber exactamente un entrenamiento en \"workouts\".");
            src=many.optJSONObject(0);
        }else if(root.has("workout"))src=root.optJSONObject("workout");else src=root;
        if(src==null)throw new IllegalArgumentException("No se ha encontrado el entrenamiento.");
        String name=src.optString("name","").trim();
        if(name.isEmpty()||name.length()>100)throw new IllegalArgumentException("El nombre debe tener entre 1 y 100 caracteres.");
        long date=parseDate(src),duration=src.optLong("duration_ms",0);
        if(duration<0||duration>7L*24L*60L*60L*1000L)throw new IllegalArgumentException("La duración no es válida.");
        JSONArray input=src.optJSONArray("exercises");
        if(input==null||input.length()==0||input.length()>100)throw new IllegalArgumentException("El entrenamiento debe contener entre 1 y 100 ejercicios.");
        JSONArray cleanExercises=new JSONArray();Set<String> seen=new HashSet<>();int totalSets=0;
        for(int i=0;i<input.length();i++){
            JSONObject ex=input.optJSONObject(i);if(ex==null)throw new IllegalArgumentException("Hay un ejercicio con formato incorrecto.");
            String exName=ex.optString("name",ex.optString("exercise","")).trim();
            if(exName.isEmpty()||exName.length()>120)throw new IllegalArgumentException("Cada ejercicio debe tener un nombre válido.");
            if(!seen.add(exName.toLowerCase(Locale.ROOT)))throw new IllegalArgumentException("El ejercicio \""+exName+"\" está duplicado; agrupa sus series.");
            JSONArray inputSets=ex.optJSONArray("sets");
            if(inputSets==null||inputSets.length()==0||inputSets.length()>100)throw new IllegalArgumentException("Cada ejercicio debe contener entre 1 y 100 series.");
            JSONArray cleanSets=new JSONArray();
            for(int j=0;j<inputSets.length();j++){
                JSONObject set=inputSets.optJSONObject(j);if(set==null)throw new IllegalArgumentException("Hay una serie con formato incorrecto.");
                int reps=set.optInt("reps",-1);
                double weight=set.has("weight_kg")?set.optDouble("weight_kg",Double.NaN):set.optDouble("weight",Double.NaN);
                if(reps<1||reps>1000)throw new IllegalArgumentException("Las repeticiones deben estar entre 1 y 1000.");
                if(Double.isNaN(weight)||Double.isInfinite(weight)||weight<0||weight>10000)throw new IllegalArgumentException("El peso debe estar entre 0 y 10000 kg.");
                boolean warmup=set.optBoolean("warmup",set.optBoolean("is_warmup",false)),completed=set.optBoolean("completed",true);
                JSONObject clean=new JSONObject();clean.put("set_number",j+1);clean.put("reps",reps);clean.put("weight_kg",weight);clean.put("warmup",warmup);clean.put("completed",completed);
                if(set.has("rpe")&&!set.isNull("rpe")){
                    double rpe=set.optDouble("rpe",Double.NaN);
                    if(Double.isNaN(rpe)||Double.isInfinite(rpe)||rpe<0||rpe>10)throw new IllegalArgumentException("El RPE debe estar entre 0 y 10.");
                    clean.put("rpe",rpe);
                }else clean.put("rpe",JSONObject.NULL);
                cleanSets.put(clean);totalSets++;if(totalSets>300)throw new IllegalArgumentException("El entrenamiento supera el máximo de 300 series.");
            }
            JSONObject cleanExercise=new JSONObject();cleanExercise.put("name",exName);cleanExercise.put("sets",cleanSets);cleanExercises.put(cleanExercise);
        }
        JSONObject result=new JSONObject();result.put("name",name);result.put("date_epoch_ms",date);result.put("duration_ms",duration);result.put("exercises",cleanExercises);return result;
    }

    private static long parseDate(JSONObject workout){
        Object raw=workout.opt("date_epoch_ms");
        if(raw instanceof Number){long value=((Number)raw).longValue();if(value>0)return value;}
        String date=workout.optString("date","").trim();
        if(!date.isEmpty()){
            String[] patterns={"yyyy-MM-dd'T'HH:mm:ss.SSSZ","yyyy-MM-dd'T'HH:mm:ssZ","yyyy-MM-dd"};
            for(String pattern:patterns)try{SimpleDateFormat fmt=new SimpleDateFormat(pattern,Locale.US);fmt.setLenient(false);Date parsed=fmt.parse(date);if(parsed!=null)return parsed.getTime();}catch(Exception ignored){}
            throw new IllegalArgumentException("Fecha no válida: usa date_epoch_ms o yyyy-MM-dd.");
        }
        return System.currentTimeMillis();
    }

    public static String describe(JSONObject workout){
        JSONArray exercises=workout.optJSONArray("exercises");int sets=0;
        if(exercises!=null)for(int i=0;i<exercises.length();i++){JSONObject ex=exercises.optJSONObject(i);if(ex!=null&&ex.optJSONArray("sets")!=null)sets+=ex.optJSONArray("sets").length();}
        String date=new SimpleDateFormat("dd/MM/yyyy",new Locale("es","ES")).format(new Date(workout.optLong("date_epoch_ms")));
        return "Nombre: "+workout.optString("name")+"\nFecha: "+date+"\nEjercicios: "+(exercises==null?0:exercises.length())+"\nSeries: "+sets;
    }

    public static void importSingle(Db db,JSONObject workout)throws Exception{
        SQLiteDatabase sql=db.getWritableDatabase();sql.beginTransaction();
        try{
            ContentValues header=new ContentValues();header.put("routine_name",workout.optString("name","Entrenamiento importado"));
            header.put("date",workout.optLong("date_epoch_ms",System.currentTimeMillis()));header.put("duration",workout.optLong("duration_ms",0));
            long workoutId=sql.insertOrThrow("workouts",null,header);JSONArray exercises=workout.getJSONArray("exercises");
            for(int i=0;i<exercises.length();i++){
                JSONObject ex=exercises.getJSONObject(i);String exerciseName=ex.getString("name");
                ContentValues custom=new ContentValues();custom.put("name",exerciseName);custom.put("muscle","Importado");
                sql.insertWithOnConflict("custom_exercises",null,custom,SQLiteDatabase.CONFLICT_IGNORE);
                JSONArray sets=ex.getJSONArray("sets");
                for(int j=0;j<sets.length();j++){
                    JSONObject set=sets.getJSONObject(j);ContentValues row=new ContentValues();row.put("workout_id",workoutId);row.put("exercise",exerciseName);
                    row.put("set_no",set.optInt("set_number",j+1));row.put("reps",set.getInt("reps"));row.put("weight",set.getDouble("weight_kg"));
                    row.put("is_warmup",set.optBoolean("warmup")?1:0);row.put("completed",set.optBoolean("completed",true)?1:0);
                    if(set.has("rpe")&&!set.isNull("rpe"))row.put("rpe",set.getDouble("rpe"));
                    sql.insertOrThrow("workout_sets",null,row);
                }
            }
            sql.setTransactionSuccessful();
        }finally{sql.endTransaction();}
    }
}
