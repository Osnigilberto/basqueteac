package com.basqueteac.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.South
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Looks
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Ícones (Material) no lugar dos emojis de drills, fundamentos e desafios.

/** Drill ou fundamento (mesmos ids). */
internal fun iconeDrill(id: String?): ImageVector = when (id) {
    "three_pointer" -> Icons.Filled.TrackChanges
    "mid_range" -> Icons.Filled.Bolt
    "layup" -> Icons.Filled.DirectionsRun
    "handles" -> Icons.Filled.TouchApp
    "free_throw" -> Icons.Filled.CenterFocusStrong
    else -> Icons.Filled.SportsBasketball
}

internal fun iconeDesafio(id: String?): ImageVector = when (id) {
    "first_targets" -> Icons.Filled.GpsFixed
    "crossover" -> Icons.Filled.SwapHoriz
    "low_base" -> Icons.Filled.South
    "combo_123" -> Icons.Filled.FormatListNumbered
    "accelerate" -> Icons.Filled.FastForward
    "reaction" -> Icons.Filled.Bolt
    "perfect_sequence" -> Icons.Filled.Link
    "weak_hand" -> Icons.Filled.BackHand
    "blitz_30" -> Icons.Filled.Timer
    "lightning" -> Icons.Filled.FlashOn
    "use_legs" -> Icons.Filled.Height
    "high_arc" -> Icons.Filled.Looks
    "three_rhythm" -> Icons.Filled.AvTimer
    "hot_three" -> Icons.Filled.Whatshot
    "shot_rhythm" -> Icons.Filled.Speed
    "elbow_90" -> Icons.Filled.SquareFoot
    "machine" -> Icons.Filled.PrecisionManufacturing
    "mid_hot" -> Icons.Filled.LocalFireDepartment
    "ft_routine" -> Icons.Filled.SelfImprovement
    "ft_clean" -> Icons.Filled.WorkspacePremium
    "ft_makes" -> Icons.Filled.AcUnit
    "layup_jump" -> Icons.Filled.RocketLaunch
    "layup_tempo" -> Icons.Filled.Loop
    else -> Icons.Filled.SportsBasketball
}

/** Ícone num quadrado arredondado com fundo na cor (suave). */
@Composable
internal fun IconeEmCaixa(icone: ImageVector, cor: Color, tamanho: Dp = 40.dp, modifier: Modifier = Modifier, cheio: Boolean = false) {
    Box(
        modifier.size(tamanho).background(if (cheio) cor else cor.copy(alpha = 0.14f), RoundedCornerShape(tamanho * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = null, tint = if (cheio) Color.White else cor, modifier = Modifier.size(tamanho * 0.55f))
    }
}
