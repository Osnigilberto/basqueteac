package com.basqueteac.app.ui.jogo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.R
import com.basqueteac.app.data.LiveGame
import com.basqueteac.app.data.nomePeriodo
import com.basqueteac.app.data.pedidosNaFase
import kotlinx.coroutines.delay

private fun mmss(s: Int) = "%d:%02d".format(s / 60, s % 60)

/**
 * Mesa do jogo: relógio de jogo (por período), relógio de posse e pedidos de tempo.
 * O tempo corre neste aparelho; o período, as faltas e os pedidos ficam salvos no jogo.
 */
@Composable
internal fun RelogioJogo(
    j: LiveGame,
    sons: Sons,
    onProximoPeriodo: (Int) -> Unit,
    onPedidoTempo: (String) -> Unit,
    onEncerrar: () -> Unit,
) {
    val r = j.regras
    val minutosPeriodo = if (j.emProrrogacao) r.minutosProrrogacao else r.minutos
    val temJogo = minutosPeriodo != null
    val temPosse = r.posse != null

    var jogo by rememberSaveable(j.id, j.periodo) { mutableIntStateOf((minutosPeriodo ?: 0) * 60) }
    var posse by rememberSaveable(j.id) { mutableIntStateOf(r.posse ?: 0) }
    var rodando by rememberSaveable(j.id) { mutableStateOf(false) }
    var tempo by rememberSaveable(j.id) { mutableIntStateOf(0) } // contagem do pedido de tempo
    var tempoDe by rememberSaveable(j.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(j.periodo) { rodando = false }

    LaunchedEffect(rodando) {
        while (rodando) {
            delay(1000)
            if (temJogo) jogo = (jogo - 1).coerceAtLeast(0)
            if (temPosse) posse = (posse - 1).coerceAtLeast(0)
            if ((temJogo && jogo == 0) || (temPosse && posse == 0)) {
                rodando = false
                sons.tocar(R.raw.buzzer)
            }
        }
    }
    LaunchedEffect(tempo > 0) {
        while (tempo > 0) {
            delay(1000)
            tempo -= 1
            if (tempo == 0) { sons.tocar(R.raw.buzzer); tempoDe = null }
        }
    }

    val acabouPeriodo = temJogo && jogo == 0
    val ultimoRegular = j.periodo >= r.periodos
    val empatado = j.teamA.score == j.teamB.score
    val prorrogacaoPorPontos = j.emProrrogacao && r.pontosProrrogacao != null

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF14181B),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nomePeriodo(j.periodo, r), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (!ultimoRegular && !j.emProrrogacao) {
                    TextButton(onClick = { onProximoPeriodo(j.periodo + 1) }) {
                        Text("Próximo", color = Color.White.copy(alpha = 0.8f))
                        Icon(Icons.Filled.SkipNext, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (prorrogacaoPorPontos) {
                Text(
                    "Vence quem fizer ${r.pontosProrrogacao} ponto${if (r.pontosProrrogacao!! > 1) "s" else ""} primeiro na prorrogação.",
                    color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
            }

            if (tempo > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Icon(Icons.Filled.PauseCircle, null, tint = Color(0xFFFFC94D))
                    Spacer(Modifier.width(8.dp))
                    Text("Pedido de tempo · ${tempoDe.orEmpty()}", Modifier.weight(1f), color = Color(0xFFFFC94D), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${tempo}s", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFC94D))
                    TextButton(onClick = { tempo = 0; tempoDe = null }) { Text("Fim", color = Color.White) }
                }
            }

            if (temJogo || temPosse) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (temJogo) {
                        Column(Modifier.weight(1f)) {
                            Text("Tempo de jogo", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            Text(
                                mmss(jogo), fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace,
                                color = if (jogo in 1..60) Color(0xFFFF6B5E) else Color.White,
                            )
                        }
                    }
                    if (temPosse) {
                        Column(if (temJogo) Modifier else Modifier.weight(1f)) {
                            Text("Posse", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            Text(
                                "$posse", fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace,
                                color = if (posse <= 5) Color(0xFFFF6B5E) else Color(0xFFFFC94D),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    IconButton(
                        onClick = {
                            if (rodando) rodando = false
                            else if (!acabouPeriodo) {
                                if (temPosse && posse == 0) posse = r.posse!!
                                tempo = 0
                                rodando = true
                            }
                            sons.tocar(R.raw.apito)
                        },
                        enabled = !acabouPeriodo,
                        modifier = Modifier.size(60.dp).background(if (acabouPeriodo) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.secondary, RoundedCornerShape(50)),
                    ) {
                        Icon(if (rodando) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (rodando) "Parar" else "Iniciar", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
                if (temPosse) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                        BotaoMesa("Posse ${r.posse}s", Modifier.weight(1f)) { posse = r.posse!! }
                        r.posseCurta?.let { c -> BotaoMesa("Posse ${c}s", Modifier.weight(1f)) { posse = c } }
                    }
                }
            } else if (!prorrogacaoPorPontos) {
                Text("Jogo sem relógio. Encerre quando a partida terminar.", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
            }

            // pedidos de tempo
            val porFase = pedidosNaFase(j.periodo, r, j.modalidade)
            if (porFase != null && porFase > 0) {
                Spacer(Modifier.height(12.dp))
                Text("Pedidos de tempo", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "B").forEach { t ->
                        val time = j.team(t)
                        val restam = (porFase - time.timeouts).coerceAtLeast(0)
                        BotaoMesa("${time.name} · $restam", Modifier.weight(1f), enabled = restam > 0 && tempo == 0) {
                            rodando = false
                            tempoDe = time.name
                            tempo = r.duracaoTempo
                            sons.tocar(R.raw.apito)
                            onPedidoTempo(t)
                        }
                    }
                }
            }

            // fim do período
            if (acabouPeriodo) {
                Spacer(Modifier.height(12.dp))
                when {
                    !ultimoRegular && !j.emProrrogacao -> Button(
                        onClick = { onProximoPeriodo(j.periodo + 1) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    ) { Text("Começar ${nomePeriodo(j.periodo + 1, r).replaceFirstChar { it.lowercase() }}") }
                    empatado && (r.minutosProrrogacao != null || r.pontosProrrogacao != null) -> Button(
                        onClick = { onProximoPeriodo(j.periodo + 1) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    ) {
                        Icon(Icons.Filled.MoreTime, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Empate: começar prorrogação")
                    }
                    else -> Button(
                        onClick = onEncerrar,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    ) {
                        Icon(Icons.Filled.Flag, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Fim de jogo: encerrar e salvar")
                    }
                }
            }
        }
    }
}

@Composable
private fun BotaoMesa(texto: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.height(40.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, disabledContentColor = Color.White.copy(alpha = 0.35f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.35f else 0.12f)),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
    ) { Text(texto, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge) }
}
