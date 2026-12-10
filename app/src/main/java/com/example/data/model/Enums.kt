package com.example.data.model

enum class ExpenseCategory(val label: String) {
    FOOD("Food"),
    TRANSPORTATION("Transportation"),
    COLLEGE_FEES("College Fees"),
    BOOKS_STATIONERY("Books & Stationery"),
    SHOPPING("Shopping"),
    ENTERTAINMENT("Entertainment"),
    HOSTEL_RENT("Hostel / Room Rent"),
    OTHER("Other");

    companion object {
        fun fromName(value: String): ExpenseCategory =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CASH("Cash"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    NET_BANKING("Net Banking"),
    OTHER("Other");

    companion object {
        fun fromName(value: String): PaymentMethod =
            entries.firstOrNull { it.name == value } ?: UPI
    }
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent");

    companion object {
        fun fromName(value: String): AttendanceStatus =
            entries.firstOrNull { it.name == value } ?: PRESENT
    }
}

enum class AttendanceTier {
    SAFE,    // >= 75% (Green)
    WARNING, // 65% to 74.99% (Orange)
    DANGER,  // < 65% (Red)
    NONE     // No classes yet
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromName(value: String): TaskPriority =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode");

    companion object {
        fun fromName(value: String): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class CurrencyOption(val code: String, val symbol: String, val displayName: String) {
    INR("INR", "₹", "Indian Rupee (₹)"),
    USD("USD", "$", "US Dollar ($)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)");

    companion object {
        fun fromCode(code: String): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: INR
    }
}
