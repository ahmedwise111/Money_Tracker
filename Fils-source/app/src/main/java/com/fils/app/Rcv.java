package com.fils.app;
import android.content.*;import android.os.*;import android.webkit.*;
public class Rcv extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){Sched.next(c);
  if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
  final PendingResult pr=goAsync();final Context a=c.getApplicationContext();
  final WebView w=new WebView(a);WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  final Runnable fin=new Runnable(){boolean d;public void run(){if(d)return;d=true;w.destroy();pr.finish();}};
  Bridge b=new Bridge(a);b.fin=fin;w.addJavascriptInterface(b,"Android");
  w.loadUrl("file:///android_asset/index.html?bg=1");new Handler(Looper.getMainLooper()).postDelayed(fin,9000);}
}
