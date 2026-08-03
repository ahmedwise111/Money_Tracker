package com.ahmed.moneytracker;
import android.content.*;import android.graphics.*;import android.util.*;import android.view.*;import java.util.*;
public class PieChartView extends View {
    private Map<String,Double> data=new LinkedHashMap<>();private final Paint p=new Paint(1);private final int[] colors={0xff155eef,0xff168a49,0xffc77700,0xff9c27b0,0xff00a3bf,0xffd64545,0xff64748b,0xfff06292};
    public PieChartView(Context c,AttributeSet a){super(c,a);}
    public void setData(Map<String,Double>d){data=d;invalidate();}
    protected void onDraw(Canvas c){super.onDraw(c);double total=0;for(double v:data.values())total+=v;if(total<=0)return;float size=Math.min(getWidth(),getHeight())-30;RectF r=new RectF((getWidth()-size)/2,15,(getWidth()+size)/2,15+size);float start=-90;int i=0;for(double v:data.values()){float sweep=(float)(360*v/total);p.setColor(colors[i++%colors.length]);c.drawArc(r,start,sweep,true,p);start+=sweep;}p.setColor(Color.WHITE);float hole=size*.42f;c.drawCircle(getWidth()/2,15+size/2,hole/2,p);}
}
