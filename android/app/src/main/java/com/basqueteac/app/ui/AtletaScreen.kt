package com.basqueteac.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Filter2
import androidx.compose.material.icons.filled.Filter3
import androidx.compose.material.icons.filled.Filter4
import androidx.compose.material.icons.filled.Filter5
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState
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
import com.basqueteac.app.data.drill
import com.basqueteac.app.data.estrelasDe
import com.basqueteac.app.data.playerLog
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth

// ============================================================================
// Ficha do atleta (aberta ao tocar no ranking): perfil, médias do período,
// jogo a jogo (6 por página), confronto direto, desafios e conquistas.
// ============================================================================

private val Ouro = Color(0xFFE0A526)
private val Vitoria = Color(0xFF2EB86B)
private const val POR_PAGINA = 6

private data class FichaPerfil(
    val nome: String,
    val foto: String,
    val cidade: String,
    val idade: Int?,
    val altura: Int?,
    val peso: Int?,
    val posicoes: List<String>,
)

private data class Conquista(val titulo: String, val icone: ImageVector, val descricao: String, val ganhou: Boolean)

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
        Conquista("Double-​double", Icons.Filled.Filter2, "10+ em duas estatísticas no mesmo jogo.", log.any { dd(it) >= 2 }),
        Conquista("Triple-​double", Icons.Filled.Filter3, "10+ em três estatísticas no mesmo jogo.", log.any { dd(it) >= 3 }),
        Conquista("Quadruple-​double", Icons.Filled.Filter4, "10+ em quatro estatísticas no mesmo jogo.", log.any { dd(it) >= 4 }),
        Conquista("Quintuple-​double", Icons.Filled.Filter5, "10+ nas cinco estatísticas no mesmo jogo. Raríssimo!", log.any { dd(it) >= 5 }),
        Conquista("Cestinha", Icons.Filled.GpsFixed, "20+ pontos em um único jogo.", log.any { it.s("points") >= 20 }),
        Conquista("Bombardeiro", Icons.Filled.RocketLaunch, "3 ou mais cestas de três em um único jogo.", log.any { it.s("threePointers") >= 3 }),
        Conquista("Muralha", Icons.Filled.Shield, "5 ou mais tocos em um único jogo.", log.any { it.s("blocks") >= 5 }),
        Conquista("Mãos rápidas", Icons.Filled.Bolt, "5 ou mais roubos de bola em um único jogo.", log.any { it.s("steals") >= 5 }),
        Conquista("Garçom", Icons.Filled.Handshake, "8 ou mais assistências em um único jogo.", log.any { it.s("assists") >= 8 }),
        Conquista("Em chamas", Icons.Filled.LocalFireDepartment, "3 jogos seguidos com 10 ou mais pontos.", emChamas),
        Conquista("Rival dominado", Icons.Filled.SportsMma, "Venceu o mesmo adversário 3 ou mais vezes no confronto direto.", (vitoriasPorRival.values.maxOrNull() ?: 0) >= 3),
        Conquista("MVP", Icons.Filled.Star, "Foi MVP de pelo menos 1 jogo.", mvps >= 1),
        Conquista("MVP em série", Icons.Filled.AutoAwesome, "Foi MVP em 3 ou mais jogos diferentes.", mvps >= 3),
        Conquista("Artilheiro", Icons.Filled.EmojiEvents, "100 pontos somados na carreira.", total("points") >= 100),
        Conquista("Reboteiro", Icons.Filled.FitnessCenter, "50 rebotes somados na carreira.", total("rebounds") >= 50),
        Conquista("Assistente", Icons.Filled.Groups, "50 assistências somadas na carreira.", total("assists") >= 50),
        Conquista("Xerife", Icons.Filled.LocalPolice, "25 tocos somados na carreira.", total("blocks") >= 25),
        Conquista("Ladrão de bolas", Icons.Filled.BackHand, "25 roubos de bola somados na carreira.", total("steals") >= 25),
        Conquista("Veterano", Icons.Filled.MilitaryTech, "10 jogos disputados.", log.size >= 10),
        Conquista("Mão de três", Icons.Filled.TrackChanges, "20 cestas de três somadas na carreira.", total("threePointers") >= 20),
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
    val empate get() = meu == dele
}

private fun confrontos(games: List<Game>, eu: String, ele: String): List<Confronto> = games.mapNotNull { g ->
    val a = g.players.firstOrNull { it.uid == eu } ?: return@mapNotNull null
    val b = g.players.firstOrNull { it.uid == ele } ?: return@mapNotNull null
    if (a.team == b.team) return@mapNotNull null
    val meu = if (a.team == "A") g.teamA.score else g.teamB.score
    val dele = if (a.team == "A") g.teamB.score else g.teamA.score
    Confronto(g.id, g.date, meu, dele)
}

private enum class PeriodoFicha(val rotulo: String) { Mes("Mês"), Ano("Ano"), Tudo("Sempre") }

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
    var pagina by rememberSaveable(periodo) { mutableIntStateOf(0) }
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

    val p = perfil
    if (grupo == null || p == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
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
    val carreira = averages(logTodo)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        // ---------------------------------------------------------- topo
        Cabecalho(p, souEu = uid == state.uid, onBack = nav.voltar)

        // resumo da carreira, sobreposto ao topo
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).offset(y = (-34).dp),
        ) {
            Row(Modifier.padding(vertical = 16.dp)) {
                val jogos = carreira?.games ?: 0
                Resumo("$jogos", if (jogos == 1) "jogo" else "jogos", Modifier.weight(1f))
                Divisor()
                Resumo(if (jogos == 0) "–" else "${(carreira!!.wins * 100) / jogos}%", "vitórias", Modifier.weight(1f))
                Divisor()
                Resumo("${carreira?.mvps ?: 0}", "MVP", Modifier.weight(1f), destaque = (carreira?.mvps ?: 0) > 0)
                Divisor()
                Resumo(carreira?.perGame?.get("points")?.umaCasa() ?: "–", "pontos/jogo", Modifier.weight(1f))
            }
        }

        Column(Modifier.offset(y = (-14).dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // ---------------------------------------------------------- médias
            Bloco("Médias por jogo", acao = { Abas(PeriodoFicha.entries.map { it.rotulo }, periodo.ordinal) { periodo = PeriodoFicha.entries[it] } }) {
                if (med == null) {
                    Vazio(when (periodo) { PeriodoFicha.Mes -> "Nenhum jogo neste mês."; PeriodoFicha.Ano -> "Nenhum jogo neste ano."; else -> "Ainda não jogou nenhum jogo." })
                } else {
                    val pm = log.sumOf { it.ownScore - it.oppScore }.toDouble() / log.size
                    val itens = listOf(
                        Triple("Pontos", med.perGame.getValue("points").umaCasa(), true),
                        Triple("Rebotes", med.perGame.getValue("rebounds").umaCasa(), false),
                        Triple("Assist.", med.perGame.getValue("assists").umaCasa(), false),
                        Triple("Tocos", med.perGame.getValue("blocks").umaCasa(), false),
                        Triple("Roubos", med.perGame.getValue("steals").umaCasa(), false),
                        Triple("Saldo", (if (pm > 0) "+" else "") + pm.umaCasa(), false),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itens.chunked(3).forEach { linha ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                linha.forEach { (rot, v, dest) -> TileNumero(v, rot, dest, Modifier.weight(1f)) }
                            }
                        }
                    }
                    Text(
                        "${med.games} ${if (med.games == 1) "jogo" else "jogos"} · ${med.wins} ${if (med.wins == 1) "vitória" else "vitórias"}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }

            // ---------------------------------------------------------- jogo a jogo
            if (log.isNotEmpty()) {
                val paginas = (log.size + POR_PAGINA - 1) / POR_PAGINA
                val atual = pagina.coerceIn(0, paginas - 1)
                Bloco("Jogo a jogo", acao = {
                    Text("${log.size} jogos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }) {
                    AnimatedContent(
                        targetState = atual,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(tween(220)) { it * dir / 4 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(180)) { -it * dir / 4 } + fadeOut(tween(180)))
                        },
                        label = "pagina",
                    ) { pg ->
                        Column {
                            log.drop(pg * POR_PAGINA).take(POR_PAGINA).forEachIndexed { i, g ->
                                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)))
                                LinhaJogo(g) { nav.abrir("jogo/${g.gameId}") }
                            }
                        }
                    }
                    if (paginas > 1) {
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            BotaoSeta(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Página anterior", atual > 0) { pagina = atual - 1 }
                            Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (paginas <= 7) {
                                    repeat(paginas) { i ->
                                        Box(
                                            Modifier.size(if (i == atual) 18.dp else 7.dp, 7.dp).clip(CircleShape)
                                                .background(if (i == atual) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                                .clickable { pagina = i },
                                        )
                                    }
                                } else {
                                    Text("${atual + 1} de $paginas", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            BotaoSeta(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próxima página", atual < paginas - 1) { pagina = atual + 1 }
                        }
                    }
                }
            }

            // ---------------------------------------------------------- confronto direto
            if (h2h != null) {
                Bloco("Confronto direto") {
                    if (h2h.isEmpty()) {
                        Vazio("Vocês ainda não jogaram um contra o outro.")
                    } else {
                        val v = h2h.count { it.venci }
                        val d = h2h.count { !it.venci && !it.empate }
                        val eu = grupo.profiles[state.uid]
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Foto(eu?.displayName ?: state.name, eu?.photoURL?.ifBlank { null } ?: state.photoUrl, 48.dp)
                                Text("Você", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$v", fontSize = 40.sp, fontWeight = FontWeight.Black, color = if (v >= d) Vitoria else MaterialTheme.colorScheme.onSurface)
                                Text("  ×  ", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$d", fontSize = 40.sp, fontWeight = FontWeight.Black, color = if (d > v) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                            }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Foto(p.nome, p.foto, 48.dp)
                                Text(p.nome, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                        val frac by animateFloatAsState(if (v + d == 0) 0.5f else v.toFloat() / (v + d), tween(600), label = "h2h")
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(6.dp).clip(RoundedCornerShape(3.dp))) {
                            if (frac > 0f) Box(Modifier.weight(frac).fillMaxHeight().background(Vitoria))
                            if (frac < 1f) Box(Modifier.weight(1f - frac).fillMaxHeight().background(MaterialTheme.colorScheme.error.copy(alpha = 0.75f)))
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            h2h.take(8).forEach { c ->
                                val cor = if (c.venci) Vitoria else if (c.empate) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                Surface(
                                    shape = RoundedCornerShape(10.dp), color = cor.copy(alpha = 0.1f),
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { nav.abrir("jogo/${c.gameId}") },
                                ) {
                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${c.meu}-${c.dele}", fontWeight = FontWeight.Bold, color = cor)
                                        Text(c.data.diaCurto(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------- desafios
            Bloco("Desafios", acao = {
                val r = recordes.orEmpty()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, null, tint = Ouro, modifier = Modifier.size(16.dp))
                    Text(" ${estrelasDe(DESAFIOS, r)} de $TOTAL_ESTRELAS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }) {
                val r = recordes
                if (r == null) {
                    Vazio("Carregando…")
                } else {
                    Row(Modifier.fillMaxWidth()) {
                        FUNDAMENTOS.forEach { f ->
                            val lista = desafiosDe(f.id)
                            val feito = estrelasDe(lista, r)
                            val max = lista.size * 3
                            val cor = Color(drill(f.id).cor)
                            val prog by animateFloatAsState(feito.toFloat() / max, tween(700), label = "anel")
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.foundation.Canvas(Modifier.size(52.dp)) {
                                        val w = 5.dp.toPx()
                                        val arco = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
                                        val o = androidx.compose.ui.geometry.Offset(w / 2, w / 2)
                                        drawArc(cor.copy(alpha = 0.15f), 0f, 360f, false, o, arco, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                                        if (prog > 0f) drawArc(cor, -90f, 360f * prog, false, o, arco, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = StrokeCap.Round))
                                    }
                                    Text("$feito", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Text(
                                    f.titulo, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, letterSpacing = 0.sp), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------- conquistas
            val ganhas = medalhas.count { it.ganhou }
            Bloco("Conquistas", acao = {
                Text("$ganhas de ${medalhas.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }) {
                LinearProgressIndicator(
                    progress = { ganhas.toFloat() / medalhas.size },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = Ouro, trackColor = Ouro.copy(alpha = 0.15f), drawStopIndicator = {}, gapSize = 0.dp,
                )
                Spacer(Modifier.height(14.dp))
                // conquistadas primeiro
                val ordem = medalhas.sortedByDescending { it.ganhou }
                ordem.chunked(4).forEach { linha ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        linha.forEach { c -> Medalha(c, Modifier.weight(1f)) { conquistaAberta = c } }
                        repeat(4 - linha.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(8.dp))
        }
    }

    conquistaAberta?.let { c ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { conquistaAberta = null },
            icon = { MedalhaIcone(c, 64.dp) },
            title = { Text(c.titulo) },
            text = { Text(c.descricao + if (c.ganhou) "\n\nConquistada." else "\n\nAinda não conquistada.", textAlign = TextAlign.Center) },
            confirmButton = { TextButton(onClick = { conquistaAberta = null }) { Text("Fechar") } },
        )
    }
}

// ---------------------------------------------------------------- peças

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Cabecalho(p: FichaPerfil, souEu: Boolean, onBack: () -> Unit) {
    val creme = Color(0xFFF3EBDD)
    Box(Modifier.fillMaxWidth().background(heroBrush())) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = creme) }
                Spacer(Modifier.weight(1f))
                if (souEu) Text("SEU PERFIL", style = MaterialTheme.typography.labelSmall, color = heroLabel(), modifier = Modifier.padding(end = 16.dp))
            }
            Box(
                Modifier.size(112.dp).border(3.dp, Brush.sweepGradient(listOf(heroLabel(), creme, heroLabel())), CircleShape).padding(6.dp),
                contentAlignment = Alignment.Center,
            ) { Foto(p.nome, p.foto, 100.dp) }
            Spacer(Modifier.height(12.dp))
            Text(p.nome, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = creme, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
            val detalhes = listOfNotNull(p.idade?.let { "$it anos" }, p.altura?.let { "${it / 100},${"%02d".format(it % 100)} m" }, p.peso?.let { "$it kg" }, p.cidade.ifBlank { null })
            if (detalhes.isNotEmpty()) {
                Text(detalhes.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium, color = creme.copy(alpha = 0.75f), modifier = Modifier.padding(top = 2.dp))
            }
            if (p.posicoes.isNotEmpty()) {
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    p.posicoes.forEach { id ->
                        Surface(shape = RoundedCornerShape(50), color = creme.copy(alpha = 0.12f), border = BorderStroke(1.dp, creme.copy(alpha = 0.25f))) {
                            Text(
                                POSICOES.firstOrNull { it.first == id }?.second ?: id,
                                style = MaterialTheme.typography.labelMedium, color = creme,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Resumo(valor: String, rotulo: String, modifier: Modifier, destaque: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = if (destaque) Ouro else MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun Divisor() = Box(Modifier.width(1.dp).height(36.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)))

/** Bloco da ficha: título simples, ação à direita e conteúdo num cartão. */
@Composable
private fun Bloco(titulo: String, acao: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                acao?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun Vazio(texto: String) =
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))

/** Seletor em pílula (Mês / Ano / Sempre). */
@Composable
private fun Abas(opcoes: List<String>, selecionada: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)).padding(3.dp),
    ) {
        opcoes.forEachIndexed { i, o ->
            val sel = i == selecionada
            Box(
                Modifier.clip(RoundedCornerShape(50))
                    .background(if (sel) MaterialTheme.colorScheme.secondary else Color.Transparent)
                    .clickable { onChange(i) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(o, style = MaterialTheme.typography.labelMedium, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TileNumero(valor: String, rotulo: String, destaque: Boolean, modifier: Modifier) {
    val cor = MaterialTheme.colorScheme.secondary
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(if (destaque) cor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = if (destaque) cor else MaterialTheme.colorScheme.onSurface)
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BotaoSeta(icone: ImageVector, descricao: String, ativo: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = ativo) {
        Box(
            Modifier.size(34.dp).clip(CircleShape)
                .background(if (ativo) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, descricao, tint = if (ativo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun LinhaJogo(g: GameLogEntry, onClick: () -> Unit) {
    val cor = if (g.won) Vitoria else if (g.tied) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(cor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Text(if (g.won) "V" else if (g.tied) "E" else "D", fontWeight = FontWeight.Black, color = cor, fontSize = 16.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${g.ownScore} – ${g.oppScore}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (g.isMvp) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.Star, "MVP", tint = Ouro, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                "${g.date.diaCurto()} · vs ${g.oppTeam}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        listOf("points" to "PTS", "rebounds" to "REB", "assists" to "AST").forEach { (k, l) ->
            Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${g.stats[k] ?: 0}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(l, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MedalhaIcone(c: Conquista, tamanho: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(tamanho).clip(CircleShape)
            .background(
                if (c.ganhou) Brush.linearGradient(listOf(Color(0xFFF2C14E), Color(0xFFC9861A)))
                else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)),
            )
            .let { if (!c.ganhou) it.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape) else it },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            c.icone, null, modifier = Modifier.size(tamanho * 0.5f),
            tint = if (c.ganhou) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        )
    }
}

@Composable
private fun Medalha(c: Conquista, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MedalhaIcone(c, 52.dp)
        Text(
            c.titulo, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp),
            fontWeight = if (c.ganhou) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = if (c.ganhou) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
    }
}
