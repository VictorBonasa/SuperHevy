package com.entrenalibre.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.net.Uri;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import android.widget.Toast;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private Db db;
    private LinearLayout root, body, nav;
    private final int blue=0xff3478f6, blueBright=0xff4b91ff, cyan=0xff54c7ec;
    private int bg=0xff0a0f18, ink=0xfff4f7fb, muted=0xff91a0b5, card=0xff151e2b, field=0xff202c3c, border=0xff27364a;
    private int success=0xff31c48d, gold=0xffffc857;
    private long activeRoutine=-1, pendingRoutineId=-1, workoutId=-1, workoutStart=0, restUntilMillis=0;
    private String activeName="";
    private final HashMap<String,Integer> setCounts=new HashMap<>();
    private final Handler timerHandler=new Handler();
    private TextView timerView;
    private String currentExerciseForRows=""; private long setWorkoutForRows=-1;
    private int monthOffset=0;
    private SharedPreferences prefs;
    private static final int REQUEST_EXPORT_WORKOUTS=4101, REQUEST_IMPORT_WORKOUT=4102;
    private String pendingWorkoutExportJson;
    private final ArrayList<String> freeExercises=new ArrayList<>();
    private final Runnable timerTicker=new Runnable(){@Override public void run(){updateRestTimer();}};

    @Override public void onCreate(Bundle b){
        SharedPreferences early=getSharedPreferences("entrenalibre_settings",MODE_PRIVATE);
        setTheme(early.getBoolean("dark_mode",true)?R.style.AppTheme_Dark:R.style.AppTheme_Light);
        super.onCreate(b);db=new Db(this);prefs=getSharedPreferences("entrenalibre_settings",MODE_PRIVATE);applyTheme();showHome();
    }
    @Override protected void onDestroy(){timerHandler.removeCallbacks(timerTicker);super.onDestroy();}

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQUEST_EXPORT_WORKOUTS && resultCode!=RESULT_OK){pendingWorkoutExportJson=null;return;}
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(requestCode==REQUEST_EXPORT_WORKOUTS){
            try(OutputStream out=getContentResolver().openOutputStream(uri)){
                if(out==null)throw new IllegalStateException("No se pudo abrir el archivo de destino.");
                if(pendingWorkoutExportJson==null)throw new IllegalStateException("No hay datos pendientes de exportar.");
                out.write(pendingWorkoutExportJson.getBytes(StandardCharsets.UTF_8));out.flush();
                Toast.makeText(this,"Archivo JSON guardado correctamente.",Toast.LENGTH_LONG).show();
            }catch(Exception e){Toast.makeText(this,"No se pudo guardar el archivo: "+e.getMessage(),Toast.LENGTH_LONG).show();}
            finally{pendingWorkoutExportJson=null;}
        }else if(requestCode==REQUEST_IMPORT_WORKOUT){importWorkoutDocument(uri);}
    }

    private boolean dark(){return prefs.getBoolean("dark_mode",true);}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void applyTheme(){
        if(dark()){bg=0xff000000;ink=0xfff5f5f7;muted=0xff8e8e93;card=0xff1c1c1e;field=0xff29292d;border=0xff303034;}
        else{bg=0xfff3f6fb;ink=0xff172235;muted=0xff66758b;card=0xffffffff;field=0xffeaf0f8;border=0xffdce4ef;}
        Window w=getWindow();w.setStatusBarColor(bg);w.setNavigationBarColor(bg);
        if(android.os.Build.VERSION.SDK_INT>=23){int flags=w.getDecorView().getSystemUiVisibility();if(!dark())flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;else flags&=~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;if(android.os.Build.VERSION.SDK_INT>=26){if(!dark())flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;else flags&=~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;}w.getDecorView().setSystemUiVisibility(flags);}
    }

    private TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(ink);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));else t.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));t.setPadding(0,dp(3),0,dp(3));t.setIncludeFontPadding(true);return t;}
    private TextView mutedText(String s,int size){TextView t=text(s,size,false);t.setTextColor(muted);return t;}
    private TextView centerText(String s,int size,boolean bold,int color){TextView t=text(s,size,bold);t.setTextColor(color);t.setGravity(Gravity.CENTER);return t;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private GradientDrawable rounded(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;}
    private GradientDrawable outlined(int color,int stroke){GradientDrawable d=rounded(color);d.setStroke(dp(1),stroke);return d;}
    private GradientDrawable gradient(int start,int end,float radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});d.setCornerRadius(dp(radius));return d;}
    private android.graphics.drawable.Drawable ripple(int color,int ripple){return new RippleDrawable(ColorStateList.valueOf(ripple),rounded(color),null);}
    private void space(LinearLayout parent,int h){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private void addCard(View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(7));v.setBackground(outlined(card,border));v.setPadding(dp(16),dp(15),dp(16),dp(15));body.addView(v,lp);}
    private TextView label(String s){TextView t=text(s.toUpperCase(Locale.ROOT),11,true);t.setTextColor(muted);t.setLetterSpacing(0.08f);return t;}
    private TextView chip(String s,int color,int foreground){TextView t=centerText(s,11,true,foreground);t.setPadding(dp(10),dp(5),dp(10),dp(5));t.setBackground(rounded(color));return t;}
    private TextView button(String s,Runnable r){
        boolean primary=s.toLowerCase(Locale.ROOT).contains("empezar")||s.toLowerCase(Locale.ROOT).contains("registrar serie")||s.toLowerCase(Locale.ROOT).contains("finalizar")||s.toLowerCase(Locale.ROOT).contains("nueva rutina")||s.toLowerCase(Locale.ROOT).contains("crear rutina");
        TextView b=centerText(s,14,true,primary?Color.WHITE:ink);b.setPadding(dp(14),dp(12),dp(14),dp(12));b.setMinHeight(dp(48));b.setBackground(ripple(primary?blue:field,primary?0xff75a9ff:0xff60738e));b.setOnClickListener(v->r.run());b.setClickable(true);return b;
    }
    private TextView smallButton(String s,Runnable r,boolean isPrimary){TextView b=centerText(s,12,true,isPrimary?Color.WHITE:ink);b.setPadding(dp(11),dp(9),dp(11),dp(9));b.setBackground(ripple(isPrimary?blue:field,0xff60738e));b.setOnClickListener(v->r.run());return b;}
    private void addFullButton(String s,Runnable r){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,dp(5));body.addView(button(s,r),p);}
    private TextView iconBadge(String glyph,int size,int fill,int foreground){TextView t=centerText(glyph,size,true,foreground);t.setBackground(rounded(fill));t.setWidth(dp(46));t.setHeight(dp(46));return t;}
    private void base(String title,int selectedTab){
        applyTheme();root=vertical();root.setBackgroundColor(bg);root.setPadding(dp(18),dp(8),dp(18),dp(4));setContentView(root);
        LinearLayout brandRow=horizontal();TextView logo=centerText("EL",13,true,Color.WHITE);logo.setBackground(gradient(blue,0xff1c54bd,14));logo.setWidth(dp(38));logo.setHeight(dp(38));brandRow.addView(logo);
        LinearLayout brandText=vertical();brandText.setPadding(dp(9),0,0,0);TextView brand=text("SUPERHEVY",14,true);brand.setLetterSpacing(0.08f);TextView tagline=mutedText("FUERZA · PROGRESO · CONSTANCIA",9);tagline.setLetterSpacing(0.08f);brandText.addView(brand);brandText.addView(tagline);brandRow.addView(brandText,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout settingsBox=vertical();settingsBox.setGravity(Gravity.CENTER);settingsBox.setBackground(ripple(card,0xff52647d));AppIconView settings=new AppIconView(this,"settings",ink);settingsBox.addView(settings,new LinearLayout.LayoutParams(dp(21),dp(21)));settingsBox.setContentDescription("Configuración");settingsBox.setOnClickListener(v->showSettings());brandRow.addView(settingsBox,new LinearLayout.LayoutParams(dp(40),dp(40)));root.addView(brandRow);
        space(root,17);TextView heading=text(title,25,true);heading.setLetterSpacing(-0.02f);root.addView(heading);TextView sub=mutedText(pageSubtitle(title),12);sub.setPadding(0,dp(2),0,dp(8));root.addView(sub);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(false);sc.setClipToPadding(false);sc.setVerticalScrollBarEnabled(false);body=vertical();body.setPadding(0,dp(5),0,dp(20));sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        nav=horizontal();nav.setBackground(outlined(card,border));nav.setPadding(dp(4),dp(5),dp(4),dp(5));String[] icons={"home","routines","progress","calendar"};String[] labels={"Inicio","Rutinas","Progreso","Agenda"};Runnable[] actions={this::showHome,this::showRoutines,this::showProgress,this::showCalendar};for(int i=0;i<4;i++)addNav(icons[i],labels[i],i==selectedTab,actions[i]);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(62));np.setMargins(0,dp(5),0,dp(3));root.addView(nav,np);
    }
    private String pageSubtitle(String title){if(title.startsWith("Tu entrenamiento"))return "TU ESPACIO DE ENTRENAMIENTO";if(title.contains("rutina")||title.contains("Rutina"))return "DISEÑA Y ORGANIZA TUS SESIONES";if(title.contains("Progreso"))return "CADA REPETICIÓN CUENTA";if(title.contains("Calendario"))return "TU CONSTANCIA, DE UN VISTAZO";if(title.contains("Entrenamiento"))return "SESIÓN EN CURSO";if(title.contains("Configuración"))return "PERSONALIZA TU EXPERIENCIA";if(title.contains("Biblioteca"))return "TODOS TUS EJERCICIOS EN UN SOLO LUGAR";return "TU HISTORIAL DE FUERZA";}
    private void addNav(String glyph,String title,boolean selected,Runnable action){LinearLayout item=vertical();item.setGravity(Gravity.CENTER);AppIconView icon=new AppIconView(this,glyph,selected?blueBright:muted);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(22),dp(22));item.addView(icon,ip);TextView txt=centerText(title,10,selected,selected?blueBright:muted);item.addView(txt);item.setPadding(0,dp(1),0,dp(1));item.setBackground(ripple(selected?(dark()?0xff1d3556:0xffe3edff):card,0xff52647d));item.setContentDescription(title);item.setOnClickListener(v->action.run());nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));}

    private void showHome(){
        base("Tu entrenamiento",0);
        LinearLayout welcome=vertical();TextView eyebrow=label("LISTO PARA TU PRÓXIMA SESIÓN");welcome.addView(eyebrow);TextView big=text("Haz que cada serie cuente.",24,true);big.setLineSpacing(dp(2),1f);welcome.addView(big);welcome.addView(mutedText("Entrena a tu ritmo. Tu progreso, tus reglas.",13));body.addView(welcome);space(body,8);
        LinearLayout hero=vertical();hero.setPadding(dp(18),dp(18),dp(18),dp(18));hero.setBackground(gradient(dark()?0xff173b70:0xff2869d9,dark()?0xff102344:0xff174bb0,22));
        LinearLayout heroTop=horizontal();heroTop.addView(chip("ENTRENAMIENTO",0x334b91ff,Color.WHITE));TextView bolt=centerText("✦",22,true,0xffb9dcff);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-2);bp.gravity=Gravity.RIGHT;bp.weight=1;heroTop.addView(bolt,bp);hero.addView(heroTop);
        space(hero,12);TextView heroTitle=centerText(workoutId>0?"Tienes una sesión\nen marcha":"Hoy es un buen día\npara superarte",24,true,Color.WHITE);heroTitle.setGravity(Gravity.LEFT);hero.addView(heroTitle);TextView heroSub=text(workoutId>0?activeName:"Empieza con una rutina o entrena libremente.",13,false);heroSub.setTextColor(0xffd9e8ff);hero.addView(heroSub);space(hero,13);
        TextView heroAction=centerText(workoutId>0?"CONTINUAR ENTRENAMIENTO  →":"EMPEZAR ENTRENAMIENTO  →",13,true,0xff12315b);heroAction.setPadding(dp(14),dp(13),dp(14),dp(13));heroAction.setBackground(rounded(0xfff3f8ff));heroAction.setOnClickListener(v->{if(workoutId>0)showWorkout();else startWorkout(-1,"Entrenamiento libre");});hero.addView(heroAction);addCard(hero);hero.setBackground(gradient(dark()?0xff173b70:0xff2869d9,dark()?0xff102344:0xff174bb0,22));

        sectionTitle("Tu semana", "RESUMEN DE LOS ÚLTIMOS 7 DÍAS");Calendar now=Calendar.getInstance();Calendar start=(Calendar)now.clone();start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);start.add(Calendar.DAY_OF_YEAR,-6);Calendar end=(Calendar)now.clone();end.add(Calendar.DAY_OF_YEAR,1);end.set(Calendar.HOUR_OF_DAY,0);end.set(Calendar.MINUTE,0);end.set(Calendar.SECOND,0);end.set(Calendar.MILLISECOND,0);double[] stats=db.stats(start.getTimeInMillis(),end.getTimeInMillis());
        LinearLayout row=horizontal();row.setGravity(Gravity.CENTER);row.addView(metric("SESIONES",String.valueOf((int)stats[0]),"◷"),new LinearLayout.LayoutParams(0,-2,1));row.addView(metric("VOLUMEN",formatVolume(stats[1]),"↗"),new LinearLayout.LayoutParams(0,-2,1));row.addView(metric("TIEMPO",String.valueOf((int)stats[2])+" min","◴"),new LinearLayout.LayoutParams(0,-2,1));addCard(row);
        sectionTitle("Acceso rápido", "TUS HERRAMIENTAS");LinearLayout tools=horizontal();tools.addView(quickAction("routines","Mis rutinas",this::showRoutines),new LinearLayout.LayoutParams(0,-2,1));tools.addView(quickAction("dumbbell","Ejercicios",this::showExercises),new LinearLayout.LayoutParams(0,-2,1));tools.addView(quickAction("trophy","Récords",this::showProgress),new LinearLayout.LayoutParams(0,-2,1));body.addView(tools);
        sectionTitle("Actividad reciente", "TUS ÚLTIMAS SESIONES");ArrayList<String> history=db.history();if(history.isEmpty()){emptyState("◷","Todavía no hay sesiones","Cuando completes tu primer entrenamiento, aparecerá aquí.");}else{for(int i=0;i<Math.min(4,history.size());i++){LinearLayout line=horizontal();TextView ico=iconBadge("↗",17,field,blueBright);line.addView(ico);TextView tx=mutedText(history.get(i),12);tx.setPadding(dp(12),dp(2),0,dp(2));line.addView(tx,new LinearLayout.LayoutParams(0,-2,1));addCard(line);}}
    }
    private void sectionTitle(String title,String eyebrow){space(body,14);body.addView(label(eyebrow));TextView t=text(title,19,true);t.setPadding(0,dp(3),0,dp(7));body.addView(t);}
    private View metric(String label,String value,String glyph){LinearLayout v=vertical();v.setGravity(Gravity.CENTER);v.setPadding(dp(4),dp(7),dp(4),dp(7));TextView g=centerText(glyph,19,true,blueBright);v.addView(g);TextView a=mutedText(label,9);a.setGravity(Gravity.CENTER);a.setLetterSpacing(.07f);v.addView(a);TextView b=centerText(value,15,true,ink);b.setPadding(0,dp(3),0,0);v.addView(b);return v;}
    private View quickAction(String glyph,String title,Runnable run){LinearLayout v=vertical();v.setGravity(Gravity.CENTER);v.setPadding(dp(4),dp(12),dp(4),dp(12));v.setBackground(outlined(card,border));AppIconView i=new AppIconView(this,glyph,blueBright);v.addView(i,new LinearLayout.LayoutParams(dp(24),dp(24)));TextView t=centerText(title,11,true,ink);t.setPadding(0,dp(5),0,0);v.addView(t);v.setOnClickListener(w->run.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);v.setLayoutParams(p);return v;}
    private void emptyState(String glyph,String title,String desc){LinearLayout box=vertical();box.setGravity(Gravity.CENTER);box.setPadding(dp(18),dp(24),dp(18),dp(24));TextView i=centerText(glyph,30,true,blueBright);box.addView(i);TextView t=centerText(title,16,true,ink);t.setPadding(0,dp(6),0,dp(3));box.addView(t);TextView d=centerText(desc,12,false,muted);box.addView(d);addCard(box);}
    private String formatVolume(double v){return String.format(Locale.getDefault(),"%.0f kg",v);}

    private EditText editField(String hint,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(ink);e.setHintTextColor(muted);e.setHint(hint);e.setInputType(type);e.setTextSize(15);e.setPadding(dp(14),dp(11),dp(14),dp(11));e.setBackground(rounded(field));return e;}
    private AlertDialog.Builder dialogBuilder(){return new AlertDialog.Builder(this);}
    private void createRoutine(){EditText e=editField("Nombre de la rutina",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);LinearLayout box=vertical();box.addView(label("NOMBRE"));box.addView(e);dialogBuilder().setTitle("Nueva rutina").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->{String n=e.getText().toString().trim();if(!n.isEmpty())db.addRoutine(n);showRoutines();}).show();}
    private void showRoutines(){base("Mis rutinas",1);LinearLayout top=horizontal();top.addView(mutedText("Organiza tus entrenamientos por objetivo.",12),new LinearLayout.LayoutParams(0,-2,1));top.addView(smallButton("＋ Nueva",this::createRoutine,true));body.addView(top);space(body,8);ArrayList<String[]> rs=db.routines();if(rs.isEmpty()){emptyState("▤","Aún no tienes rutinas","Crea tu primera rutina y empieza a construir tu plan.");}for(String[] r:rs){long id=Long.parseLong(r[0]);LinearLayout item=vertical();LinearLayout titleRow=horizontal();titleRow.addView(iconBadge("▤",19,dark()?0xff18345a:0xffe8f0ff,blueBright));LinearLayout tx=vertical();tx.setPadding(dp(12),0,0,0);tx.addView(text(r[1],17,true));ArrayList<String> ex=db.routineExercises(id);tx.addView(mutedText(ex.size()+" ejercicios · rutina personalizada",11));titleRow.addView(tx,new LinearLayout.LayoutParams(0,-2,1));titleRow.addView(chip("ACTIVA",dark()?0xff173c35:0xffe1f7ee,success));item.addView(titleRow);space(item,13);LinearLayout actions=horizontal();actions.addView(smallButton("Editar",()->editRoutine(id,r[1]),false),new LinearLayout.LayoutParams(0,-2,1));View gap=new View(this);actions.addView(gap,new LinearLayout.LayoutParams(dp(8),1));actions.addView(smallButton("Empezar →",()->startWorkout(id,r[1]),true),new LinearLayout.LayoutParams(0,-2,1));item.addView(actions);space(item,6);TextView delete=mutedText("Eliminar rutina",11);delete.setTextColor(0xffe07878);delete.setGravity(Gravity.RIGHT);delete.setOnClickListener(v->dialogBuilder().setMessage("¿Eliminar esta rutina?").setNegativeButton("No",null).setPositiveButton("Sí",(d,w)->{db.deleteRoutine(id);showRoutines();}).show());item.addView(delete);addCard(item);}}
    private void editRoutine(long id,String name){activeRoutine=id;activeName=name;base("Editar rutina",1);body.addView(label("TU PLAN DE ENTRENAMIENTO"));body.addView(text(name,22,true));ArrayList<String> ex=db.routineExercises(id);sectionTitle("Ejercicios",ex.size()+" EJERCICIOS EN LA RUTINA");if(ex.isEmpty())emptyState("＋","Añade el primer ejercicio","Selecciona ejercicios de la biblioteca o crea uno nuevo.");for(int i=0;i<ex.size();i++){LinearLayout row=horizontal();row.addView(chip(String.format(Locale.getDefault(),"%02d",i+1),dark()?0xff1a3150:0xffe5efff,blueBright));ExerciseIllustrationView art=new ExerciseIllustrationView(this,ex.get(i));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(dp(44),dp(44));ap.setMargins(dp(8),0,dp(8),0);row.addView(art,ap);TextView t=text(ex.get(i),15,true);row.addView(t);addCard(row);}addFullButton("＋ Añadir ejercicio",()->chooseExercise(id));space(body,8);addFullButton("Empezar entrenamiento",()->startWorkout(id,name));}
    private void chooseExercise(long id){
        ArrayList<String> all=db.exercises();final AlertDialog[] picker={null};LinearLayout content=vertical();content.setPadding(dp(12),dp(8),dp(12),dp(4));EditText search=editField("Buscar ejercicio",InputType.TYPE_CLASS_TEXT);content.addView(search);ScrollView sc=new ScrollView(this);LinearLayout rows=vertical();sc.addView(rows);content.addView(sc,new LinearLayout.LayoutParams(-1,dp(430)));
        Runnable render=()->{rows.removeAllViews();String q=search.getText().toString().toLowerCase(Locale.ROOT);for(String ex:all){if(!ex.toLowerCase(Locale.ROOT).contains(q))continue;LinearLayout r=horizontal();ExerciseIllustrationView art=new ExerciseIllustrationView(this,ex);r.addView(art,new LinearLayout.LayoutParams(dp(54),dp(54)));LinearLayout tx=vertical();tx.setPadding(dp(10),0,0,0);tx.addView(text(ex,15,true));tx.addView(mutedText(muscleForExercise(ex),11));r.addView(tx,new LinearLayout.LayoutParams(0,-2,1));TextView info=centerText("i",14,true,muted);r.addView(info,new LinearLayout.LayoutParams(dp(28),dp(40)));info.setOnClickListener(v->dialogBuilder().setTitle(ex).setMessage("Grupo muscular: "+muscleForExercise(ex)).setPositiveButton("Cerrar",null).show());r.setPadding(dp(4),dp(8),dp(4),dp(8));r.setOnClickListener(v->{db.addToRoutine(id,ex);pendingRoutineId=-1;if(picker[0]!=null)picker[0].dismiss();editRoutine(id,activeName);});rows.addView(r);View line=new View(this);line.setBackgroundColor(border);rows.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));}};
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){render.run();}public void afterTextChanged(Editable e){}});render.run();pendingRoutineId=id;picker[0]=dialogBuilder().setTitle("Agregar ejercicio").setView(content).setNeutralButton("Crear ejercicio",(d,w)->createExercise()).setNegativeButton("Cancelar",(d,w)->pendingRoutineId=-1).show();
    }
    private String muscleForExercise(String e){String x=e.toLowerCase(Locale.ROOT);if(x.contains("press")||x.contains("pecho")||x.contains("fondos"))return "Pecho";if(x.contains("jalón")||x.contains("jalon")||x.contains("remo")||x.contains("dominada"))return "Espalda";if(x.contains("hombro")||x.contains("lateral")||x.contains("militar"))return "Hombros";if(x.contains("curl")||x.contains("bíceps")||x.contains("biceps"))return "Bíceps";if(x.contains("tríceps")||x.contains("triceps"))return "Tríceps";if(x.contains("sentadilla")||x.contains("pierna")||x.contains("femoral")||x.contains("peso muerto")||x.contains("gemelo"))return "Piernas";if(x.contains("correr")||x.contains("cardio"))return "Cardio";return "General";}

    private void createExercise(){EditText e=editField("Nombre del ejercicio",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);LinearLayout box=vertical();box.addView(label("NOMBRE DEL EJERCICIO"));box.addView(e);dialogBuilder().setTitle("Nuevo ejercicio").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{String n=e.getText().toString().trim();if(!n.isEmpty()){db.addExercise(n);if(pendingRoutineId>0){db.addToRoutine(pendingRoutineId,n);pendingRoutineId=-1;}if(workoutId>0&&activeRoutine<0&&!freeExercises.contains(n))freeExercises.add(n);}if(workoutId>0)showWorkout();else if(activeRoutine>0)editRoutine(activeRoutine,activeName);else showExercises();}).show();}
    private void showExercises(){
        base("Biblioteca de ejercicios",1);EditText search=editField("⌕  Buscar ejercicio",InputType.TYPE_CLASS_TEXT);body.addView(search);space(body,8);addFullButton("＋ Crear ejercicio",this::createExercise);LinearLayout list=vertical();body.addView(list);ArrayList<String> exercises=db.exercises();Runnable render=()->{list.removeAllViews();String q=search.getText().toString().toLowerCase(Locale.ROOT);int count=0;for(String ex:exercises){if(!ex.toLowerCase(Locale.ROOT).contains(q))continue;LinearLayout row=horizontal();ExerciseIllustrationView art=new ExerciseIllustrationView(this,ex);row.addView(art,new LinearLayout.LayoutParams(dp(54),dp(54)));LinearLayout tx=vertical();tx.setPadding(dp(12),0,0,0);tx.addView(text(ex,15,true));tx.addView(mutedText(muscleForExercise(ex),12));row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));TextView info=centerText("i",14,true,muted);info.setBackground(rounded(field));row.addView(info,new LinearLayout.LayoutParams(dp(30),dp(34)));info.setOnClickListener(v->dialogBuilder().setTitle(ex).setMessage("Grupo muscular: "+muscleForExercise(ex)+"\n\nAñade este ejercicio a una rutina o a una sesión libre.").setPositiveButton("Cerrar",null).show());row.setPadding(dp(10),dp(10),dp(10),dp(10));row.setBackground(rounded(card));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,dp(3),0,dp(3));list.addView(row,rp);count++;}if(count==0){TextView empty=centerText("No hay resultados para esta búsqueda",13,false,muted);empty.setPadding(0,dp(24),0,dp(24));list.addView(empty);}};search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){render.run();}public void afterTextChanged(Editable e){}});render.run();
    }
    private void startWorkout(long routine,String name){activeRoutine=routine;activeName=name;freeExercises.clear();workoutId=db.startWorkout(name);workoutStart=System.currentTimeMillis();restUntilMillis=0;setCounts.clear();if(routine>0)for(String ex:db.routineExercises(routine))setCounts.put(ex,0);showWorkout();}
    private ArrayList<String> workoutExercises(){if(activeRoutine>0)return db.routineExercises(activeRoutine);return new ArrayList<>(freeExercises);}
    private void showWorkout(){
        applyTheme();root=vertical();root.setBackgroundColor(bg);root.setPadding(0,0,0,0);setContentView(root);
        // Compact session toolbar, intentionally separate from the normal page header/navigation.
        LinearLayout toolbar=horizontal();toolbar.setPadding(dp(18),dp(10),dp(18),dp(10));toolbar.setBackgroundColor(dark()?0xff1c1c1e:0xffffffff);
        TextView collapse=centerText("⌄",29,false,ink);toolbar.addView(collapse,new LinearLayout.LayoutParams(dp(34),dp(48)));collapse.setOnClickListener(v->showWorkoutSummary());
        LinearLayout titleBox=vertical();titleBox.setPadding(dp(8),0,0,0);TextView title=text(activeName,14,true);TextView elapsed=mutedText("ENTRENAMIENTO EN CURSO",9);elapsed.setLetterSpacing(.08f);titleBox.addView(title);titleBox.addView(elapsed);toolbar.addView(titleBox,new LinearLayout.LayoutParams(0,-2,1));
        AppIconView clock=new AppIconView(this,"clock",blueBright);toolbar.addView(clock,new LinearLayout.LayoutParams(dp(25),dp(25)));
        TextView finish=centerText("Terminar",14,true,Color.WHITE);finish.setPadding(dp(15),dp(11),dp(15),dp(11));finish.setBackground(ripple(blue,0xff75a9ff));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-2,-2);fp.setMargins(dp(14),0,0,0);toolbar.addView(finish,fp);finish.setOnClickListener(v->finishWorkout());root.addView(toolbar);
        View progress=new View(this);progress.setBackgroundColor(blue);root.addView(progress,new LinearLayout.LayoutParams(dp(34),dp(3)));
        ScrollView sc=new ScrollView(this);sc.setFillViewport(false);sc.setClipToPadding(false);sc.setVerticalScrollBarEnabled(false);body=vertical();body.setPadding(dp(16),dp(10),dp(16),dp(18));sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout sensor=horizontal();sensor.setPadding(dp(16),dp(8),dp(16),dp(8));sensor.setBackgroundColor(dark()?0xff111113:0xffe9eef6);TextView dot=text("◔",14,true);dot.setTextColor(success);sensor.addView(dot);TextView sensorText=mutedText("  Entrenamiento guardado localmente · sin sensores conectados",11);sensor.addView(sensorText);body.addView(sensor);space(body,10);
        ArrayList<String> ex=workoutExercises();
        if(activeRoutine<0){addFullButton("＋  Añadir ejercicio",this::addFreeExercise);space(body,5);}
        if(ex.isEmpty()&&activeRoutine>0)emptyState("＋","Esta rutina está vacía","Añade ejercicios antes de registrar series.");
        for(String exercise:ex) addWorkoutExercise(exercise);
        space(body,5);addFullButton("＋  Añadir ejercicio",this::addFreeExercise);
        TextView discard=centerText("Descartar entrenamiento",12,true,0xffdf7777);discard.setPadding(0,dp(12),0,dp(12));discard.setOnClickListener(v->dialogBuilder().setMessage("¿Eliminar esta sesión sin guardarla?").setNegativeButton("Cancelar",null).setPositiveButton("Descartar",(d,w)->{db.deleteWorkout(workoutId);workoutId=-1;restUntilMillis=0;timerHandler.removeCallbacks(timerTicker);showHome();}).show());body.addView(discard);
        // Persistent rest controls, matching the reference training screen.
        LinearLayout restBar=vertical();restBar.setPadding(dp(16),dp(9),dp(16),dp(10));restBar.setBackgroundColor(dark()?0xff1c1c1e:0xffe8edf5);
        View track=new View(this);track.setBackgroundColor(blue);restBar.addView(track,new LinearLayout.LayoutParams(-1,dp(3)));
        LinearLayout controls=horizontal();TextView minus=centerText("−15",13,true,ink);minus.setBackground(rounded(field));controls.addView(minus,new LinearLayout.LayoutParams(dp(64),dp(42)));minus.setOnClickListener(v->adjustRest(-15));
        timerView=centerText("LISTO",27,false,ink);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(46),1);controls.addView(timerView,tp);
        TextView plus=centerText("+15",13,true,ink);plus.setBackground(rounded(field));controls.addView(plus,new LinearLayout.LayoutParams(dp(64),dp(42)));plus.setOnClickListener(v->adjustRest(15));
        TextView skip=centerText("Omitir",14,true,Color.WHITE);skip.setBackground(ripple(blue,0xff75a9ff));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(88),dp(46));sp.setMargins(dp(10),0,0,0);controls.addView(skip,sp);skip.setOnClickListener(v->{restUntilMillis=0;updateRestTimer();});restBar.addView(controls);root.addView(restBar);
        updateRestTimer();
    }

    private void addWorkoutExercise(String exercise){
        LinearLayout cardBox=vertical();cardBox.setPadding(dp(0),dp(10),dp(0),dp(12));
        LinearLayout titleRow=horizontal();ExerciseIllustrationView art=new ExerciseIllustrationView(this,exercise);titleRow.addView(art,new LinearLayout.LayoutParams(dp(62),dp(62)));
        TextView name=text(exercise,18,true);name.setTextColor(blueBright);name.setPadding(dp(10),0,dp(4),0);titleRow.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView more=centerText("⋮",24,true,muted);titleRow.addView(more,new LinearLayout.LayoutParams(dp(30),dp(44)));more.setOnClickListener(v->new AlertDialog.Builder(this).setItems(new String[]{"Ver progresión","Eliminar de esta sesión"},(d,w)->{if(w==0)dialogBuilder().setMessage(progressionText(exercise)).setPositiveButton("Cerrar",null).show();else if(activeRoutine<0){freeExercises.remove(exercise);setCounts.remove(exercise);showWorkout();}}).show());cardBox.addView(titleRow);
        space(cardBox,8);LinearLayout actions=horizontal();TextView restChip=chip("◷  Descanso: "+(prefs.getInt("rest_seconds",90)/60)+" min",dark()?0xff24262c:0xffe5eaf2,ink);actions.addView(restChip);restChip.setOnClickListener(v->chooseRestDuration());View gap=new View(this);actions.addView(gap,new LinearLayout.LayoutParams(dp(8),1));TextView note=chip("▤  Nota",dark()?0xff24262c:0xffe5eaf2,ink);actions.addView(note);note.setOnClickListener(v->editExerciseNote(exercise));cardBox.addView(actions);
        String savedNote=prefs.getString("note_"+exercise,"");TextView cue=mutedText(savedNote.isEmpty()?"▢  Técnica controlada · deja 1–3 repeticiones en reserva. Ajusta el peso según sensaciones.":"▢  "+savedNote,12);cue.setPadding(dp(2),dp(10),dp(2),dp(9));cardBox.addView(cue);
        LinearLayout headings=horizontal();String[] heads={"SERIE","ANTERIOR","KG","REPS","RPE","✓"};float[] weights={.72f,1.05f,.95f,.9f,.75f,.55f};for(int i=0;i<heads.length;i++){TextView h=centerText(heads[i],9,true,muted);h.setLetterSpacing(.04f);headings.addView(h,new LinearLayout.LayoutParams(0,dp(28),weights[i]));}cardBox.addView(headings);
        ArrayList<Db.WorkoutSet> sets=db.workoutSets(workoutId,exercise);currentExerciseForRows=exercise;setWorkoutForRows=workoutId;int effective=0,warm=0;for(Db.WorkoutSet set:sets){if(set.warmup){addWorkoutSetRow(cardBox,set,"W");warm++;}else{effective++;addWorkoutSetRow(cardBox,set,String.valueOf(effective));}}
        setCounts.put(exercise,sets.size());
        LinearLayout addRows=horizontal();TextView warmBtn=smallButton("＋ Calentamiento",()->addSetDialog(exercise,true),false);addRows.addView(warmBtn,new LinearLayout.LayoutParams(0,dp(44),1));View separator=new View(this);addRows.addView(separator,new LinearLayout.LayoutParams(dp(8),1));TextView setBtn=smallButton("＋ Añadir serie",()->addSetDialog(exercise,false),true);addRows.addView(setBtn,new LinearLayout.LayoutParams(0,dp(44),1));cardBox.addView(addRows);
        TextView summary=mutedText(warm+" calentamiento · "+effective+" series efectivas",10);summary.setPadding(dp(3),dp(7),0,0);cardBox.addView(summary);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(4),0,dp(10));cardBox.setBackground(outlined(card,border));cardBox.setPadding(dp(12),dp(12),dp(12),dp(12));body.addView(cardBox,cp);
    }

    private void addWorkoutSetRow(LinearLayout parent,Db.WorkoutSet set,String displayNo){
        LinearLayout row=horizontal();int fill=set.completed?(set.warmup?(dark()?0xff29290f:0xfffff5d6):(dark()?0xff142b16:0xffe5f8e9)):(dark()?0xff171e29:0xfff7f9fc);row.setPadding(dp(2),dp(5),dp(2),dp(5));row.setBackground(rounded(fill));
        String label=displayNo;TextView no=centerText(label,14,true,set.warmup?gold:ink);no.setBackground(rounded(dark()?0xff252a33:0xffe8edf5));row.addView(no,new LinearLayout.LayoutParams(0,dp(43),.72f));
        double[] previous=db.previousPerformance(currentExerciseForRows,setWorkoutForRows);TextView prev=centerText(previous[0]>0?String.format(Locale.getDefault(),"%.0f×%.0f",previous[0],previous[1]):"—",10,false,muted);row.addView(prev,new LinearLayout.LayoutParams(0,dp(43),1.05f));
        TextView kg=centerText(String.format(Locale.getDefault(),"%.1f",set.weight),14,true,ink);row.addView(kg,new LinearLayout.LayoutParams(0,dp(43),.95f));TextView reps=centerText(String.valueOf(set.reps),14,true,ink);row.addView(reps,new LinearLayout.LayoutParams(0,dp(43),.9f));TextView rpe=centerText(set.rpe>0?String.format(Locale.getDefault(),"%.1f",set.rpe):"—",11,false,muted);row.addView(rpe,new LinearLayout.LayoutParams(0,dp(43),.75f));
        TextView check=centerText(set.completed?"✓":"○",20,true,set.completed?Color.WHITE:muted);check.setBackground(rounded(set.completed?success:field));row.addView(check,new LinearLayout.LayoutParams(0,dp(43),.55f));check.setOnClickListener(v->{db.setCompleted(set.id,!set.completed);check.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);showWorkout();});
        row.setOnLongClickListener(v->{new AlertDialog.Builder(this).setItems(new String[]{"Marcar como "+(set.completed?"pendiente":"completada"),"Eliminar serie"},(d,w)->{if(w==0)db.setCompleted(set.id,!set.completed);else db.deleteSet(set.id);showWorkout();}).show();return true;});parent.addView(row);space(parent,4);
    }
    private void editExerciseNote(String exercise){String key="note_"+exercise;EditText e=editField("Notas de técnica, sensaciones...",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setSingleLine(false);e.setMinLines(3);e.setText(prefs.getString(key,""));dialogBuilder().setTitle("Nota · "+exercise).setView(e).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->prefs.edit().putString(key,e.getText().toString()).apply()).show();}
    private void adjustRest(int seconds){if(restUntilMillis<=0)restUntilMillis=System.currentTimeMillis()+Math.max(0,seconds)*1000L;else restUntilMillis=Math.max(System.currentTimeMillis(),restUntilMillis+seconds*1000L);updateRestTimer();}
    private void finishWorkout(){db.finishWorkout(workoutId,System.currentTimeMillis()-workoutStart);workoutId=-1;restUntilMillis=0;timerHandler.removeCallbacks(timerTicker);showHistory();}
    private void showWorkoutSummary(){new AlertDialog.Builder(this).setTitle(activeName).setMessage("Entrenamiento en curso. Puedes volver a la sesión o terminarla.").setNegativeButton("Seguir entrenando",null).setPositiveButton("Terminar",(d,w)->finishWorkout()).show();}
    private void addFreeExercise(){ArrayList<String> ex=db.exercises();String[] items=ex.toArray(new String[0]);dialogBuilder().setTitle("Añadir ejercicio a la sesión").setItems(items,(d,w)->{setCounts.put(items[w],setCounts.containsKey(items[w])?setCounts.get(items[w]):0);if(activeRoutine<0&&!freeExercises.contains(items[w]))freeExercises.add(items[w]);showWorkout();}).setNeutralButton("Crear ejercicio",(d,w)->createExercise()).setNegativeButton("Cancelar",null).show();}

    private void addSetDialog(String exercise,boolean warmup){
        LinearLayout box=vertical();TextView suggestion=mutedText(warmup?"SERIE DE CALENTAMIENTO":"OBJETIVO SUGERIDO",10);suggestion.setLetterSpacing(.08f);box.addView(suggestion);TextView prog=mutedText(progressionText(exercise),12);prog.setPadding(0,dp(3),0,dp(12));box.addView(prog);
        LinearLayout fields=horizontal();LinearLayout repsBox=vertical();repsBox.addView(label("REPETICIONES"));EditText reps=editField("Ej. 10",InputType.TYPE_CLASS_NUMBER);repsBox.addView(reps,new LinearLayout.LayoutParams(-1,dp(52)));fields.addView(repsBox,new LinearLayout.LayoutParams(0,-2,1));View spacer=new View(this);fields.addView(spacer,new LinearLayout.LayoutParams(dp(10),1));LinearLayout weightBox=vertical();weightBox.addView(label("PESO · KG"));EditText weight=editField("Ej. 40",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);double[] last=db.lastPerformance(exercise);if(last[0]>0)weight.setText(String.format(Locale.US,"%.1f",warmup?last[0]*0.5:last[0]));weightBox.addView(weight,new LinearLayout.LayoutParams(-1,dp(52)));fields.addView(weightBox,new LinearLayout.LayoutParams(0,-2,1));View spacer2=new View(this);fields.addView(spacer2,new LinearLayout.LayoutParams(dp(8),1));LinearLayout rpeBox=vertical();rpeBox.addView(label("RPE"));EditText rpe=editField("8",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);rpeBox.addView(rpe,new LinearLayout.LayoutParams(-1,dp(52)));fields.addView(rpeBox,new LinearLayout.LayoutParams(0,-2,0.72f));box.addView(fields);
        dialogBuilder().setTitle((warmup?"Calentamiento · ":"Serie efectiva · ")+exercise).setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Guardar serie",(d,w)->{try{int rp=Integer.parseInt(reps.getText().toString().trim());double kg=weight.getText().toString().trim().isEmpty()?0:Double.parseDouble(weight.getText().toString().replace(',','.'));if(rp<=0||kg<0)throw new NumberFormatException();double[] old=db.personalRecords(exercise);boolean weightPr=!warmup&&kg>old[0]+0.0001;double est=kg*(1.0+rp/30.0);boolean oneRmPr=!warmup&&est>old[1]+0.0001;boolean repsPr=!warmup&&rp>old[2];int n=db.workoutSets(workoutId,exercise).size()+1;double effort=rpe.getText().toString().trim().isEmpty()?0:Double.parseDouble(rpe.getText().toString().replace(',','.'));if(effort<0||effort>10)throw new NumberFormatException();db.addSet(workoutId,exercise,n,rp,kg,warmup,effort);setCounts.put(exercise,n);int rest=prefs.getInt("rest_seconds",90);restUntilMillis=System.currentTimeMillis()+(warmup?45:rest)*1000L;showWorkout();if(weightPr||oneRmPr||repsPr)showPrDialog(exercise,kg,rp,est,weightPr,oneRmPr,repsPr);}catch(Exception x){Toast.makeText(this,"Introduce peso y repeticiones válidos",Toast.LENGTH_SHORT).show();}}).show();
    }
    private void showPrDialog(String exercise,double kg,int reps,double oneRm,boolean weightPr,boolean oneRmPr,boolean repsPr){
        Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);LinearLayout panel=vertical();panel.setGravity(Gravity.CENTER);panel.setPadding(dp(23),dp(24),dp(23),dp(20));panel.setBackground(outlined(dark()?0xff172333:0xffffffff,dark()?0xff35465d:0xffd9e2ef));
        TextView spark=centerText("✦     ✧     ✦",19,true,gold);panel.addView(spark);space(panel,9);LinearLayout trophyBadge=vertical();trophyBadge.setGravity(Gravity.CENTER);trophyBadge.setBackground(gradient(0xff5b461c,0xff302614,50));AppIconView trophy=new AppIconView(this,"trophy",gold);trophyBadge.addView(trophy,new LinearLayout.LayoutParams(dp(52),dp(52)));trophyBadge.setLayoutParams(new LinearLayout.LayoutParams(dp(100),dp(100)));panel.addView(trophyBadge);space(panel,13);
        TextView headline=centerText("¡NUEVO RÉCORD PERSONAL!",17,true,ink);headline.setLetterSpacing(.02f);panel.addView(headline);TextView sub=centerText(exercise,14,true,blueBright);sub.setPadding(0,dp(4),0,dp(14));panel.addView(sub);
        LinearLayout stats=horizontal();stats.setGravity(Gravity.CENTER);if(weightPr)stats.addView(prMetric(String.format(Locale.getDefault(),"%.1f kg",kg),"MAYOR PESO"),new LinearLayout.LayoutParams(0,-2,1));if(oneRmPr)stats.addView(prMetric(String.format(Locale.getDefault(),"%.1f kg",oneRm),"1RM ESTIMADO"),new LinearLayout.LayoutParams(0,-2,1));if(repsPr)stats.addView(prMetric(String.valueOf(reps),"REPETICIONES"),new LinearLayout.LayoutParams(0,-2,1));panel.addView(stats);space(panel,16);
        TextView congrats=centerText("Trabajo hecho. Guarda este momento y sigue construyendo.",12,false,muted);panel.addView(congrats);space(panel,16);TextView ok=centerText("SEGUIR ENTRENANDO",13,true,Color.WHITE);ok.setPadding(dp(16),dp(13),dp(16),dp(13));ok.setBackground(ripple(blue,0xff8ab6ff));ok.setOnClickListener(v->dialog.dismiss());panel.addView(ok);
        dialog.setContentView(panel);Window win=dialog.getWindow();if(win!=null){win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams lp=win.getAttributes();lp.width=getResources().getDisplayMetrics().widthPixels-dp(42);lp.height=WindowManager.LayoutParams.WRAP_CONTENT;lp.gravity=Gravity.CENTER;lp.dimAmount=.78f;win.setAttributes(lp);}dialog.setCanceledOnTouchOutside(true);dialog.show();if(win!=null)win.setLayout(getResources().getDisplayMetrics().widthPixels-dp(42),WindowManager.LayoutParams.WRAP_CONTENT);
        trophyBadge.setScaleX(.35f);trophyBadge.setScaleY(.35f);trophyBadge.setRotation(-18f);AnimatorSet anim=new AnimatorSet();anim.playTogether(ObjectAnimator.ofFloat(trophyBadge,"scaleX",.35f,1.12f,1f),ObjectAnimator.ofFloat(trophyBadge,"scaleY",.35f,1.12f,1f),ObjectAnimator.ofFloat(trophyBadge,"rotation",-18f,6f,0f));anim.setDuration(650);anim.setInterpolator(new DecelerateInterpolator());anim.start();
    }
    private View prMetric(String value,String title){LinearLayout col=vertical();col.setGravity(Gravity.CENTER);col.setPadding(dp(3),dp(10),dp(3),dp(10));col.setBackground(rounded(dark()?0xff202c3c:0xfff0f5fc));TextView val=centerText(value,16,true,success);col.addView(val);TextView lbl=centerText(title,8,true,muted);lbl.setPadding(0,dp(4),0,0);col.addView(lbl);return col;}
    private String progressionText(String exercise){double[] last=db.lastPerformance(exercise);if(last[1]<=0)return "Progresión: registra una primera sesión para calcular tu objetivo.";if(last[0]<=0)return "Progresión sugerida: intenta añadir 1 repetición respecto a la última sesión.";if(last[1]>=10){double inc=last[0]<20?1.0:2.5;return String.format(Locale.getDefault(),"Prueba %.1f kg en la próxima sesión (último máximo: %.1f kg × %.0f).",last[0]+inc,last[0],last[1]);}if(last[1]>=8)return String.format(Locale.getDefault(),"Repite %.1f kg e intenta llegar a 10 repeticiones.",last[0]);return String.format(Locale.getDefault(),"Mantén %.1f kg e intenta sumar 1 repetición.",last[0]);}
    private void updateRestTimer(){if(timerView==null)return;long left=restUntilMillis-System.currentTimeMillis();if(restUntilMillis<=0){timerView.setText("LISTO");timerHandler.removeCallbacks(timerTicker);return;}if(left<=0){restUntilMillis=0;timerView.setText("¡DESCANSO TERMINADO!");timerHandler.removeCallbacks(timerTicker);try{((android.media.AudioManager)getSystemService(AUDIO_SERVICE)).playSoundEffect(android.view.SoundEffectConstants.CLICK);}catch(Exception ignored){}return;}long sec=(left+999)/1000;timerView.setText(String.format(Locale.getDefault(),"%02d:%02d",sec/60,sec%60));timerHandler.removeCallbacks(timerTicker);timerHandler.postDelayed(timerTicker,1000);}

    private void showHistory(){base("Historial",0);ArrayList<String> h=db.history();if(h.isEmpty())emptyState("◷","Aún no hay entrenamientos","Tu actividad aparecerá aquí al completar una sesión.");else for(String s:h){LinearLayout row=horizontal();row.addView(iconBadge("✓",17,dark()?0xff173c35:0xffe1f7ed,success));TextView t=text(s,13,true);t.setPadding(dp(12),0,0,0);row.addView(t);addCard(row);}addFullButton("Volver al inicio",this::showHome);}

    private void showProgress(){
        base("Progreso y récords",2);ArrayList<String> ex=db.progressExercises();if(ex.isEmpty()){emptyState("↗","Tu progreso empieza aquí","Registra tus entrenamientos para ver gráficas, marcas y tendencias.");return;}
        LinearLayout exerciseHead=horizontal();exerciseHead.addView(label("EJERCICIO"),new LinearLayout.LayoutParams(0,-2,1));body.addView(exerciseHead);Spinner spinner=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,ex){@Override public View getView(int position,View convertView,ViewGroup parent){TextView t=(TextView)super.getView(position,convertView,parent);t.setTextColor(ink);t.setTextSize(15);t.setTypeface(null,Typeface.BOLD);return t;}@Override public View getDropDownView(int position,View convertView,ViewGroup parent){TextView t=(TextView)super.getDropDownView(position,convertView,parent);t.setTextColor(ink);t.setBackgroundColor(card);t.setPadding(dp(12),dp(10),dp(12),dp(10));return t;}};adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);spinner.setBackground(rounded(field));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(52));sp.setMargins(0,dp(5),0,dp(10));body.addView(spinner,sp);
        ProgressChartView chart=new ProgressChartView(this);chart.setMinimumHeight(250);chart.setBackground(rounded(card));LinearLayout.LayoutParams chartLp=new LinearLayout.LayoutParams(-1,dp(255));chartLp.setMargins(0,dp(5),0,dp(8));body.addView(chart,chartLp);
        LinearLayout detailCard=vertical();TextView details=mutedText("",13);details.setLineSpacing(dp(4),1.05f);detailCard.addView(details);addCard(detailCard);
        AdapterView.OnItemSelectedListener listener=new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){String name=ex.get(pos);double[] r=db.personalRecords(name);ArrayList<double[]> values=db.exerciseProgress(name);chart.setData(values,dark());details.setText(String.format(Locale.getDefault(),"RÉCORDS DE %s\nMayor peso: %.1f kg\n1RM estimado (Epley): %.1f kg\nMáximas repeticiones: %.0f\nSesiones registradas: %d\n\nLa gráfica muestra el mayor peso de cada sesión.",name.toUpperCase(new Locale("es","ES")),r[0],r[1],r[2],values.size()));}};spinner.setOnItemSelectedListener(listener);listener.onItemSelected(spinner,null,0,0);
        sectionTitle("Estadísticas", "TU ACTIVIDAD RECIENTE");Calendar now=Calendar.getInstance();Calendar monday=(Calendar)now.clone();int dow=(monday.get(Calendar.DAY_OF_WEEK)+5)%7;monday.add(Calendar.DAY_OF_YEAR,-dow);monday.set(Calendar.HOUR_OF_DAY,0);monday.set(Calendar.MINUTE,0);monday.set(Calendar.SECOND,0);monday.set(Calendar.MILLISECOND,0);Calendar tomorrow=(Calendar)now.clone();tomorrow.add(Calendar.DAY_OF_YEAR,1);tomorrow.set(Calendar.HOUR_OF_DAY,0);tomorrow.set(Calendar.MINUTE,0);tomorrow.set(Calendar.SECOND,0);tomorrow.set(Calendar.MILLISECOND,0);double[] week=db.stats(monday.getTimeInMillis(),tomorrow.getTimeInMillis());Calendar first=Calendar.getInstance();first.set(Calendar.DAY_OF_MONTH,1);first.set(Calendar.HOUR_OF_DAY,0);first.set(Calendar.MINUTE,0);first.set(Calendar.SECOND,0);first.set(Calendar.MILLISECOND,0);Calendar next=(Calendar)first.clone();next.add(Calendar.MONTH,1);double[] month=db.stats(first.getTimeInMillis(),next.getTimeInMillis());LinearLayout stats=horizontal();stats.addView(metric("SEMANA",String.format(Locale.getDefault(),"%.0f ses.",week[0]),"◷"),new LinearLayout.LayoutParams(0,-2,1));stats.addView(metric("VOLUMEN",formatVolume(week[1]),"↗"),new LinearLayout.LayoutParams(0,-2,1));stats.addView(metric("MES",String.format(Locale.getDefault(),"%.0f ses.",month[0]),"▦"),new LinearLayout.LayoutParams(0,-2,1));addCard(stats);
    }

    private void showCalendar(){
        base("Calendario",3);Calendar shown=Calendar.getInstance();shown.add(Calendar.MONTH,monthOffset);int year=shown.get(Calendar.YEAR),month=shown.get(Calendar.MONTH);LinearLayout cal=vertical();LinearLayout top=horizontal();TextView prev=centerText("‹",25,true,blueBright);prev.setOnClickListener(v->{monthOffset--;showCalendar();});top.addView(prev,new LinearLayout.LayoutParams(dp(42),dp(42)));SimpleDateFormat fmt=new SimpleDateFormat("MMMM yyyy",new Locale("es","ES"));TextView monthName=centerText(fmt.format(shown.getTime()),17,true,ink);top.addView(monthName,new LinearLayout.LayoutParams(0,dp(42),1));TextView next=centerText("›",25,true,blueBright);next.setOnClickListener(v->{monthOffset++;showCalendar();});top.addView(next,new LinearLayout.LayoutParams(dp(42),dp(42)));cal.addView(top);
        Set<String> trained=db.workoutDays(year,month);String[] headers={"L","M","X","J","V","S","D"};LinearLayout header=horizontal();for(String h:headers){TextView t=centerText(h,11,true,muted);header.addView(t,new LinearLayout.LayoutParams(0,dp(34),1));}cal.addView(header);Calendar first=Calendar.getInstance();first.clear();first.set(year,month,1);int offset=(first.get(Calendar.DAY_OF_WEEK)+5)%7;int days=first.getActualMaximum(Calendar.DAY_OF_MONTH);LinearLayout week=null;for(int cell=0;cell<offset+days;cell++){if(cell%7==0){week=horizontal();cal.addView(week);}int day=cell-offset+1;TextView t=centerText(day>0?String.valueOf(day):"",13,day>0,ink);if(day>0){String key=String.format(Locale.US,"%04d-%02d-%02d",year,month+1,day);boolean did=trained.contains(key);t.setBackground(rounded(did?blue:(dark()?0xff1c2838:0xffedf2f8)));if(did)t.setTextColor(Color.WHITE);}LinearLayout.LayoutParams cellLp=new LinearLayout.LayoutParams(0,dp(43),1);cellLp.setMargins(dp(2),dp(2),dp(2),dp(2));week.addView(t,cellLp);}
        addCard(cal);Calendar start=Calendar.getInstance();start.clear();start.set(year,month,1);Calendar end=(Calendar)start.clone();end.add(Calendar.MONTH,1);double[] m=db.stats(start.getTimeInMillis(),end.getTimeInMillis());sectionTitle("Resumen del mes", "CONSTANCIA Y VOLUMEN");LinearLayout stats=horizontal();stats.addView(metric("DÍAS",String.valueOf(trained.size()),"✓"),new LinearLayout.LayoutParams(0,-2,1));stats.addView(metric("SESIONES",String.format(Locale.getDefault(),"%.0f",m[0]),"◷"),new LinearLayout.LayoutParams(0,-2,1));stats.addView(metric("TIEMPO",String.format(Locale.getDefault(),"%.0f min",m[2]),"◴"),new LinearLayout.LayoutParams(0,-2,1));addCard(stats);body.addView(mutedText("Los días azules indican que completaste al menos un entrenamiento.",12));
    }

    private void showSettings(){
        base("Configuración",-1);
        LinearLayout appearance=vertical();appearance.addView(label("APARIENCIA"));LinearLayout row=horizontal();LinearLayout tx=vertical();tx.addView(text("Modo oscuro",15,true));tx.addView(mutedText("Interfaz azul y negro inspirada en apps de entrenamiento.",11));row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));Switch darkSwitch=new Switch(this);darkSwitch.setButtonTintList(ColorStateList.valueOf(blue));darkSwitch.setTextColor(ink);darkSwitch.setChecked(dark());darkSwitch.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("dark_mode",on).apply();recreate();});row.addView(darkSwitch);appearance.addView(row);addCard(appearance);
        LinearLayout rest=vertical();rest.addView(label("ENTRENAMIENTO"));rest.addView(text("Temporizador de descanso",16,true));rest.addView(mutedText("Duración automática después de registrar cada serie.",12));space(rest,8);rest.addView(smallButton("Duración actual · "+prefs.getInt("rest_seconds",90)+" segundos  →",this::chooseRestDuration,true));addCard(rest);
        LinearLayout data=vertical();data.addView(label("DATOS DE ENTRENAMIENTO"));data.addView(text("Tus datos son tuyos",16,true));data.addView(mutedText("Exporta una o varias sesiones a JSON para compartirlas con una IA. También puedes importar una sesión generada en formato JSON. Todo se procesa localmente; no se envían datos a ningún servidor.",12));space(data,10);
        data.addView(smallButton("Exportar entrenamientos (JSON)",this::showWorkoutExport,true));space(data,6);
        data.addView(smallButton("Importar entrenamiento (JSON)",this::selectWorkoutImport,false));addCard(data);
        LinearLayout privacy=vertical();privacy.addView(label("PRIVACIDAD"));privacy.addView(text("Sin cuentas ni conexión con servicios externos",15,true));privacy.addView(mutedText("SuperHevy no envía tu historial a proveedores de IA. Tú decides qué archivo compartes y con qué servicio.",12));addCard(privacy);
    }

    private void showWorkoutExport(){
        ArrayList<WorkoutJson.WorkoutSummary> workouts=WorkoutJson.listWorkouts(db);
        if(workouts.isEmpty()){new AlertDialog.Builder(this).setTitle("Sin entrenamientos").setMessage("Todavía no hay sesiones con series para exportar.").setPositiveButton("Aceptar",null).show();return;}
        String[] labels=new String[workouts.size()];boolean[] checked=new boolean[workouts.size()];
        for(int i=0;i<workouts.size();i++)labels[i]=workouts.get(i).label;
        new AlertDialog.Builder(this).setTitle("Selecciona sesiones").setMultiChoiceItems(labels,checked,(dialog,which,isChecked)->checked[which]=isChecked)
            .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(dialog,which)->{
                ArrayList<Long> ids=new ArrayList<>();for(int i=0;i<checked.length;i++)if(checked[i])ids.add(workouts.get(i).id);
                if(ids.isEmpty()){Toast.makeText(this,"Selecciona al menos un entrenamiento.",Toast.LENGTH_SHORT).show();return;}
                try{
                    pendingWorkoutExportJson=WorkoutJson.exportSelected(db,ids).toString(2);
                    String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Calendar.getInstance().getTime());
                    Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("application/json");intent.putExtra(Intent.EXTRA_TITLE,"superhevy-entrenamientos-"+date+".json");
                    startActivityForResult(intent,REQUEST_EXPORT_WORKOUTS);
                }catch(Exception e){pendingWorkoutExportJson=null;Toast.makeText(this,"No se pudo preparar la exportación: "+e.getMessage(),Toast.LENGTH_LONG).show();}
            }).show();
    }

    private void selectWorkoutImport(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/json");
        try{startActivityForResult(intent,REQUEST_IMPORT_WORKOUT);}
        catch(Exception e){Toast.makeText(this,"No se pudo abrir el selector de archivos.",Toast.LENGTH_LONG).show();}
    }

    private String readWorkoutJson(Uri uri)throws Exception{
        try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(in==null)throw new IllegalStateException("No se pudo abrir el archivo.");
            byte[] buffer=new byte[4096];int read,total=0;
            while((read=in.read(buffer))!=-1){total+=read;if(total>1024*1024)throw new IllegalArgumentException("El JSON supera el límite de 1 MB.");out.write(buffer,0,read);}
            return new String(out.toByteArray(),StandardCharsets.UTF_8);
        }
    }

    private void importWorkoutDocument(Uri uri){
        try{
            JSONObject workout=WorkoutJson.parseSingle(readWorkoutJson(uri));
            String preview=WorkoutJson.describe(workout);
            new AlertDialog.Builder(this).setTitle("Importar entrenamiento")
                .setMessage(preview+"\n\nSe añadirá como una nueva sesión. No se modificarán tus entrenamientos actuales.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Importar",(dialog,which)->{
                    try{WorkoutJson.importSingle(db,workout);Toast.makeText(this,"Entrenamiento importado correctamente.",Toast.LENGTH_LONG).show();showHistory();}
                    catch(Exception e){Toast.makeText(this,"No se pudo importar: "+e.getMessage(),Toast.LENGTH_LONG).show();}
                }).show();
        }catch(Exception e){Toast.makeText(this,"JSON no válido: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }

    private void chooseRestDuration(){String[] labels={"30 segundos","45 segundos","60 segundos","90 segundos","120 segundos","150 segundos","180 segundos"};int[] values={30,45,60,90,120,150,180};dialogBuilder().setTitle("Duración del descanso").setItems(labels,(d,w)->{prefs.edit().putInt("rest_seconds",values[w]).apply();showSettings();}).show();}
}
