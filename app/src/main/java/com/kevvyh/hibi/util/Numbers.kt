package com.kevvyh.hibi.util

/**
 * Como [toDoubleOrNull], pero rechaza NaN e Infinity ("NaN", "Infinity", "1e999" son válidos para
 * Kotlin/Java). Un valor no finito guardado en SQLite rompe promedios, gráficos y respaldos.
 */
fun String.toFiniteDoubleOrNull(): Double? = toDoubleOrNull()?.takeIf { it.isFinite() }
