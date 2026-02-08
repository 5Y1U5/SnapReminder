package com.snapreminder.domain.model

import java.time.LocalDate

enum class QuickDate {
    TODAY,
    TOMORROW,
    DAY_AFTER_TOMORROW,
    CUSTOM;

    fun toLocalDate(): LocalDate = when (this) {
        TODAY -> LocalDate.now()
        TOMORROW -> LocalDate.now().plusDays(1)
        DAY_AFTER_TOMORROW -> LocalDate.now().plusDays(2)
        CUSTOM -> LocalDate.now() // Will be overridden by custom date
    }
}
