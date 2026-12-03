package com.fils.app;
import android.app.*;import android.os.Bundle;import android.webkit.*;
public class MainActivity extends Activity{
 WebView w;
 protected void onCreate(Bundle b){super.onCreate(b);w=new WebView(this);setContentView(w);
  WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);w.setWebChromeClient(new WebChromeClient());
  w.addJavascriptInterface(new Bridge(this),"Android");w.loadUrl("file:///android_asset/index.html");
  requestPermissions(new String[]{"android.permission.READ_SMS","android.permission.RECEIVE_SMS","android.permission.POST_NOTIFICATIONS"},1);}
 protected void onResume(){super.onResume();if(w!=null)w.evaluateJavascript("try{load()}catch(e){}",null);}
 public void onRequestPermissionsResult(int c,String[] p,int[] r){w.reload();}
}
