package com.fils.app;
import android.content.*;
public class Rcv extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){Sched.next(c);
  if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
  Bg.run(c,goAsync(),"?bg=1",null);}
}
