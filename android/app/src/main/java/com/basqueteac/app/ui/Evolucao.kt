package com.basqueteac.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.basqueteac.app.data.MesEvolucao

private class Medida(val titulo: String, val valor: (MesEvolucao) -> Int?, val fmt: (Int?) -> String, val max: Int? = null)

private val MEDIDAS = listOf(
    Medida("Presença", { it.presenca }, { v -> v?.let { "$it%" } ?: "sem chamada" }, max = 100),
    Medida("Pontos em jogos", { it.pontos }, { "${it ?: 0} pts" }),
    Medida("Desafios", { it.desafios }, { "${it ?: 0}" }),
)

/**
 * Três gráficos pequenos (presença %, pontos em jogos, desafios), barra por mês.
 * O valor do mês atual fica escrito; tocar numa barra mostra o daquele mês.
 * Espelho de web/src/components/Evolucao/EvolucaoMensal.jsx.
 */
@Composable
internal fun EvolucaoMensal(dados: List<MesEvolucao>, semConta: Boolean = false, modifier: Modifier = Modifier) {
    val medidas = if (semConta) MEDIDAS.take(1) else MEDIDAS
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        medidas.forEach { m -> Mini(m, dados, Modifier.weight(1f)) }
    }
}

@Composable
private fun Mini(m: Medida, dados: List<MesEvolucao>, modifier: Modifier) {
    if (dados.isEmpty()) return
    var foco by remember { mutableStateOf<Int?>(null) }
    val i = foco ?: dados.lastIndex
    val max = m.max ?: (dados.maxOf { m.valor(it) ?: 0 }).coerceAtLeast(1)
    val cor = MaterialTheme.colorScheme.primary
    Column(modifier.semantics { contentDescription = m.titulo + ": " + dados.joinToString { "${it.rotulo} ${m.fmt(m.valor(it))}" } }) {
        Text(m.titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(m.fmt(m.valor(dados[i])), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(" " + dados[i].rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            dados.forEachIndexed { j, d ->
                val v = m.valor(d) ?: 0
                val frac = if (v <= 0) 0f else (v.toFloat() / max).coerceIn(0.05f, 1f)
                Box(Modifier.weight(1f).fillMaxHeight().clickable { foco = j }, contentAlignment = Alignment.BottomCenter) {
                    if (frac > 0f) Box(
                        Modifier.fillMaxWidth().fillMaxHeight(frac)
                            .background(cor.copy(alpha = if (j == i) 1f else 0.45f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                    )
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            dados.forEach {
                Text(it.rotulo.take(1).uppercase(), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}
