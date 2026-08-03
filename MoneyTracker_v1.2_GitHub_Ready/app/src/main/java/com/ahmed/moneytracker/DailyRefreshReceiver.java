package com.ahmed.moneytracker;
import android.content.*;
import android.content.pm.PackageManager;
public class DailyRefreshReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){ if(c.checkSelfPermission("android.permission.READ_SMS")==PackageManager.PERMISSION_GRANTED) SmsImporter.importAll(c); MainActivity.scheduleDaily(c); }
}
