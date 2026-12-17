package com.presensiku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.domain.Formatters
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors
import com.presensiku.app.ui.theme.presensiShapes
import java.time.LocalDate
import java.time.ZoneId

/**
 * Satu baris riwayat: tanggal, ringkasan jam atau catatan, dan stempel status.
 * Seluruh kartu dapat diketuk (role Button, area >= 64dp) untuk membuka detail.
 */
@Composable
fun RecordRow(
    record: AttendanceRecord,
    zone: ZoneId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val date = remember(record.date) {
        runCatching { Formatters.parseIsoDate(record.date) }.getOrNull()
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = presensiShapes().card,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(role = Role.Button, onClickLabel = "Buka detail", onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DateBadge(date = date)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = primaryLine(record, zone),
                        style = typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    StampBadge(text = recordStatusLabel(record), tone = stampToneFor(record))
                }
                Text(
                    text = secondaryLine(record),
                    style = typography.small,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DateBadge(date: LocalDate?) {
    val colors = presensiColors()
    val typography = localTypography()
    Column(
        modifier = Modifier.width(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = date?.let { Formatters.shortWeekday(it).uppercase() } ?: "-",
            style = typography.micro,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = date?.dayOfMonth?.toString() ?: "-",
            style = typography.title,
            color = colors.onSurface,
        )
    }
}

private fun primaryLine(record: AttendanceRecord, zone: ZoneId): String {
    val checkIn = record.checkInAt
    val checkOut = record.checkOutAt
    return when {
        record.type != AttendanceType.HADIR -> record.type.label
        checkIn == null -> "Hadir"
        checkOut == null -> "Masuk ${Formatters.timeOfDay(checkIn, zone)}"
        else -> "${Formatters.timeOfDay(checkIn, zone)} - ${Formatters.timeOfDay(checkOut, zone)}"
    }
}

private fun secondaryLine(record: AttendanceRecord): String {
    if (record.type != AttendanceType.HADIR) return record.note.ifBlank { "Tanpa catatan." }
    val duration = record.durationMillis
    val note = record.note
    return when {
        duration != null && note.isNotBlank() ->
            "Total kerja ${Formatters.duration(duration)}; $note"
        duration != null -> "Total kerja ${Formatters.duration(duration)}"
        record.checkInAt != null -> note.ifBlank { "Belum absen pulang." }
        else -> note.ifBlank { "Tanpa catatan." }
    }
}
