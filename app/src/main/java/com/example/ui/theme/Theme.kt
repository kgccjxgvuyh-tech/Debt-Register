package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DebtLedgerColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = SurfacePure,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldRoyal,
    onSecondary = SurfacePure,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldBright,
    onTertiary = SurfacePure,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfacePure,
    onSurface = TextPrimary,
    surfaceVariant = EmeraldMintBg,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceDivider,
    error = DebtRed,
    onError = SurfacePure,
    errorContainer = DebtRedSoft,
    onErrorContainer = DebtRed,
)

private val DebtLedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun DebtLedgerTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = DebtLedgerColorScheme,
            typography = AppTypography,
            shapes = DebtLedgerShapes,
            content = content,
        )
    }
}
