package io.github.m201200.anime365.shared.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.shared.R
import java.time.Period

@Composable
fun periodText(period: Period): String = listOfNotNull(
    period.years.takeIf { it > 0 }?.let { stringResource(R.string.period_years, it) },
    period.months.takeIf { it > 0 }?.let { stringResource(R.string.period_months, it) },
    period.days.takeIf { it > 0 && period.years == 0 }?.let { stringResource(R.string.period_days, it) },
).joinToString(" ")
