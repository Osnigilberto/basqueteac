package com.basqueteac.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.basqueteac.app.data.ZONA

/** Foto redonda com a inicial por baixo (aparece enquanto carrega ou se não houver foto). */
@Composable
internal fun Foto(nome: String, url: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            nome.take(1).uppercase(),
            style = if (size > 48.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
        )
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** Card padrão das telas: rótulo pequeno com ícone e o conteúdo. */
@Composable
internal fun Secao(
    icone: ImageVector,
    titulo: String,
    modifier: Modifier = Modifier,
    extra: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .let { if (onClick != null) it.clip(CardDefaults.shape).clickable(onClick = onClick) else it },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    titulo.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                extra?.invoke()
            }
            Spacer(Modifier.padding(top = 10.dp))
            content()
        }
    }
}

/** Número grande com legenda (ex.: 12.5 / PPG). */
@Composable
internal fun Numero(valor: String, legenda: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text(legenda.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun LinhaDeNumeros(vararg itens: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        itens.forEach { (v, l) -> Numero(v, l, Modifier.weight(1f)) }
    }
}

@Composable
internal fun Selinho(texto: String, cor: Color = MaterialTheme.colorScheme.secondary) {
    Surface(shape = RoundedCornerShape(50), color = cor.copy(alpha = 0.15f), contentColor = cor) {
        Text(
            texto,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun TextoVazio(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
    )
}

private val PT = Locale.forLanguageTag("pt-BR")
private val DIA_HORA = DateTimeFormatter.ofPattern("EEE, d 'de' MMM · HH'h'mm", PT)
private val DIA_CURTO = DateTimeFormatter.ofPattern("d MMM", PT)

internal fun Instant.diaHora(): String = DIA_HORA.format(atZone(ZONA)).replaceFirstChar { it.uppercase() }
internal fun Instant.diaCurto(): String = DIA_CURTO.format(atZone(ZONA))

internal fun Double.umaCasa() = String.format(PT, "%.1f", this)

internal fun nomeDoMes(m: java.time.YearMonth): String =
    m.month.getDisplayName(java.time.format.TextStyle.FULL, PT).replaceFirstChar { it.uppercase() }

/** Filtro com as cores do tema (vermelho Farmers / laranja no escuro). */
@Composable
internal fun Chip(selecionado: Boolean, texto: String, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = selecionado,
        onClick = onClick,
        label = { Text(texto) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondary,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
        ),
    )
}
