package com.basqueteac.app.ui.jogo

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.GameRepository
import com.basqueteac.app.data.Profile
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.ui.BotaoPrincipal
import com.basqueteac.app.ui.Campo
import com.basqueteac.app.ui.Chip
import com.basqueteac.app.ui.DadosDoGrupo
import com.basqueteac.app.ui.Foto
import com.basqueteac.app.ui.LocalNav
import com.basqueteac.app.ui.Secao
import com.basqueteac.app.ui.Segmentado
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal val ALVOS = listOf(10, 15, 21, 30)
private const val LOCAL_PADRAO = "Ginásio Municipal"
private val PRESETS_TIMES = listOf("Time Branco" to "Time Preto", "Time Verde" to "Time Amarelo", "Time Azul" to "Time Vermelho")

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
    var local by rememberSaveable { mutableStateOf(LOCAL_PADRAO) }
    var recentes by remember { mutableStateOf(listOf(LOCAL_PADRAO)) }
    var tipo by rememberSaveable { mutableStateOf("teams") }
    var alvo by rememberSaveable { mutableStateOf<Int?>(null) }
    var alvoOutro by rememberSaveable { mutableStateOf("") }
    var nomeA by rememberSaveable { mutableStateOf("Time Branco") }
    var nomeB by rememberSaveable { mutableStateOf("Time Preto") }
    var busca by rememberSaveable { mutableStateOf("") }
    var escolhidos by rememberSaveable { mutableStateOf(listOf<String>()) }
    var duelo1 by rememberSaveable { mutableStateOf<String?>(null) }
    var duelo2 by rememberSaveable { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { repo.locaisRecentes() }.onSuccess { recentes = (listOf(LOCAL_PADRAO) + it).distinct().take(4) }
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
        hoje -> "hoje"
        hoje.plusDays(1) -> "amanhã"
        else -> data.format(DateTimeFormatter.ofPattern("dd/MM"))
    } + " " + hora

    val falta = when {
        local.isBlank() -> "Informe o local"
        tipo == "1v1" && (duelo1 == null || duelo2 == null) -> "Escolha os dois jogadores"
        tipo == "teams" && (nomeA.isBlank() || nomeB.isBlank()) -> "Dê nome às duas equipes"
        tipo == "teams" && escolhidos.size < 2 -> "Escolha pelo menos 2 jogadores"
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
                    alvo = alvo,
                    umContraUm = if (tipo == "1v1") (duelo1!! to nome(duelo1)) to (duelo2!! to nome(duelo2)) else null,
                    nomeA = nomeA.trim(),
                    nomeB = nomeB.trim(),
                    roster = escolhidos,
                )
            }.onSuccess { id -> nav.trocar("jogo/$id") }
                .onFailure {
                    aviso("Não foi possível criar o jogo. Tente de novo.")
                    salvando = false
                }
        }
    }

    TelaInterna(
        titulo = "Criar jogo",
        rotulo = "Jogos",
        rodape = {
            Column {
                Text(
                    falta ?: if (tipo == "1v1") "${nome(duelo1)} x ${nome(duelo2)} · $quando" else "${escolhidos.size} confirmados · $quando",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (falta != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                BotaoPrincipal(if (salvando) "Criando…" else "Criar jogo", ::criar, enabled = falta == null, ocupado = salvando)
            }
        },
    ) {
        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)) {
            item {
                Secao(Icons.Filled.CalendarMonth, "Quando e onde") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(data == hoje, "Hoje") { dia = hoje.toString() }
                        Chip(data == hoje.plusDays(1), "Amanhã") { dia = hoje.plusDays(1).toString() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        OutlinedButton(
                            onClick = {
                                DatePickerDialog(ctx, { _, y, m, d -> dia = LocalDate.of(y, m + 1, d).toString() }, data.year, data.monthValue - 1, data.dayOfMonth).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                        }
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(ctx, { _, h, min -> hora = LocalTime.of(h, min).toString() }, horario.hour, horario.minute, true).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.AccessTime, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(hora)
                        }
                    }
                    Campo(local, { local = it }, "Local", placeholder = LOCAL_PADRAO)
                    if (recentes.size > 1) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentes.forEach { l -> Chip(local == l, l) { local = l } }
                        }
                    }
                }
            }
            item {
                Secao(Icons.Filled.Tune, "Formato") {
                    Segmentado(listOf("teams" to "Time x Time", "1v1" to "1×1"), tipo, { tipo = it })
                    Spacer(Modifier.height(12.dp))
                    Text("Pontos para vencer", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
                        ALVOS.forEach { v -> Chip(alvo == v, "$v") { alvo = v } }
                        Chip(alvo == null, "Livre") { alvo = null }
                        if (alvo != null && alvo !in ALVOS) Chip(true, "$alvo") {}
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            alvoOutro, { alvoOutro = it.filter(Char::isDigit).take(3) },
                            label = { Text("Outro") }, singleLine = true, modifier = Modifier.width(120.dp),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        )
                        TextButton(onClick = { alvoOutro.toIntOrNull()?.takeIf { it > 0 }?.let { alvo = it }; alvoOutro = "" }) { Text("Usar") }
                    }
                    Text(
                        "Pode mudar isso a qualquer momento, mesmo com o jogo rolando.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (tipo == "teams") {
                item {
                    Secao(Icons.Filled.Checkroom, "Times") {
                        Campo(nomeA, { nomeA = it }, "Equipe 1")
                        Spacer(Modifier.height(6.dp))
                        Campo(nomeB, { nomeB = it }, "Equipe 2")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PRESETS_TIMES.forEach { (a, b) ->
                                Chip(nomeA == a && nomeB == b, "${a.removePrefix("Time ")} x ${b.removePrefix("Time ")}") { nomeA = a; nomeB = b }
                            }
                        }
                    }
                }
                item {
                    Secao(
                        Icons.Filled.Groups, "Quem vai jogar",
                        extra = { Text("${escolhidos.size} confirmados", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary) },
                    ) {
                        OutlinedTextField(
                            busca, { busca = it },
                            placeholder = { Text("Buscar jogador…") },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                        Row {
                            TextButton(onClick = { escolhidos = (escolhidos + visiveis.map { it.uid }).distinct() }) { Text("Todos") }
                            TextButton(onClick = { escolhidos = escolhidos - visiveis.map { it.uid }.toSet() }) { Text("Limpar") }
                        }
                        if (dados.grupo == null) TextoVazio("Carregando jogadores…")
                        else if (visiveis.isEmpty()) TextoVazio("Nenhum jogador encontrado.")
                        visiveis.forEach { j ->
                            LinhaJogador(j, j.uid in escolhidos) {
                                escolhidos = if (j.uid in escolhidos) escolhidos - j.uid else escolhidos + j.uid
                            }
                        }
                        Text(
                            "Os times são montados (ou sorteados) na tela do jogo, antes de começar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            } else {
                item {
                    Secao(Icons.Filled.Groups, "Duelo 1×1") {
                        Text("Jogador 1", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        jogadores.filter { it.uid != duelo2 }.forEach { j -> LinhaJogador(j, duelo1 == j.uid) { duelo1 = if (duelo1 == j.uid) null else j.uid } }
                        Spacer(Modifier.height(12.dp))
                        Text("Jogador 2", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        jogadores.filter { it.uid != duelo1 }.forEach { j -> LinhaJogador(j, duelo2 == j.uid) { duelo2 = if (duelo2 == j.uid) null else j.uid } }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LinhaJogador(j: Jogador, marcado: Boolean, onClick: () -> Unit) {
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (marcado) cor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (marcado) cor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Foto(j.profile.displayName, j.profile.photoURL, 32.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                j.profile.displayName, Modifier.weight(1f),
                fontWeight = if (marcado) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (marcado) Icon(Icons.Filled.CheckCircle, null, tint = cor)
        }
    }
}
