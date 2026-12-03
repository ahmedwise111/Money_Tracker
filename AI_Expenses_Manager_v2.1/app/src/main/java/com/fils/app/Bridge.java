package com.fils.app;
import android.app.Activity;import android.content.*;import android.content.pm.PackageManager;import android.database.Cursor;import android.net.Uri;import android.os.*;import android.provider.*;import android.webkit.*;import org.json.*;import java.io.OutputStream;
public class Bridge{
 Context c;Runnable fin;String live;
 Bridge(Context c){this.c=c;}
 @JavascriptInterface public String readSms(int days){JSONArray a=new JSONArray();int n=0;
  try(Cursor k=c.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},"date>?",new String[]{""+(System.currentTimeMillis()-days*86400000L)},"date DESC")){
   while(k!=null&&k.moveToNext()&&n<8000){String ad=k.getString(0),bo=k.getString(1);if(bo==null)continue;if(ad==null)ad="";
    boolean alpha=ad.matches(".*[A-Za-z].*");
    if(alpha||bo.matches("(?is).*(\\bBHD\\b|\\bBD\\b|\\bSAR\\b|\\bSR\\b|\\bUSD\\b|\\bAED\\b|\\bKWD\\b|\\bQAR\\b|\\bOMR\\b|benefit|salam|beyon|stc).*")){a.put(new JSONObject().put("a",ad).put("b",bo).put("d",k.getLong(2)));n++;}}
  }catch(Exception e){}
  return a.toString();}
 @JavascriptInterface public String saveCsv(String n,String t){
  try{ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,n);v.put(MediaStore.Downloads.MIME_TYPE,"text/csv");
   Uri u=c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
   try(OutputStream o=c.getContentResolver().openOutputStream(u)){o.write(t.getBytes("UTF-8"));}
   return "ok";}catch(Exception e){return "err";}}

 @JavascriptInterface public String smsStatus(){boolean g=false,r=false;int total=-1;
  try{g=c.checkSelfPermission("android.permission.READ_SMS")==PackageManager.PERMISSION_GRANTED;r=c.checkSelfPermission("android.permission.RECEIVE_SMS")==PackageManager.PERMISSION_GRANTED;}catch(Exception e){}
  if(g){try(Cursor k=c.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"_id"},null,null,null)){total=k==null?-1:k.getCount();}catch(Exception e){}}
  return "{\"read\":"+g+",\"recv\":"+r+",\"total\":"+total+"}";}
 @JavascriptInterface public void askSms(){if(c instanceof Activity){final Activity a=(Activity)c;a.runOnUiThread(new Runnable(){public void run(){a.requestPermissions(new String[]{"android.permission.READ_SMS","android.permission.RECEIVE_SMS"},2);}});}}
 @JavascriptInterface public void openSettings(){try{Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+c.getPackageName()));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);}catch(Exception e){}}
 @JavascriptInterface public String liveSms(){return live==null?"[]":live;}
 @JavascriptInterface public void setRt(int v){c.getSharedPreferences("f",0).edit().putBoolean("rt",v!=0).apply();}
 @JavascriptInterface public void schedule(String hm){Sched.set(c,hm);}
 @JavascriptInterface public void notify(String t,String x){Sched.notify(c,t,x);}
 @JavascriptInterface public void done(){if(fin!=null)new Handler(Looper.getMainLooper()).post(fin);}
}
