package com.basqueteac.app.ui.jogo

import android.content.Intent
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.MenuBook
import com.basqueteac.app.data.consequenciaFalta
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.basqueteac.app.R
import com.basqueteac.app.data.Acao
import com.basqueteac.app.data.GameRepository
import com.basqueteac.app.data.GroupRepository
import com.basqueteac.app.data.LIMITE_DESFAZER
import com.basqueteac.app.data.LiveGame
import com.basqueteac.app.data.LiveLine
import com.basqueteac.app.data.Profile
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.averages
import com.basqueteac.app.data.descricao
import com.basqueteac.app.data.inversa
import com.basqueteac.app.data.mvpAoVivo
import com.basqueteac.app.data.perfisDe
import com.basqueteac.app.data.playerLog
import com.basqueteac.app.data.sortearTimes
import com.basqueteac.app.ui.Chip
import com.basqueteac.app.ui.ComoChegar
import com.basqueteac.app.ui.Confirmar
import com.basqueteac.app.ui.Foto
import com.basqueteac.app.ui.LocalNav
import com.basqueteac.app.ui.SITE_URL
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import com.basqueteac.app.ui.diaHora
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Year

private val STATS_LINHA = listOf("rebounds" to "REB", "assists" to "AST", "blocks" to "BLO", "steals" to "ROU")
private val COR_B = Color(0xFF3B82F6)

@Composable
private fun corTime(t: String) = if (t == "A") MaterialTheme.colorScheme.secondary else COR_B

/** Toca um som curto do res/raw (apito, buzina). */
internal class Sons(private val ctx: android.content.Context) {
    private val tocando = mutableListOf<MediaPlayer>()
    fun tocar(@RawRes id: Int) {
        runCatching {
            MediaPlayer.create(ctx, id)?.apply {
                tocando += this
                setOnCompletionListener { it.release(); tocando.remove(it) }
                start()
            }
        }
    }
    fun soltar() { tocando.forEach { runCatching { it.release() } }; tocando.clear() }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun JogoScreen(state: AppState.SignedIn, gameId: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val repo = remember { GameRepository() }

    val jogoFlow = remember(gameId) { repo.observarJogo(gameId) }
    val linhasFlow = remember(gameId) { repo.observarLinhas(gameId) }
    var carregou by remember { mutableStateOf(false) }
    val jogo by jogoFlow.collectAsState(initial = null)
    val linhas by linhasFlow.collectAsState(initial = emptyList())
    LaunchedEffect(jogoFlow) { jogoFlow.collect { carregou = true } }

    var perfis by remember { mutableStateOf<Map<String, Profile>>(emptyMap()) }
    val chaveRoster = jogo?.let { (it.roster + it.teamA.players + it.teamB.players).toSortedSet().joinToString(",") }.orEmpty()
    LaunchedEffect(chaveRoster) {
        if (chaveRoster.isNotEmpty()) perfis = perfisDe(chaveRoster.split(","))
    }
    fun nome(uid: String) = perfis[uid]?.displayName ?: "Jogador"
    fun nomeCurto(uid: String) = nome(uid)

    // Ações marcadas neste aparelho (para desfazer)
    var pilha by remember { mutableStateOf(listOf<Acao>()) }
    var desfazendo by remember { mutableStateOf(false) }
    var selecionado by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmaFim by remember { mutableStateOf(false) }
    var confirmaExcluir by remember { mutableStateOf(false) }
    var ajustesAbertos by rememberSaveable { mutableStateOf(false) }
    var trocando by remember { mutableStateOf<String?>(null) }

    val sons = remember { Sons(ctx) }
    DisposableEffect(Unit) { onDispose { sons.soltar() } }

    fun marcar(a: Acao, registrar: Boolean = true) {
        if (registrar) pilha = (pilha + a).takeLast(LIMITE_DESFAZER)
        val jg = jogo
        if (a is Acao.Falta && a.value > 0 && jg != null) {
            val r = jg.regras
            val doJogador = (linhas.firstOrNull { it.uid == a.uid }?.fouls ?: 0) + 1
            val doTime = jg.team(a.team).fouls + 1
            val msg = when {
                r.limiteFaltas != null && doJogador >= r.limiteFaltas -> "${nomeCurto(a.uid)} chegou a $doJogador faltas e está excluído do jogo."
                else -> consequenciaFalta(doTime, jg.modalidade, r)?.let { "Falta nº $doTime do time: $it" }
            }
            if (msg != null) aviso(msg)
        }
        scope.launch {
            runCatching { repo.aplicar(gameId, a) }.onFailure { aviso("Sem conexão: a marcação não foi salva.") }
        }
    }

    fun desfazer() {
        val ultima = pilha.lastOrNull() ?: return
        if (desfazendo) return
        desfazendo = true
        pilha = pilha.dropLast(1)
        scope.launch {
            runCatching { repo.aplicar(gameId, ultima.inversa()) }
            desfazendo = false
        }
    }

    fun trocarTime(uid: String) {
        val l = linhas.firstOrNull { it.uid == uid } ?: return
        if (trocando != null) return
        trocando = uid
        scope.launch {
            runCatching { repo.trocarDeTime(gameId, uid, l.team) }.onFailure { aviso("Não foi possível trocar o jogador de time.") }
            trocando = null
        }
    }

    val j = jogo
    if (j == null) {
        TelaInterna("Jogo", "Jogos") {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
                if (carregou) TextoVazio("Jogo não encontrado (pode ter sido excluído).") else CircularProgressIndicator()
            }
        }
        return
    }

    val mvp = if (j.isFinished) mvpAoVivo(linhas) else null
    val vencedor = if (j.isFinished) when {
        j.teamA.score > j.teamB.score -> "A"
        j.teamB.score > j.teamA.score -> "B"
        else -> null
    } else null
    val alvoAtingido = j.regras.pontosVitoria?.takeIf { !j.emProrrogacao }?.let { alvo ->
        when {
            j.teamA.score >= alvo -> j.teamA.name
            j.teamB.score >= alvo -> j.teamB.name
            else -> null
        }
    }
    val venceuProrrogacao = j.baseProrrogacao?.takeIf { j.emProrrogacao }?.let { (ba, bb) ->
        val n = j.regras.pontosProrrogacao ?: return@let null
        when {
            j.teamA.score - ba >= n -> j.teamA.name
            j.teamB.score - bb >= n -> j.teamB.name
            else -> null
        }
    }
    fun linhasDo(t: String) = linhas.filter { it.team == t }.sortedByDescending { it.points }

    TelaInterna(
        titulo = "${j.teamA.name} x ${j.teamB.name}",
        rotulo = when (j.status) { "live" -> "● Ao vivo"; "finished" -> "Finalizado"; else -> "Agendado" },
        acoes = {
            IconButton(onClick = { nav.abrir("regras/${j.modalidade?.id ?: "racha"}") }) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, "Regras")
            }
            IconButton(onClick = {
                scope.launch {
                    runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { gerarSumula(ctx, j, linhas, perfis) } }
                        .onSuccess { compartilharSumula(ctx, it) }
                        .onFailure { aviso("Não foi possível gerar a súmula.") }
                }
            }) { Icon(Icons.Filled.PictureAsPdf, "Súmula em PDF") }
            if (j.status == "finished") IconButton(onClick = {
                scope.launch {
                    runCatching { baixarCartao(ctx, j.id) }
                        .onSuccess { compartilharCartao(ctx, it) }
                        .onFailure { aviso("Não foi possível gerar o cartão. Confira a internet.") }
                }
            }) { Icon(Icons.Filled.Image, "Cartão para o Instagram") }
            IconButton(onClick = {
                val texto = "Confere o jogo: ${j.teamA.name} ${j.teamA.score} x ${j.teamB.score} ${j.teamB.name}\n$SITE_URL/app/game/${j.id}"
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto), "Compartilhar jogo"))
            }) { Icon(Icons.Filled.Share, "Compartilhar") }
        },
    ) {
        Placar(j, vencedor)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (j.isLive && pilha.isNotEmpty()) {
                item {
                    val u = pilha.last()
                    OutlinedButton(
                        onClick = ::desfazer, enabled = !desfazendo,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Desfazer: ${u.descricao()} ${nome(u.uid)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (alvoAtingido != null && j.isLive) {
                item {
                    Aviso("$alvoAtingido chegou a ${j.regras.pontosVitoria} pontos e venceu!") {
                        TextButton(onClick = { confirmaFim = true }) { Text("Encerrar jogo", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            if (venceuProrrogacao != null && j.isLive) {
                item {
                    Aviso("$venceuProrrogacao venceu na prorrogação!") {
                        TextButton(onClick = { confirmaFim = true }) { Text("Encerrar jogo", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            if (mvp != null) {
                item { Aviso("MVP: ${mvp.first.joinToString(" e ") { nome(it) }} (${mvp.second} na soma geral)") }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Info(Icons.Filled.CalendarMonth, j.date.diaHora())
                    if (j.location.isNotBlank()) Info(Icons.Filled.Place, j.location)
                    if (j.modalidade != null) Info(iconeModalidade(j.modalidade), j.modalidade.titulo)
                    resumoRegras(j.modalidade, j.regras).take(if (j.modalidade == null) 1 else 2).forEach { (ic, t) -> Info(ic, t) }
                }
            }
            if (j.isScheduled && (j.location.isNotBlank() || j.endereco.isNotBlank())) item { ComoChegar(j.location, j.endereco, j.localGeo, "Como chegar ao jogo") }

            // MONTAR OS TIMES
            if (j.isScheduled && j.needsTeamSetup) {
                item { MontarTimes(j, perfis, repo, gameId) }
            }
            if (j.isScheduled && !j.needsTeamSetup) {
                item {
                    Button(
                        onClick = { scope.launch { runCatching { repo.iniciar(gameId) }.onFailure { aviso("Não foi possível iniciar.") } } },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    ) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Iniciar jogo", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (j.isLive) item {
                RelogioJogo(
                    j, sons,
                    onProximoPeriodo = { novo -> scope.launch { runCatching { repo.mudarPeriodo(j, novo) }.onFailure { aviso("Sem conexão: o período não mudou.") } } },
                    onPedidoTempo = { t -> scope.launch { runCatching { repo.pedidoDeTempo(gameId, t, 1) } } },
                    onEncerrar = { confirmaFim = true },
                )
            }

            if (!j.needsTeamSetup) {
                if (j.isLive) {
                    item {
                        Text(
                            "Toque num jogador para marcar pontos e estatísticas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }
                }
                listOf("A", "B").forEach { t ->
                    item(key = "time$t") {
                        TabelaTime(j.team(t).name, j.team(t).score, t, linhasDo(t), perfis, mvp?.first.orEmpty(), j.isLive, faltas = j.modalidade != null, limite = j.regras.limiteFaltas) { selecionado = it }
                    }
                }
                if (linhas.any { it.switchedTeams }) {
                    item {
                        Text(
                            "⇄ trocou de time durante o jogo: os pontos contam no placar do time em que foram feitos; o total mostra o placar oficial.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (j.isLive) {
                item {
                    Button(
                        onClick = { confirmaFim = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.Filled.Flag, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Encerrar jogo", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // AJUSTES
            if (!j.isFinished || j.isScheduled) {
                item {
                    Ajustes(
                        j = j, aberto = ajustesAbertos, onToggle = { ajustesAbertos = !ajustesAbertos },
                        linhas = linhas, nome = ::nome, trocando = trocando, onTrocar = ::trocarTime,
                        podeExcluir = j.isScheduled && j.createdBy == state.uid,
                        onExcluir = { confirmaExcluir = true },
                        onAlvo = { v -> scope.launch { runCatching { repo.alvo(gameId, v, j.regrasSalvas != null) } } },
                        onNomes = { a, b -> scope.launch { runCatching { repo.nomes(gameId, a, b) } } },
                    )
                }
            }
        }
    }

    // PAINEL DO JOGADOR
    val sel = linhas.firstOrNull { it.uid == selecionado }
    if (sel != null && j.isLive) {
        ModalBottomSheet(onDismissRequest = { selecionado = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            PainelJogador(
                j = j, l = sel, linhas = linhas, nome = ::nome,
                ultima = pilha.lastOrNull(), desfazendo = desfazendo, trocando = trocando,
                onSelecionar = { selecionado = it },
                onMarcar = { marcar(it) },
                onDesfazer = ::desfazer,
                onTrocar = { trocarTime(sel.uid) },
            )
        }
    }

    if (confirmaFim) {
        Confirmar(
            "Encerrar o jogo?",
            "${j.teamA.name} ${j.teamA.score} × ${j.teamB.score} ${j.teamB.name}\n\nO placar e as estatísticas ficam salvos e entram no ranking. Não dá para voltar ao jogo depois.",
            "Encerrar",
            onConfirm = {
                confirmaFim = false
                selecionado = null
                pilha = emptyList()
                scope.launch {
                    // Pelo servidor (avisa os jogadores); sem internet, grava direto no aparelho.
                    if (!com.basqueteac.app.data.Avisos.finalizarJogo(gameId)) runCatching { repo.encerrar(gameId) }.onFailure { aviso("Não foi possível encerrar.") }
                }
            },
            onDismiss = { confirmaFim = false },
            cancelar = "Continuar jogando",
        )
    }
    if (confirmaExcluir) {
        Confirmar(
            "Excluir este jogo?",
            "${j.teamA.name} × ${j.teamB.name}, ${j.date.diaHora()}.\n\nO jogo some da lista para todo mundo e não dá para desfazer.",
            "Excluir",
            perigo = true,
            onConfirm = {
                confirmaExcluir = false
                scope.launch {
                    runCatching { repo.excluir(gameId, linhas.map { it.uid }) }
                        .onSuccess { nav.voltar() }
                        .onFailure { aviso("Só quem criou o jogo pode excluí-lo.") }
                }
            },
            onDismiss = { confirmaExcluir = false },
        )
    }
}

@Composable
private fun Placar(j: LiveGame, vencedor: String?) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LadoPlacar(j, "A", vencedor, Modifier.weight(1f))
                Text("×", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp))
                LadoPlacar(j, "B", vencedor, Modifier.weight(1f))
            }
            if (j.modalidade != null && !j.isFinished && j.regras.controlaFaltas) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    listOf("A", "B").forEach { t -> FaltasTime(j, t, Modifier.weight(1f)) }
                }
            }
            if (j.regras.pontosVitoria != null && !j.isFinished && !j.emProrrogacao) {
                Text(
                    "Vence quem chegar a ${j.regras.pontosVitoria} pontos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun LadoPlacar(j: LiveGame, t: String, vencedor: String?, modifier: Modifier) {
    val time = j.team(t)
    val perdeu = vencedor != null && vencedor != t
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            time.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = if (perdeu) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "${time.score}",
            fontSize = 56.sp, lineHeight = 60.sp, fontWeight = FontWeight.ExtraBold,
            color = if (perdeu) MaterialTheme.colorScheme.onSurfaceVariant else corTime(t),
        )
        val alvo = j.regras.pontosVitoria
        if (alvo != null && !j.isFinished && !j.emProrrogacao) {
            LinearProgressIndicator(
                progress = { (time.score.toFloat() / alvo).coerceIn(0f, 1f) },
                color = corTime(t),
                modifier = Modifier.fillMaxWidth(0.8f).height(6.dp),
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun FaltasTime(j: LiveGame, t: String, modifier: Modifier) {
    val r = j.regras
    val n = j.team(t).fouls
    val bonus = r.faltaBonus != null && n >= r.faltaBonus - 1
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Faltas $n", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (bonus) {
            Spacer(Modifier.width(6.dp))
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.error) {
                Text("Bônus", Modifier.padding(horizontal = 8.dp, vertical = 1.dp), style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun Info(icone: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Icon(icone, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Aviso(texto: String, acao: (@Composable () -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            com.basqueteac.app.ui.IconeEmCaixa(androidx.compose.material.icons.Icons.Filled.EmojiEvents, MaterialTheme.colorScheme.secondary, 32.dp)
            androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
            Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            acao?.invoke()
        }
    }
}

// ---------------------------------------------------------------- montar times

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MontarTimes(j: LiveGame, perfis: Map<String, Profile>, repo: GameRepository, gameId: String) {
    val scope = rememberCoroutineScope()
    val aviso = avisar()
    var times by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var equilibrar by rememberSaveable { mutableStateOf(true) }
    var sorteando by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }

    fun girar(uid: String) {
        times = when (times[uid]) {
            null -> times + (uid to "A")
            "A" -> times + (uid to "B")
            else -> times - uid
        }
    }

    fun sortear() {
        sorteando = true
        scope.launch {
            val notas = if (equilibrar) runCatching {
                val ano = Year.now(ZONA).value
                val temporada = GroupRepository().load().finished.filter { it.date.atZone(ZONA).year == ano }
                j.roster.associateWith { uid -> averages(playerLog(temporada, uid))?.perGame?.get("points") ?: 0.0 }
            }.getOrDefault(emptyMap()) else emptyMap()
            val (a, b) = sortearTimes(j.roster, notas)
            times = a.associateWith { "A" } + b.associateWith { "B" }
            sorteando = false
        }
    }

    val semTime = j.roster.filter { it !in times }
    val podeConfirmar = times.values.contains("A") && times.values.contains("B")

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Groups, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(6.dp))
                Text("Montar os times", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${j.roster.size} confirmados", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = ::sortear, enabled = !sorteando) {
                    Icon(Icons.Filled.Casino, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (sorteando) "Sorteando…" else "Sortear times")
                }
                Spacer(Modifier.width(8.dp))
                Row(Modifier.clickable { equilibrar = !equilibrar }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(equilibrar, { equilibrar = it })
                    Text("Equilibrar pelo PPG", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A", "B").forEach { t ->
                    val nomes = j.roster.filter { times[it] == t }
                    Column(
                        Modifier.weight(1f)
                            .background(corTime(t).copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                    ) {
                        Text(
                            "${j.team(t).name} · ${nomes.size}",
                            style = MaterialTheme.typography.labelLarge, color = corTime(t),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        if (nomes.isEmpty()) Text("Ninguém ainda", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        nomes.forEach { uid -> ChipJogador(perfis[uid], corTime(t)) { girar(uid) } }
                    }
                }
            }
            if (semTime.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Sem time · ${semTime.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    semTime.forEach { uid -> ChipJogador(perfis[uid], null, compacto = true) { girar(uid) } }
                }
            }
            Text(
                "Toque num jogador para trocar: sem time → ${j.teamA.name} → ${j.teamB.name}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            Button(
                onClick = {
                    salvando = true
                    scope.launch {
                        runCatching {
                            repo.confirmarTimes(gameId, j.roster.filter { times[it] == "A" }, j.roster.filter { times[it] == "B" })
                        }.onFailure { aviso("Não foi possível salvar os times.") }
                        salvando = false
                    }
                },
                enabled = podeConfirmar && !salvando,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) { Text("Confirmar times", style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
private fun ChipJogador(p: Profile?, cor: Color?, compacto: Boolean = false, onClick: () -> Unit) {
    val nome = p?.displayName ?: "Jogador"
    Surface(
        shape = RoundedCornerShape(50),
        color = cor?.copy(alpha = 0.14f) ?: MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, cor ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.padding(vertical = 3.dp).let { if (compacto) it else it.fillMaxWidth() }.clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Foto(nome, p?.photoURL.orEmpty(), 26.dp)
            Spacer(Modifier.width(6.dp))
            Text(nome, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------------------------------------------------------------- tabelas

@Composable
private fun TabelaTime(
    titulo: String, placar: Int, t: String, linhas: List<LiveLine>, perfis: Map<String, Profile>,
    mvp: Set<String>, editavel: Boolean, faltas: Boolean = false, limite: Int? = null, onSelect: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(vertical = 12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(corTime(t), RoundedCornerShape(50)))
                Spacer(Modifier.width(8.dp))
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$placar", style = MaterialTheme.typography.titleLarge, color = corTime(t))
            }
            Spacer(Modifier.height(6.dp))
            LinhaTabela("Jogador", listOf("PTS", "REB", "AST", "BLO", "ROU") + if (faltas) listOf("FAL") else emptyList(), cabecalho = true)
            HorizontalDivider()
            if (linhas.isEmpty()) TextoVazio("Nenhum jogador.", Modifier.padding(horizontal = 16.dp))
            linhas.forEach { l ->
                val p = perfis[l.uid]
                LinhaTabela(
                    nome = (p?.displayName ?: "Jogador") + (if (l.switchedTeams) " ⇄" else "") + (if (l.uid in mvp) " ★" else ""),
                    valores = (listOf(l.points, l.rebounds, l.assists, l.blocks, l.steals) + if (faltas) listOf(l.fouls) else emptyList()).map { "$it" },
                    alerta = limite != null && l.fouls >= limite,
                    foto = p,
                    onClick = if (editavel) ({ onSelect(l.uid) }) else null,
                )
            }
            if (linhas.size > 1) {
                HorizontalDivider()
                LinhaTabela(
                    "Total",
                    listOf("$placar") + (listOf<(LiveLine) -> Int>({ it.rebounds }, { it.assists }, { it.blocks }, { it.steals }) + if (faltas) listOf<(LiveLine) -> Int>({ it.fouls }) else emptyList()).map { f -> "${linhas.sumOf(f)}" },
                    cabecalho = true,
                )
            }
        }
    }
}

@Composable
private fun LinhaTabela(nome: String, valores: List<String>, cabecalho: Boolean = false, foto: Profile? = null, alerta: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = if (cabecalho) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (foto != null) {
                Foto(foto.displayName, foto.photoURL, 28.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                nome, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = if (cabecalho) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                color = if (cabecalho) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
        valores.forEachIndexed { i, v ->
            Text(
                v, Modifier.width(if (valores.size > 5) 32.dp else 36.dp), textAlign = TextAlign.Center,
                style = if (cabecalho) MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp) else MaterialTheme.typography.bodyMedium,
                fontWeight = if ((i == 0 || (alerta && i == valores.lastIndex)) && !cabecalho) FontWeight.ExtraBold else null,
                color = when {
                    cabecalho -> MaterialTheme.colorScheme.onSurfaceVariant
                    alerta && i == valores.lastIndex -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

// ---------------------------------------------------------------- painel do jogador

@Composable
private fun PainelJogador(
    j: LiveGame, l: LiveLine, linhas: List<LiveLine>, nome: (String) -> String,
    ultima: Acao?, desfazendo: Boolean, trocando: String?,
    onSelecionar: (String) -> Unit, onMarcar: (Acao) -> Unit, onDesfazer: () -> Unit, onTrocar: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(nome(l.uid), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${l.points} pts · ${l.threePointers} de 3", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        // troca de jogador sem fechar o painel
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("A", "B").forEach { t ->
                linhas.filter { it.team == t }.sortedByDescending { it.points }.forEach { o ->
                    val cor = corTime(t)
                    val ativo = o.uid == l.uid
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (ativo) cor else cor.copy(alpha = 0.10f),
                        contentColor = if (ativo) Color.White else cor,
                        modifier = Modifier.clickable { onSelecionar(o.uid) },
                    ) {
                        Text("${nome(o.uid)} ${o.points}", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        val r = j.regras
        val excluido = r.limiteFaltas != null && l.fouls >= r.limiteFaltas
        if (excluido) {
            Text(
                "Excluído: ${l.fouls} faltas. Precisa ser substituído.",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            r.valores.forEach { v ->
                Button(
                    onClick = { onMarcar(Acao.Pontos(l.uid, l.team, v)) },
                    modifier = Modifier.weight(1f).height(72.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = corTime(l.team)),
                ) { Text("+$v", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
            Text("Corrigir:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { onMarcar(Acao.Pontos(l.uid, l.team, -1)) }, enabled = l.points > 0) { Text("−1") }
            if (2 in r.valores && 3 !in r.valores) TextButton(onClick = { onMarcar(Acao.Pontos(l.uid, l.team, -2)) }, enabled = l.points >= 2) { Text("−2") }
            if (3 in r.valores) TextButton(onClick = { onMarcar(Acao.TiraTres(l.uid, l.team)) }, enabled = l.threePointers > 0) { Text("−3 (cesta de 3)") }
        }
        if (j.modalidade != null) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Faltas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        " ${l.fouls}" + (r.limiteFaltas?.let { " de $it" } ?: ""),
                        style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f),
                        color = if (excluido) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    Text("time: ${j.team(l.team).fouls}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { onMarcar(Acao.Falta(l.uid, l.team, -1)) }, enabled = l.fouls > 0) { Text("−", fontSize = 22.sp) }
                    IconButton(
                        onClick = { onMarcar(Acao.Falta(l.uid, l.team, 1)) },
                        modifier = Modifier.background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f), RoundedCornerShape(50)),
                    ) { Text("+", fontSize = 22.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
                }
            }
        }
        // estatísticas 2×2
        STATS_LINHA.chunked(2).forEach { par ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                par.forEach { (campo, rotulo) ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(rotulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(" ${l.get(campo)}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onMarcar(Acao.Stat(l.uid, campo, -1)) }, enabled = l.get(campo) > 0) { Text("−", fontSize = 22.sp) }
                            IconButton(
                                onClick = { onMarcar(Acao.Stat(l.uid, campo, 1)) },
                                modifier = Modifier.background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), RoundedCornerShape(50)),
                            ) { Text("+", fontSize = 22.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (ultima != null) {
            OutlinedButton(onClick = onDesfazer, enabled = !desfazendo, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Desfazer: ${ultima.descricao()} ${nome(ultima.uid)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (j.gameType != "1v1") {
            TextButton(onClick = onTrocar, enabled = trocando == null, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.SwapHoriz, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (trocando == l.uid) "Trocando…" else "Trocar para ${j.team(if (l.team == "A") "B" else "A").name}")
            }
        }
    }
}

// ---------------------------------------------------------------- ajustes

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ajustes(
    j: LiveGame, aberto: Boolean, onToggle: () -> Unit,
    linhas: List<LiveLine>, nome: (String) -> String, trocando: String?, onTrocar: (String) -> Unit,
    podeExcluir: Boolean, onExcluir: () -> Unit,
    onAlvo: (Int?) -> Unit, onNomes: (String, String) -> Unit,
) {
    var nomeA by remember(j.teamA.name) { mutableStateOf(j.teamA.name) }
    var nomeB by remember(j.teamB.name) { mutableStateOf(j.teamB.name) }
    var outro by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Tune, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(8.dp))
            Text("Ajustes do jogo", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(if (aberto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
        }
        AnimatedVisibility(aberto) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                if (!j.isFinished) {
                    Text("Nomes das equipes", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(nomeA, { nomeA = it }, singleLine = true, modifier = Modifier.weight(1f))
                        Text("x")
                        OutlinedTextField(nomeB, { nomeB = it }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    if (nomeA.trim() != j.teamA.name || nomeB.trim() != j.teamB.name) {
                        TextButton(onClick = { onNomes(nomeA.trim().ifBlank { j.teamA.name }, nomeB.trim().ifBlank { j.teamB.name }) }) {
                            Icon(Icons.Filled.Edit, null, Modifier.size(16.dp))
                            Text(" Salvar nomes")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Pontos para vencer", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ALVOS.forEach { v -> Chip(j.targetScore == v, "$v") { onAlvo(v) } }
                        Chip(j.targetScore == null, "Livre") { onAlvo(null) }
                        j.targetScore?.takeIf { it !in ALVOS }?.let { Chip(true, "$it") {} }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            outro, { outro = it.filter(Char::isDigit).take(3) }, label = { Text("Outro") }, singleLine = true,
                            modifier = Modifier.width(110.dp),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        )
                        TextButton(onClick = { outro.toIntOrNull()?.takeIf { it > 0 }?.let(onAlvo); outro = "" }) { Text("Usar") }
                    }
                }
                if (j.gameType != "1v1" && !j.needsTeamSetup && !j.isFinished) {
                    Spacer(Modifier.height(10.dp))
                    Text("Trocar jogador de time", style = MaterialTheme.typography.labelLarge)
                    if (j.isLive) Text("Os pontos já marcados continuam no placar do time antigo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    linhas.sortedBy { it.team }.forEach { l ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = trocando == null) { onTrocar(l.uid) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(8.dp).background(corTime(l.team), RoundedCornerShape(50)))
                            Spacer(Modifier.width(8.dp))
                            Text(nome(l.uid), Modifier.weight(1f))
                            Text(
                                if (trocando == l.uid) "Trocando…" else "→ ${j.team(if (l.team == "A") "B" else "A").name}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
                if (podeExcluir) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onExcluir) {
                        Icon(Icons.Filled.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        Text(" Excluir jogo", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
