package com.basqueteac.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.Animacao
import com.basqueteac.app.data.Animacoes
import com.basqueteac.app.data.BancoExercicios
import com.basqueteac.app.data.CategoriaGestao
import com.basqueteac.app.data.Chamada
import com.basqueteac.app.data.ETAPAS
import com.basqueteac.app.data.Exercicio
import com.basqueteac.app.data.GestaoRepository
import com.basqueteac.app.data.horaDoPlano
import com.basqueteac.app.data.PlanoTreino
import com.basqueteac.app.data.TreinoStore
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.drillDoFundamento
import com.basqueteac.app.data.proximoTreinoDe
import com.basqueteac.app.data.trainingStreak
import com.basqueteac.app.ui.gestao.FolhaEditarPlano
import com.basqueteac.app.ui.gestao.JanelaQuadra
import com.basqueteac.app.ui.gestao.QuadraAnimada
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val VERDE = Color(0xFF1F8A3A)

/** "Hoje", "Amanhã" ou "Quinta, 11/12" (igual ao site). */
internal fun quandoTreino(iso: String): String {
    val dia = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    val hoje = LocalDate.now(ZONA)
    return when (dia) {
        hoje -> "Hoje"
        hoje.plusDays(1) -> "Amanhã"
        hoje.minusDays(1) -> "Ontem"
        else -> dia.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")).substringBefore('-')
            .replaceFirstChar { it.uppercase() } + ", %02d/%02d".format(dia.dayOfMonth, dia.monthValue)
    }
}

/**
 * Pedido de outra tela para a aba Treinos: qual aba abrir (0 = Do time, 1 = Com IA)
 * e, opcionalmente, qual treino com IA já deixar escolhido (Treinar em casa).
 */
internal object PedidoTreinos {
    var aba by mutableIntStateOf(0)
    var drill by mutableStateOf<String?>(null)
    fun comIA(drillId: String? = null) { aba = 1; drill = drillId }
}

/** O plano como exercícios do banco, por etapa, mais o texto livre dos planos antigos. */
internal class PlanoLido(val etapas: List<Pair<String, List<Exercicio>>>, val extras: List<com.basqueteac.app.data.BlocoTreino>) {
    val exercicios get() = etapas.flatMap { it.second }
}

internal fun BancoExercicios.ler(p: PlanoTreino): PlanoLido {
    val (escolhas, extras) = escolhasDe(p.blocos)
    return PlanoLido(ETAPAS.map { et -> et.nome to escolhas[et.id].orEmpty().mapNotNull { exercicio(it) } }.filter { it.second.isNotEmpty() }, extras)
}

/** Título do cartão: o do técnico ou, sem título, os fundamentos do dia ("Arremesso e defesa"). */
internal fun BancoExercicios.tituloDe(p: PlanoTreino, lido: PlanoLido): String {
    if (p.titulo.isNotBlank()) return p.titulo
    val f = lido.exercicios.filter { it.bloco == "fundamentos" }.map { nomeFundamento(it.fundamento) }.distinct()
    return when (f.size) {
        0 -> "Treino"
        1 -> f[0]
        else -> f.first() + f.drop(1).dropLast(1).joinToString("") { ", " + it.lowercase() } + " e " + f.last().lowercase()
    }
}

private fun PlanoLido.resumo(p: PlanoTreino, turma: CategoriaGestao?): String {
    val n = exercicios.size
    return listOfNotNull(
        turma?.local?.takeIf { it.isNotBlank() },
        p.minutos.takeIf { it > 0 }?.let { "$it min" },
        if (n > 0) "$n " + (if (n == 1) "exercício" else "exercícios") else "${p.blocos.size} " + (if (p.blocos.size == 1) "bloco" else "blocos"),
    ).joinToString(" · ")
}

/** Dá para fazer sozinho em casa: tem treino com IA do fundamento ou está marcado no catálogo ("casa"). */
internal fun sozinho(e: Exercicio): Boolean = e.bloco != "jogo" && (drillDoFundamento(e.fundamento) != null || e.casa)

// ---------------------------------------------------------------- Início: cartão "Hoje"

/**
 * Início: um cartão só para o dia. Em cima o treino do time (hoje ou o próximo),
 * embaixo a sequência e o atalho para o treino com IA.
 */
@Composable
internal fun CartaoHoje(state: AppState.SignedIn, dias: List<LocalDate>, onAba: (Aba) -> Unit) {
    val ctx = LocalContext.current
    val banco = remember { BancoExercicios.de(ctx) }
    val cats = state.member?.takeIf { it.isActive }?.categoryIds.orEmpty()
    var time by remember { mutableStateOf<Pair<PlanoTreino, CategoriaGestao?>?>(null) }
    LaunchedEffect(cats) { if (cats.isNotEmpty()) time = runCatching { proximoTreinoDe(cats) }.getOrNull() }
    val hoje = LocalDate.now(ZONA)
    val sequencia = trainingStreak(dias, hoje)
    val treinouHoje = hoje in dias
    val cor = MaterialTheme.colorScheme.secondary

    Secao(
        Icons.Filled.Today, "Hoje",
        extra = {
            Selinho(
                when (sequencia) { 0 -> "sem sequência"; 1 -> "🔥 1 dia"; else -> "🔥 $sequencia dias" },
                if (sequencia > 0) cor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        time?.let { (p, t) ->
            val lido = remember(p) { banco.ler(p) }
            Surface(
                onClick = { PedidoTreinos.aba = 0; onAba(Aba.Treinos) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            (if (p.data == hoje.toString()) "Treino do time" else "Próximo treino do time") +
                                (t?.name?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            listOfNotNull(quandoTreino(p.data), horaDoPlano(p, t?.horario)).joinToString(" · "),
                            style = MaterialTheme.typography.labelLarge, color = cor, fontWeight = FontWeight.Bold,
                        )
                        Text(banco.tituloDe(p, lido), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(lido.resumo(p, t), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ver treino")
                }
            }
            Spacer(Modifier.size(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, null, tint = if (sequencia > 0) cor else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    treinouHoje -> "Você já treinou hoje. Amanhã tem mais!"
                    sequencia == 0 -> "Treine hoje para começar uma sequência."
                    else -> "Treine hoje para manter a sequência."
                },
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            )
        }
        TextButton(onClick = { PedidoTreinos.comIA(); onAba(Aba.Treinos) }, contentPadding = PaddingValues(0.dp)) {
            Text("Treinar com IA")
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

// ---------------------------------------------------------------- o cartão do treino

/**
 * Um treino do time: data, turma, título e, tocando, os exercícios em lista.
 * Comissão: Editar e Iniciar treino. Atleta: "Você participou" e, nos que já passaram, Treinar em casa.
 */
@Composable
internal fun CartaoTreino(
    p: PlanoTreino,
    turma: CategoriaGestao?,
    uid: String,
    abertoAntes: Boolean = false,
    gestor: Boolean = false,
    chamada: Chamada? = null,
    onEditar: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val nav = LocalNav.current
    val banco = remember { BancoExercicios.de(ctx) }
    val anims = remember { Animacoes.de(ctx) }
    val lido = remember(p) { banco.ler(p) }
    var aberto by remember(p.id) { mutableStateOf(abertoAntes) }
    val cor = MaterialTheme.colorScheme.secondary
    val hoje = LocalDate.now(ZONA).toString()
    val passou = p.data < hoje
    val realizado = p.realizado || chamada != null
    val presentes = p.presentes ?: chamada?.presentes?.size

    Secao(
        Icons.Filled.Today,
        listOfNotNull(quandoTreino(p.data), horaDoPlano(p, turma?.horario)).joinToString(" · "),
        extra = { turma?.name?.takeIf { it.isNotBlank() }?.let { Selinho(it, cor) } },
        onClick = { aberto = !aberto },
    ) {
        Text(banco.tituloDe(p, lido), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (p.objetivo.isNotBlank()) Text(p.objetivo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(lido.resumo(p, turma), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Icon(if (aberto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = if (aberto) "Fechar exercícios" else "Ver exercícios")
        }
        if (realizado || chamada?.presentes?.contains(uid) == true) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (realizado) Selinho("Realizado" + (presentes?.let { " · $it presentes" } ?: ""), VERDE)
                if (chamada?.presentes?.contains(uid) == true) Selinho("Você participou", cor)
            }
        }
        if (gestor) {
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEditar) { Icon(Icons.Filled.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Editar") }
                if (p.data <= hoje) Button(onClick = { nav.abrir("treino-time/${p.id}") }) {
                    Icon(if (realizado) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (realizado) "Rever chamada" else "Iniciar treino")
                }
            }
        }
        if (aberto) ListaExercicios(lido, anims, uid, emCasa = passou && !gestor)
    }
}

/** Os exercícios do plano, numerados por etapa; tocando mostra a descrição e a dica. */
@Composable
private fun ListaExercicios(lido: PlanoLido, anims: Map<String, Animacao>, uid: String, emCasa: Boolean) {
    var vendo by remember { mutableStateOf<Exercicio?>(null) }
    var guiado by remember { mutableStateOf<Exercicio?>(null) }
    var abertoId by remember { mutableStateOf<String?>(null) }
    val cor = MaterialTheme.colorScheme.secondary
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        var n = 0
        lido.etapas.forEach { (etapa, lista) ->
            Text(
                "$etapa · ${lista.sumOf { it.minutos }} min".uppercase(),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
            lista.forEach { e ->
                n++
                val num = n
                val aberto = abertoId == e.id
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable { abertoId = if (aberto) null else e.id }.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).background(cor.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                            Text("$num", style = MaterialTheme.typography.labelMedium, color = cor, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.nome, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                            Text("${e.minutos} min · ${e.material}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (e.id in anims) IconButton(onClick = { vendo = e }) { Icon(Icons.Filled.PlayCircle, "Ver ${e.nome} na quadra", tint = cor) }
                    }
                    if (aberto) {
                        Text(e.descricao, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp, end = 8.dp))
                        if (e.dica.isNotBlank()) Text("Dica: ${e.dica}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, end = 8.dp))
                    }
                    if (emCasa && sozinho(e)) {
                        TextButton(
                            onClick = { drillDoFundamento(e.fundamento)?.let { PedidoTreinos.comIA(it) } ?: run { guiado = e } },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                        ) {
                            Icon(Icons.Filled.Home, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                            Text(if (drillDoFundamento(e.fundamento) != null) "Treinar em casa com IA" else "Treinar em casa")
                        }
                    }
                }
            }
        }
        lido.extras.forEach { b ->
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(10.dp)) {
                Row {
                    Text(b.nome.ifBlank { "Bloco" }, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (b.minutos > 0) Text("${b.minutos} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (b.descricao.isNotBlank()) Text(b.descricao, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    vendo?.let { e -> anims[e.id]?.let { JanelaQuadra(e, it) { vendo = null } } }
    guiado?.let { e -> TreinoGuiado(e, anims[e.id], uid) { guiado = null } }
}

/** Treinar em casa sem IA: a animação, o cronômetro do exercício e "Concluí" (conta na sequência). */
@Composable
private fun TreinoGuiado(e: Exercicio, anim: Animacao?, uid: String, onFechar: () -> Unit) {
    val ctx = LocalContext.current
    val aviso = avisar()
    val total = (e.minutos.coerceAtLeast(1)) * 60
    var resta by remember { mutableIntStateOf(total) }
    var rodando by remember { mutableStateOf(false) }
    var comecou by remember { mutableStateOf(false) }
    LaunchedEffect(rodando) {
        while (rodando && resta > 0) { delay(1000); resta-- }
        if (resta == 0) rodando = false
    }
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(e.nome) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                anim?.let { QuadraAnimada(it) }
                Text(e.descricao, style = MaterialTheme.typography.bodyMedium)
                if (e.dica.isNotBlank()) Text("Dica: ${e.dica}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "%d:%02d".format(resta / 60, resta % 60),
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    color = if (resta == 0) VERDE else MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { if (resta == 0) resta = total; rodando = !rodando; comecou = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (rodando) "Pausar" else if (comecou && resta in 1 until total) "Continuar" else "Começar") }
            }
        },
        confirmButton = {
            TextButton(enabled = comecou, onClick = {
                TreinoStore(ctx.applicationContext, uid).salvarGuiado(e.id, e.nome, total - resta)
                aviso("Boa! Conta na sua sequência.")
                onFechar()
            }) { Text("Concluí") }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text("Fechar") } },
    )
}

// ---------------------------------------------------------------- aba Treinos → Do time

/**
 * Aba Treinos → "Do time": os planos da comissão (próximos e os 10 anteriores).
 * Técnico/admin veem todas as turmas ativas, editam e iniciam o treino pelo cartão.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TreinosDoTime(state: AppState.SignedIn) {
    val nav = LocalNav.current
    val gestor = state.gestor()
    val minhas = state.member?.takeIf { it.isActive }?.categoryIds.orEmpty()
    var versao by remember { mutableIntStateOf(0) }
    var editando by remember { mutableStateOf<PlanoTreino?>(null) }
    var dados by remember { mutableStateOf<Triple<List<PlanoTreino>, Map<String, CategoriaGestao>, Map<String, Chamada>>?>(null) }
    LaunchedEffect(gestor, minhas, versao) {
        dados = runCatching {
            val repo = GestaoRepository()
            val cats = repo.categorias()
            val ids = if (gestor) (cats.filter { it.active }.map { it.id } + minhas).distinct() else minhas
            val planos = repo.planos(ids)
            val desde = planos.minOfOrNull { it.data }?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(ZONA)
            val chamadas = runCatching { repo.chamadas(ids, desde) }.getOrDefault(emptyList()).associateBy { "${it.categoryId}_${it.data}" }
            Triple(planos, cats.associateBy { it.id }, chamadas)
        }.getOrDefault(Triple(emptyList(), emptyMap(), emptyMap()))
    }
    val hoje = LocalDate.now(ZONA).toString()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
        val d = dados
        if (d == null) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            return@LazyColumn
        }
        val (planos, turmas, chamadas) = d
        val proximos = planos.filter { it.data >= hoje }.sortedBy { it.data }
        val passados = planos.filter { it.data < hoje }.sortedByDescending { it.data }.take(10)
        if (planos.isEmpty()) item {
            TextoVazio(
                if (gestor) "Nenhum treino planejado ainda. Toque em Planejar treino para montar o primeiro."
                else "A comissão ainda não planejou treinos para a sua turma.",
                Modifier.padding(horizontal = 20.dp),
            )
        }
        if (proximos.isNotEmpty()) item { RotuloGrupo("Próximos") }
        items(proximos, key = { it.id }) { p ->
            CartaoTreino(p, turmas[p.categoryId], state.uid, abertoAntes = p == proximos.first(), gestor = gestor, chamada = chamadas["${p.categoryId}_${p.data}"], onEditar = { editando = p })
        }
        if (passados.isNotEmpty()) item { RotuloGrupo("Anteriores") }
        items(passados, key = { it.id }) { p ->
            CartaoTreino(p, turmas[p.categoryId], state.uid, gestor = gestor, chamada = chamadas["${p.categoryId}_${p.data}"], onEditar = { editando = p })
        }
        if (gestor) item {
            OutlinedButton(onClick = { nav.abrir("planos") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Planejar treino")
            }
        }
    }
    editando?.let { p -> FolhaEditarPlano(p, state.uid, onFechar = { editando = null }, onMudou = { versao++ }) }
}
