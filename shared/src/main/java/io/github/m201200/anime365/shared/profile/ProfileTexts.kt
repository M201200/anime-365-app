package io.github.m201200.anime365.shared.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.premiumEndDate
import io.github.m201200.anime365.shared.premiumLeft
import java.time.LocalDate
import java.time.Period

@Composable
fun subscriptionText(user: User): String {
    if (!user.isPremium) return stringResource(R.string.profile_no_premium)
    val endDate = stringResource(R.string.profile_premium, user.premiumEndDate)
    val period = user.premiumLeft(LocalDate.now())?.let { periodText(it) }.orEmpty()
    if (period.isEmpty()) return endDate
    val timeLeft = stringResource(R.string.profile_premium_left, period).replace(' ', '\u00A0')
    return "$endDate, $timeLeft"
}

@Composable
fun appInfoText(version: String): String =
    "${stringResource(R.string.profile_version, version)} · ${stringResource(R.string.unofficial)}"

@Composable
private fun periodText(period: Period): String = listOfNotNull(
    period.years.takeIf { it > 0 }?.let { stringResource(R.string.period_years, it) },
    period.months.takeIf { it > 0 }?.let { stringResource(R.string.period_months, it) },
    period.days.takeIf { it > 0 && period.years == 0 }?.let { stringResource(R.string.period_days, it) },
).joinToString(" ")
