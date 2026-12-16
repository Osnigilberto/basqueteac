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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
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

/**
 * Avatar de quem não tem foto: inicial em creme sobre o verde FARMERS, com as linhas
 * da bola de basquete bem suaves ao fundo. Mesmo desenho do site (span.avatar-farmers).
 */
@Composable
internal fun AvatarInicial(nome: String, size: Dp) {
    val creme = Color(0xFFF4EAD2)
    Box(Modifier.fillMaxSize().background(Color(0xFF0F3D23)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val linha = Stroke(width = w * 0.035f)
            val cor = creme.copy(alpha = 0.2f)
            drawLine(cor, Offset(w / 2, 0f), Offset(w / 2, h), strokeWidth = linha.width)
            drawLine(cor, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = linha.width)
            for (lado in listOf(-1f, 1f)) {
                val x = w / 2 + lado * w * 0.22f
                val path = Path().apply {
                    moveTo(x, h * 0.03f)
                    quadraticTo(w / 2 + lado * w * 0.46f, h / 2, x, h * 0.97f)
                }
                drawPath(path, cor, style = linha)
            }
        }
        Text(
            nome.trim().take(1).uppercase(),
            fontSize = (size.value * 0.42f).sp,
            color = creme,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/** Foto redonda com a inicial por baixo (aparece enquanto carrega ou se não houver foto). */
@Composable
internal fun Foto(nome: String, url: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AvatarInicial(nome, size)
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
    val forma = RoundedCornerShape(22.dp)
    Surface(
        shape = forma,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp)
            .let { if (onClick != null) it.clip(forma).clickable(onClick = onClick) else it },
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                extra?.invoke()
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** Número grande com legenda (ex.: 12.5 / PPG). */
@Composable
internal fun Numero(valor: String, legenda: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(legenda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            maxLines = 1,
            softWrap = false,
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
    Box(
        Modifier.padding(vertical = 4.dp).clip(RoundedCornerShape(50))
            .background(if (selecionado) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.sp),
            fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Medium,
            color = if (selecionado) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * Tela interna: faixa do topo com voltar, rótulo pequeno e título, e o conteúdo
 * por baixo ocupando o resto. `acoes` aparecem à direita do título.
 */
@Composable
internal fun TelaInterna(
    titulo: String,
    rotulo: String? = null,
    onBack: () -> Unit = LocalNav.current.voltar,
    acoes: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    rodape: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val creme = Color(0xFFF4EAD2)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().background(heroBrush()).statusBarsPadding()
                .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = creme)
            }
            Column(Modifier.weight(1f)) {
                if (rotulo != null) Text(rotulo.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp), color = heroLabel(), maxLines = 1)
                Text(titulo, style = MaterialTheme.typography.titleLarge, color = creme, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides creme) { acoes() }
        }
        Column(Modifier.weight(1f).fillMaxWidth()) { content() }
        if (rodape != null) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) { rodape() }
            }
        }
    }
}

/** Rótulo de grupo entre cards. */
@Composable
internal fun RotuloGrupo(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp),
    )
}

/** Campo de texto padrão. */
@Composable
internal fun Campo(
    valor: String,
    onChange: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    numerico: Boolean = false,
    linhas: Int = 1,
) {
    androidx.compose.material3.OutlinedTextField(
        value = valor,
        onValueChange = onChange,
        label = { Text(rotulo) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = linhas == 1,
        minLines = linhas,
        keyboardOptions = if (numerico) androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
        else androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Botão principal cheio, na cor de destaque. */
@Composable
internal fun BotaoPrincipal(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, ocupado: Boolean = false, icone: ImageVector? = null) {
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled && !ocupado,
        modifier = modifier.fillMaxWidth().height(50.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
    ) {
        if (ocupado) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSecondary)
            Spacer(Modifier.width(8.dp))
        } else if (icone != null) {
            Icon(icone, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

/** Pergunta de confirmação (ex.: encerrar, excluir). */
@Composable
internal fun Confirmar(
    titulo: String,
    texto: String,
    confirmar: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelar: String = "Cancelar",
    perigo: Boolean = false,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                Text(confirmar, color = if (perigo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(cancelar) } },
    )
}

/** Mensagem curta no rodapé (toast). */
@Composable
internal fun avisar(): (String) -> Unit {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return { msg -> android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show() }
}

/** Grupo de opções lado a lado (segmentado). */
@Composable
internal fun <T> Segmentado(opcoes: List<Pair<T, String>>, valor: T, onChange: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opcoes.forEach { (v, rotulo) -> Chip(v == valor, rotulo) { onChange(v) } }
    }
}

internal val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
