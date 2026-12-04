package com.example.util

import java.util.Calendar

/**
 * Ordem das listas mês a mês: primeiro o que ainda está em aberto (meses atrasados,
 * este mês e os próximos, do mais antigo para o mais novo), depois os meses que já
 * passaram e foram pagos (do mais recente para o mais antigo).
 */
object MonthOrder {
    /** Índice do mês: ano × 12 + (mês − 1). */
    fun index(year: Int, month: Int): Int = year * 12 + (month - 1)

    /** Índice do mês de hoje. */
    fun current(calendar: Calendar = Calendar.getInstance()): Int =
        index(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1)

    data class Arranged<T>(val open: List<T>, val settled: List<T>)

    fun <T> arrange(list: List<T>, now: Int, key: (T) -> Int, isSettled: (T) -> Boolean): Arranged<T> {
        val (settled, open) = list.partition { key(it) < now && isSettled(it) }
        return Arranged(open.sortedBy(key), settled.sortedByDescending(key))
    }
}
