package com.expensetracker.app.sms

import com.expensetracker.app.data.Category
import com.expensetracker.app.data.CategoryRule

object Categorizer {
    private val rules: List<Pair<Category, List<String>>> = listOf(
        Category.FOOD to listOf("talabat", "kudu", "mcdonald", "burger", "pizza", "kfc", "hardee", "shawarma",
            "restaurant", "cafe", "bakery", "jahez", "deliveroo", "zero guilt", "subway", "wendy"),
        Category.BEVERAGE to listOf("starbucks", "costa", "juice", "tim horton", "caribou", "dunkin", "coffee"),
        Category.TRAVEL to listOf("uber", "careem", "taxi", "airline", "gulf air", "flight", "airport", "booking.com",
            "expedia", "hotel", "petrol", "fuel", "gas station", "parking"),
        Category.SPORTS to listOf("gym", "fitness", "sports", "nike", "adidas", "decathlon", "yoga", "crossfit"),
        Category.HEALTH to listOf("pharmacy", "hospital", "clinic", "medical", "dental", "health"),
        Category.GROCERIES to listOf("carrefour", "lulu", "megamart", "grocery", "supermarket", "spinneys", "geant"),
        Category.SHOPPING to listOf("mall", "fashion", "shein", "amazon", "noon", "h&m", "zara", "electronics"),
        Category.BILLS_UTILITIES to listOf("ewa", "electricity", "batelco", "stc bill", "zain", "viva", "telecom"),
        Category.ENTERTAINMENT to listOf("cinema", "netflix", "spotify", "vox", "movie", "playstation", "steam"),
        Category.CASH_WITHDRAWAL to listOf("atm", "cash withdrawal", "withdrawal")
    )

    /** Returns a category NAME: user rules first, then built-ins, else OTHER. */
    fun categorize(merchant: String, isTransfer: Boolean, custom: List<CategoryRule> = emptyList()): String {
        if (isTransfer) return Category.TRANSFER.name
        val lower = merchant.lowercase()
        custom.sortedWith(compareByDescending<CategoryRule> { it.exact }.thenByDescending { it.keyword.length }.thenByDescending { it.id }).firstOrNull { it.keyword.isNotBlank() && if (it.exact) lower.trim() == it.keyword.lowercase().trim() else lower.contains(it.keyword.lowercase()) }?.let { return it.name }
        for ((cat, kws) in rules) if (kws.any { lower.contains(it) }) return cat.name
        return Category.OTHER.name
    }
}
