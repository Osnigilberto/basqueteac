package com.basqueteac.app.ui.torneio

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.EquipeTorneio
import com.basqueteac.app.data.FormatoTorneio
import com.basqueteac.app.data.Modalidade
import com.basqueteac.app.data.PlacarJogo
import com.basqueteac.app.data.Profile
import com.basqueteac.app.data.SituacaoPartida
import com.basqueteac.app.data.TabelaTorneio
import com.basqueteac.app.data.Torneio
import com.basqueteac.app.data.TorneioRepository
import com.basqueteac.app.data.Avisos
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.averages
import com.basqueteac.app.data.distribuirEmGrupos
import com.basqueteac.app.data.gerarPartidas
import com.basqueteac.app.data.nomeRodadaMata
import com.basqueteac.app.data.playerLog
import com.basqueteac.app.data.proximaPotenciaDe2
import com.basqueteac.app.data.sortearEquipes
import com.basqueteac.app.ui.BotaoPrincipal
import com.basqueteac.app.ui.ComoChegar
import com.basqueteac.app.ui.Campo
import com.basqueteac.app.ui.Chip
import com.basqueteac.app.ui.Confirmar
import com.basqueteac.app.ui.DadosDoGrupo
import com.basqueteac.app.ui.Foto
import com.basqueteac.app.ui.IconeEmCaixa
import com.basqueteac.app.ui.LocalNav
import com.basqueteac.app.ui.PT_BR
import com.basqueteac.app.ui.RotuloGrupo
import com.basqueteac.app.ui.SITE_URL
import com.basqueteac.app.ui.Secao
import com.basqueteac.app.ui.Selinho
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import com.basqueteac.app.ui.gestor
import com.basqueteac.app.ui.jogo.BotaoOpcao
import com.basqueteac.app.ui.jogo.Dica
import com.basqueteac.app.ui.jogo.GradeJogadores
import com.basqueteac.app.ui.jogo.Jogador
import com.basqueteac.app.ui.jogo.iconeModalidade
import com.basqueteac.app.ui.jogo.resumoRegras
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

private val COR_CLASSIFICA = Color(0xFF1F8A3A)
private val DATA_CURTA = DateTimeFormatter.ofPattern("d 'de' MMM", PT_BR)

/** Modalidades que fazem sentido num torneio de equipes. */
private val MODALIDADES_TORNEIO = listOf(Modalidade.TRES, Modalidade.TRES_SUB12, Modalidade.CINCO, Modalidade.MINI, Modalidade.RACHA)

private val NOMES_EQUIPES = listOf(
    "Branco", "Preto", "Vermelho", "Azul", "Verde", "Amarelo", "Laranja", "Roxo",
    "Cinza", "Dourado", "Prata", "Vinho", "Celeste", "Marrom", "Rosa", "Grafite",
)

internal fun urlTorneio(id: String) = "$SITE_URL/torneio/$id"

private fun compartilhar(ctx: android.content.Context, t: Torneio) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, "${t.nome}: tabela, classificação e chave ao vivo\n${urlTorneio(t.id)}")
    ctx.startActivity(Intent.createChooser(i, "Compartilhar torneio"))
}

/** Média de pontos de cada jogador (para equilibrar as equipes). */
private fun notasPPG(dados: DadosDoGrupo): Map<String, Double> {
    val g = dados.grupo ?: return emptyMap()
    return g.profiles.keys.associateWith { uid -> averages(playerLog(g.finished, uid))?.perGame?.get("points") ?: 0.0 }
}

// ============================================================ lista

@Composable
internal fun TorneiosScreen(state: AppState.SignedIn) {
    val nav = LocalNav.current
    val repo = remember { TorneioRepository() }
    var lista by remember { mutableStateOf<List<Torneio>?>(null) }
    var erro by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { repo.lista() }.onSuccess { lista = it }.onFailure { erro = true; lista = emptyList() }
    }
    val podeCriar = state.gestor()

    TelaInterna(
        titulo = "Torneios",
        rotulo = "Jogos",
        rodape = if (podeCriar) ({ BotaoPrincipal("Criar torneio", { nav.abrir("torneio/novo") }, icone = Icons.Filled.Add) }) else null,
    ) {
        val l = lista
        if (l == null) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) { CircularProgressIndicator() }
            return@TelaInterna
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 10.dp)) {
            if (l.isEmpty()) {
                item {
                    Secao(Icons.Filled.EmojiEvents, "Nenhum torneio ainda") {
                        TextoVazio(
                            if (erro) "Não foi possível carregar. Verifique a conexão."
                            else if (podeCriar) "Monte o primeiro: grupos, mata-mata ou pontos corridos, com quantas equipes quiser."
                            else "Quando a comissão criar um torneio, a tabela e a chave aparecem aqui.",
                        )
                    }
                }
            }
            val (andamento, encerrados) = l.partition { !it.encerrado }
            if (andamento.isNotEmpty()) item { RotuloGrupo("Em andamento") }
            items(andamento, key = { it.id }) { CartaoTorneio(it) { nav.abrir("torneio/${it.id}") } }
            if (encerrados.isNotEmpty()) item { RotuloGrupo("Encerrados") }
            items(encerrados, key = { it.id }) { CartaoTorneio(it) { nav.abrir("torneio/${it.id}") } }
        }
    }
}

@Composable
private fun CartaoTorneio(t: Torneio, onClick: () -> Unit) {
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconeEmCaixa(Icons.Filled.EmojiEvents, cor, 46.dp, cheio = !t.encerrado)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.nome, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(t.modalidade.titulo, t.formato.titulo, "${t.equipes.size} equipes", t.data?.atZone(ZONA)?.format(DATA_CURTA)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ============================================================ criar

@Composable
private fun Contador(rotulo: String, valor: Int, min: Int, max: Int, onChange: (Int) -> Unit, detalhe: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(rotulo, style = MaterialTheme.typography.bodyLarge)
            if (detalhe != null) Text(detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { if (valor > min) onChange(valor - 1) }, enabled = valor > min) { Icon(Icons.Filled.Remove, "Menos") }
        Text("$valor", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
        IconButton(onClick = { if (valor < max) onChange(valor + 1) }, enabled = valor < max) { Icon(Icons.Filled.Add, "Mais") }
    }
}

@Composable
private fun LinhaSwitch(rotulo: String, detalhe: String, valor: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(rotulo, style = MaterialTheme.typography.bodyLarge)
            Text(detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(valor, onChange)
    }
}

@Composable
private fun CartaoFormato(f: FormatoTorneio, marcado: Boolean, onClick: () -> Unit) {
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (marcado) cor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (marcado) 2.dp else 1.dp, if (marcado) cor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(f.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(f.resumo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (marcado) Icon(Icons.Filled.CheckCircle, null, tint = cor)
        }
    }
}

/** Faixa de jogadores por equipe de cada modalidade (em quadra + reservas). */
private fun faixaElenco(m: Modalidade): Triple<Int, Int, Int> = when (m) {
    Modalidade.TRES, Modalidade.TRES_SUB12 -> Triple(3, 5, 4)
    Modalidade.CINCO -> Triple(5, 12, 10)
    Modalidade.MINI -> Triple(5, 12, 10)
    else -> Triple(1, 12, 5)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NovoTorneioScreen(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val repo = remember { TorneioRepository() }

    var nome by rememberSaveable { mutableStateOf("") }
    var local by rememberSaveable { mutableStateOf("") }
    var ponto by remember { mutableStateOf<com.basqueteac.app.data.PontoMapa?>(null) }
    var dia by rememberSaveable { mutableStateOf(LocalDate.now(ZONA).toString()) }
    var hora by rememberSaveable { mutableStateOf("") }
    var modId by rememberSaveable { mutableStateOf(Modalidade.TRES.id) }
    val modalidade = Modalidade.de(modId) ?: Modalidade.TRES
    var formatoId by rememberSaveable { mutableStateOf(FormatoTorneio.GRUPOS.id) }
    val formato = FormatoTorneio.de(formatoId)
    var grupos by rememberSaveable { mutableStateOf(2) }
    var classificam by rememberSaveable { mutableStateOf(2) }
    var extras by rememberSaveable { mutableStateOf(0) }
    var turnos by rememberSaveable { mutableStateOf(1) }
    var terceiro by rememberSaveable { mutableStateOf(true) }
    val (minEl, maxEl, padraoEl) = faixaElenco(modalidade)
    var elenco by rememberSaveable(modId) { mutableStateOf(padraoEl) }
    var equilibrado by rememberSaveable { mutableStateOf(true) }
    var equipes by remember { mutableStateOf(listOf<EquipeTorneio>()) }
    var editando by remember { mutableStateOf<EquipeTorneio?>(null) }
    var montando by remember { mutableStateOf(false) }
    var semente by remember { mutableStateOf(0) }
    var salvando by remember { mutableStateOf(false) }

    val jogadores = remember(dados.grupo) {
        dados.grupo?.profiles.orEmpty().map { (uid, p) -> Jogador(uid, p) }.sortedBy { it.profile.displayName.lowercase() }
    }
    val perfis: Map<String, Profile> = dados.grupo?.profiles.orEmpty()
    val notas = remember(dados.grupo) { notasPPG(dados) }
    fun forca(e: EquipeTorneio) = e.jogadores.sumOf { notas[it] ?: 0.0 }

    // Equipes na ordem de força (ou sorteadas) e já distribuídas nos grupos
    val ordenadas = remember(equipes, equilibrado, semente) {
        if (equilibrado) equipes.sortedByDescending { forca(it) } else equipes.shuffled(java.util.Random(semente.toLong()))
    }
    val nGrupos = if (formato == FormatoTorneio.GRUPOS) grupos.coerceAtMost(maxOf(1, equipes.size / 2)) else 1
    val distribuidas = remember(ordenadas, nGrupos, formato) {
        if (formato == FormatoTorneio.GRUPOS) distribuirEmGrupos(ordenadas, nGrupos) else ordenadas.map { it.copy(grupo = if (formato == FormatoTorneio.PONTOS) "A" else null) }
    }
    val menorGrupo = distribuidas.groupBy { it.grupo }.values.minOfOrNull { it.size } ?: 0
    val vagas = nGrupos * classificam + extras
    val partidas = remember(distribuidas, formato, classificam, extras, turnos, terceiro) {
        if (equipes.size < 2) emptyList() else gerarPartidas(formato, distribuidas, classificam, extras, turnos, terceiro)
    }

    val falta = when {
        nome.isBlank() -> "Dê um nome ao torneio"
        equipes.size < 2 -> "Cadastre pelo menos 2 equipes"
        formato == FormatoTorneio.GRUPOS && menorGrupo < 2 -> "Cada grupo precisa de 2 equipes ou mais"
        formato == FormatoTorneio.GRUPOS && classificam >= menorGrupo && nGrupos > 1 -> "Classificam mais equipes do que o menor grupo tem"
        formato == FormatoTorneio.GRUPOS && vagas < 2 -> "Pelo menos 2 equipes precisam avançar"
        formato == FormatoTorneio.GRUPOS && extras >= nGrupos && extras > 0 -> "Repescagem maior que o número de grupos"
        else -> null
    }

    fun criar() {
        if (falta != null || salvando) return
        salvando = true
        val t = Torneio(
            id = "", nome = nome.trim(), modalidade = modalidade, regras = modalidade.regras, formato = formato,
            grupos = nGrupos, classificam = classificam, extras = extras, turnos = turnos,
            terceiro = terceiro && formato != FormatoTorneio.PONTOS, jogadoresPorEquipe = elenco, local = local.trim(),
            data = LocalDate.parse(dia).atTime(runCatching { java.time.LocalTime.parse(hora) }.getOrDefault(java.time.LocalTime.of(9, 0))).atZone(ZONA).toInstant(),
            hora = hora.ifBlank { null }, endereco = ponto?.endereco.orEmpty(), localGeo = ponto, equipes = distribuidas, partidas = partidas, createdBy = state.uid,
        )
        scope.launch {
            runCatching { repo.criar(t, state.uid) }
                .onSuccess { Avisos.avisarEvento("torneio", it); nav.trocar("torneio/$it") }
                .onFailure { aviso("Não foi possível criar. Só admin e técnicos criam torneios."); salvando = false }
        }
    }

    TelaInterna(
        titulo = "Criar torneio",
        rotulo = "Torneios",
        rodape = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        falta ?: "${equipes.size} equipes · ${partidas.count { it.fonteA != "bye" && it.fonteB != "bye" }} jogos",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2,
                        color = if (falta != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                BotaoPrincipal(if (salvando) "Criando…" else "Criar", ::criar, Modifier.width(130.dp), enabled = falta == null, ocupado = salvando)
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                Secao(Icons.Filled.EmojiEvents, "Torneio") {
                    Campo(nome, { nome = it }, "Nome", placeholder = "Ex.: Copa Farmers de 3x3")
                    Spacer(Modifier.height(8.dp))
                    Campo(local, { local = it }, "Nome do local", placeholder = "Ex.: Pracinha")
                    Spacer(Modifier.height(8.dp))
                    com.basqueteac.app.ui.EscolherNoMapa(ponto) { ponto = it; if (local.isBlank() && it != null) local = it.endereco.substringBefore(" · ") }
                    Spacer(Modifier.height(8.dp))
                    val d = LocalDate.parse(dia)
                    OutlinedButton(onClick = {
                        DatePickerDialog(ctx, { _, y, m, dd -> dia = LocalDate.of(y, m + 1, dd).toString() }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                    }) {
                        Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(d.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR)).replaceFirstChar { it.uppercase() })
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        val h = runCatching { java.time.LocalTime.parse(hora) }.getOrDefault(java.time.LocalTime.of(9, 0))
                        TimePickerDialog(ctx, { _, hh, mm -> hora = "%02d:%02d".format(hh, mm) }, h.hour, h.minute, true).show()
                    }) {
                        Icon(Icons.Filled.Schedule, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (hora.isBlank()) "Hora (opcional)" else "Às $hora")
                    }
                }
            }
            item {
                Secao(Icons.Filled.SportsBasketball, "Modalidade") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MODALIDADES_TORNEIO.forEach { m -> Chip(m == modalidade, m.titulo) { modId = m.id } }
                    }
                    Spacer(Modifier.height(6.dp))
                    resumoRegras(modalidade, modalidade.regras).take(4).forEach { (_, t) -> Dica("• $t") }
                    Contador(
                        "Jogadores por equipe", elenco, minEl, maxEl, { elenco = it },
                        detalhe = modalidade.emQuadra?.let { q -> if (elenco > q) "$q em quadra + ${elenco - q} reserva${if (elenco - q > 1) "s" else ""} (entra se alguém se machucar)" else "$q em quadra, sem reserva" },
                    )
                }
            }
            item {
                Secao(Icons.Filled.Leaderboard, "Formato") {
                    FormatoTorneio.entries.forEach { f -> CartaoFormato(f, f == formato) { formatoId = f.id } }
                    Spacer(Modifier.height(6.dp))
                    when (formato) {
                        FormatoTorneio.GRUPOS -> {
                            Contador(
                                "Grupos", grupos, 1, 8, { grupos = it; if (extras >= it) extras = 0 },
                                if (nGrupos < grupos) "Com ${equipes.size} equipes cabem ${nGrupos} grupo(s) de 2 ou mais" else if (grupos == 1) "Grupo único" else "Grupos A a ${'A' + grupos - 1}",
                            )
                            Contador("Classificam por grupo", classificam, 1, 4, { classificam = it }, "Os ${classificam} primeiros de cada grupo")
                            if (grupos > 1) Contador(
                                "Repescagem", extras, 0, grupos - 1, { extras = it },
                                if (extras == 0) "Sem vaga extra" else "Os $extras melhores ${classificam + 1}ºs colocados também avançam",
                            )
                            Contador("Turnos na fase de grupos", turnos, 1, 2, { turnos = it }, if (turnos == 1) "Cada equipe enfrenta as outras uma vez" else "Ida e volta")
                            val tam = proximaPotenciaDe2(vagas)
                            Dica(
                                "Mata-mata com $vagas equipes" + if (tam > vagas) " (chave de $tam: ${tam - vagas} melhor${if (tam - vagas > 1) "es" else ""} cabeça${if (tam - vagas > 1) "s" else ""} de chave folga${if (tam - vagas > 1) "m" else ""} na 1ª rodada)." else ".",
                            )
                        }
                        FormatoTorneio.PONTOS -> Contador("Turnos", turnos, 1, 2, { turnos = it }, if (turnos == 1) "Cada equipe enfrenta as outras uma vez" else "Ida e volta")
                        FormatoTorneio.MATA -> {
                            val tam = proximaPotenciaDe2(maxOf(2, equipes.size))
                            Dica(if (equipes.size >= 2 && tam > equipes.size) "Chave de $tam: ${tam - equipes.size} equipe(s) folgam na 1ª rodada." else "Chave eliminatória simples.")
                        }
                    }
                    if (formato != FormatoTorneio.PONTOS) LinhaSwitch("Disputa de 3º lugar", "Jogo entre os perdedores das semifinais", terceiro) { terceiro = it }
                    Spacer(Modifier.height(4.dp))
                    Dica(
                        if (modalidade == Modalidade.TRES || modalidade == Modalidade.TRES_SUB12)
                            "Desempate (FIBA 3x3): vitórias, confronto direto, média de pontos (até 21 por jogo) e pontos marcados."
                        else "Desempate (FIBA): pontos de classificação (vitória 2, derrota 1), confronto direto, saldo de pontos e pontos marcados.",
                    )
                }
            }
            item {
                Secao(
                    Icons.Filled.Groups, "Equipes (${equipes.size})",
                    extra = {
                        TextButton(onClick = { montando = true }) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Montar")
                        }
                    },
                ) {
                    if (equipes.isEmpty()) Dica("Cadastre cada equipe com nome e elenco, ou toque em Montar para sortear equipes equilibradas pela média de pontos (PPG).")
                    equipes.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth().clickable { editando = e }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    e.jogadores.joinToString(", ") { perfis[it]?.displayName ?: "Jogador" }.ifBlank { "Sem elenco" },
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { equipes = equipes.filterNot { it.id == e.id } }) { Icon(Icons.Filled.Close, "Remover") }
                        }
                        HorizontalDivider()
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { editando = EquipeTorneio(UUID.randomUUID().toString().take(8), "Equipe ${NOMES_EQUIPES.getOrElse(equipes.size) { "${equipes.size + 1}" }}", emptyList()) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Adicionar equipe")
                    }
                }
            }
            if (formato != FormatoTorneio.PONTOS && equipes.size >= 2) {
                item {
                    Secao(
                        Icons.Filled.Casino, if (formato == FormatoTorneio.GRUPOS) "Grupos" else "Cabeças de chave",
                        extra = if (!equilibrado) ({ TextButton(onClick = { semente++ }) { Text("Sortear de novo") } }) else null,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotaoOpcao("Equilibrado (PPG)", equilibrado, Modifier.weight(1f)) { equilibrado = true }
                            BotaoOpcao("Sorteio", !equilibrado, Modifier.weight(1f)) { equilibrado = false; semente++ }
                        }
                        Dica(
                            if (equilibrado) "As equipes mais fortes (soma do PPG do elenco) são espalhadas para não se enfrentarem cedo."
                            else "Ordem aleatória. Toque em Sortear de novo para trocar.",
                        )
                        if (formato == FormatoTorneio.GRUPOS) {
                            distribuidas.groupBy { it.grupo }.toSortedMap(compareBy { it }).forEach { (g, eqs) ->
                                Text("Grupo $g", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                                Text(eqs.joinToString(" · ") { it.nome }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            distribuidas.forEachIndexed { i, e -> Text("${i + 1}. ${e.nome}", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editando?.let { e ->
        val ocupados = equipes.filter { it.id != e.id }.flatMap { it.jogadores }.toSet()
        EditorEquipe(e, jogadores.filter { it.uid !in ocupados }, elenco, onDismiss = { editando = null }) { nova ->
            equipes = if (equipes.any { it.id == nova.id }) equipes.map { if (it.id == nova.id) nova else it } else equipes + nova
            editando = null
        }
    }
    if (montando) {
        MontarEquipes(jogadores, elenco, onDismiss = { montando = false }) { uids, qtd ->
            val times = sortearEquipes(uids, qtd, notas)
            equipes = times.mapIndexed { i, j -> EquipeTorneio(UUID.randomUUID().toString().take(8), "Equipe ${NOMES_EQUIPES.getOrElse(i) { "${i + 1}" }}", j) }
            montando = false
        }
    }
}

@Composable
private fun EditorEquipe(e: EquipeTorneio, livres: List<Jogador>, limite: Int, onDismiss: () -> Unit, onSalvar: (EquipeTorneio) -> Unit) {
    var nome by remember { mutableStateOf(e.nome) }
    var escolhidos by remember { mutableStateOf(e.jogadores) }
    var busca by remember { mutableStateOf("") }
    val visiveis = livres.filter { busca.isBlank() || it.profile.displayName.lowercase().contains(busca.trim().lowercase()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Equipe") },
        text = {
            Column {
                Campo(nome, { nome = it }, "Nome da equipe")
                Spacer(Modifier.height(8.dp))
                Campo(busca, { busca = it }, "Buscar jogador")
                Text("${escolhidos.size} de $limite jogadores", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    GradeJogadores(visiveis, { it in escolhidos }) { uid ->
                        escolhidos = when {
                            uid in escolhidos -> escolhidos - uid
                            escolhidos.size < limite -> escolhidos + uid
                            else -> escolhidos
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSalvar(e.copy(nome = nome.trim().ifBlank { e.nome }, jogadores = escolhidos)) }) { Text("Salvar", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun MontarEquipes(jogadores: List<Jogador>, elenco: Int, onDismiss: () -> Unit, onMontar: (List<String>, Int) -> Unit) {
    var escolhidos by remember { mutableStateOf(listOf<String>()) }
    val sugestao = maxOf(2, (escolhidos.size + elenco - 1) / elenco)
    var qtd by remember { mutableStateOf<Int?>(null) }
    val quantidade = qtd ?: sugestao
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Montar equipes") },
        text = {
            Column {
                Text("Marque quem vai jogar. As equipes saem equilibradas pela média de pontos (PPG).", style = MaterialTheme.typography.bodySmall)
                Contador("Equipes", quantidade, 2, maxOf(2, escolhidos.size), { qtd = it }, "${escolhidos.size} jogadores marcados")
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    GradeJogadores(jogadores, { it in escolhidos }) { uid -> escolhidos = if (uid in escolhidos) escolhidos - uid else escolhidos + uid }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onMontar(escolhidos, quantidade) }, enabled = escolhidos.size >= 2) { Text("Montar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ============================================================ torneio

private enum class AbaTorneio(val rotulo: String) { Classificacao("Classificação"), Jogos("Jogos"), Chave("Chave"), Equipes("Equipes") }

@Composable
internal fun TorneioScreen(state: AppState.SignedIn, dados: DadosDoGrupo, id: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val repo = remember { TorneioRepository() }
    var t by remember { mutableStateOf<Torneio?>(null) }
    var placares by remember { mutableStateOf<Map<String, PlacarJogo>>(emptyMap()) }
    var carregando by remember { mutableStateOf(true) }
    var acao by remember { mutableStateOf<SituacaoPartida?>(null) }
    var lancando by remember { mutableStateOf<SituacaoPartida?>(null) }
    var excluir by remember { mutableStateOf(false) }
    val gestor = state.gestor()

    fun carregar() {
        scope.launch {
            carregando = true
            val novo = runCatching { repo.um(id) }.getOrNull()
            t = novo
            if (novo != null) placares = runCatching { repo.placares(novo) }.getOrDefault(emptyMap())
            carregando = false
        }
    }
    LaunchedEffect(id) { carregar() }

    val torneio = t
    if (torneio == null) {
        TelaInterna("Torneio", "Torneios") {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
                if (carregando) CircularProgressIndicator() else TextoVazio("Torneio não encontrado.")
            }
        }
        return
    }
    val tabela = remember(torneio, placares) { TabelaTorneio(torneio, placares) }
    val abas = AbaTorneio.entries.filter {
        when (it) {
            AbaTorneio.Classificacao -> torneio.formato != FormatoTorneio.MATA
            AbaTorneio.Chave -> torneio.temMataMata
            else -> true
        }
    }
    var aba by rememberSaveable { mutableStateOf(abas.first()) }
    val perfis = dados.grupo?.profiles.orEmpty()

    TelaInterna(
        titulo = torneio.nome,
        rotulo = "${torneio.modalidade.titulo} · ${torneio.formato.titulo}",
        acoes = {
            IconButton(onClick = { carregar() }) { Icon(Icons.Filled.Refresh, "Atualizar") }
            IconButton(onClick = { compartilhar(ctx, torneio) }) { Icon(Icons.Filled.Share, "Compartilhar") }
            if (gestor) IconButton(onClick = { excluir = true }) { Icon(Icons.Filled.Delete, "Excluir") }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    abas.forEach { a -> Chip(a == aba, a.rotulo) { aba = a } }
                }
            }
            item { Progresso(torneio, tabela) }
            if ((torneio.local.isNotBlank() || torneio.endereco.isNotBlank()) && !torneio.encerrado) item { ComoChegar(torneio.local, torneio.endereco, torneio.localGeo, "Como chegar ao torneio") }
            when (aba) {
                AbaTorneio.Classificacao -> {
                    torneio.nomesGrupos.ifEmpty { listOf("A") }.forEach { g ->
                        item(key = "g$g") { TabelaGrupo(torneio, tabela, g) }
                    }
                    item { CriteriosDesempate(torneio) }
                }
                AbaTorneio.Jogos -> {
                    val blocos = torneio.partidas.groupBy {
                        when {
                            it.fase == "terceiro" -> "Disputa de 3º lugar"
                            it.fase == "mata" -> nomeRodadaMata(torneio.partidas.count { p -> p.fase == "mata" && p.rodada == it.rodada })
                            torneio.formato == FormatoTorneio.PONTOS -> "${it.rodada}ª rodada"
                            else -> "Grupo ${it.grupo} · ${it.rodada}ª rodada"
                        }
                    }
                    blocos.forEach { (titulo, ps) ->
                        item(key = titulo) { RotuloGrupo(titulo) }
                        items(ps, key = { it.id }) { p ->
                            val s = tabela.situacoes[p.id] ?: return@items
                            LinhaPartida(s) {
                                when {
                                    s.folga -> Unit
                                    p.gameId != null -> nav.abrir("jogo/${p.gameId}")
                                    gestor && s.equipeA != null && s.equipeB != null -> acao = s
                                    s.equipeA == null || s.equipeB == null -> aviso("As equipes desse jogo ainda não estão definidas.")
                                }
                            }
                        }
                    }
                }
                AbaTorneio.Chave -> item {
                    Chave(torneio, tabela) { s ->
                        val gid = s.partida.gameId
                        if (gid != null) nav.abrir("jogo/$gid") else if (gestor && s.equipeA != null && s.equipeB != null) acao = s
                    }
                }
                AbaTorneio.Equipes -> items(torneio.equipes, key = { it.id }) { e ->
                    Secao(Icons.Filled.Groups, e.nome, extra = e.grupo?.takeIf { torneio.formato == FormatoTorneio.GRUPOS }?.let { g -> { Selinho("Grupo $g") } }) {
                        if (e.jogadores.isEmpty()) TextoVazio("Sem elenco cadastrado.")
                        e.jogadores.forEachIndexed { i, uid ->
                            val p = perfis[uid]
                            Row(Modifier.fillMaxWidth().clickable { nav.abrir("atleta/$uid") }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Foto(p?.displayName ?: "J", p?.photoURL.orEmpty(), 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(p?.displayName ?: "Jogador", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                val q = torneio.modalidade.emQuadra
                                if (q != null && i >= q) Selinho("Reserva", MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (gestor) {
                item {
                    TextButton(
                        onClick = { scope.launch { runCatching { repo.encerrar(torneio.id, !torneio.encerrado) }; carregar() } },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) { Text(if (torneio.encerrado) "Reabrir torneio" else "Marcar torneio como encerrado") }
                }
            }
        }
    }

    acao?.let { s ->
        AlertDialog(
            onDismissRequest = { acao = null },
            title = { Text("${s.rotuloA} x ${s.rotuloB}") },
            text = { Text(if (s.encerrada) "O placar já foi lançado. Quer corrigir?" else "Narre o jogo ao vivo no placar (com estatísticas) ou só lance o resultado final.") },
            confirmButton = {
                if (!s.encerrada) TextButton(onClick = {
                    acao = null
                    scope.launch {
                        runCatching { repo.criarJogo(torneio, s, state.uid, torneio.local) }
                            .onSuccess { nav.abrir("jogo/$it") }
                            .onFailure { aviso("Não foi possível criar o jogo.") }
                    }
                }) { Text("Jogo ao vivo", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { lancando = s; acao = null }) { Text("Lançar placar") } },
        )
    }
    lancando?.let { s ->
        var a by remember { mutableStateOf(s.placarA?.toString().orEmpty()) }
        var b by remember { mutableStateOf(s.placarB?.toString().orEmpty()) }
        val empateMata = s.partida.fase != "grupos" && a.isNotBlank() && a == b
        AlertDialog(
            onDismissRequest = { lancando = null },
            title = { Text("Placar final") },
            text = {
                Column {
                    Campo(a, { a = it.filter(Char::isDigit).take(3) }, s.rotuloA, numerico = true)
                    Spacer(Modifier.height(8.dp))
                    Campo(b, { b = it.filter(Char::isDigit).take(3) }, s.rotuloB, numerico = true)
                    if (empateMata) Dica("No mata-mata não há empate: lance o placar com a prorrogação.")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = a.isNotBlank() && b.isNotBlank() && !empateMata,
                    onClick = {
                        lancando = null
                        scope.launch {
                            runCatching { repo.atualizarPartida(torneio.id, s.partida.id) { it.copy(placarA = a.toInt(), placarB = b.toInt()) } }
                                .onFailure { aviso("Não foi possível salvar.") }
                            carregar()
                        }
                    },
                ) { Text("Salvar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                if (s.partida.placarA != null) TextButton(onClick = {
                    lancando = null
                    scope.launch { runCatching { repo.atualizarPartida(torneio.id, s.partida.id) { it.copy(placarA = null, placarB = null) } }; carregar() }
                }) { Text("Apagar placar") } else TextButton(onClick = { lancando = null }) { Text("Cancelar") }
            },
        )
    }
    if (excluir) {
        Confirmar(
            "Excluir torneio?", "A tabela e a chave somem. Os jogos ao vivo já criados continuam no histórico.", "Excluir",
            onConfirm = {
                excluir = false
                scope.launch { runCatching { repo.excluir(torneio.id) }.onSuccess { nav.voltar() }.onFailure { aviso("Não foi possível excluir.") } }
            },
            onDismiss = { excluir = false }, perigo = true,
        )
    }
}

@Composable
private fun Progresso(t: Torneio, tabela: TabelaTorneio) {
    val podio = tabela.podio
    Secao(Icons.Filled.EmojiEvents, if (podio.firstOrNull() != null) "Campeão" else "Andamento") {
        if (podio.firstOrNull() != null) {
            val medalhas = listOf("🥇", "🥈", "🥉")
            podio.forEachIndexed { i, e ->
                if (e != null) Text("${medalhas[i]}  ${t.equipe(e)?.nome}", style = if (i == 0) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(vertical = 2.dp))
            }
        } else {
            val total = tabela.totalPartidas
            val feitos = tabela.encerradas
            androidx.compose.material3.LinearProgressIndicator(
                progress = { if (total == 0) 0f else feitos.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                listOfNotNull("$feitos de $total jogos encerrados", t.local.ifBlank { null }, t.data?.atZone(ZONA)?.format(DATA_CURTA)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TabelaGrupo(t: Torneio, tabela: TabelaTorneio, g: String) {
    val linhas = tabela.classificacao[g].orEmpty()
    val fiba3 = t.modalidade == Modalidade.TRES || t.modalidade == Modalidade.TRES_SUB12
    val vagas = if (t.formato == FormatoTorneio.GRUPOS) t.classificam else 0
    Secao(Icons.Filled.Leaderboard, if (t.formato == FormatoTorneio.PONTOS) "Classificação" else "Grupo $g", extra = if (g in tabela.gruposCompletos) ({ Selinho("Encerrado", COR_CLASSIFICA) }) else null) {
        @Composable
        fun Celula(texto: String, peso: Float, forte: Boolean = false, alinhar: TextAlign = TextAlign.Center, cor: Color = Color.Unspecified) =
            Text(texto, Modifier.width((peso * 34).dp), style = MaterialTheme.typography.bodyMedium, fontWeight = if (forte) FontWeight.Bold else FontWeight.Normal, textAlign = alinhar, color = cor, maxLines = 1)

        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("EQUIPE", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf("J", "V", "D", if (fiba3) "MÉD" else "SAL", if (fiba3) "PTS" else "CLA").forEach { Celula(it, if (it.length > 1) 1.2f else 0.9f, cor = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        HorizontalDivider()
        linhas.forEachIndexed { i, l ->
            val classifica = i < vagas
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 4.dp, height = 20.dp).background(if (classifica) COR_CLASSIFICA else Color.Transparent, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(6.dp))
                Text("${i + 1}", Modifier.width(18.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(t.equipe(l.equipe)?.nome ?: "?", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Celula("${l.jogos}", 0.9f)
                Celula("${l.vitorias}", 0.9f, forte = true)
                Celula("${l.derrotas}", 0.9f)
                Celula(if (fiba3) String.format(PT_BR, "%.1f", l.mediaFiba) else (if (l.saldo > 0) "+${l.saldo}" else "${l.saldo}"), 1.2f)
                Celula(if (fiba3) "${l.pontosPro}" else "${l.pontos}", 1.2f, forte = !fiba3)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
        if (vagas > 0) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(COR_CLASSIFICA, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(6.dp))
                Text("Vaga no mata-mata" + if (t.extras > 0) " (+ ${t.extras} melhores ${t.classificam + 1}ºs)" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CriteriosDesempate(t: Torneio) {
    val fiba3 = t.modalidade == Modalidade.TRES || t.modalidade == Modalidade.TRES_SUB12
    Text(
        if (fiba3) "Ordem: vitórias → confronto direto → média de pontos (no máx. 21 por jogo) → pontos marcados. MÉD = média FIBA, PTS = pontos marcados."
        else "Ordem: pontos de classificação (vitória 2, derrota 1) → confronto direto → saldo → pontos marcados. SAL = saldo, CLA = pontos de classificação.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

@Composable
private fun LinhaPartida(s: SituacaoPartida, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                LadoPartida(s.rotuloA, s.placarA, s.equipeA != null, s.vencedor != null && s.vencedor == s.equipeA)
                Spacer(Modifier.height(4.dp))
                LadoPartida(s.rotuloB, s.placarB, s.equipeB != null, s.vencedor != null && s.vencedor == s.equipeB)
            }
            Spacer(Modifier.width(10.dp))
            when {
                s.folga -> Selinho("Folga", MaterialTheme.colorScheme.onSurfaceVariant)
                s.aoVivo -> Selinho("Ao vivo", MaterialTheme.colorScheme.secondary)
                s.encerrada -> Selinho("Final", COR_CLASSIFICA)
                s.equipeA == null || s.equipeB == null -> Selinho("A definir", MaterialTheme.colorScheme.onSurfaceVariant)
                else -> Selinho("Jogar", MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun LadoPartida(nome: String, placar: Int?, definido: Boolean, venceu: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            nome, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (venceu) FontWeight.Bold else FontWeight.Normal,
            color = if (definido) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(placar?.toString() ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = if (venceu) FontWeight.ExtraBold else FontWeight.Normal)
    }
}

/** Chave em colunas (uma por rodada), com rolagem lateral. */
@Composable
private fun Chave(t: Torneio, tabela: TabelaTorneio, onClick: (SituacaoPartida) -> Unit) {
    val rodadas = t.partidas.filter { it.fase == "mata" }.groupBy { it.rodada }.toSortedMap()
    if (rodadas.isEmpty()) { TextoVazio("Sem mata-mata.", Modifier.padding(horizontal = 20.dp)); return }
    val alturaBase = 74
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
        rodadas.entries.forEachIndexed { idx, (_, ps) ->
            Column(Modifier.width(190.dp).padding(horizontal = 4.dp)) {
                Text(nomeRodadaMata(ps.size), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(bottom = 6.dp, start = 4.dp))
                val espaco = ((1 shl idx) - 1) * alturaBase
                Spacer(Modifier.height((espaco / 2).dp))
                ps.sortedBy { it.ordem }.forEach { p ->
                    val s = tabela.situacoes[p.id] ?: return@forEach
                    Box(Modifier.height(alturaBase.dp)) { CaixaChave(s) { onClick(s) } }
                    Spacer(Modifier.height(espaco.dp))
                }
                if (ps.size == 1) {
                    tabela.situacoes["terceiro"]?.let { s ->
                        Text("3º lugar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 4.dp))
                        Box(Modifier.height(alturaBase.dp)) { CaixaChave(s) { onClick(s) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaixaChave(s: SituacaoPartida, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (s.aoVivo) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            if (s.folga) {
                LadoChave(if (s.partida.fonteA == "bye") s.rotuloB else s.rotuloA, null, true)
                Text("folga", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LadoChave(s.rotuloA, s.placarA, s.vencedor != null && s.vencedor == s.equipeA)
                HorizontalDivider(Modifier.padding(vertical = 3.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                LadoChave(s.rotuloB, s.placarB, s.vencedor != null && s.vencedor == s.equipeB)
            }
        }
    }
}

@Composable
private fun LadoChave(nome: String, placar: Int?, venceu: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(nome, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = if (venceu) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (placar != null) Text("$placar", style = MaterialTheme.typography.bodyMedium, fontWeight = if (venceu) FontWeight.ExtraBold else FontWeight.Normal)
    }
}
