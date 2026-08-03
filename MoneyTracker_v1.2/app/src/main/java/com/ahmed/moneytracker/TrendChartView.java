package com.ahmed.moneytracker;
import android.content.*;import android.graphics.*;import android.util.*;import android.view.*;import java.util.*;
public class TrendChartView extends View {
    private List<Float> values=new ArrayList<>(); private final Paint p=new Paint(1);
    public TrendChartView(Context c,AttributeSet a){super(c,a);p.setStrokeWidth(5);p.setStyle(Paint.Style.STROKE);}
    public void setValues(List<Float> v){values=v;invalidate();}
    protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();p.setColor(Color.LTGRAY);p.setStrokeWidth(2);c.drawLine(35,h-30,w-15,h-30,p);c.drawLine(35,15,35,h-30,p);if(values.size()<2)return;float max=1;for(float v:values)max=Math.max(max,v);Path path=new Path();for(int i=0;i<values.size();i++){float x=35+i*(w-55)/(values.size()-1);float y=h-30-(values.get(i)/max)*(h-55);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}p.setColor(Color.rgb(21,94,239));p.setStrokeWidth(6);c.drawPath(path,p);}
}
