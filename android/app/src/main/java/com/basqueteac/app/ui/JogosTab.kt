package com.basqueteac.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.Game
import com.basqueteac.app.data.ZONA
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private val COR_VITORIA = Color(0xFF1F8A3A)
private val MES_CURTO = DateTimeFormatter.ofPattern("MMM", PT_BR)
private val HORA = DateTimeFormatter.ofPattern("HH'h'mm")

private enum class Filtro { Todos, Meus }

/** Resultado do jogo para um jogador: "V", "D", "E" ou null se não jogou. */
private fun resultadoDe(j: Game, uid: String): String? {
    val meu = j.players.firstOrNull { it.uid == uid } ?: return null
    val (eu, eles) = if (meu.team == "A") j.teamA.score to j.teamB.score else j.teamB.score to j.teamA.score
    return when {
        eu > eles -> "V"
        eu < eles -> "D"
        else -> "E"
    }
}

@Composable
internal fun JogosTab(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val nav = LocalNav.current
    val grupo = dados.grupo ?: return Carregando(dados)
    var filtro by rememberSaveable { mutableStateOf(Filtro.Todos) }
    // meses abertos ("AAAA-MM", separados por vírgula); null = só o mais recente
    var abertos by rememberSaveable { mutableStateOf<String?>(null) }

    val aoVivo = grupo.upcoming.filter { it.isLive }
    val agenda = grupo.upcoming.filter { !it.isLive }
    val encerrados = remember(grupo, filtro) {
        if (filtro == Filtro.Meus) grupo.finished.filter { j -> j.players.any { it.uid == state.uid } } else grupo.finished
    }
    val porMes = remember(encerrados) { encerrados.groupBy { it.month }.toList() }
    val meusResultados = remember(grupo, state.uid) { grupo.finished.mapNotNull { resultadoDe(it, state.uid) } }
    val setAbertos = abertos?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: setOfNotNull(porMes.firstOrNull()?.first?.toString())

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Column {
            Button(
                onClick = { nav.abrir("jogo/novo") },
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Criar jogo", style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { nav.abrir("torneios") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Torneios", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { nav.abrir("regras") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Regras", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        } }

        if (meusResultados.isNotEmpty()) {
            item {
                val v = meusResultados.count { it == "V" }
                val d = meusResultados.count { it == "D" }
                val e = meusResultados.count { it == "E" }
                Secao(Icons.Filled.Add, "Seu histórico") {
                    LinhaDeNumeros(
                        "${meusResultados.size}" to "jogos",
                        "$v" to "vitórias",
                        "$d" to "derrotas",
                        "${v * 100 / meusResultados.size}%" to "aproveit.",
                    )
                    if (e > 0) {
                        Text(
                            "$e empate${if (e > 1) "s" else ""}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        if (aoVivo.isNotEmpty()) {
            item { RotuloGrupo("Ao vivo agora") }
            item {
                CartaoLista {
                    aoVivo.forEachIndexed { i, j ->
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 72.dp))
                        LinhaAgendada(j) { nav.abrir("jogo/${j.id}") }
                    }
                }
            }
        }
        if (agenda.isNotEmpty()) {
            item { RotuloGrupo("Agenda") }
            item {
                CartaoLista {
                    agenda.forEachIndexed { i, j ->
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 72.dp))
                        LinhaAgendada(j) { nav.abrir("jogo/${j.id}") }
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Encerrados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Chip(filtro == Filtro.Todos, "Todos") { filtro = Filtro.Todos }
                Spacer(Modifier.width(6.dp))
                Chip(filtro == Filtro.Meus, "Meus") { filtro = Filtro.Meus }
            }
        }
        if (porMes.isEmpty()) {
            item {
                TextoVazio(
                    if (filtro == Filtro.Meus) "Você ainda não jogou nenhum jogo encerrado." else "Nenhum jogo encerrado ainda.",
                    Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        porMes.forEach { (mes, jogos) ->
            val chave = mes.toString()
            val aberto = chave in setAbertos
            item(key = "m$chave") {
                val res = jogos.mapNotNull { resultadoDe(it, state.uid) }
                CartaoLista {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            abertos = (if (aberto) setAbertos - chave else setAbertos + chave).joinToString(",")
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                mes.month.getDisplayName(TextStyle.FULL, PT_BR).replaceFirstChar { it.uppercase() } + " de ${mes.year}",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${jogos.size} jogo${if (jogos.size > 1) "s" else ""}" +
                                    if (res.isNotEmpty()) " · você: ${res.count { it == "V" }}V ${res.count { it == "D" }}D" + (res.count { it == "E" }.takeIf { it > 0 }?.let { " ${it}E" } ?: "") else "",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(if (aberto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = if (aberto) "Recolher" else "Abrir")
                    }
                    AnimatedVisibility(aberto) {
                        Column {
                            jogos.forEach { j ->
                                HorizontalDivider(Modifier.padding(start = 72.dp))
                                LinhaEncerrado(j, state.uid) { nav.abrir("jogo/${j.id}") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoLista(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).clip(RoundedCornerShape(22.dp)),
    ) { Column { content() } }
}

@Composable
private fun CaixaData(j: Game, destaque: Boolean = false) {
    val d = j.date.atZone(ZONA)
    Column(
        Modifier.width(44.dp).background(
            if (destaque) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
            RoundedCornerShape(12.dp),
        ).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val cor = if (destaque) Color.White else MaterialTheme.colorScheme.onSurface
        Text("${d.dayOfMonth}", fontSize = 18.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = cor)
        Text(MES_CURTO.format(d).removeSuffix(".").lowercase(), fontSize = 11.sp, lineHeight = 13.sp, color = cor.copy(alpha = 0.8f))
    }
}

@Composable
private fun LinhaEncerrado(j: Game, uid: String, onClick: () -> Unit) {
    val r = resultadoDe(j, uid)
    val meu = j.players.firstOrNull { it.uid == uid }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CaixaData(j)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            LinhaPlacar(j.teamA.name, j.teamA.score, j.teamA.score > j.teamB.score)
            LinhaPlacar(j.teamB.name, j.teamB.score, j.teamB.score > j.teamA.score)
            val detalhes = listOfNotNull(
                j.modalidade?.titulo,
                j.location.takeIf { it.isNotBlank() },
                meu?.let { "você: ${it.stats["points"] ?: 0} pts" },
            ).joinToString(" · ")
            if (detalhes.isNotEmpty()) {
                Text(detalhes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(10.dp))
        if (r != null) {
            val cor = when (r) {
                "V" -> COR_VITORIA
                "D" -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(Modifier.size(30.dp).background(cor.copy(alpha = 0.14f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                Text(r, color = cor, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LinhaPlacar(time: String, pontos: Int, venceu: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            time, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge, fontWeight = if (venceu) FontWeight.Bold else FontWeight.Normal,
            color = if (venceu) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "$pontos", style = MaterialTheme.typography.titleMedium,
            fontWeight = if (venceu) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (venceu) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LinhaAgendada(j: Game, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CaixaData(j, destaque = j.isLive)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (j.isLive) {
                LinhaPlacar(j.teamA.name, j.teamA.score, j.teamA.score > j.teamB.score)
                LinhaPlacar(j.teamB.name, j.teamB.score, j.teamB.score > j.teamA.score)
            } else {
                Text(
                    "${j.teamA.name} x ${j.teamB.name}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                listOfNotNull(
                    HORA.format(j.date.atZone(ZONA)),
                    j.modalidade?.titulo,
                    j.location.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        when {
            j.isLive -> Selinho("Ao vivo", MaterialTheme.colorScheme.secondary)
            j.atrasado -> Selinho("Sem resultado", MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
