package com.fils.app;
import android.app.*;import android.content.*;import java.util.Calendar;
class Sched{
 static void set(Context c,String hm){c.getSharedPreferences("f",0).edit().putString("t",hm).apply();next(c);}
 static void next(Context c){try{String[] p=c.getSharedPreferences("f",0).getString("t","07:00").split(":");
  Calendar k=Calendar.getInstance();k.set(Calendar.HOUR_OF_DAY,Integer.parseInt(p[0]));k.set(Calendar.MINUTE,Integer.parseInt(p[1]));k.set(Calendar.SECOND,0);
  if(k.getTimeInMillis()<=System.currentTimeMillis())k.add(Calendar.DAY_OF_YEAR,1);
  PendingIntent pi=PendingIntent.getBroadcast(c,1,new Intent(c,Rcv.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  ((AlarmManager)c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,k.getTimeInMillis(),pi);}catch(Exception e){}}
 static void notify(Context c,String t,String x){NotificationManager m=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
  m.createNotificationChannel(new NotificationChannel("w","Weekly review",NotificationManager.IMPORTANCE_DEFAULT));
  m.notify((int)(System.currentTimeMillis()%1000000),new Notification.Builder(c,"w").setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle(t).setContentText(x).setStyle(new Notification.BigTextStyle().bigText(x)).setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).setAutoCancel(true).build());}
}
