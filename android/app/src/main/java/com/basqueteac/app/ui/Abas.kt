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
import androidx.compose.material.icons.filled.Edit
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
internal fun Carregando(dados: DadosDoGrupo) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
        if (dados.erro) TextoVazio("Sem conexão. Puxe para baixo para tentar de novo.") else CircularProgressIndicator()
    }
}

@Composable
private fun Rotulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp),
    )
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
    val nav = LocalNav.current
    val perfil = dados.grupo?.profiles?.get(state.uid)
    val meuNome = perfil?.displayName ?: state.name
    val minhaFoto = perfil?.photoURL?.takeIf { it.isNotBlank() } ?: state.photoUrl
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
                Foto(meuNome, minhaFoto, 96.dp)
                Spacer(Modifier.height(12.dp))
                Text(meuNome, style = MaterialTheme.typography.headlineMedium)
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
            // Igual ao site: abre a sua ficha completa (médias por período e jogo a jogo)
            Secao(
                Icons.Filled.SportsBasketball, "Carreira",
                extra = { Text("Ver stats ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary) },
                onClick = if (carreira != null) ({ nav.abrir("atleta/${state.uid}") }) else null,
            ) {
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
            item { MeusFilhos(state) }
        }
        item {
            Secao(Icons.Filled.Settings, "Conta") {
                ItemConta("Editar perfil", Icons.Filled.Edit) { nav.abrir("perfil/editar") }
                HorizontalDivider()
                ItemConta("Site da associação", Icons.Filled.Public) { uri.openUri(SITE_URL) }
                HorizontalDivider()
                ItemConta("Termos de uso", Icons.Filled.Public) { uri.openUri("$SITE_URL/termos") }
                HorizontalDivider()
                ItemConta("Privacidade", Icons.Filled.Public) { uri.openUri("$SITE_URL/privacidade") }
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
