package com.entrenalibre.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Small offline exercise thumbnail: clean line-art athlete with a muscle-group accent. */
public class ExerciseIllustrationView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String exercise;
    private final int blue=0xff4b91ff, muted=0xff9aa9bd;
    public ExerciseIllustrationView(Context c,String name){super(c);exercise=name==null?"":name.toLowerCase();setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
    private void stroke(Canvas c,int color,float width){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float sx=getWidth()/76f,sy=getHeight()/76f;c.save();c.scale(sx,sy);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff17263a);c.drawCircle(38,38,36,p);p.setColor(0xff203b5e);c.drawCircle(38,38,31,p);
        int muscle=muscleColor();stroke(c,muted,2.4f);
        // compact neutral athlete silhouette
        c.drawCircle(38,13,5,p);c.drawLine(38,19,38,39,p);c.drawLine(38,24,26,32,p);c.drawLine(26,32,21,43,p);c.drawLine(38,24,50,31,p);c.drawLine(50,31,55,42,p);c.drawLine(38,39,29,53,p);c.drawLine(29,53,25,66,p);c.drawLine(38,39,47,53,p);c.drawLine(47,53,51,66,p);
        p.setStyle(Paint.Style.FILL);p.setColor(muscle);if(exercise.contains("pecho")||exercise.contains("banca")||exercise.contains("fondos")){c.drawOval(29,23,47,32,p);}else if(exercise.contains("hombro")||exercise.contains("lateral")||exercise.contains("militar")){c.drawCircle(27,25,4,p);c.drawCircle(49,25,4,p);}else if(exercise.contains("bíceps")||exercise.contains("biceps")||exercise.contains("curl")||exercise.contains("tríceps")||exercise.contains("triceps")){c.drawCircle(27,32,3.2f,p);c.drawCircle(50,32,3.2f,p);}else if(exercise.contains("pierna")||exercise.contains("sentadilla")||exercise.contains("peso muerto")||exercise.contains("femoral")||exercise.contains("gemelo")){c.drawRoundRect(27,40,34,57,3,3,p);c.drawRoundRect(42,40,49,57,3,3,p);}else if(exercise.contains("espalda")||exercise.contains("jalón")||exercise.contains("jalon")||exercise.contains("remo")||exercise.contains("dominada")){c.drawRoundRect(32,22,44,39,4,4,p);}else{c.drawOval(30,22,46,39,p);}
        // Exercise-specific prop cue
        stroke(c,0xffd7e5f7,2f);if(exercise.contains("banca")||exercise.contains("press")){c.drawLine(15,46,61,46,p);c.drawLine(21,42,21,50,p);c.drawLine(55,42,55,50,p);c.drawLine(25,26,51,26,p);}else if(exercise.contains("sentadilla")||exercise.contains("peso muerto")){c.drawLine(14,65,62,65,p);c.drawLine(19,61,19,69,p);c.drawLine(57,61,57,69,p);}else if(exercise.contains("jalón")||exercise.contains("jalon")){c.drawLine(17,9,59,9,p);c.drawLine(22,9,22,18,p);c.drawLine(54,9,54,18,p);}else{c.drawLine(18,44,58,44,p);}
        c.restore();}
    private int muscleColor(){if(exercise.contains("pecho")||exercise.contains("banca")||exercise.contains("fondos"))return 0xffff8a76;if(exercise.contains("hombro")||exercise.contains("lateral")||exercise.contains("militar"))return 0xffffc45c;if(exercise.contains("bíceps")||exercise.contains("biceps")||exercise.contains("curl")||exercise.contains("tríceps")||exercise.contains("triceps"))return 0xffc28cff;if(exercise.contains("pierna")||exercise.contains("sentadilla")||exercise.contains("peso muerto")||exercise.contains("femoral")||exercise.contains("gemelo"))return 0xff71d6a2;if(exercise.contains("espalda")||exercise.contains("jalón")||exercise.contains("jalon")||exercise.contains("remo")||exercise.contains("dominada"))return 0xff63c5ef;return blue;}
}
