package com.ahmed.moneytracker;

public class Transaction {
    public long id;
    public String source, merchant, category, currency, rawSafe;
    public double amount;
    public long timestamp;

    public Transaction(long id, String source, String merchant, String category, String currency,
                       double amount, long timestamp, String rawSafe) {
        this.id=id; this.source=source; this.merchant=merchant; this.category=category;
        this.currency=currency; this.amount=amount; this.timestamp=timestamp; this.rawSafe=rawSafe;
    }
}
