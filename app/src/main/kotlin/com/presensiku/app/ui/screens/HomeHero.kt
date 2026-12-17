package com.presensiku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.presensiku.app.core.AppClock
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.domain.Formatters
import com.presensiku.app.ui.components.PerforatedDivider
import com.presensiku.app.ui.components.StampBadge
import com.presensiku.app.ui.components.StampTone
import com.presensiku.app.ui.components.stampToneFor
import com.presensiku.app.ui.components.recordStatusLabel
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes
import kotlinx.coroutines.delay

/**
 * Kartu absen hero: stempel status, jam berjalan dengan detik, garis perforasi,
 * jam masuk/pulang, dan progres kerja terhadap target harian.
 */
@Composable
internal fun HeroCard(today: AttendanceRecord?, targetHours: Int, clock: AppClock) {
    val colors = presensiColors()
    val typography = localTypography()
    val now = rememberTickMillis(clock, 1_000L)
    val zone = clock.zone()
    val checkInAt = today?.checkInAt
    val checkOutAt = today?.checkOutAt

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = presensiShapes().hero,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StampBadge(
                text = recordStatusLabel(today),
                tone = today?.let(::stampToneFor) ?: StampTone.NEUTRAL,
            )
            Text(
                text = Formatters.timeWithSeconds(now, zone),
                style = typography.displayClock,
                color = colors.onSurface,
            )
            PerforatedDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TimeSlot(
                    label = "Masuk",
                    value = checkInAt?.let { Formatters.timeOfDay(it, zone) } ?: "--:--",
                    modifier = Modifier.weight(1f),
                )
                TimeSlot(
                    label = "Pulang",
                    value = checkOutAt?.let { Formatters.timeOfDay(it, zone) } ?: "--:--",
                    modifier = Modifier.weight(1f),
                )
            }
            HeroProgress(record = today, targetHours = targetHours, now = now)
            if (today != null && today.note.isNotBlank()) {
                Text(
                    text = today.note,
                    style = typography.small,
                    color = colors.onSurfaceVariant,
                )
            }
            if (today != null && today.type == AttendanceType.HADIR && checkOutAt != null) {
                Text(
                    text = "Total kerja ${Formatters.duration(today.durationMillis ?: 0L)}",
                    style = typography.small,
                    color = colors.onSurfaceVariant,
                )
            }
            if (today != null && today.latitude != null && today.longitude != null) {
                Text(
                    text = "Lokasi: ${String.format(java.util.Locale.US, "%.4f, %.4f", today.latitude, today.longitude)}",
                    style = typography.small,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HeroProgress(record: AttendanceRecord?, targetHours: Int, now: Long) {
    val colors = presensiColors()
    val typography = localTypography()
    val present = record?.takeIf { it.type == AttendanceType.HADIR }
    if (present == null) {
        Text(
            text = "Target harian $targetHours jam",
            style = typography.small,
            color = colors.onSurfaceVariant,
        )
        return
    }
    val checkInAt = present.checkInAt
    val checkOutAt = present.checkOutAt
    val workedMillis = when {
        checkOutAt != null -> present.durationMillis ?: 0L
        checkInAt != null -> (now - checkInAt).coerceAtLeast(0L)
        else -> 0L
    }
    val fraction = Formatters.progressFraction(workedMillis, targetHours)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }
        Text(
            text = "${Formatters.duration(workedMillis)} dari $targetHours jam",
            style = typography.small,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimeSlot(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = presensiColors()
    val typography = localTypography()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label.uppercase(), style = typography.micro, color = colors.onSurfaceVariant)
        Text(text = value, style = typography.value, color = colors.onSurface)
    }
}

@Composable
private fun rememberTickMillis(clock: AppClock, intervalMillis: Long): Long =
    produceState(initialValue = clock.nowMillis()) {
        while (true) {
            delay(intervalMillis)
            value = clock.nowMillis()
        }
    }.value
