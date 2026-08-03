package com.ahmed.moneytracker;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;

public class SmsParser {
    private static final Locale LOCALE = Locale.US;

    public static Transaction parse(String sender, String body, long smsTime) {
        if (body == null) return null;
        String upper = body.toUpperCase(Locale.US);
        String source = detectSource(sender, upper);
        if (source == null) return null;

        double amount = -1; String currency = "BHD"; String merchant = "Transfer"; long time = smsTime;
        Matcher m;
        if (source.equals("Beyon Money")) {
            m = Pattern.compile("BHD\\s*-?([0-9]+(?:\\.[0-9]+)?)\\s+AT\\s+(.+?),\\s*[A-Z]{3}\\s+ON\\s+(\\d{4}-\\d{2}-\\d{2}\\s+\\d{2}:\\d{2}:\\d{2})", Pattern.CASE_INSENSITIVE).matcher(body);
            if (!m.find()) return null;
            amount = d(m.group(1)); merchant = cleanMerchant(m.group(2)); time = date(m.group(3), "yyyy-MM-dd HH:mm:ss", smsTime);
        } else if (source.equals("Al Salam Bank")) {
            m = Pattern.compile("BHD\\s+([0-9]+(?:\\.[0-9]+)?)\\s+HAS BEEN DEBITED.*?ON\\s+(\\d{2}/\\d{2}/\\d{2})\\s+AT\\s+(\\d{2}:\\d{2})", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(body);
            if (!m.find()) return null;
            amount = d(m.group(1)); merchant = "Account debit"; time = date(m.group(2)+" "+m.group(3), "dd/MM/yy HH:mm", smsTime);
        } else if (source.equals("STC Pay")) {
            m = Pattern.compile("(SAR|BHD|BD)\\s+([0-9]+(?:\\.[0-9]+)?)\\s+PURCHASE.*?AT\\s+(.+?)\\s+ON\\s+(\\d{2}/\\d{2}/\\d{2}\\s+\\d{2}:\\d{2}:\\d{2})", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(body);
            if (!m.find()) return null;
            currency = normalizeCurrency(m.group(1)); amount = d(m.group(2)); merchant = cleanMerchant(m.group(3)); time = date(m.group(4), "dd/MM/yy HH:mm:ss", smsTime);
        } else {
            // BenefitPay OTP: capture amount but never store the OTP itself.
            m = Pattern.compile("TRANSFERRED AMOUNT OF\\s+(BD|BHD)\\s+([0-9]+(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE).matcher(body);
            if (!m.find()) return null;
            currency = "BHD"; amount = d(m.group(2)); merchant = "BenefitPay transfer";
        }
        if (amount < 0) return null;
        String category = categorize(merchant);
        String safe = body.replaceAll("(?i)((?:ONE\\s+TIME\\s+PASSWORD\\s*\\(OTP\\)|OTP)(?:\\s+IS)?\\s*)\\d{4,8}", "$1******")
                .replaceAll("\\b\\d{12,19}\\b", "************");
        long id = (source + "|" + amount + "|" + merchant + "|" + time).hashCode();
        return new Transaction(id, source, merchant, category, currency, amount, time, safe);
    }

    private static String detectSource(String sender, String upper) {
        String s = sender == null ? "" : sender.toUpperCase(Locale.US);
        if (upper.contains("THANK YOU FOR USING CARD") || s.contains("BEYON")) return "Beyon Money";
        if (upper.contains("DEAR CLIENT") && upper.contains("AL SALAM BANK") || s.contains("ALSALAM")) return "Al Salam Bank";
        if (upper.contains("PURCHASE WAS MADE ON CARD") || s.contains("STCPAY") || s.contains("STC PAY")) return "STC Pay";
        if (upper.contains("BENEFIT") && upper.contains("ONE TIME PASSWORD") || s.contains("BENEFIT")) return "BenefitPay";
        return null;
    }

    public static String categorize(String merchant) {
        String s = merchant.toUpperCase(Locale.US);
        if (has(s,"TALABAT","BURGER","KUDU","RESTAURANT","CAFE","COFFEE","PIZZA","MCDONALD","FOOD")) return "Food & Beverage";
        if (has(s,"CAREEM","UBER","TAXI","FUEL","PETROL","AIR","HOTEL","RIDE")) return "Travel";
        if (has(s,"GYM","SPORT","FITNESS","CLUB")) return "Sports";
        if (has(s,"PHARMACY","HOSPITAL","CLINIC","MEDICAL","HEALTH")) return "Health";
        if (has(s,"MARKET","CARREFOUR","LULU","GROCERY","HYPER")) return "Groceries";
        if (has(s,"TRANSFER","ACCOUNT DEBIT")) return "Transfers";
        if (has(s,"NETFLIX","SPOTIFY","GOOGLE","APPLE","SUBSCRIPTION")) return "Subscriptions";
        return "Other";
    }
    private static boolean has(String s, String... terms){ for(String t:terms) if(s.contains(t)) return true; return false; }
    private static double d(String s){ try{return Double.parseDouble(s);}catch(Exception e){return -1;} }
    private static long date(String s,String p,long fallback){ try{return new SimpleDateFormat(p,LOCALE).parse(s).getTime();}catch(ParseException e){return fallback;} }
    private static String normalizeCurrency(String s){ return s.equalsIgnoreCase("BD")?"BHD":s.toUpperCase(LOCALE); }
    private static String cleanMerchant(String s){ return s.replaceAll("\\s+", " ").trim(); }
}
