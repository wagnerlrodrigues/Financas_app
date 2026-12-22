package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CreditCardBrand(
    val displayName: String,
    val defaultColorHex: String
) {
    MASTERCARD("Mastercard", "#EA001B"),
    VISA("Visa", "#1A1F71"),
    ELO("Elo", "#00A4E0"),
    HIPERCARD("Hipercard", "#B3131B"),
    AMEX("American Express", "#2E77BC"),
    OUTRA("Outra", "#455A64");

    companion object {
        fun fromString(brandStr: String): CreditCardBrand {
            return entries.firstOrNull {
                it.name.equals(brandStr, ignoreCase = true) ||
                        it.displayName.equals(brandStr, ignoreCase = true)
            } ?: OUTRA
        }
    }
}

@Entity(tableName = "credit_cards")
data class CreditCard(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val brand: String = "Mastercard",
    val cardLimit: Double = 5000.0,
    val closingDay: Int = 25,
    val dueDay: Int = 5,
    val colorHex: String = "#8A05BE", // Nubank Purple default, customizable
    val lastFourDigits: String = "1234"
)
