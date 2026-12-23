package com.entrenalibre.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class ProgressChartView extends View {
    private final Paint line=new Paint(Paint.ANTI_ALIAS_FLAG), grid=new Paint(Paint.ANTI_ALIAS_FLAG), label=new Paint(Paint.ANTI_ALIAS_FLAG), fill=new Paint(Paint.ANTI_ALIAS_FLAG), point=new Paint(Paint.ANTI_ALIAS_FLAG);
    private ArrayList<double[]> data=new ArrayList<>();
    private int textColor=0xff91a0b5, lineColor=0xff4b91ff, gridColor=0x332f80ed;
    private boolean dark=true;
    public ProgressChartView(Context c){super(c);line.setColor(lineColor);line.setStrokeWidth(5);line.setStyle(Paint.Style.STROKE);line.setStrokeCap(Paint.Cap.ROUND);line.setStrokeJoin(Paint.Join.ROUND);grid.setColor(gridColor);grid.setStrokeWidth(1);label.setColor(textColor);label.setTextSize(25);label.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));fill.setStyle(Paint.Style.FILL);point.setColor(lineColor);point.setStyle(Paint.Style.FILL);}
    public void setData(ArrayList<double[]> d,boolean isDark){data=d==null?new ArrayList<>():d;dark=isDark;textColor=dark?0xff9aabc1:0xff66758b;lineColor=dark?0xff62a0ff:0xff2563eb;gridColor=dark?0x334b91ff:0x222563eb;label.setColor(textColor);line.setColor(lineColor);point.setColor(lineColor);grid.setColor(gridColor);invalidate();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);float left=dp(24),top=dp(30),right=getWidth()-dp(20),bottom=getHeight()-dp(48);float w=Math.max(1,right-left),h=Math.max(1,bottom-top);
        for(int i=0;i<4;i++){float y=top+h*i/3f;c.drawLine(left,y,right,y,grid);}
        if(data.size()<1){label.setTextSize(dp(12));c.drawText("Registra sesiones para ver tu evolución",left,top+h/2,label);return;}
        double max=1;for(double[] r:data)max=Math.max(max,r[1]);
        Path p=new Path();Path area=new Path();float firstX=0,lastX=0;
        for(int i=0;i<data.size();i++){float x=left+(data.size()==1?w/2:w*i/(data.size()-1));float y=bottom-(float)(data.get(i)[1]/(max*1.14))*h;if(i==0){p.moveTo(x,y);area.moveTo(x,bottom);area.lineTo(x,y);firstX=x;}else{p.lineTo(x,y);area.lineTo(x,y);}lastX=x;}
        area.lineTo(lastX,bottom);area.close();fill.setShader(new LinearGradient(0,top,0,bottom,dark?0x554b91ff:0x442563eb,0x002563eb,Shader.TileMode.CLAMP));c.drawPath(area,fill);fill.setShader(null);c.drawPath(p,line);
        for(int i=0;i<data.size();i++){float x=left+(data.size()==1?w/2:w*i/(data.size()-1));float y=bottom-(float)(data.get(i)[1]/(max*1.14))*h;c.drawCircle(x,y,dp(6),point);Paint halo=new Paint(Paint.ANTI_ALIAS_FLAG);halo.setColor(dark?0xff18283f:0xffffffff);c.drawCircle(x,y,dp(3),halo);}
        label.setTextSize(dp(12));c.drawText(String.format(Locale.getDefault(),"Máximo · %.1f kg",max),left,dp(20),label);
        SimpleDateFormat f=new SimpleDateFormat("dd/MM",Locale.getDefault());c.drawText(f.format(new Date((long)data.get(0)[0])),left,bottom+dp(28),label);String end=f.format(new Date((long)data.get(data.size()-1)[0]));float tw=label.measureText(end);c.drawText(end,Math.max(left,right-tw),bottom+dp(28),label);
    }
    private float dp(float v){return v*getResources().getDisplayMetrics().density;}
}
