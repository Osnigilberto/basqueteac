package com.basqueteac.app.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.Game
import com.basqueteac.app.data.STAT_KEYS
import com.basqueteac.app.data.STAT_LABELS
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.averages
import com.basqueteac.app.data.latestActiveMonth
import com.basqueteac.app.data.playerLog
import com.basqueteac.app.data.rankings
import com.basqueteac.app.data.trainingStreak
import java.time.LocalDate
import java.time.YearMonth

@Composable
private fun Carregando(dados: DadosDoGrupo) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
        if (dados.erro) TextoVazio("Sem conexão. Puxe para baixo para tentar de novo.") else CircularProgressIndicator()
    }
}

@Composable
private fun Rotulo(texto: String) {
    Text(
        texto.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
    )
}

// ---------------------------------------------------------------- Jogos

@Composable
internal fun JogosTab(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val web = abrirNoWeb()
    val grupo = dados.grupo ?: return Carregando(dados)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Button(
                onClick = { web("/game/new") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Criar jogo")
            }
        }
        if (grupo.upcoming.isNotEmpty()) {
            item { Rotulo("Agenda") }
            items(grupo.upcoming, key = { "p" + it.id }) { j -> ProximoJogo(j) { web("/game/${j.id}") } }
        }
        item { Rotulo("Encerrados") }
        if (grupo.finished.isEmpty()) item { TextoVazio("Nenhum jogo encerrado ainda.", Modifier.padding(horizontal = 20.dp)) }
        items(grupo.finished, key = { it.id }) { j -> JogoEncerrado(j, state.uid) { web("/game/${j.id}") } }
    }
}

@Composable
private fun JogoEncerrado(j: Game, uid: String, onClick: () -> Unit) {
    val meu = j.players.firstOrNull { it.uid == uid }
    Secao(
        Icons.Filled.History,
        j.date.diaCurto() + if (j.location.isNotBlank()) " · ${j.location}" else "",
        onClick = onClick,
        extra = {
            if (meu != null) {
                if (meu.team == "A") Resultado(j.teamA.score, j.teamB.score) else Resultado(j.teamB.score, j.teamA.score)
            }
        },
    ) {
        PlacarLinha(j.teamA.name, j.teamA.score, j.teamA.score > j.teamB.score)
        PlacarLinha(j.teamB.name, j.teamB.score, j.teamB.score > j.teamA.score)
        if (meu != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Você: ${meu.stats["points"] ?: 0} pts · ${meu.stats["rebounds"] ?: 0} reb · ${meu.stats["assists"] ?: 0} ast",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlacarLinha(time: String, pontos: Int, venceu: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(time, style = MaterialTheme.typography.titleMedium, fontWeight = if (venceu) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Text("$pontos", style = MaterialTheme.typography.titleLarge, fontWeight = if (venceu) FontWeight.ExtraBold else FontWeight.Normal)
    }
}

// ---------------------------------------------------------------- Treinos

@Composable
internal fun TreinosTab(dados: DadosDoGrupo) {
    val web = abrirNoWeb()
    val hoje = LocalDate.now(ZONA)
    val sequencia = trainingStreak(dados.diasDeTreino, hoje)
    val noMes = dados.diasDeTreino.count { YearMonth.from(it) == YearMonth.from(hoje) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)) {
        item {
            Secao(Icons.Filled.LocalFireDepartment, "Sua sequência") {
                LinhaDeNumeros(
                    "$sequencia" to if (sequencia == 1) "dia seguido" else "dias seguidos",
                    "$noMes" to "dias no mês",
                    "${dados.diasDeTreino.size}" to "dias no total",
                )
            }
        }
        item {
            Secao(Icons.Filled.Videocam, "Treino com câmera") {
                Text(
                    "Arremesso e drible com análise do movimento. A análise é feita no próprio celular.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { web("/training") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                ) { Text("Começar treino") }
            }
        }
        item {
            Secao(Icons.Filled.EmojiEvents, "Desafios") {
                Text("Bronze, prata e ouro em cada fundamento. Compare com a sua categoria.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { web("/training/challenges") }, modifier = Modifier.fillMaxWidth()) { Text("Ver desafios") }
            }
        }
        item {
            Text(
                "Por enquanto o treino com câmera e os desafios abrem no navegador.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- Stats

private enum class Periodo { Mes, Ano, Tudo }

@Composable
internal fun StatsTab(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val grupo = dados.grupo ?: return Carregando(dados)
    var periodo by rememberSaveable { mutableStateOf(Periodo.Mes) }
    var stat by rememberSaveable { mutableStateOf("points") }

    // "Mês" = o atual, ou o último que teve jogo (igual ao ranking do Início)
    val (mes, mesAtual) = remember(grupo) { latestActiveMonth(grupo.finished) }
    fun rotulo(p: Periodo) = when (p) {
        Periodo.Mes -> if (mesAtual) "Este mês" else nomeDoMes(mes)
        Periodo.Ano -> "Este ano"
        Periodo.Tudo -> "Sempre"
    }

    val jogos = remember(grupo, periodo) {
        grupo.finished.filter {
            when (periodo) {
                Periodo.Mes -> it.month == mes
                Periodo.Ano -> it.month.year == YearMonth.now(ZONA).year
                Periodo.Tudo -> true
            }
        }
    }
    val ranking = remember(jogos) { rankings(jogos, grupo.profiles) }
    val minhas = remember(jogos, state.uid) { averages(playerLog(jogos, state.uid)) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Periodo.entries.forEach { p ->
                    Chip(periodo == p, rotulo(p)) { periodo = p }
                }
            }
        }
        item {
            Secao(Icons.Filled.Person, "Suas médias · ${rotulo(periodo).lowercase()}") {
                if (minhas == null) {
                    TextoVazio("Você não jogou nesse período.")
                } else {
                    LinhaDeNumeros(
                        "${minhas.games}" to "jogos",
                        minhas.perGame.getValue("points").umaCasa() to "ppg",
                        minhas.perGame.getValue("rebounds").umaCasa() to "rpg",
                        minhas.perGame.getValue("assists").umaCasa() to "apg",
                    )
                    Spacer(Modifier.height(10.dp))
                    LinhaDeNumeros(
                        "${minhas.wins}" to "vitórias",
                        minhas.perGame.getValue("blocks").umaCasa() to "tocos",
                        minhas.perGame.getValue("steals").umaCasa() to "roubos",
                        "${minhas.mvps}" to "mvp",
                    )
                }
            }
        }
        item {
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                STAT_KEYS.forEach { k ->
                    Chip(stat == k, STAT_LABELS.getValue(k)) { stat = k }
                }
            }
        }
        item {
            Secao(Icons.Filled.Leaderboard, "Ranking · ${STAT_LABELS.getValue(stat)}") {
                val lista = ranking[stat].orEmpty()
                if (lista.isEmpty()) TextoVazio("Nenhum jogo nesse período.")
                lista.forEach { LinhaRanking(it, it.uid == state.uid) }
            }
        }
    }
}

// ---------------------------------------------------------------- Perfil

@Composable
internal fun PerfilTab(state: AppState.SignedIn, dados: DadosDoGrupo, onSignOut: () -> Unit) {
    val web = abrirNoWeb()
    val uri = LocalUriHandler.current
    val carreira = remember(dados.grupo, state.uid) { dados.grupo?.let { averages(playerLog(it.finished, state.uid)) } }
    val nomesCategorias = remember(state) {
        val ids = state.member?.categoryIds.orEmpty()
        state.categories.filter { it.id in ids }.map { it.name }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Foto(state.name, state.photoUrl, 96.dp)
                Spacer(Modifier.height(12.dp))
                Text(state.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    state.member?.let { rolesLabel(it) } ?: "Visitante",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (nomesCategorias.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { nomesCategorias.forEach { Selinho(it, MaterialTheme.colorScheme.primary) } }
                }
            }
        }
        item {
            Secao(Icons.Filled.SportsBasketball, "Carreira") {
                if (carreira == null) {
                    TextoVazio(if (dados.grupo == null) "Carregando…" else "Nenhum jogo registrado ainda.")
                } else {
                    LinhaDeNumeros(
                        "${carreira.games}" to "jogos",
                        "${carreira.wins}" to "vitórias",
                        "${carreira.mvps}" to "mvp",
                        carreira.perGame.getValue("points").umaCasa() to "ppg",
                    )
                }
            }
        }
        if (state.member?.has("responsavel") == true) {
            item {
                Secao(Icons.Filled.FamilyRestroom, "Meus filhos") {
                    TextoVazio("Em breve: presença, evolução e autorizações dos seus filhos.")
                }
            }
        }
        item {
            Secao(Icons.Filled.Settings, "Conta") {
                ItemConta("Editar perfil", Icons.AutoMirrored.Filled.OpenInNew) { web("/profile/edit") }
                HorizontalDivider()
                ItemConta("Site da associação", Icons.Filled.Public) { uri.openUri(SITE_URL) }
                HorizontalDivider()
                ItemConta("Sair", Icons.AutoMirrored.Filled.Logout, MaterialTheme.colorScheme.secondary, onSignOut)
            }
        }
        item {
            Text(
                state.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ItemConta(texto: String, icone: androidx.compose.ui.graphics.vector.ImageVector, cor: Color = Color.Unspecified, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(texto, Modifier.weight(1f), color = if (cor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else cor, style = MaterialTheme.typography.bodyLarge)
        Icon(icone, contentDescription = null, tint = if (cor == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else cor)
    }
}
