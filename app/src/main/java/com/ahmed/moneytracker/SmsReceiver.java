package com.ahmed.moneytracker;

import android.content.*;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsMessage;

public class SmsReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        Bundle b=intent.getExtras(); if(b==null) return;
        for(SmsMessage msg: Telephony.Sms.Intents.getMessagesFromIntent(intent)){
            Transaction t=SmsParser.parse(msg.getOriginatingAddress(),msg.getMessageBody(),msg.getTimestampMillis());
            if(t!=null) DataStore.addUnique(context,t);
        }
    }
}
