package com.basqueteac.app.ui.gestao

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.data.Animacao
import com.basqueteac.app.data.LinhaAnimacao
import com.basqueteac.app.data.Pt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Mesmas cores do site (web/src/components/Quadra/QuadraAnimada.jsx).
private val PISO = Color(0xFFC98A52)
private val GARRAFAO = Color(0xFFB8692F).copy(alpha = 0.55f)
private val LINHA = Color.White.copy(alpha = 0.85f)
private val ARO = Color(0xFFFF7A3D)
private val BOLA = Color(0xFFF2701D)
private val BOLA_LINHA = Color(0xFF3A1A05)
private val CONE = Color(0xFFFFCC1A)
private val CONE_LINHA = Color(0xFF7A5A00)
private val COR_TIPO = mapOf(
    "ataque" to Color(0xFFE8542B),
    "apoio" to Color(0xFF138A6E),
    "defesa" to Color(0xFF2457D6),
    "tecnico" to Color(0xFF3B3F46),
)
private const val PAUSA_NO_FIM = 1.2f

/** O exercício animado na quadra, com legenda e controles (tocar, recomeçar, câmera lenta). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuadraAnimada(anim: Animacao, modifier: Modifier = Modifier) {
    val linha = remember(anim) { LinhaAnimacao(anim) }
    var t by remember(anim) { mutableFloatStateOf(0f) }
    var tocando by remember { mutableStateOf(true) }
    var lento by remember { mutableStateOf(false) }

    LaunchedEffect(anim, tocando, lento) {
        if (!tocando) return@LaunchedEffect
        var ultimo = -1L
        while (true) {
            withFrameNanos { agora ->
                if (ultimo >= 0) {
                    t += (agora - ultimo) / 1e9f * (if (lento) 0.5f else 1f)
                    if (t > linha.fim + PAUSA_NO_FIM) t = 0f
                }
                ultimo = agora
            }
        }
    }

    val tt = t.coerceAtMost(linha.fim)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Quadra(linha, tt, t, Modifier.fillMaxWidth().heightIn(max = 520.dp))
        Text(linha.legenda(tt).ifBlank { " " }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, minLines = 2)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { tocando = !tocando }) {
                Icon(if (tocando) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (tocando) "Pausar" else "Tocar")
            }
            IconButton(onClick = { t = 0f; tocando = true }) { Icon(Icons.Filled.Replay, "Recomeçar") }
            LinearProgressIndicator(progress = { if (linha.fim > 0) tt / linha.fim else 0f }, modifier = Modifier.weight(1f))
            TextButton(onClick = { lento = !lento }) { Text(if (lento) "0,5x" else "1x") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Legenda(COR_TIPO.getValue("ataque"), "atletas")
            if (anim.atores.any { it.tipo == "apoio" }) Legenda(COR_TIPO.getValue("apoio"), "rebote / apoio")
            if (anim.atores.any { it.tipo == "defesa" }) Legenda(COR_TIPO.getValue("defesa"), "defesa")
            if (anim.atores.any { it.tipo == "tecnico" }) Legenda(COR_TIPO.getValue("tecnico"), "técnico")
        }
    }
}

@Composable
private fun Legenda(cor: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(cor))
        Text(texto, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Quadra(linha: LinhaAnimacao, tt: Float, relogio: Float, modifier: Modifier) {
    val anim = linha.anim
    val alto = if (anim.inteira) 280f else 140f
    val medidor = rememberTextMeasurer()
    Canvas(modifier.aspectRatio(162f / (alto + 12f), matchHeightConstraintsFirst = false).clip(RoundedCornerShape(12.dp))) {
        val s = size.width / 162f
        fun o(x: Float, y: Float) = Offset((x + 6f) * s, (y + 6f) * s)
        fun op(p: Pt) = o(p.x, p.y)

        drawRect(PISO)
        drawRect(LINHA, topLeft = o(0f, 0f), size = Size(150f * s, alto * s), style = Stroke(1f * s))
        meiaQuadra(s, ::o, espelho = false)
        if (anim.inteira) {
            meiaQuadra(s, ::o, espelho = true)
            drawLine(LINHA, o(0f, 140f), o(150f, 140f), strokeWidth = 0.8f * s)
            drawCircle(LINHA, 18f * s, o(75f, 140f), style = Stroke(0.8f * s))
        } else {
            drawPath(arco(75f, 140f, 18f, PI.toFloat(), 2 * PI.toFloat(), ::o), LINHA, style = Stroke(0.8f * s))
        }

        // caminhos tracejados
        linha.caminhos.forEach { (ator, pts) ->
            val p = Path().apply { pts.forEachIndexed { i, pt -> val q = op(pt); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) } }
            drawPath(p, (COR_TIPO[ator.tipo] ?: Color.DarkGray).copy(alpha = 0.45f), style = Stroke(0.9f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f * s, 2f * s))))
        }

        // atores
        anim.atores.forEach { a ->
            val p = linha.posAtor(a.id, tt) ?: return@forEach
            val c = op(p)
            if (a.tipo == "cone") {
                val tri = Path().apply {
                    moveTo(c.x, c.y - 3.6f * s); lineTo(c.x + 3.2f * s, c.y + 2.4f * s); lineTo(c.x - 3.2f * s, c.y + 2.4f * s); close()
                }
                drawPath(tri, CONE)
                drawPath(tri, CONE_LINHA, style = Stroke(0.6f * s))
            } else {
                drawCircle(COR_TIPO[a.tipo] ?: Color.DarkGray, 5.4f * s, c)
                drawCircle(Color.White, 5.4f * s, c, style = Stroke(1f * s))
                a.rotulo?.let { r ->
                    val txt = medidor.measure(r, TextStyle(color = Color.White, fontSize = (5.6f * s).toSp(), fontWeight = FontWeight.ExtraBold))
                    drawText(txt, topLeft = Offset(c.x - txt.size.width / 2f, c.y - txt.size.height / 2f))
                }
            }
        }

        // bolas
        linha.bolas(tt).forEach { b ->
            val r = (2.6f + b.voo * 1.6f) * s
            val quique = if (b.drible) abs(sin(relogio * PI.toFloat() * 2.6f + b.i * 1.3f)) else 1f
            val c = o(b.p.x, b.p.y + if (b.drible) 2.5f - quique * 2.5f else 0f)
            if (b.voo > 0f) drawOval(Color.Black.copy(alpha = 0.25f * (1 - b.voo / 2)), topLeft = Offset(c.x - 2.4f * s, c.y + (8f * b.voo + 1f) * s), size = Size(4.8f * s, 2f * s))
            drawCircle(BOLA, r, c)
            drawCircle(BOLA_LINHA, r, c, style = Stroke(0.6f * s))
            drawLine(BOLA_LINHA, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 0.4f * s)
            drawLine(BOLA_LINHA, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 0.4f * s)
        }
    }
}

/** Arco de círculo (ângulos em radianos, y para baixo) como caminho. */
private fun arco(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, o: (Float, Float) -> Offset, espelho: Boolean = false): Path {
    val passos = 48
    return Path().apply {
        for (i in 0..passos) {
            val a = a0 + (a1 - a0) * i / passos
            val x = cx + r * cos(a)
            val y = cy + r * sin(a)
            val q = o(x, if (espelho) 280f - y else y)
            if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
        }
    }
}

/** Garrafão, lance livre, linha de 3, meia-lua e cesta (a cesta fica em cima; espelho = a outra metade). */
private fun DrawScope.meiaQuadra(s: Float, o: (Float, Float) -> Offset, espelho: Boolean) {
    fun p(x: Float, y: Float) = o(x, if (espelho) 280f - y else y)
    val traco = Stroke(0.8f * s)
    val pontilhado = Stroke(0.8f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * s, 3f * s)))
    // garrafão
    val g0 = p(50.5f, 0f)
    val g1 = p(99.5f, 58f)
    val topo = Offset(g0.x, minOf(g0.y, g1.y))
    val tam = Size(g1.x - g0.x, abs(g1.y - g0.y))
    drawRect(GARRAFAO, topo, tam)
    drawRect(LINHA, topo, tam, style = traco)
    // lance livre: metade de fora cheia, metade de dentro pontilhada
    drawPath(arco(75f, 58f, 18f, 0f, PI.toFloat(), o, espelho), LINHA, style = traco)
    drawPath(arco(75f, 58f, 18f, PI.toFloat(), 2 * PI.toFloat(), o, espelho), LINHA, style = pontilhado)
    // linha de 3
    val y3 = 16f + sqrt(67.5f * 67.5f - 66f * 66f)
    drawLine(LINHA, p(9f, 0f), p(9f, y3), strokeWidth = 0.8f * s)
    drawLine(LINHA, p(141f, 0f), p(141f, y3), strokeWidth = 0.8f * s)
    val ang = atan2(y3 - 16f, 66f)
    drawPath(arco(75f, 16f, 67.5f, ang, PI.toFloat() - ang, o, espelho), LINHA, style = traco)
    // meia-lua, tabela e aro
    drawPath(arco(75f, 16f, 12.5f, 0f, PI.toFloat(), o, espelho), LINHA, style = traco)
    drawLine(LINHA, p(66f, 12f), p(84f, 12f), strokeWidth = 1.4f * s)
    drawCircle(ARO, 2.3f * s, p(75f, 16f), style = Stroke(1f * s))
}
