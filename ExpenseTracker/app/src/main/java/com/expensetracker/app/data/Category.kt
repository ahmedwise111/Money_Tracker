package com.expensetracker.app.data

enum class Category(val displayName: String) {
    FOOD("Food"), BEVERAGE("Beverage"), TRAVEL("Travel"), SPORTS("Sports"), HEALTH("Health"),
    GROCERIES("Groceries"), SHOPPING("Shopping"), BILLS_UTILITIES("Bills & Utilities"),
    ENTERTAINMENT("Entertainment"), TRANSFER("Transfer"), CASH_WITHDRAWAL("Cash Withdrawal"), OTHER("Other");

    companion object {
        /** Built-in enum name -> display name; custom category names are shown as typed. */
        fun display(name: String): String = values().firstOrNull { it.name == name }?.displayName ?: name
    }
}
