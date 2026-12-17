package com.presensiku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.presensiku.app.domain.AttendanceRecord
import com.presensiku.app.domain.AttendanceType
import com.presensiku.app.ui.theme.localTypography
import com.presensiku.app.ui.theme.presensiColors

/** Nada warna stempel status presensi. */
enum class StampTone { NEUTRAL, WORK, DONE, LEAVE, SICK }

/**
 * Stempel status pill: huruf besar micro, border 1dp, warna dari token tema.
 * Teks selalu ada sehingga status tidak disampaikan lewat warna saja.
 */
@Composable
fun StampBadge(
    text: String,
    tone: StampTone = StampTone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val colors = presensiColors()
    val typography = localTypography()
    val container: Color
    val content: Color
    when (tone) {
        StampTone.NEUTRAL -> {
            container = colors.surfaceVariant
            content = colors.onSurfaceVariant
        }
        StampTone.WORK -> {
            container = colors.primaryContainer
            content = colors.onPrimaryContainer
        }
        StampTone.DONE -> {
            container = colors.successContainer
            content = colors.onSuccessContainer
        }
        StampTone.LEAVE -> {
            container = colors.accentContainer
            content = colors.onAccentContainer
        }
        StampTone.SICK -> {
            container = colors.warningContainer
            content = colors.onWarningContainer
        }
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
        contentColor = content,
        border = BorderStroke(1.dp, content.copy(alpha = 0.28f)),
    ) {
        Text(
            text = text.uppercase(),
            style = typography.micro,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Nada stempel untuk sebuah catatan: izin, sakit, selesai, atau sedang bekerja. */
fun stampToneFor(record: AttendanceRecord): StampTone = when {
    record.type == AttendanceType.IZIN -> StampTone.LEAVE
    record.type == AttendanceType.SAKIT -> StampTone.SICK
    record.checkOutAt != null -> StampTone.DONE
    else -> StampTone.WORK
}

/** Label status awam untuk sebuah catatan; null berarti belum ada catatan hari ini. */
fun recordStatusLabel(record: AttendanceRecord?): String = when {
    record == null -> "Belum absen"
    record.type == AttendanceType.IZIN -> "Izin"
    record.type == AttendanceType.SAKIT -> "Sakit"
    record.checkOutAt != null -> "Selesai"
    else -> "Sedang bekerja"
}
