package com.example.util

import com.example.data.model.CreditCard
import java.util.Calendar

object CardInvoiceCalculator {

    private val threadLocalCalendar = ThreadLocal.withInitial { Calendar.getInstance() }

    /**
     * Calculates the invoice due month and year for a credit card transaction.
     * 
     * Rule:
     * - If transaction day is strictly before the closingDay (e.g. 27th with closingDay 28th),
     *   it closes on the current month's closingDay.
     * - If transaction day is on or after the closingDay (e.g. 28th with closingDay 28th),
     *   it rolls over to the next month's closing cycle (Melhor dia de compra!).
     * 
     * Due date determination:
     * - If closingDay > dueDay (e.g., closing on 28th, due on 5th): the invoice is due in the month
     *   following the closing date (e.g., closes 28/08 -> due in September; closes 28/09 -> due in October).
     * - If closingDay <= dueDay (e.g., closing on 10th, due on 20th): the invoice is due in the same month
     *   as the closing date (e.g., closes 10/08 -> due in August; closes 10/09 -> due in September).
     * 
     * @return Pair(dueYear, dueMonth) where dueMonth is 0..11
     */
    fun getInvoiceDueMonthYear(
        txDateMillis: Long,
        closingDay: Int,
        dueDay: Int
    ): Pair<Int, Int> {
        val cal = threadLocalCalendar.get()!!
        cal.timeInMillis = txDateMillis
        val day = cal.get(Calendar.DAY_OF_MONTH)
        var closingMonth = cal.get(Calendar.MONTH)
        var closingYear = cal.get(Calendar.YEAR)

        // If purchase is made on or after the closing day, it belongs to the next closing cycle
        if (day >= closingDay) {
            closingMonth += 1
            if (closingMonth > 11) {
                closingMonth = 0
                closingYear += 1
            }
        }

        // Calculate the due month
        var dueMonth = closingMonth
        var dueYear = closingYear

        if (closingDay > dueDay) {
            dueMonth += 1
            if (dueMonth > 11) {
                dueMonth = 0
                dueYear += 1
            }
        }

        return Pair(dueYear, dueMonth)
    }

    /**
     * Checks if a credit card transaction belongs to the invoice of a given target year and month.
     */
    fun isTransactionInInvoice(
        txDateMillis: Long,
        card: CreditCard,
        targetYear: Int,
        targetMonth: Int
    ): Boolean {
        val (dueYear, dueMonth) = getInvoiceDueMonthYear(txDateMillis, card.closingDay, card.dueDay)
        return dueYear == targetYear && dueMonth == targetMonth
    }

    /**
     * Returns a human readable explanation for a given purchase date and card.
     */
    fun getInvoiceExplanation(
        txDateMillis: Long,
        card: CreditCard
    ): InvoiceExplanation {
        val cal = threadLocalCalendar.get()!!
        cal.timeInMillis = txDateMillis
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val isAfterClosing = day >= card.closingDay
        val (dueYear, dueMonth) = getInvoiceDueMonthYear(txDateMillis, card.closingDay, card.dueDay)

        val monthNames = arrayOf(
            "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
            "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
        )
        val invoiceLabel = "${monthNames[dueMonth]}/$dueYear"

        val formattedDueDate = String.format("%02d/%02d/%04d", card.dueDay, dueMonth + 1, dueYear)

        return InvoiceExplanation(
            invoiceLabel = invoiceLabel,
            dueDateFormatted = formattedDueDate,
            isBestDayToBuy = isAfterClosing,
            closingDay = card.closingDay,
            dueDay = card.dueDay,
            dueMonth = dueMonth,
            dueYear = dueYear
        )
    }
}

data class InvoiceExplanation(
    val invoiceLabel: String,
    val dueDateFormatted: String,
    val isBestDayToBuy: Boolean,
    val closingDay: Int,
    val dueDay: Int,
    val dueMonth: Int,
    val dueYear: Int
)
