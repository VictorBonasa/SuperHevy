package com.entrenalibre.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Lightweight, consistent outline icon set; no network assets or third-party dependency. */
public class AppIconView extends View {
    private final String name;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color;
    public AppIconView(Context context,String icon,int tint){super(context);name=icon;color=tint;p.setColor(tint);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
    public void setTint(int tint){color=tint;p.setColor(tint);invalidate();}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float sx=getWidth()/24f,sy=getHeight()/24f;canvas.save();canvas.scale(sx,sy);p.setColor(color);switch(name){
        case "home": drawHome(canvas);break;
        case "routines": drawRoutines(canvas);break;
        case "progress": drawProgress(canvas);break;
        case "calendar": drawCalendar(canvas);break;
        case "settings": drawSettings(canvas);break;
        case "trophy": drawTrophy(canvas);break;
        case "plus": canvas.drawLine(12,5,12,19,p);canvas.drawLine(5,12,19,12,p);break;
        case "dumbbell": drawDumbbell(canvas);break;
        case "clock": drawClock(canvas);break;
        case "check": drawCheck(canvas);break;
        default: drawActivity(canvas);break;
    }canvas.restore();}
    private void drawHome(Canvas c){Path roof=new Path();roof.moveTo(3,10);roof.lineTo(12,3);roof.lineTo(21,10);c.drawPath(roof,p);c.drawRoundRect(5,9,19,21,2,2,p);c.drawRoundRect(10,14,14,21,1,1,p);}
    private void drawRoutines(Canvas c){c.drawRoundRect(4,3,20,21,2,2,p);for(int y=8;y<=16;y+=4){c.drawCircle(8,y,0.8f,p);c.drawLine(11,y,17,y,p);}}
    private void drawProgress(Canvas c){c.drawLine(4,20,4,4,p);c.drawLine(4,20,21,20,p);Path path=new Path();path.moveTo(6,16);path.lineTo(10,12);path.lineTo(13,14);path.lineTo(19,7);c.drawPath(path,p);c.drawCircle(19,7,1.3f,p);}
    private void drawCalendar(Canvas c){c.drawRoundRect(3,5,21,21,2,2,p);c.drawLine(3,9,21,9,p);c.drawLine(8,3,8,7,p);c.drawLine(16,3,16,7,p);for(int x=7;x<=17;x+=5)c.drawCircle(x,13,0.7f,p);c.drawCircle(7,17,0.7f,p);c.drawCircle(12,17,0.7f,p);}
    private void drawSettings(Canvas c){c.drawCircle(12,12,3.2f,p);c.drawCircle(12,12,8,p);for(int a=0;a<8;a++){double t=Math.PI*a/4.0;float x1=(float)(12+8*Math.cos(t)),y1=(float)(12+8*Math.sin(t));float x2=(float)(12+10*Math.cos(t)),y2=(float)(12+10*Math.sin(t));c.drawLine(x1,y1,x2,y2,p);}}
    private void drawTrophy(Canvas c){Path cup=new Path();cup.moveTo(6,4);cup.lineTo(18,4);cup.lineTo(17,11);cup.quadTo(16.5f,15,12,16);cup.quadTo(7.5f,15,7,11);cup.close();c.drawPath(cup,p);Path left=new Path();left.moveTo(6,6);left.lineTo(3,6);left.lineTo(3,9);left.quadTo(3,13,8,13);c.drawPath(left,p);Path right=new Path();right.moveTo(18,6);right.lineTo(21,6);right.lineTo(21,9);right.quadTo(21,13,16,13);c.drawPath(right,p);c.drawLine(12,16,12,20,p);c.drawLine(8,21,16,21,p);c.drawLine(9,19,15,19,p);}
    private void drawDumbbell(Canvas c){c.drawLine(5,12,19,12,p);c.drawRoundRect(2,7,6,17,1,1,p);c.drawRoundRect(6,9,8,15,1,1,p);c.drawRoundRect(16,9,18,15,1,1,p);c.drawRoundRect(18,7,22,17,1,1,p);}
    private void drawClock(Canvas c){c.drawCircle(12,12,8.5f,p);c.drawLine(12,7,12,12,p);c.drawLine(12,12,16,14,p);}
    private void drawCheck(Canvas c){Path path=new Path();path.moveTo(5,12);path.lineTo(10,17);path.lineTo(19,7);c.drawPath(path,p);}
    private void drawActivity(Canvas c){Path path=new Path();path.moveTo(3,13);path.lineTo(7,13);path.lineTo(9,7);path.lineTo(13,18);path.lineTo(15,12);path.lineTo(17,13);path.lineTo(21,13);c.drawPath(path,p);}
}
