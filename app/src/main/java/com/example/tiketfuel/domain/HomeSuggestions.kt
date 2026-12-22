package com.example.tiketfuel.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/**
 * The voucher to offer first on the home: among the usable ones (active or expiring, remaining
 * credit above zero) the one that expires first; on a tie the one with less credit (to use it up),
 * then the lowest id. Null when nothing is usable.
 */
fun <T : VoucherWithId> suggestedVoucher(vouchers: List<T>, today: LocalDate): T? =
    vouchers
        .filter { statusOf(it, today).isUsable && it.remainingCents > 0 }
        .minWithOrNull(compareBy<T> { it.expiresOn }.thenBy { it.remainingCents }.thenBy { it.id })

/**
 * A message for the top of the home, as data: the text lives in string resources.
 * Never contains a PIN or any part of it.
 */
sealed class HomeMessage {
    /** The nearest usable voucher expires in [days] days (0 = today). */
    data class ExpiringSoon(val days: Int) : HomeMessage()

    /** Usable credit [cents] over [count] vouchers. */
    data class Total(val cents: Long, val count: Int) : HomeMessage()

    /** No voucher can be used. */
    data object NoUsable : HomeMessage()

    /** One of the fixed light phrases, by [index] (0 until [PHRASE_COUNT]). */
    data class Phrase(val index: Int) : HomeMessage()
}

/** Number of fixed phrases (`home_phrase_1..5` in strings.xml). */
const val PHRASE_COUNT = 5

/** Messages the home can show now: computed ones from the data, plus the fixed phrases. */
fun homeMessages(vouchers: List<VoucherFacts>, today: LocalDate): List<HomeMessage> {
    val usable = vouchers.filter { statusOf(it, today).isUsable }
    val messages = mutableListOf<HomeMessage>()
    if (usable.isEmpty()) {
        messages += HomeMessage.NoUsable
    } else {
        usable.minOf { it.expiresOn }.let { nearest ->
            val days = ChronoUnit.DAYS.between(today, nearest)
            if (days <= EXPIRING_WITHIN_DAYS) messages += HomeMessage.ExpiringSoon(days.toInt())
        }
        messages += HomeMessage.Total(usable.sumOf { it.remainingCents }, usable.size)
    }
    for (i in 0 until PHRASE_COUNT) messages += HomeMessage.Phrase(i)
    return messages
}

/** Picks a message at random, never the same as [lastShown] when there is another to choose. */
fun pickMessage(messages: List<HomeMessage>, lastShown: HomeMessage?, random: Random = Random): HomeMessage? {
    if (messages.isEmpty()) return null
    val candidates = if (messages.size > 1) messages.filter { it != lastShown }.ifEmpty { messages } else messages
    return candidates[random.nextInt(candidates.size)]
}
