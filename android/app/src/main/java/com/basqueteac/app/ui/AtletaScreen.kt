package com.basqueteac.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.CORES_NIVEL
import com.basqueteac.app.data.DESAFIOS
import com.basqueteac.app.data.FUNDAMENTOS
import com.basqueteac.app.data.Game
import com.basqueteac.app.data.GameLogEntry
import com.basqueteac.app.data.Recorde
import com.basqueteac.app.data.TOTAL_ESTRELAS
import com.basqueteac.app.data.TreinoStore
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.averages
import com.basqueteac.app.data.desafiosDe
import com.basqueteac.app.data.estrelasDe
import com.basqueteac.app.data.playerLog
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth

// ============================================================================
// Ficha do atleta (aberta ao tocar no ranking): perfil, médias do período,
// jogo a jogo, confronto direto, conquistas e estrelas dos desafios.
// Igual ao PlayerModal do web; serve para qualquer pessoa do grupo.
// ============================================================================

private data class FichaPerfil(
    val nome: String,
    val foto: String,
    val cidade: String,
    val idade: Int?,
    val altura: Int?,
    val peso: Int?,
    val posicoes: List<String>,
)

private data class Conquista(val titulo: String, val emoji: String, val descricao: String, val ganhou: Boolean)

private fun dd(e: GameLogEntry) = listOf("points", "rebounds", "assists", "blocks", "steals").count { (e.stats[it] ?: 0) >= 10 }
private fun GameLogEntry.s(k: String) = stats[k] ?: 0

/** As 20 conquistas do web (lib/achievements.js). `log` em ordem cronológica. */
private fun conquistas(log: List<GameLogEntry>, vitoriasPorRival: Map<String, Int>): List<Conquista> {
    fun total(k: String) = log.sumOf { it.s(k) }
    var seq = 0
    var emChamas = false
    log.forEach { if (it.s("points") >= 10) { seq++; if (seq >= 3) emChamas = true } else seq = 0 }
    val mvps = log.count { it.isMvp }
    return listOf(
        Conquista("Double-double", "🏀", "10+ em duas estatísticas no mesmo jogo.", log.any { dd(it) >= 2 }),
        Conquista("Triple-double", "💎", "10+ em três estatísticas no mesmo jogo.", log.any { dd(it) >= 3 }),
        Conquista("Quadruple-double", "🏆", "10+ em quatro estatísticas no mesmo jogo.", log.any { dd(it) >= 4 }),
        Conquista("Quintuple-double", "👑", "10+ nas cinco estatísticas no mesmo jogo. Raríssimo!", log.any { dd(it) >= 5 }),
        Conquista("Cestinha", "🎯", "20+ pontos em um único jogo.", log.any { it.s("points") >= 20 }),
        Conquista("Bombardeiro", "💣", "3 ou mais cestas de três em um único jogo.", log.any { it.s("threePointers") >= 3 }),
        Conquista("Muralha", "🛡️", "5 ou mais tocos em um único jogo.", log.any { it.s("blocks") >= 5 }),
        Conquista("Mãos rápidas", "🥷", "5 ou mais roubos de bola em um único jogo.", log.any { it.s("steals") >= 5 }),
        Conquista("Garçom", "🙌", "8 ou mais assistências em um único jogo.", log.any { it.s("assists") >= 8 }),
        Conquista("Em chamas", "🔥", "3 jogos seguidos com 10 ou mais pontos.", emChamas),
        Conquista("Rival dominado", "🥊", "Venceu o mesmo adversário 3 ou mais vezes no confronto direto.", (vitoriasPorRival.values.maxOrNull() ?: 0) >= 3),
        Conquista("MVP", "⭐", "Foi MVP de pelo menos 1 jogo.", mvps >= 1),
        Conquista("MVP em série", "🌟", "Foi MVP em 3 ou mais jogos diferentes.", mvps >= 3),
        Conquista("Artilheiro", "🏅", "100 pontos somados na carreira.", total("points") >= 100),
        Conquista("Reboteiro", "💪", "50 rebotes somados na carreira.", total("rebounds") >= 50),
        Conquista("Assistente", "🤝", "50 assistências somadas na carreira.", total("assists") >= 50),
        Conquista("Xerife", "🚓", "25 tocos somados na carreira.", total("blocks") >= 25),
        Conquista("Ladrão de bolas", "🦝", "25 roubos de bola somados na carreira.", total("steals") >= 25),
        Conquista("Veterano", "🎖️", "10 jogos disputados.", log.size >= 10),
        Conquista("Artilheiro de três", "🏹", "20 cestas de três somadas na carreira.", total("threePointers") >= 20),
    )
}

/** Vitórias de `uid` contra cada adversário que estava no outro time. */
private fun vitoriasPorRival(games: List<Game>, uid: String): Map<String, Int> {
    val m = mutableMapOf<String, Int>()
    games.forEach { g ->
        val eu = g.players.firstOrNull { it.uid == uid } ?: return@forEach
        val meu = if (eu.team == "A") g.teamA.score else g.teamB.score
        val deles = if (eu.team == "A") g.teamB.score else g.teamA.score
        if (meu <= deles) return@forEach
        g.players.filter { it.team != eu.team }.forEach { m[it.uid] = (m[it.uid] ?: 0) + 1 }
    }
    return m
}

private data class Confronto(val gameId: String, val data: java.time.Instant, val meu: Int, val dele: Int) {
    val venci get() = meu > dele
}

private fun confrontos(games: List<Game>, eu: String, ele: String): List<Confronto> = games.mapNotNull { g ->
    val a = g.players.firstOrNull { it.uid == eu } ?: return@mapNotNull null
    val b = g.players.firstOrNull { it.uid == ele } ?: return@mapNotNull null
    if (a.team == b.team) return@mapNotNull null
    val meu = if (a.team == "A") g.teamA.score else g.teamB.score
    val dele = if (a.team == "A") g.teamB.score else g.teamA.score
    Confronto(g.id, g.date, meu, dele)
}

private enum class PeriodoFicha(val rotulo: String) { Mes("Este mês"), Ano("Este ano"), Tudo("Sempre") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AtletaScreen(state: AppState.SignedIn, dados: DadosDoGrupo, uid: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val grupo = dados.grupo
    val base = grupo?.profiles?.get(uid)
    var perfil by remember(uid) { mutableStateOf<FichaPerfil?>(null) }
    var recordes by remember(uid) { mutableStateOf<Map<String, Recorde>?>(null) }
    var periodo by rememberSaveable { mutableStateOf(PeriodoFicha.Tudo) }
    var conquistaAberta by remember { mutableStateOf<Conquista?>(null) }

    LaunchedEffect(uid) {
        val d = runCatching { FirebaseFirestore.getInstance().document("users/$uid").get().await() }.getOrNull()
        fun num(k: String) = (d?.get(k) as? Number)?.toInt() ?: d?.getString(k)?.toIntOrNull()
        perfil = FichaPerfil(
            nome = d?.getString("nickname")?.ifBlank { null } ?: d?.getString("name")?.ifBlank { null } ?: base?.displayName ?: "Jogador",
            foto = d?.getString("photoURL")?.ifBlank { null } ?: base?.photoURL.orEmpty(),
            cidade = d?.getString("city").orEmpty(),
            idade = d?.getString("birthDate")?.let { runCatching { Period.between(LocalDate.parse(it.take(10)), LocalDate.now()).years }.getOrNull() },
            altura = num("height"),
            peso = num("weight"),
            posicoes = (d?.get("positions") as? List<*>)?.filterIsInstance<String>().orEmpty(),
        )
        recordes = runCatching { TreinoStore(ctx.applicationContext, uid).recordes() }.getOrDefault(emptyMap())
    }

    val nome = perfil?.nome ?: base?.displayName ?: "Atleta"
    TelaInterna(nome, if (uid == state.uid) "Você" else "Atleta") {
        val p = perfil
        if (grupo == null || p == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@TelaInterna
        }
        val logTodo = remember(grupo, uid) { playerLog(grupo.finished, uid) }
        val hoje = YearMonth.now(ZONA)
        val log = logTodo.filter {
            when (periodo) {
                PeriodoFicha.Mes -> YearMonth.from(it.date.atZone(ZONA)) == hoje
                PeriodoFicha.Ano -> it.date.atZone(ZONA).year == hoje.year
                PeriodoFicha.Tudo -> true
            }
        }
        val med = averages(log)
        val medalhas = remember(logTodo, grupo) { conquistas(logTodo.sortedBy { it.date }, vitoriasPorRival(grupo.finished, uid)) }
        val h2h = if (uid != state.uid) remember(grupo, uid) { confrontos(grupo.finished, state.uid, uid) } else null

        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            // ---- cabeçalho
            item {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Foto(p.nome, p.foto, 76.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.nome, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val detalhes = listOfNotNull(p.cidade.ifBlank { null }, p.idade?.let { "$it anos" }, p.altura?.let { "$it cm" }, p.peso?.let { "$it kg" })
                        if (detalhes.isNotEmpty()) Text(detalhes.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (p.posicoes.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                p.posicoes.forEach { id -> Selinho(POSICOES.firstOrNull { it.first == id }?.second ?: id) }
                            }
                        }
                    }
                }
            }
            // ---- médias
            item {
                Secao(Icons.Filled.TrendingUp, "Médias por jogo") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PeriodoFicha.entries.forEach { x -> Chip(periodo == x, x.rotulo) { periodo = x } }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (med == null) {
                        TextoVazio(if (periodo == PeriodoFicha.Mes) "Nenhum jogo neste mês." else if (periodo == PeriodoFicha.Ano) "Nenhum jogo neste ano." else "Ainda não jogou nenhum jogo.")
                    } else {
                        Text(
                            "${med.games} ${if (med.games == 1) "jogo" else "jogos"} · ${med.wins} ${if (med.wins == 1) "vitória" else "vitórias"}" +
                                if (med.mvps > 0) " · ${med.mvps}× MVP" else "",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        val pm = log.sumOf { it.ownScore - it.oppScore }.toDouble() / log.size
                        val itens = listOf(
                            med.perGame.getValue("points").umaCasa() to "PPG",
                            med.perGame.getValue("rebounds").umaCasa() to "RPG",
                            med.perGame.getValue("assists").umaCasa() to "APG",
                            med.perGame.getValue("blocks").umaCasa() to "BPG",
                            med.perGame.getValue("steals").umaCasa() to "SPG",
                            ((if (pm > 0) "+" else "") + pm.umaCasa()) to "+/-",
                        )
                        itens.chunked(3).forEach { linha ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { linha.forEach { (v, l) -> Numero(v, l, Modifier.weight(1f)) } }
                        }
                    }
                }
            }
            // ---- jogo a jogo
            if (log.isNotEmpty()) {
                item { RotuloGrupo("Jogo a jogo") }
                items(log, key = { it.gameId }) { g -> LinhaJogo(g) { nav.abrir("jogo/${g.gameId}") } }
            }
            // ---- confronto direto
            if (h2h != null) item {
                Secao(Icons.AutoMirrored.Filled.CompareArrows, "Confronto direto") {
                    if (h2h.isEmpty()) {
                        TextoVazio("Vocês ainda não jogaram um contra o outro.")
                    } else {
                        val v = h2h.count { it.venci }
                        Text("Você $v × ${h2h.size - v} ${p.nome}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        h2h.forEach { c ->
                            Row(
                                Modifier.fillMaxWidth().clickable { nav.abrir("jogo/${c.gameId}") }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(c.data.diaCurto(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                                Text(
                                    "${c.meu} - ${c.dele}  " + if (c.venci) "vitória sua" else if (c.meu == c.dele) "empate" else "derrota sua",
                                    color = if (c.venci) Color(0xFF34C759) else if (c.meu == c.dele) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
            // ---- desafios
            item {
                val r = recordes.orEmpty()
                Secao(Icons.Filled.EmojiEvents, "Desafios", extra = {
                    Text("★ ${estrelasDe(DESAFIOS, r)}/$TOTAL_ESTRELAS", color = Color(CORES_NIVEL[2]), fontWeight = FontWeight.Bold)
                }) {
                    if (recordes == null) TextoVazio("Carregando…")
                    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FUNDAMENTOS.forEach { f ->
                            val lista = desafiosDe(f.id)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(f.icone, fontSize = 22.sp)
                                Text("${estrelasDe(lista, r)}/${lista.size * 3}", style = MaterialTheme.typography.labelLarge, color = Color(CORES_NIVEL[2]))
                            }
                        }
                    }
                }
            }
            // ---- conquistas
            item {
                Secao(Icons.Filled.MilitaryTech, "Conquistas", extra = {
                    Text("${medalhas.count { it.ganhou }}/${medalhas.size}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }) {
                    FlowRow(
                        Modifier.fillMaxWidth(), maxItemsInEachRow = 4,
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        medalhas.forEach { c ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (c.ganhou) MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (c.ganhou) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)) else null,
                                modifier = Modifier.weight(1f).height(78.dp).clickable { conquistaAberta = c },
                            ) {
                                Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text(if (c.ganhou) c.emoji else "🔒", fontSize = 22.sp, color = if (c.ganhou) Color.Unspecified else Color.Gray)
                                    Text(
                                        c.titulo, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        color = if (c.ganhou) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }

    conquistaAberta?.let { c ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { conquistaAberta = null },
            icon = { Text(c.emoji, fontSize = 36.sp) },
            title = { Text(c.titulo) },
            text = { Text(c.descricao + "\n\n" + if (c.ganhou) "Conquistada!" else "Ainda não conquistada.") },
            confirmButton = { TextButton(onClick = { conquistaAberta = null }) { Text("Ok") } },
        )
    }
}

@Composable
private fun LinhaJogo(g: GameLogEntry, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.date.diaCurto(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (g.won) "V" else if (g.tied) "E" else "D", fontWeight = FontWeight.ExtraBold,
                    color = if (g.won) Color(0xFF34C759) else if (g.tied) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
                Text(" ${g.ownScore}-${g.oppScore}", style = MaterialTheme.typography.labelLarge)
                if (g.isMvp) Text(" ★MVP", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary, maxLines = 1, softWrap = false)
            }
            Text("${g.ownTeam} vs ${g.oppTeam}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        listOf("points" to "PTS", "rebounds" to "REB", "assists" to "AST", "blocks" to "TOC", "steals" to "ROU").forEach { (k, l) ->
            Column(Modifier.width(36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${g.stats[k] ?: 0}", fontWeight = FontWeight.Bold)
                Text(l, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
