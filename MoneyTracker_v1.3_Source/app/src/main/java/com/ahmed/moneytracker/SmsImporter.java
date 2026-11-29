package com.ahmed.moneytracker;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;

public class SmsImporter {
    public static int importAll(Context c){
        int count=0;
        Cursor cur=null;
        try{
            cur=c.getContentResolver().query(Uri.parse("content://sms/inbox"),new String[]{"address","body","date"},null,null,"date DESC");
            if(cur!=null) while(cur.moveToNext()){
                Transaction t=SmsParser.parse(cur.getString(0),cur.getString(1),cur.getLong(2));
                if(t!=null && DataStore.addUnique(c,t)) count++;
            }
        } finally { if(cur!=null) cur.close(); }
        return count;
    }
}
