package nova.lunavane.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal data class StatusPalette(
    val container: Color,
    val ring: Color,
    val icon: Color,
    val text: Color,
)

private data class Triad(val ring: Color, val container: Color, val icon: Color)

private fun connectedTriad(mode: StatusPaletteMode, dark: Boolean): Triad = when (mode) {
    StatusPaletteMode.GREEN ->
        if (dark) Triad(Color(0xFF6FDC8C), Color(0xFF124A24), Color(0xFFC8F5D2))
        else Triad(Color(0xFF1E8E3E), Color(0xFFCFF0D6), Color(0xFF0B3D1A))
    StatusPaletteMode.BLUE ->
        if (dark) Triad(Color(0xFF8AB4F8), Color(0xFF0842A0), Color(0xFFD3E3FD))
        else Triad(Color(0xFF1A73E8), Color(0xFFD3E3FD), Color(0xFF062E6F))
    StatusPaletteMode.PURPLE ->
        if (dark) Triad(Color(0xFFCFBCFF), Color(0xFF4F3290), Color(0xFFE9DDFF))
        else Triad(Color(0xFF7B3FD1), Color(0xFFE9DDFF), Color(0xFF22005D))
}

private fun busyTriad(dark: Boolean): Triad =
    if (dark) Triad(Color(0xFFFFB066), Color(0xFF5A3200), Color(0xFFFFE0B8))
    else Triad(Color(0xFFE8710A), Color(0xFFFFE0B8), Color(0xFF4A2300))

private fun failureTriad(dark: Boolean): Triad =
    if (dark) Triad(Color(0xFFFF8A80), Color(0xFF7A1A12), Color(0xFFFFDAD6))
    else Triad(Color(0xFFD93025), Color(0xFFFCDAD6), Color(0xFF410002))

internal fun statusPalette(
    status: ConnectionStatus,
    enabled: Boolean,
    scheme: ColorScheme,
    prefs: VisualPrefs,
): StatusPalette {
    val connected = status == ConnectionStatus.CONNECTED
    val failure = status.isFailure
    val busy = status.isBusy

    if (prefs.statusColors) {
        val dark = scheme.surface.luminance() < 0.5f
        val triad = when {
            connected -> connectedTriad(prefs.palette, dark)
            failure -> failureTriad(dark)
            busy -> busyTriad(dark)
            else -> null
        }
        if (triad != null) {
            return StatusPalette(
                container = triad.container,
                ring = triad.ring,
                icon = triad.icon,
                text = triad.ring,
            )
        }
        return StatusPalette(
            container = scheme.surfaceContainerHigh,
            ring = scheme.outlineVariant,
            icon = if (enabled) scheme.onSurface else scheme.onSurfaceVariant,
            text = scheme.onSurface,
        )
    }

    return StatusPalette(
        container = when {
            connected -> scheme.primaryContainer
            failure -> scheme.errorContainer
            else -> scheme.surfaceContainerHigh
        },
        ring = when {
            connected -> scheme.primary
            failure -> scheme.error
            busy -> scheme.primary
            else -> scheme.outlineVariant
        },
        icon = when {
            connected -> scheme.onPrimaryContainer
            failure -> scheme.onErrorContainer
            enabled -> scheme.onSurface
            else -> scheme.onSurfaceVariant
        },
        text = when {
            failure -> scheme.error
            connected -> scheme.primary
            else -> scheme.onSurface
        },
    )
}
