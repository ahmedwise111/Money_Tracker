package com.ahmed.moneytracker;

import android.content.*;
import org.json.*;
import java.util.*;

public class DataStore {
    private static final String PREF="money_tracker_data", KEY="transactions";
    public static List<Transaction> load(Context c){
        List<Transaction> out=new ArrayList<>();
        String raw=c.getSharedPreferences(PREF,0).getString(KEY,"[]");
        try{ JSONArray a=new JSONArray(raw); for(int i=0;i<a.length();i++){
            JSONObject o=a.getJSONObject(i);
            out.add(new Transaction(o.getLong("id"),o.getString("source"),o.getString("merchant"),o.getString("category"),o.getString("currency"),o.getDouble("amount"),o.getLong("timestamp"),o.optString("rawSafe","")));
        }}catch(Exception ignored){}
        return out;
    }
    public static void save(Context c,List<Transaction> list){
        JSONArray a=new JSONArray();
        try{ for(Transaction t:list){ JSONObject o=new JSONObject(); o.put("id",t.id);o.put("source",t.source);o.put("merchant",t.merchant);o.put("category",t.category);o.put("currency",t.currency);o.put("amount",t.amount);o.put("timestamp",t.timestamp);o.put("rawSafe",t.rawSafe);a.put(o); } }catch(Exception ignored){}
        c.getSharedPreferences(PREF,0).edit().putString(KEY,a.toString()).apply();
    }
    public static boolean addUnique(Context c,Transaction t){
        List<Transaction> list=load(c); for(Transaction x:list) if(x.id==t.id) return false; list.add(t); save(c,list); return true;
    }
}
