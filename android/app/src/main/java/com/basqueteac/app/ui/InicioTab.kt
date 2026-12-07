package com.basqueteac.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.Game
import com.basqueteac.app.data.RankEntry
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.averages
import com.basqueteac.app.data.latestActiveMonth
import com.basqueteac.app.data.periodMvp
import com.basqueteac.app.data.playerLog
import com.basqueteac.app.data.rankings
import com.basqueteac.app.data.trainingStreak
import java.time.YearMonth

private val VITORIA = Color(0xFF1F8A3A)

/** Início: o painel do atleta, como era no BasqueteAC. */
@Composable
internal fun InicioTab(state: AppState.SignedIn, dados: DadosDoGrupo, onAba: (Aba) -> Unit) {
    val web = abrirNoWeb()
    val nav = LocalNav.current
    val grupo = dados.grupo
    val painel = remember(grupo, state.uid) {
        grupo?.let { g ->
            val log = playerLog(g.finished, state.uid)
            val agora = YearMonth.now(ZONA)
            val (mes, atual) = latestActiveMonth(g.finished)
            val jogosDoMes = g.finished.filter { it.month == mes }
            Painel(
                ultimo = log.firstOrNull(),
                meuMes = averages(log.filter { YearMonth.from(it.date.atZone(ZONA)) == agora }),
                mesRanking = mes,
                rankingAtual = atual,
                ranking = rankings(jogosDoMes, g.profiles, limit = 3),
                mvp = periodMvp(jogosDoMes, g.profiles),
            )
        }
    }
    val sequencia = trainingStreak(dados.diasDeTreino)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)) {
                Text("Olá, ${state.name.substringBefore(' ')}!", style = MaterialTheme.typography.headlineMedium)
                Text(
                    when {
                        state.member == null -> "Bem-vindo à Antônio Carlos Farmers."
                        !state.member.isActive -> "Seu cadastro está em análise."
                        else -> "Pronto pro próximo jogo?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.member == null) {
            item { VisitanteCard(state) }
        } else if (!state.member.isActive) {
            item {
                AvisoCard(
                    "Cadastro aguardando aprovação",
                    "A diretoria vai confirmar sua categoria. Se você é menor de idade, " +
                        "seu responsável recebe um pedido de autorização antes de liberar o acesso.",
                )
            }
        }

        // Atalhos 2x2
        item {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row {
                    AtalhoTile(Icons.Filled.Add, "Criar jogo", Modifier.weight(1f)) { web("/game/new") }
                    AtalhoTile(Icons.Filled.SportsBasketball, "Treinar", Modifier.weight(1f)) { onAba(Aba.Treinos) }
                }
                Row {
                    AtalhoTile(Icons.Filled.EmojiEvents, "Desafios", Modifier.weight(1f)) { nav.abrir("desafios") }
                    AtalhoTile(Icons.Filled.Leaderboard, "Ranking", Modifier.weight(1f)) { onAba(Aba.Stats) }
                }
            }
        }

        if (grupo == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    if (dados.erro) TextoVazio("Sem conexão. Puxe para baixo para tentar de novo.")
                    else CircularProgressIndicator()
                }
            }
            return@LazyColumn
        }

        // Próximo jogo / ao vivo
        item {
            val jogo = grupo.upcoming.firstOrNull { !it.atrasado }
            if (jogo == null) {
                Secao(Icons.Filled.CalendarMonth, "Próximo jogo") {
                    TextoVazio("Nenhum jogo agendado ainda.")
                }
            } else {
                ProximoJogo(jogo) { web("/game/${jogo.id}") }
            }
        }

        // Seu último jogo
        painel?.ultimo?.let { u ->
            item {
                Secao(
                    Icons.Filled.History, "Seu último jogo",
                    extra = { Text(u.date.diaCurto(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = { web("/game/${u.gameId}") },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Resultado(u.ownScore, u.oppScore)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${u.ownTeam} ${u.ownScore} × ${u.oppScore} ${u.oppTeam}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinhaDeNumeros(
                            "${u.stats["points"] ?: 0}" to "pts",
                            "${u.stats["rebounds"] ?: 0}" to "reb",
                            "${u.stats["assists"] ?: 0}" to "ast",
                        )
                    }
                    if (u.isMvp) {
                        Spacer(Modifier.height(8.dp))
                        Selinho("★ MVP do jogo", MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }

        // Próximo treino planejado pela comissão (some se não houver)
        state.member?.takeIf { it.isActive && it.categoryIds.isNotEmpty() }?.let { m ->
            item { ProximoTreino(m.categoryIds) }
        }

        // Treino do dia
        item {
            Secao(
                Icons.Filled.LocalFireDepartment, "Treino do dia",
                extra = {
                    Selinho(
                        when (sequencia) { 0 -> "sem sequência"; 1 -> "1 dia"; else -> "$sequencia dias seguidos" },
                        if (sequencia > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = { onAba(Aba.Treinos) },
            ) {
                Text(
                    if (sequencia == 0) "Treine hoje para começar uma sequência." else "Mantenha a sequência: treine hoje também.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { onAba(Aba.Treinos) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("Abrir treinos")
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // Seu mês
        painel?.meuMes?.let { m ->
            item {
                Secao(Icons.Filled.TrendingUp, "Seu mês · ${nomeDoMes(YearMonth.now(ZONA))}") {
                    LinhaDeNumeros(
                        "${m.games}" to "jogos",
                        m.perGame.getValue("points").umaCasa() to "ppg",
                        m.perGame.getValue("rebounds").umaCasa() to "rpg",
                        m.perGame.getValue("assists").umaCasa() to "apg",
                    )
                }
            }
        }

        // Ranking do mês
        painel?.let { p ->
            item {
                Secao(
                    Icons.Filled.EmojiEvents, "Ranking de ${nomeDoMes(p.mesRanking)}",
                    extra = {
                        Text(
                            "Completo ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onAba(Aba.Stats) }.padding(4.dp),
                        )
                    },
                ) {
                    if (!p.rankingAtual) {
                        TextoVazio("Último mês com jogos — ainda não teve jogo este mês.")
                    }
                    p.mvp?.let { (nomes, vezes) ->
                        Text(
                            "MVP do mês: ${nomes.joinToString(" e ")} ($vezes ${if (vezes == 1) "vez" else "vezes"})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    listOf("points" to "Pontos", "rebounds" to "Rebotes", "assists" to "Assistências").forEach { (k, l) ->
                        TopTres(l, p.ranking[k].orEmpty(), state.uid)
                    }
                }
            }
        }
    }
}

private data class Painel(
    val ultimo: com.basqueteac.app.data.GameLogEntry?,
    val meuMes: com.basqueteac.app.data.Averages?,
    val mesRanking: YearMonth,
    val rankingAtual: Boolean,
    val ranking: Map<String, List<RankEntry>>,
    val mvp: Pair<List<String>, Int>?,
)

@Composable
private fun AtalhoTile(icone: ImageVector, titulo: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.padding(4.dp).height(84.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** Vitória / Empate / Derrota do ponto de vista do jogador. */
@Composable
internal fun Resultado(meu: Int, deles: Int) = when {
    meu > deles -> Selinho("Vitória", VITORIA)
    meu == deles -> Selinho("Empate", MaterialTheme.colorScheme.onSurfaceVariant)
    else -> Selinho("Derrota", MaterialTheme.colorScheme.secondary)
}

@Composable
internal fun ProximoJogo(jogo: Game, onClick: () -> Unit) {
    Secao(
        if (jogo.isLive) Icons.Filled.SportsBasketball else Icons.Filled.CalendarMonth,
        when {
            jogo.isLive -> "Em andamento"
            jogo.atrasado -> "Sem resultado"
            else -> "Próximo jogo"
        },
        onClick = onClick,
        extra = if (jogo.atrasado) {
            { Selinho("encerrar no jogo", MaterialTheme.colorScheme.onSurfaceVariant) }
        } else null,
    ) {
        if (!jogo.isLive) {
            Text(jogo.date.diaHora(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (jogo.location.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(4.dp))
                Text(jogo.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Selinho(jogo.teamA.name + if (jogo.isLive) " · ${jogo.teamA.score}" else " · ${jogo.teamA.players} jog.", MaterialTheme.colorScheme.primary)
            Selinho(jogo.teamB.name + if (jogo.isLive) " · ${jogo.teamB.score}" else " · ${jogo.teamB.players} jog.", MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun TopTres(titulo: String, lista: List<RankEntry>, meuUid: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
    )
    if (lista.isEmpty()) {
        TextoVazio("—")
        return
    }
    lista.forEach { LinhaRanking(it, it.uid == meuUid) }
}

@Composable
internal fun LinhaRanking(e: RankEntry, souEu: Boolean) {
    val nav = LocalNav.current
    Row(Modifier.fillMaxWidth().clickable { nav.abrir("atleta/${e.uid}") }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${e.rank}º",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (e.rank == 1) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp),
        )
        Foto(e.name, e.photoURL, 30.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            e.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (souEu) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (souEu) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text("${e.value}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
