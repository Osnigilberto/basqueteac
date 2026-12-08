package com.basqueteac.app.ui.jogo

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Filter3
import androidx.compose.material.icons.filled.Filter5
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.GameRepository
import com.basqueteac.app.data.Avisos
import com.basqueteac.app.data.Modalidade
import com.basqueteac.app.data.Profile
import com.basqueteac.app.data.RegrasJogo
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.ui.BotaoPrincipal
import com.basqueteac.app.ui.Campo
import com.basqueteac.app.ui.Chip
import com.basqueteac.app.ui.DadosDoGrupo
import com.basqueteac.app.ui.Foto
import com.basqueteac.app.ui.IconeEmCaixa
import com.basqueteac.app.ui.LocalNav
import com.basqueteac.app.ui.Secao
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal val ALVOS = listOf(11, 15, 21, 30)
private val PRESETS_TIMES = listOf("Time Branco" to "Time Preto", "Time Verde" to "Time Amarelo", "Time Azul" to "Time Vermelho")

/** Modalidades na ordem da tela (o 3x3 sub-12 é uma chave dentro do 3x3). */
private val OPCOES = listOf(Modalidade.TRES, Modalidade.CINCO, Modalidade.MINI, Modalidade.RACHA, Modalidade.UM)

internal fun iconeModalidade(m: Modalidade?): ImageVector = when (m) {
    Modalidade.TRES, Modalidade.TRES_SUB12 -> Icons.Filled.Filter3
    Modalidade.CINCO -> Icons.Filled.Filter5
    Modalidade.MINI -> Icons.Filled.ChildCare
    Modalidade.UM -> Icons.Filled.Person
    else -> Icons.Filled.Groups
}

/** Opções de cada ajuste por modalidade (null = "sem"). */
private fun opcoesPontos(m: Modalidade): List<Int?> = when (m) {
    Modalidade.TRES, Modalidade.TRES_SUB12 -> listOf(21, 15, 10)
    Modalidade.CINCO, Modalidade.MINI -> listOf(null)
    Modalidade.UM -> listOf(11, 15, 21, null)
    Modalidade.RACHA -> listOf(null, 11, 15, 21, 30)
}

private fun opcoesMinutos(m: Modalidade): List<Int?> = when (m) {
    Modalidade.TRES, Modalidade.TRES_SUB12 -> listOf(10, 15, 21)
    Modalidade.CINCO -> listOf(10, 8, 6, 5)
    Modalidade.MINI -> listOf(8, 6, 10)
    Modalidade.UM, Modalidade.RACHA -> listOf(null, 10, 15, 20)
}

private fun opcoesPosse(m: Modalidade): List<Int?> = when (m) {
    Modalidade.TRES -> listOf(12, null)
    Modalidade.TRES_SUB12, Modalidade.MINI -> listOf(null, 24)
    Modalidade.CINCO -> listOf(24, null)
    Modalidade.UM -> listOf(14, 12, 24, null)
    Modalidade.RACHA -> listOf(24, 14, 12, null)
}

/** Próxima meia hora cheia. */
private fun proximaMeiaHora(): LocalDateTime {
    val agora = LocalDateTime.now(ZONA).withSecond(0).withNano(0)
    val m = agora.minute
    return when {
        m == 0 -> agora
        m <= 30 -> agora.withMinute(30)
        else -> agora.withMinute(0).plusHours(1)
    }
}

internal data class Jogador(val uid: String, val profile: Profile)

/** Frases curtas que descrevem as regras escolhidas. */
internal fun resumoRegras(m: Modalidade?, r: RegrasJogo): List<Pair<ImageVector, String>> = buildList {
    add(
        Icons.Filled.Flag to when {
            r.minutos != null && r.pontosVitoria != null -> "Vence quem fizer ${r.pontosVitoria} primeiro ou estiver na frente após ${r.minutos} min"
            r.minutos != null && r.periodos > 1 -> "${r.periodos} quartos de ${r.minutos} min · vence quem tiver mais pontos"
            r.minutos != null -> "Jogo de ${r.minutos} min · vence quem tiver mais pontos"
            r.pontosVitoria != null -> "Vence quem fizer ${r.pontosVitoria} pontos primeiro"
            else -> "Sem limite: você encerra o jogo quando quiser"
        },
    )
    add(
        Icons.Filled.Timer to if (r.posse != null) {
            "Posse de ${r.posse}s" + (r.posseCurta?.let { " (${it}s após rebote de ataque)" } ?: "")
        } else "Sem relógio de posse",
    )
    if (r.faltaBonus != null) {
        add(
            Icons.Filled.FrontHand to when (m) {
                Modalidade.TRES -> "A partir da 7ª falta do time: 2 lances livres; da 10ª: 2 lances + posse"
                else -> "A partir da ${r.faltaBonus}ª falta do time no quarto: 2 lances livres"
            } + (r.limiteFaltas?.let { " · $it faltas exclui o jogador" } ?: ""),
        )
    } else if (m == Modalidade.TRES_SUB12) {
        add(Icons.Filled.FrontHand to "Sem bônus de faltas: falta fora do arremesso volta com bola no topo")
    }
    when {
        r.pedidosTempo == 0 -> add(Icons.Filled.PauseCircle to "Sem pedidos de tempo")
        m == Modalidade.CINCO -> add(Icons.Filled.PauseCircle to "Pedidos de tempo: 2 no 1º tempo, 3 no 2º, 1 por prorrogação")
        r.pedidosTempo != null -> add(Icons.Filled.PauseCircle to "${r.pedidosTempo} pedido de tempo de ${r.duracaoTempo}s por time")
    }
    when {
        r.pontosProrrogacao != null && r.minutos != null ->
            add(Icons.Filled.MoreTime to "Empate no fim: prorrogação, vence quem fizer ${r.pontosProrrogacao} ponto${if (r.pontosProrrogacao > 1) "s" else ""} primeiro")
        r.minutosProrrogacao != null && r.minutos != null ->
            add(Icons.Filled.MoreTime to "Empate no fim: prorrogação de ${r.minutosProrrogacao} min (quantas forem precisas)")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NovoJogoScreen(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val repo = remember { GameRepository() }

    val inicio = remember { proximaMeiaHora() }
    var dia by rememberSaveable { mutableStateOf(inicio.toLocalDate().toString()) }
    var hora by rememberSaveable { mutableStateOf(inicio.toLocalTime().toString()) }
    var local by rememberSaveable { mutableStateOf("") }
    var endereco by rememberSaveable { mutableStateOf("") }
    var recentes by remember { mutableStateOf(listOf<Pair<String, String>>()) }

    var modId by rememberSaveable { mutableStateOf(Modalidade.TRES.id) }
    var sub12 by rememberSaveable { mutableStateOf(false) }
    val base = OPCOES.first { it.id == modId }
    val modalidade = if (base == Modalidade.TRES && sub12) Modalidade.TRES_SUB12 else base
    // ajustes: "-" = usar o padrão da modalidade; "0" = sem
    var pontosAj by rememberSaveable(modalidade) { mutableStateOf("-") }
    var minutosAj by rememberSaveable(modalidade) { mutableStateOf("-") }
    var posseAj by rememberSaveable(modalidade) { mutableStateOf("-") }
    fun valor(aj: String, padrao: Int?) = when (aj) { "-" -> padrao; "0" -> null; else -> aj.toIntOrNull() }
    val regras = modalidade.regras.let { r ->
        r.copy(
            pontosVitoria = valor(pontosAj, r.pontosVitoria),
            minutos = valor(minutosAj, r.minutos),
            posse = valor(posseAj, r.posse),
        )
    }

    var nomeA by rememberSaveable { mutableStateOf("Time Branco") }
    var nomeB by rememberSaveable { mutableStateOf("Time Preto") }
    var busca by rememberSaveable { mutableStateOf("") }
    var escolhidos by rememberSaveable { mutableStateOf(listOf<String>()) }
    var duelo1 by rememberSaveable { mutableStateOf<String?>(null) }
    var duelo2 by rememberSaveable { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }
    var escolhendo by rememberSaveable { mutableStateOf(1) }

    LaunchedEffect(Unit) {
        runCatching { repo.locaisRecentes() }.onSuccess { recentes = it.take(4) }
    }

    val jogadores = remember(dados.grupo) {
        dados.grupo?.profiles.orEmpty().map { (uid, p) -> Jogador(uid, p) }
            .sortedBy { it.profile.displayName.lowercase() }
    }
    val visiveis = remember(jogadores, busca) {
        val t = busca.trim().lowercase()
        if (t.isEmpty()) jogadores else jogadores.filter { "${it.profile.displayName} ${it.profile.name}".lowercase().contains(t) }
    }
    fun nome(uid: String?) = jogadores.firstOrNull { it.uid == uid }?.profile?.displayName ?: "Jogador"

    val hoje = LocalDate.now(ZONA)
    val data = LocalDate.parse(dia)
    val horario = LocalTime.parse(hora)
    val quando = when (data) {
        hoje -> "Hoje"
        hoje.plusDays(1) -> "Amanhã"
        else -> data.format(DateTimeFormatter.ofPattern("dd/MM"))
    } + " às " + hora

    val umXum = modalidade.umContraUm
    val falta = when {
        local.isBlank() -> "Informe o local"
        umXum && (duelo1 == null || duelo2 == null) -> "Escolha os dois jogadores"
        !umXum && (nomeA.isBlank() || nomeB.isBlank()) -> "Dê nome às duas equipes"
        !umXum && escolhidos.size < 2 -> "Escolha pelo menos 2 jogadores"
        else -> null
    }

    fun criar() {
        if (falta != null || salvando) return
        salvando = true
        scope.launch {
            runCatching {
                repo.criar(
                    uid = state.uid,
                    data = LocalDateTime.of(data, horario).atZone(ZONA).toInstant(),
                    local = local.trim(),
                    endereco = endereco.trim(),
                    alvo = regras.pontosVitoria,
                    modalidade = modalidade,
                    regras = regras,
                    umContraUm = if (umXum) (duelo1!! to nome(duelo1)) to (duelo2!! to nome(duelo2)) else null,
                    nomeA = nomeA.trim(),
                    nomeB = nomeB.trim(),
                    roster = escolhidos,
                )
            }.onSuccess { id -> Avisos.avisarEvento("jogo", id); nav.trocar("jogo/$id") }
                .onFailure {
                    aviso("Não foi possível criar o jogo. Tente de novo.")
                    salvando = false
                }
        }
    }

    var pedirOutro by remember { mutableStateOf(false) }

    TelaInterna(
        titulo = "Criar jogo",
        rotulo = "Jogos",
        acoes = {
            androidx.compose.material3.IconButton(onClick = { nav.abrir("regras/${modalidade.id}") }) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Regras")
            }
        },
        rodape = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        falta ?: (modalidade.titulo + " · " + if (umXum) "${nome(duelo1)} x ${nome(duelo2)}" else "${escolhidos.size} jogadores"),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                        color = if (falta != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(quando, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BotaoPrincipal(
                    if (salvando) "Criando…" else "Criar jogo", ::criar,
                    modifier = Modifier.width(150.dp), enabled = falta == null, ocupado = salvando,
                )
            }
        },
    ) {
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                Secao(Icons.Filled.Groups, "Modalidade") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OPCOES.forEach { m ->
                            CartaoModalidade(m, m == base) { modId = m.id }
                            if (m == Modalidade.TRES) AnimatedVisibility(base == Modalidade.TRES) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp, bottom = 4.dp).clickable { sub12 = !sub12 },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Categoria sub-12", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Adaptação oficial: sem relógio de posse, sem bônus de faltas e sem pedidos de tempo.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(sub12, { sub12 = it })
                        }
                            }
                        }
                    }
                }
            }
            item {
                Secao(
                    Icons.Filled.Flag, "Regras do jogo",
                    extra = {
                        TextButton(onClick = { nav.abrir("regras/${modalidade.id}") }) { Text("Ver regras") }
                    },
                ) {
                    val opPontos = opcoesPontos(modalidade)
                    if (opPontos != listOf<Int?>(null)) {
                        Rotulo("Pontos para vencer")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            opPontos.forEach { v ->
                                Chip(regras.pontosVitoria == v, v?.let { "$it" } ?: "Sem limite") { pontosAj = v?.toString() ?: "0" }
                            }
                            if (modalidade == Modalidade.RACHA || modalidade == Modalidade.UM) {
                                val outro = regras.pontosVitoria?.takeIf { it !in opPontos }
                                Chip(outro != null, outro?.let { "$it" } ?: "Outro…") { pedirOutro = true }
                            }
                        }
                    }
                    Rotulo(if (regras.periodos > 1) "Duração de cada quarto" else "Duração")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        opcoesMinutos(modalidade).forEach { v ->
                            Chip(regras.minutos == v, v?.let { "$it min" } ?: "Sem relógio") {
                                minutosAj = v?.toString() ?: "0"
                                if (modalidade == Modalidade.TRES || modalidade == Modalidade.TRES_SUB12) pontosAj = v?.toString() ?: "-"
                            }
                        }
                    }
                    if (modalidade == Modalidade.TRES || modalidade == Modalidade.TRES_SUB12) {
                        Dica("Sem placar eletrônico, a FIBA recomenda combinar tempo e pontos: 10 min/10 pts, 15 min/15 pts ou 21 min/21 pts.")
                    }
                    Rotulo("Relógio de posse")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        opcoesPosse(modalidade).forEach { v ->
                            Chip(regras.posse == v, v?.let { "${it}s" } ?: "Sem") { posseAj = v?.toString() ?: "0" }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            resumoRegras(modalidade, regras).forEach { (icone, texto) ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(icone, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text(texto, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Secao(Icons.Filled.CalendarMonth, "Quando e onde") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(data == hoje, "Hoje") { dia = hoje.toString() }
                        Chip(data == hoje.plusDays(1), "Amanhã") { dia = hoje.plusDays(1).toString() }
                        ChipIcone(Icons.Filled.CalendarMonth, data.format(DateTimeFormatter.ofPattern("dd/MM")), data != hoje && data != hoje.plusDays(1)) {
                            DatePickerDialog(ctx, { _, y, m, d -> dia = LocalDate.of(y, m + 1, d).toString() }, data.year, data.monthValue - 1, data.dayOfMonth).show()
                        }
                        ChipIcone(Icons.Filled.AccessTime, hora, true) {
                            TimePickerDialog(ctx, { _, h, min -> hora = LocalTime.of(h, min).toString() }, horario.hour, horario.minute, true).show()
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Campo(local, { local = it }, "Nome do local", placeholder = "Ex.: Pracinha, Ginásio Municipal")
                    if (recentes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentes.forEach { (nome, end) -> Chip(local == nome, nome) { local = nome; endereco = end } }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Campo(endereco, { endereco = it }, "Endereço (opcional)", placeholder = "Rua, número, bairro")
                    if (endereco.trim().length > 5) {
                        TextButton(onClick = {
                            val q = android.net.Uri.encode(com.basqueteac.app.ui.enderecoCompleto(endereco))
                            runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/search/?api=1&query=$q"))) }
                        }) {
                            Icon(Icons.Filled.Place, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Conferir no mapa")
                        }
                    }
                }
            }
            if (!umXum) {
                item {
                    Secao(Icons.Filled.Groups, "Equipes") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(nomeA, { nomeA = it }, singleLine = true, modifier = Modifier.weight(1f), label = { Text("Equipe 1") })
                            Text("x", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(nomeB, { nomeB = it }, singleLine = true, modifier = Modifier.weight(1f), label = { Text("Equipe 2") })
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PRESETS_TIMES.forEach { (a, b) ->
                                Chip(nomeA == a && nomeB == b, "${a.removePrefix("Time ")} x ${b.removePrefix("Time ")}") { nomeA = a; nomeB = b }
                            }
                        }
                    }
                }
                item {
                    Secao(
                        Icons.Filled.Groups, "Quem vai jogar",
                        extra = { Text("${escolhidos.size}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold) },
                    ) {
                        modalidade.emQuadra?.let { n ->
                            val ideal = when (modalidade) {
                                Modalidade.TRES, Modalidade.TRES_SUB12 -> "No 3x3 cada equipe tem até 4 jogadores: 3 em quadra e 1 reserva (6 a 8 no total)."
                                Modalidade.CINCO -> "No 5x5 são 5 em quadra por equipe; a súmula aceita até 12 por equipe."
                                Modalidade.MINI -> "No minibasquete todos devem jogar pelo menos uma parte de cada tempo."
                                else -> null
                            }
                            if (ideal != null) Dica(ideal)
                            val minimo = n * 2
                            if (escolhidos.isNotEmpty() && escolhidos.size < minimo) {
                                Text(
                                    "Para um jogo completo faltam ${minimo - escolhidos.size} jogador(es).",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                busca, { busca = it },
                                placeholder = { Text("Buscar jogador") },
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                singleLine = true, modifier = Modifier.weight(1f),
                            )
                            val todos = visiveis.isNotEmpty() && visiveis.all { it.uid in escolhidos }
                            TextButton(onClick = {
                                escolhidos = if (todos) escolhidos - visiveis.map { it.uid }.toSet() else (escolhidos + visiveis.map { it.uid }).distinct()
                            }) { Text(if (todos) "Limpar" else "Todos") }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (dados.grupo == null) TextoVazio("Carregando jogadores…")
                        else if (visiveis.isEmpty()) TextoVazio("Nenhum jogador encontrado.")
                        GradeJogadores(visiveis, { it in escolhidos }) { uid ->
                            escolhidos = if (uid in escolhidos) escolhidos - uid else escolhidos + uid
                        }
                        Dica("Os times são montados (ou sorteados de forma equilibrada) na tela do jogo, antes de começar.")
                    }
                }
            } else {
                item {
                    Secao(Icons.Filled.Person, "Duelo 1x1") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotaoOpcao("1 · ${duelo1?.let(::nome) ?: "escolha"}", escolhendo == 1, Modifier.weight(1f)) { escolhendo = 1 }
                            BotaoOpcao("2 · ${duelo2?.let(::nome) ?: "escolha"}", escolhendo == 2, Modifier.weight(1f)) { escolhendo = 2 }
                        }
                        Spacer(Modifier.height(8.dp))
                        GradeJogadores(jogadores, { it == duelo1 || it == duelo2 }) { uid ->
                            when {
                                uid == duelo1 -> duelo1 = null
                                uid == duelo2 -> duelo2 = null
                                escolhendo == 1 -> { duelo1 = uid; if (duelo2 == null) escolhendo = 2 }
                                else -> { duelo2 = uid; if (duelo1 == null) escolhendo = 1 }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pedirOutro) {
        var valorDigitado by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pedirOutro = false },
            title = { Text("Pontos para vencer") },
            text = {
                OutlinedTextField(
                    valorDigitado, { valorDigitado = it.filter(Char::isDigit).take(3) }, singleLine = true, label = { Text("Pontos") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                )
            },
            confirmButton = { TextButton(onClick = { valorDigitado.toIntOrNull()?.takeIf { it > 0 }?.let { pontosAj = "$it" }; pedirOutro = false }) { Text("Usar") } },
            dismissButton = { TextButton(onClick = { pedirOutro = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun CartaoModalidade(m: Modalidade, marcado: Boolean, onClick: () -> Unit) {
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (marcado) cor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (marcado) 2.dp else 1.dp, if (marcado) cor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconeEmCaixa(iconeModalidade(m), cor, 42.dp, cheio = marcado)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(m.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(m.resumo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (marcado) Icon(Icons.Filled.CheckCircle, null, tint = cor)
        }
    }
}

@Composable
private fun Rotulo(texto: String) {
    Text(
        texto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
    )
}

@Composable
internal fun Dica(texto: String) {
    Text(
        texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 6.dp), lineHeight = 17.sp,
    )
}

/** Chip com ícone (data, hora). */
@Composable
private fun ChipIcone(icone: androidx.compose.ui.graphics.vector.ImageVector, texto: String, marcado: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = marcado, onClick = onClick,
        label = { Text(texto) },
        leadingIcon = { Icon(icone, null, Modifier.size(18.dp)) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
            selectedLabelColor = MaterialTheme.colorScheme.secondary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.secondary,
        ),
    )
}

/** Opção grande (metade da largura). */
@Composable
internal fun BotaoOpcao(texto: String, marcado: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (marcado) cor else MaterialTheme.colorScheme.surface,
        contentColor = if (marcado) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (marcado) cor else MaterialTheme.colorScheme.outline),
        modifier = modifier.height(44.dp).clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(texto, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp))
        }
    }
}

/** Jogadores em duas colunas: foto + nome, marcado em destaque. */
@Composable
internal fun GradeJogadores(lista: List<Jogador>, marcado: (String) -> Boolean, onClick: (String) -> Unit) {
    lista.chunked(2).forEach { par ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
            par.forEach { j -> CartaoJogador(j, marcado(j.uid), Modifier.weight(1f)) { onClick(j.uid) } }
            if (par.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun CartaoJogador(j: Jogador, marcado: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (marcado) cor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (marcado) 2.dp else 1.dp, if (marcado) cor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Foto(j.profile.displayName, j.profile.photoURL, 30.dp)
                if (marcado) Icon(Icons.Filled.CheckCircle, null, tint = cor, modifier = Modifier.size(14.dp).align(Alignment.BottomEnd).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50)))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                j.profile.displayName, Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (marcado) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
