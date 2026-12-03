package com.fils.app;
import android.content.*;import android.os.*;import android.webkit.*;
class Bg{
 static void run(Context c,final BroadcastReceiver.PendingResult pr,String q,String live){
  final Context a=c.getApplicationContext();final WebView w=new WebView(a);WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  final Runnable fin=new Runnable(){boolean d;public void run(){if(d)return;d=true;w.destroy();pr.finish();}};
  Bridge b=new Bridge(a);b.fin=fin;b.live=live;w.addJavascriptInterface(b,"Android");
  w.loadUrl("file:///android_asset/index.html"+q);new Handler(Looper.getMainLooper()).postDelayed(fin,9000);}
}
