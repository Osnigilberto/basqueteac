package com.basqueteac.app.ui.gestao

import com.basqueteac.app.data.ETAPAS
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.AtletaSemConta
import com.basqueteac.app.data.BlocoTreino
import com.basqueteac.app.data.BancoExercicios
import com.basqueteac.app.data.Animacao
import com.basqueteac.app.data.Animacoes
import com.basqueteac.app.data.Exercicio
import com.basqueteac.app.data.CORES_NIVEL
import com.basqueteac.app.data.CategoriaGestao
import com.basqueteac.app.data.Chamada
import com.basqueteac.app.data.Convite
import com.basqueteac.app.data.DESAFIOS
import com.basqueteac.app.data.FUNDAMENTOS
import com.basqueteac.app.data.GestaoRepository
import com.basqueteac.app.data.Avisos
import com.basqueteac.app.data.horaDoTexto
import com.basqueteac.app.data.Integrante
import com.basqueteac.app.data.PlanoTreino
import com.basqueteac.app.data.Recorde
import com.basqueteac.app.data.TOTAL_ESTRELAS
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.desafiosDe
import com.basqueteac.app.data.estrelasDe
import com.basqueteac.app.ui.BotaoPrincipal
import com.basqueteac.app.ui.Campo
import com.basqueteac.app.ui.Chip
import com.basqueteac.app.ui.Confirmar
import com.basqueteac.app.ui.Foto
import com.basqueteac.app.ui.LinhaDeNumeros
import com.basqueteac.app.ui.PT_BR
import com.basqueteac.app.ui.RotuloGrupo
import com.basqueteac.app.ui.Secao
import com.basqueteac.app.ui.Selinho
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Date

// ============================================================================
// Ferramentas da Gestão (administração e comissão técnica).
// ============================================================================

private val DATA_LONGA = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", PT_BR)
private val DATA_CURTA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)
private fun String.dataBonita() = runCatching { LocalDate.parse(this).format(DATA_LONGA).replaceFirstChar { it.uppercase() } }.getOrDefault(this)
private fun Date.curta() = DATA_CURTA.format(toInstant().atZone(ZONA))

private fun AppState.SignedIn.admin() = member?.has("admin") == true

/** Categorias que a pessoa gerencia: admin vê todas as ativas; técnico, as suas. */
private fun AppState.SignedIn.minhasCategorias(todas: List<CategoriaGestao>): List<CategoriaGestao> =
    if (admin()) todas.filter { it.active } else todas.filter { it.id in member?.categoryIds.orEmpty() }

/** Carrega as categorias uma vez e guarda a escolhida. */
@Composable
private fun rememberCategorias(state: AppState.SignedIn, repo: GestaoRepository): Pair<List<CategoriaGestao>?, List<CategoriaGestao>> {
    var todas by remember { mutableStateOf<List<CategoriaGestao>?>(null) }
    LaunchedEffect(Unit) { todas = runCatching { repo.categorias() }.getOrDefault(emptyList()) }
    return todas to (todas?.let { state.minhasCategorias(it) } ?: emptyList())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeletorCategoria(lista: List<CategoriaGestao>, selecionada: String?, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        lista.forEach { c -> Chip(c.id == selecionada, c.name) { onChange(c.id) } }
    }
}

@Composable
private fun Carregando() = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

@Composable
private fun SemCategoria() = TextoVazio(
    "Você ainda não está ligado a nenhuma categoria. Peça à administração para incluir você como técnico de uma turma em Membros.",
    Modifier.padding(20.dp),
)

private fun escolherData(ctx: android.content.Context, atual: LocalDate, onData: (LocalDate) -> Unit) {
    DatePickerDialog(ctx, { _, y, m, d -> onData(LocalDate.of(y, m + 1, d)) }, atual.year, atual.monthValue - 1, atual.dayOfMonth).show()
}

private fun compartilhar(ctx: android.content.Context, texto: String) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
    ctx.startActivity(Intent.createChooser(i, "Compartilhar"))
}

// ---------------------------------------------------------------- Categorias

@Composable
internal fun CategoriasScreen(state: AppState.SignedIn) {
    val repo = remember { GestaoRepository() }
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    var lista by remember { mutableStateOf<List<CategoriaGestao>?>(null) }
    var aberta by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { lista = runCatching { repo.categorias().sortedByDescending { it.active } }.getOrDefault(emptyList()) }

    fun salvar(c: CategoriaGestao, msg: String) {
        scope.launch {
            runCatching { repo.salvarCategoria(c) }
                .onSuccess { lista = lista?.map { if (it.id == c.id) c else it }; aviso(msg) }
                .onFailure { aviso("Não foi possível salvar. Confira a conexão.") }
        }
    }

    TelaInterna("Categorias", "Gestão") {
        val l = lista ?: return@TelaInterna Carregando()
        LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
            item {
                Text(
                    "${l.count { it.active }} de ${l.size} categorias abertas. As abertas aparecem no site (Turmas e pré-inscrição) e no app.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            items(l, key = { it.id }) { c ->
                CartaoCategoria(c, aberta == c.id, onToggle = { aberta = if (aberta == c.id) null else c.id },
                    onAtivar = { salvar(c.copy(active = it), if (it) "${c.name} aberta" else "${c.name} fechada") },
                    onSalvar = { salvar(it, "Categoria salva"); aberta = null })
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun CartaoCategoria(c: CategoriaGestao, aberta: Boolean, onToggle: () -> Unit, onAtivar: (Boolean) -> Unit, onSalvar: (CategoriaGestao) -> Unit) {
    var dias by remember(c) { mutableStateOf(c.dias.takeIf { it != "A definir" }.orEmpty()) }
    var horario by remember(c) { mutableStateOf(c.horario) }
    var local by remember(c) { mutableStateOf(c.local.takeIf { it != "A definir" }.orEmpty()) }
    var foco by remember(c) { mutableStateOf(c.foco) }
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    listOf(c.idade, c.dias.takeIf { it.isNotBlank() && it != "A definir" }, c.horario.ifBlank { null }).filterNotNull().joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(c.active, onAtivar, colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.secondary))
        }
        if (aberta) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(dias, { dias = it }, "Dias", placeholder = "Ter e Qui")
                Campo(horario, { horario = it }, "Horário", placeholder = "19h às 21h")
                Campo(local, { local = it }, "Local", placeholder = "Ginásio municipal")
                Campo(foco, { foco = it }, "Foco da turma", linhas = 2)
                BotaoPrincipal("Salvar", { onSalvar(c.copy(dias = dias, horario = horario, local = local, foco = foco)) })
            }
        }
    }
}

// ---------------------------------------------------------------- Convites

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConvitesScreen(state: AppState.SignedIn) {
    val repo = remember { GestaoRepository() }
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val (todas, minhas) = rememberCategorias(state, repo)
    var lista by remember { mutableStateOf<List<Convite>?>(null) }
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var rotulo by rememberSaveable { mutableStateOf("") }
    var dias by rememberSaveable { mutableIntStateOf(30) }
    var criando by remember { mutableStateOf(false) }
    var desativar by remember { mutableStateOf<Convite?>(null) }
    LaunchedEffect(Unit) { lista = runCatching { repo.convites() }.getOrDefault(emptyList()) }
    LaunchedEffect(minhas) { if (cat == null) cat = minhas.firstOrNull()?.id }

    fun nomeCat(id: String) = todas?.firstOrNull { it.id == id }?.name ?: id
    fun texto(c: Convite) =
        "Convite da Antônio Carlos Farmers (${nomeCat(c.categoryId)}).\n\n" +
            "1. Instale o app Farmers e entre com sua conta Google.\n" +
            "2. Toque em \"Tenho um convite\" e digite o código: ${c.codigo}\n\n" +
            "O código vale até ${c.expiresAt?.curta() ?: "--"}."

    TelaInterna("Convites", "Gestão") {
        val l = lista ?: return@TelaInterna Carregando()
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Secao(Icons.Filled.Add, "Novo convite") {
                    Text("Quem usar o código entra como atleta pendente, com a categoria sugerida. Você aprova em Membros.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    if (minhas.isEmpty()) Text("Nenhuma categoria aberta.", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { minhas.forEach { c -> Chip(cat == c.id, c.name) { cat = c.id } } }
                    Campo(rotulo, { rotulo = it }, "Para quem (opcional)", placeholder = "Ex.: Turma de terça")
                    Spacer(Modifier.height(6.dp))
                    Text("Validade", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(7, 30, 90).forEach { d -> Chip(dias == d, "$d dias") { dias = d } } }
                    Spacer(Modifier.height(8.dp))
                    BotaoPrincipal("Criar convite", {
                        val c = cat ?: return@BotaoPrincipal
                        criando = true
                        scope.launch {
                            runCatching { repo.criarConvite(c, rotulo, dias, state.uid) }
                                .onSuccess { codigo ->
                                    val novo = Convite(codigo, c, rotulo.trim(), true, Date(System.currentTimeMillis() + dias * 86_400_000L), 0, Date())
                                    lista = listOf(novo) + l
                                    rotulo = ""
                                    compartilhar(ctx, texto(novo))
                                }
                                .onFailure { aviso("Não foi possível criar o convite.") }
                            criando = false
                        }
                    }, enabled = cat != null, ocupado = criando, icone = Icons.Filled.Share)
                }
            }
            item { RotuloGrupo("Convites") }
            if (l.isEmpty()) item { TextoVazio("Nenhum convite criado ainda.", Modifier.padding(horizontal = 20.dp)) }
            items(l, key = { it.codigo }) { c ->
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                c.codigo, fontFamily = FontFamily.Monospace, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                                color = if (c.valido) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                listOfNotNull(nomeCat(c.categoryId), c.label.ifBlank { null }).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                (if (c.valido) "Vale até ${c.expiresAt?.curta() ?: "--"}" else if (!c.active) "Desativado" else "Expirou") +
                                    " · ${c.uses} ${if (c.uses == 1) "uso" else "usos"}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (c.valido) {
                            IconButton(onClick = { compartilhar(ctx, texto(c)) }) { Icon(Icons.Filled.Share, "Compartilhar") }
                            IconButton(onClick = { desativar = c }) { Icon(Icons.Filled.Delete, "Desativar", tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
    desativar?.let { c ->
        Confirmar(
            "Desativar convite?", "O código ${c.codigo} deixa de funcionar. Quem já entrou continua no cadastro.", "Desativar",
            onConfirm = {
                desativar = null
                scope.launch {
                    runCatching { repo.desativarConvite(c.codigo) }
                        .onSuccess { lista = lista?.map { if (it.codigo == c.codigo) it.copy(active = false) else it } }
                        .onFailure { aviso("Não foi possível desativar.") }
                }
            },
            onDismiss = { desativar = null }, perigo = true,
        )
    }
}

// ---------------------------------------------------------------- Atletas

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AtletasScreen(state: AppState.SignedIn) {
    val repo = remember { GestaoRepository() }
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val (todas, minhas) = rememberCategorias(state, repo)
    var filtro by rememberSaveable { mutableStateOf<String?>(null) }
    var comConta by remember { mutableStateOf<List<Integrante>?>(null) }
    var semConta by remember { mutableStateOf<List<AtletaSemConta>?>(null) }
    var editando by remember { mutableStateOf<AtletaSemConta?>(null) }
    var versao by remember { mutableIntStateOf(0) }

    LaunchedEffect(minhas, versao) {
        if (todas == null) return@LaunchedEffect
        val ids = minhas.map { it.id }.toSet()
        comConta = runCatching { repo.turma(ids).filter { it.temConta } }.getOrDefault(emptyList())
        semConta = runCatching { repo.atletasSemConta().filter { a -> state.admin() || a.categoryIds.any { it in ids } } }.getOrDefault(emptyList())
    }
    fun nomeCat(id: String) = todas?.firstOrNull { it.id == id }?.name ?: id

    TelaInterna(
        "Atletas", "Gestão",
        rodape = { BotaoPrincipal("Cadastrar atleta sem conta", { editando = AtletaSemConta("", "", "", listOfNotNull(filtro ?: minhas.firstOrNull()?.id), "", "") }, icone = Icons.Filled.Add) },
    ) {
        if (todas == null || comConta == null || semConta == null) return@TelaInterna Carregando()
        val visiveisConta = comConta!!.filter { filtro == null || filtro in it.categoryIds }
        val visiveisSem = semConta!!.filter { filtro == null || filtro in it.categoryIds }
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(filtro == null, "Todas") { filtro = null }
                    minhas.forEach { c -> Chip(filtro == c.id, c.name) { filtro = c.id } }
                }
            }
            item { RotuloGrupo("Com conta no app · ${visiveisConta.size}") }
            if (visiveisConta.isEmpty()) item { TextoVazio("Ninguém aprovado nesta categoria ainda.", Modifier.padding(horizontal = 20.dp)) }
            items(visiveisConta, key = { it.id }) { a ->
                LinhaPessoa(a.nome, a.foto, listOfNotNull(a.idade?.let { "$it anos" }, a.categoryIds.joinToString(", ") { nomeCat(it) }).joinToString(" · "))
            }
            item { RotuloGrupo("Sem conta (cadastrados pela comissão) · ${visiveisSem.size}") }
            if (visiveisSem.isEmpty()) item { TextoVazio("Use o botão abaixo para cadastrar crianças e atletas que não usam o app.", Modifier.padding(horizontal = 20.dp)) }
            items(visiveisSem, key = { "s" + it.id }) { a ->
                val idade = runCatching { Period.between(LocalDate.parse(a.birthDate), LocalDate.now()).years }.getOrNull()
                LinhaPessoa(
                    a.name, "",
                    listOfNotNull(idade?.let { "$it anos" }, a.categoryIds.joinToString(", ") { nomeCat(it) }, a.responsavel.ifBlank { null }?.let { "Resp.: $it" }).joinToString(" · "),
                ) { editando = a }
            }
        }
    }

    editando?.let { a ->
        ModalBottomSheet(onDismissRequest = { editando = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            EditorAtleta(
                a, if (state.admin()) todas.orEmpty().filter { it.active } else minhas, podeExcluir = state.admin() && a.id.isNotBlank(),
                onSalvar = { novo ->
                    scope.launch {
                        runCatching { repo.salvarAtleta(novo, state.uid) }
                            .onSuccess { aviso("Atleta salvo"); editando = null; versao++ }
                            .onFailure { aviso("Não foi possível salvar.") }
                    }
                },
                onExcluir = {
                    scope.launch {
                        runCatching { repo.excluirAtleta(a.id) }
                            .onSuccess { aviso("Cadastro excluído"); editando = null; versao++ }
                            .onFailure { aviso("Não foi possível excluir.") }
                    }
                },
            )
        }
    }
}

@Composable
private fun LinhaPessoa(nome: String, foto: String, detalhe: String, extra: @Composable () -> Unit = {}, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Foto(nome, foto, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(nome, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detalhe.isNotBlank()) Text(detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        extra()
        if (onClick != null) Icon(Icons.Filled.Edit, "Editar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorAtleta(a: AtletaSemConta, categorias: List<CategoriaGestao>, podeExcluir: Boolean, onSalvar: (AtletaSemConta) -> Unit, onExcluir: () -> Unit) {
    val ctx = LocalContext.current
    var nome by remember { mutableStateOf(a.name) }
    var nasc by remember { mutableStateOf(a.birthDate) }
    var cats by remember { mutableStateOf(a.categoryIds) }
    var resp by remember { mutableStateOf(a.responsavel) }
    var tel by remember { mutableStateOf(a.telefone) }
    var excluir by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (a.id.isBlank()) "Novo atleta" else "Editar atleta", style = MaterialTheme.typography.titleLarge)
        Campo(nome, { nome = it }, "Nome completo")
        val data = runCatching { LocalDate.parse(nasc) }.getOrNull()
        OutlinedButton(onClick = { escolherData(ctx, data ?: LocalDate.now().minusYears(12)) { nasc = it.toString() } }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(data?.let { "Nascimento: ${it.format(DATA_CURTA)} · ${Period.between(it, LocalDate.now()).years} anos" } ?: "Data de nascimento", Modifier.weight(1f))
        }
        Text("Categorias", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categorias.forEach { c -> Chip(c.id in cats, c.name) { cats = if (c.id in cats) cats - c.id else cats + c.id } }
        }
        Campo(resp, { resp = it }, "Responsável", placeholder = "Nome da mãe, pai ou responsável")
        Campo(tel, { tel = it.filter { ch -> ch.isDigit() || ch in "()+- " }.take(20) }, "Telefone do responsável", numerico = true)
        Text("Contato visível só para a administração, o técnico da categoria e o responsável.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BotaoPrincipal("Salvar", { onSalvar(a.copy(name = nome, birthDate = nasc, categoryIds = cats, responsavel = resp, telefone = tel)) }, enabled = nome.trim().length > 1 && cats.isNotEmpty())
        if (podeExcluir) TextButton(onClick = { excluir = true }, modifier = Modifier.fillMaxWidth()) { Text("Excluir cadastro", color = MaterialTheme.colorScheme.error) }
    }
    if (excluir) Confirmar(
        "Excluir ${a.name}?", "O cadastro e o contato do responsável são apagados de vez. As chamadas antigas continuam, mas sem o nome.", "Excluir",
        onConfirm = { excluir = false; onExcluir() }, onDismiss = { excluir = false }, perigo = true,
    )
}

// ---------------------------------------------------------------- Chamada

@Composable
internal fun ChamadaScreen(state: AppState.SignedIn) {
    val repo = remember { GestaoRepository() }
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val (todas, minhas) = rememberCategorias(state, repo)
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var dia by rememberSaveable { mutableStateOf(LocalDate.now(ZONA).toString()) }
    var turma by remember { mutableStateOf<List<Integrante>?>(null) }
    var presentes by remember { mutableStateOf(setOf<String>()) }
    var obs by remember { mutableStateOf("") }
    var jaSalva by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    LaunchedEffect(minhas) { if (cat == null) cat = minhas.firstOrNull()?.id }
    LaunchedEffect(cat) { turma = null; cat?.let { c -> turma = runCatching { repo.turma(listOf(c)) }.getOrDefault(emptyList()) } }
    LaunchedEffect(cat, dia) {
        val c = cat ?: return@LaunchedEffect
        val ch = runCatching { repo.chamada(c, dia) }.getOrNull()
        presentes = ch?.presentes.orEmpty(); obs = ch?.observacao.orEmpty(); jaSalva = ch != null
    }

    TelaInterna(
        "Chamada", "Comissão técnica",
        rodape = {
            BotaoPrincipal(if (jaSalva) "Atualizar chamada" else "Salvar chamada", {
                val c = cat ?: return@BotaoPrincipal
                salvando = true
                scope.launch {
                    runCatching { repo.salvarChamada(Chamada(c, dia, presentes, turma.orEmpty().size, obs), state.uid) }
                        .onSuccess { jaSalva = true; aviso("Chamada salva: ${presentes.size} presentes") }
                        .onFailure { aviso("Não foi possível salvar. Confira a conexão.") }
                    salvando = false
                }
            }, enabled = cat != null && turma != null, ocupado = salvando)
        },
    ) {
        if (todas == null) return@TelaInterna Carregando()
        if (minhas.isEmpty()) return@TelaInterna SemCategoria()
        SeletorCategoria(minhas, cat) { cat = it }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val hoje = LocalDate.now(ZONA)
            Chip(dia == hoje.toString(), "Hoje") { dia = hoje.toString() }
            Chip(dia == hoje.minusDays(1).toString(), "Ontem") { dia = hoje.minusDays(1).toString() }
            OutlinedButton(onClick = { escolherData(ctx, LocalDate.parse(dia)) { dia = it.toString() } }) {
                Icon(Icons.Filled.CalendarMonth, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text(dia.dataBonita())
            }
        }
        val t = turma
        if (t == null) return@TelaInterna Carregando()
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${presentes.size}/${t.size} presentes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (jaSalva) Selinho("salva", Color(0xFF34C759))
            TextButton(onClick = { presentes = if (presentes.size == t.size) emptySet() else t.map { it.id }.toSet() }) {
                Text(if (presentes.size == t.size && t.isNotEmpty()) "Limpar" else "Todos")
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            if (t.isEmpty()) item { TextoVazio("Nenhum atleta nesta categoria. Aprove membros ou cadastre atletas em Atletas.", Modifier.padding(horizontal = 20.dp)) }
            items(t, key = { it.id }) { a ->
                val p = a.id in presentes
                Row(
                    Modifier.fillMaxWidth().clickable { presentes = if (p) presentes - a.id else presentes + a.id }
                        .background(if (p) Color(0xFF34C759).copy(alpha = 0.08f) else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Foto(a.nome, a.foto, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.nome, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!a.temConta) Text("sem conta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Checkbox(p, { presentes = if (p) presentes - a.id else presentes + a.id })
                }
            }
            item { Campo(obs, { obs = it }, "Observação do treino (opcional)", Modifier.padding(16.dp), linhas = 2) }
        }
    }
}

// ---------------------------------------------------------------- Planejar treino

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanosScreen(state: AppState.SignedIn) {
    val repo = remember { GestaoRepository() }
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val (todas, minhas) = rememberCategorias(state, repo)
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var planos by remember { mutableStateOf<List<PlanoTreino>?>(null) }
    var editando by remember { mutableStateOf<PlanoTreino?>(null) }
    var versao by remember { mutableIntStateOf(0) }
    LaunchedEffect(minhas) { if (cat == null) cat = minhas.firstOrNull()?.id }
    LaunchedEffect(cat, versao) { cat?.let { c -> planos = runCatching { repo.planos(listOf(c)) }.getOrDefault(emptyList()) } }

    TelaInterna(
        "Planejar treino", "Comissão técnica",
        rodape = {
            BotaoPrincipal("Novo plano", {
                val c = cat ?: return@BotaoPrincipal
                editando = PlanoTreino("", c, LocalDate.now(ZONA).toString(), "", "", emptyList())
            }, enabled = cat != null, icone = Icons.Filled.Add)
        },
    ) {
        if (todas == null) return@TelaInterna Carregando()
        if (minhas.isEmpty()) return@TelaInterna SemCategoria()
        SeletorCategoria(minhas, cat) { cat = it; planos = null }
        val l = planos ?: return@TelaInterna Carregando()
        val hoje = LocalDate.now(ZONA).toString()
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            if (l.isEmpty()) item { TextoVazio("Nenhum plano ainda. Toque em Novo plano e marque os exercícios de cada etapa.", Modifier.padding(horizontal = 20.dp)) }
            val proximos = l.filter { it.data >= hoje }.sortedBy { it.data }
            val passados = l.filter { it.data < hoje }
            if (proximos.isNotEmpty()) item { RotuloGrupo("Próximos") }
            items(proximos, key = { it.id }) { p -> CartaoPlano(p) { editando = p } }
            if (passados.isNotEmpty()) item { RotuloGrupo("Anteriores") }
            items(passados, key = { it.id }) { p -> CartaoPlano(p) { editando = p } }
        }
    }

    editando?.let { p -> FolhaEditarPlano(p, state.uid, onFechar = { editando = null }, onMudou = { versao++ }) }
}

/** Editor do plano numa folha, com salvar, excluir e usar como modelo (Planejar treino e aba Do time). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolhaEditarPlano(p: PlanoTreino, uid: String, onFechar: () -> Unit, onMudou: () -> Unit) {
    val repo = remember { GestaoRepository() }
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    var plano by remember(p) { mutableStateOf(p) }
    ModalBottomSheet(onDismissRequest = onFechar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        EditorPlano(
            plano,
            onSalvar = { novo ->
                scope.launch {
                    runCatching { repo.salvarPlano(novo, uid) }
                        .onSuccess { id -> Avisos.avisarEvento("treino", id); aviso("Plano salvo"); onMudou(); onFechar() }
                        .onFailure { aviso("Não foi possível salvar.") }
                }
            },
            onExcluir = {
                scope.launch {
                    runCatching { repo.excluirPlano(plano.id) }
                        .onSuccess { aviso("Plano excluído"); onMudou(); onFechar() }
                        .onFailure { aviso("Não foi possível excluir.") }
                }
            },
            onDuplicar = { plano = plano.copy(id = "", data = LocalDate.now(ZONA).toString(), status = "", presentes = null, total = null) },
        )
    }
}

@Composable
private fun CartaoPlano(p: PlanoTreino, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.data.dataBonita() + (if (p.hora.isNotBlank()) " · ${p.hora}" else ""), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                Text("${p.minutos} min", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(p.titulo.ifBlank { "Treino" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (p.objetivo.isNotBlank()) Text(p.objetivo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(p.blocos.joinToString(" → ") { "${it.nome} ${it.minutos}'" }, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorPlano(p: PlanoTreino, onSalvar: (PlanoTreino) -> Unit, onExcluir: () -> Unit, onDuplicar: () -> Unit) {
    val ctx = LocalContext.current
    val banco = remember { BancoExercicios.de(ctx) }
    val anims = remember { Animacoes.de(ctx) }
    val nivel = remember(p.categoryId) { banco.nivelDaCategoria(p.categoryId) }
    val inicial = remember(p) { banco.escolhasDe(p.blocos) }
    var data by remember(p) { mutableStateOf(p.data) }
    var hora by remember(p) { mutableStateOf(p.hora) }
    // Sem hora no plano: sugere a do horário da turma ("19h às 21h" → 19:00)
    LaunchedEffect(p) {
        if (p.hora.isBlank()) runCatching { GestaoRepository().categorias().firstOrNull { it.id == p.categoryId }?.horario }.getOrNull()
            ?.let { horaDoTexto(it) }?.let { hora = it }
    }
    var titulo by remember(p) { mutableStateOf(p.titulo) }
    var objetivo by remember(p) { mutableStateOf(p.objetivo) }
    var escolhas by remember(p) { mutableStateOf(inicial.first) }
    var extras by remember(p) { mutableStateOf(inicial.second) }
    var etapa by remember(p) { mutableStateOf(ETAPAS.first().id) }
    var fund by remember(p) { mutableStateOf<String?>(null) }
    var sugerindo by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var vendo by remember { mutableStateOf<Exercicio?>(null) }
    val cor = MaterialTheme.colorScheme.secondary
    val total = banco.minutos(escolhas) + extras.sumOf { it.minutos }
    val marcados = escolhas[etapa].orEmpty()
    val funds = banco.fundamentos.filter { banco.para(nivel, etapa, it.id).isNotEmpty() }
    val doNivel = banco.para(nivel, etapa, fund)
    // marcados de outro nível (plano antigo ou turma trocada) continuam aparecendo
    val lista = marcados.mapNotNull { banco.exercicio(it) }.filter { it !in doNivel && (fund == null || it.fundamento == fund) } + doNivel
    val blocos = banco.montar(escolhas, extras)

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (p.id.isBlank()) "Novo plano" else "Editar plano", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("$total min", style = MaterialTheme.typography.titleMedium, color = cor)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { escolherData(ctx, runCatching { LocalDate.parse(data) }.getOrDefault(LocalDate.now())) { data = it.toString() } }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(data.dataBonita())
            }
            OutlinedButton(onClick = {
                val h = runCatching { java.time.LocalTime.parse(hora) }.getOrDefault(java.time.LocalTime.of(19, 0))
                TimePickerDialog(ctx, { _, hh, mm -> hora = "%02d:%02d".format(hh, mm) }, h.hour, h.minute, true).show()
            }) {
                Icon(Icons.Filled.Schedule, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(hora.ifBlank { "Hora" })
            }
        }
        Campo(titulo, { titulo = it }, "Título", placeholder = "Ex.: Arremesso após drible")
        Campo(objetivo, { objetivo = it }, "Objetivo", placeholder = "O que a turma deve sair sabendo", linhas = 2)
        OutlinedButton(onClick = { sugerindo = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
            Text("Montar treino sugerido (${banco.niveis.firstOrNull { it.id == nivel }?.nome.orEmpty()})")
        }

        Text("Etapas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ETAPAS.chunked(2).forEach { par ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                par.forEach { et ->
                    val sel = et.id == etapa
                    val n = escolhas[et.id].orEmpty().size
                    Surface(
                        onClick = { etapa = et.id; fund = null },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) cor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        contentColor = if (sel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(et.nome, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (n == 0) "nenhum exercício" else "$n " + (if (n == 1) "exercício" else "exercícios") + " · ${banco.minutos(escolhas, et.id)} min",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }

        if (funds.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(fund == null, "Todos") { fund = null }
            funds.forEach { f -> Chip(fund == f.id, f.nome) { fund = f.id } }
        }
        Text("Toque para marcar na ordem do treino; toque de novo para tirar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (lista.isEmpty()) Text("Nenhum exercício desta etapa para o nível da turma.", style = MaterialTheme.typography.bodyMedium)
        lista.chunked(2).forEach { par ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                par.forEach { e ->
                    CartaoExercicio(
                        e, ordem = marcados.indexOf(e.id) + 1, fundamento = banco.nomeFundamento(e.fundamento), animado = e.id in anims,
                        onClick = { escolhas = banco.alternar(escolhas, e) }, onVer = { vendo = e },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (par.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (extras.isNotEmpty()) {
            Text("Texto livre (plano antigo)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            extras.forEachIndexed { i, b ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                    Row(Modifier.padding(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(listOf(b.nome.ifBlank { "Bloco" }, if (b.minutos > 0) "${b.minutos} min" else null).filterNotNull().joinToString(" · "), fontWeight = FontWeight.Bold)
                            if (b.descricao.isNotBlank()) Text(b.descricao, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { extras = extras.toMutableList().also { it.removeAt(i) } }) {
                            Icon(Icons.Filled.Delete, "Remover bloco", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        BotaoPrincipal("Salvar plano", { onSalvar(p.copy(data = data, hora = hora, titulo = titulo, objetivo = objetivo, blocos = blocos)) }, enabled = blocos.isNotEmpty())
        if (p.id.isNotBlank()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onDuplicar) { Text("Usar como modelo") }
                TextButton(onClick = { excluir = true }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    vendo?.let { e -> anims[e.id]?.let { JanelaQuadra(e, it) { vendo = null } } }
    if (excluir) Confirmar("Excluir plano?", "O plano de ${p.data.dataBonita()} será apagado de vez.", "Excluir", onConfirm = { excluir = false; onExcluir() }, onDismiss = { excluir = false }, perigo = true)
    if (sugerindo) androidx.compose.material3.AlertDialog(
        onDismissRequest = { sugerindo = false },
        title = { Text("Treino sugerido") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Escolha o foco do dia. A grade fica marcada com 1 aquecimento, 3 fundamentos, 1 jogo e 1 volta à calma. Dá para trocar tudo depois.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    banco.focos.forEach { f ->
                        Chip(false, f.nome) {
                            val s = banco.treinoSugerido(nivel, f.id)
                            escolhas = s.escolhas
                            if (titulo.isBlank()) titulo = s.titulo
                            if (objetivo.isBlank()) objetivo = s.objetivo
                            etapa = ETAPAS.first().id; fund = null; sugerindo = false
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { sugerindo = false }) { Text("Cancelar") } },
    )
}

/** Cartão da grade: toque marca (mostra a ordem) e toque de novo desmarca. */
@Composable
private fun CartaoExercicio(e: Exercicio, ordem: Int, fundamento: String, animado: Boolean, onClick: () -> Unit, onVer: () -> Unit, modifier: Modifier) {
    val marcado = ordem > 0
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp),
        color = if (marcado) cor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (marcado) BorderStroke(2.dp, cor) else null,
    ) {
        Column(Modifier.fillMaxHeight().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(e.nome, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                if (marcado) Box(Modifier.padding(start = 4.dp).size(22.dp).background(cor, CircleShape), contentAlignment = Alignment.Center) {
                    Text("$ordem", color = MaterialTheme.colorScheme.onSecondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Text("${e.minutos} min · $fundamento", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            if (animado) Row(
                Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onVer).padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.PlayCircle, null, Modifier.size(16.dp), tint = cor); Spacer(Modifier.width(4.dp))
                Text("Ver na quadra", style = MaterialTheme.typography.labelMedium, color = cor)
            }
        }
    }
}

/** O exercício animado na quadra. */
@Composable
internal fun JanelaQuadra(e: Exercicio, anim: Animacao, onFechar: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(e.nome) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuadraAnimada(anim)
                Text("${e.material} · ${e.minutos} min. ${e.descricao}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onFechar) { Text("Fechar") } },
    )
}

// ---------------------------------------------------------------- Desafios da turma

@Composable
internal fun DesafiosTurmaScreen(state: AppState.SignedIn) {
    val nav = com.basqueteac.app.ui.LocalNav.current
    val repo = remember { GestaoRepository() }
    val (todas, minhas) = rememberCategorias(state, repo)
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var fundamento by rememberSaveable { mutableStateOf<String?>(null) }
    var dados by remember { mutableStateOf<Pair<List<Integrante>, Map<String, Map<String, Recorde>>>?>(null) }
    LaunchedEffect(minhas) { if (cat == null) cat = minhas.firstOrNull()?.id }
    LaunchedEffect(cat) {
        val c = cat ?: return@LaunchedEffect
        dados = null
        val t = runCatching { repo.turma(listOf(c)).filter { it.temConta } }.getOrDefault(emptyList())
        val r = runCatching { repo.recordesDe(t.mapNotNull { it.uid }) }.getOrDefault(emptyMap())
        dados = t to r
    }

    TelaInterna("Desafios da turma", "Comissão técnica") {
        if (todas == null) return@TelaInterna Carregando()
        if (minhas.isEmpty()) return@TelaInterna SemCategoria()
        SeletorCategoria(minhas, cat) { cat = it }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(fundamento == null, "Geral") { fundamento = null }
            FUNDAMENTOS.forEach { f -> Chip(fundamento == f.id, f.titulo) { fundamento = f.id } }
        }
        val (turma, recordes) = dados ?: return@TelaInterna Carregando()
        val lista = if (fundamento == null) DESAFIOS else desafiosDe(fundamento!!)
        val max = lista.size * 3
        val ranking = turma.map { a -> a to estrelasDe(lista, recordes[a.uid].orEmpty()) }.sortedByDescending { it.second }
        val ativos = ranking.count { it.second > 0 }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Secao(Icons.Filled.EmojiEvents, "Resumo") {
                    LinhaDeNumeros(
                        "${turma.size}" to "atletas",
                        "$ativos" to "já jogaram",
                        (if (turma.isEmpty()) "--" else String.format(PT_BR, "%.1f", ranking.sumOf { it.second }.toDouble() / turma.size).removeSuffix(",0")) to "★ média",
                    )
                }
            }
            if (turma.isEmpty()) item { TextoVazio("Os desafios são feitos no app. Atletas sem conta não aparecem aqui.", Modifier.padding(horizontal = 20.dp)) }
            items(ranking, key = { it.first.id }) { (a, estrelas) ->
                Row(Modifier.fillMaxWidth().clickable { a.uid?.let { nav.abrir("atleta/$it") } }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val pos = ranking.indexOfFirst { it.second == estrelas } + 1
                    Text(if (estrelas > 0) "$pos" else "–", Modifier.width(28.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Foto(a.nome, a.foto, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.nome, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(
                            progress = { estrelas.toFloat() / max }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(5.dp),
                            color = Color(CORES_NIVEL[2]), drawStopIndicator = {},
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("★ $estrelas", color = Color(CORES_NIVEL[2]), fontWeight = FontWeight.Bold)
                }
            }
            item {
                Text(
                    "Total possível: ${if (fundamento == null) TOTAL_ESTRELAS else max} estrelas.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item { cat?.let { AvisarDesafio(it, lista) } }
        }
    }
}

/** Comissão manda "Novo desafio da turma" (push) para atletas e responsáveis da turma. */
@Composable
private fun AvisarDesafio(cat: String, lista: List<com.basqueteac.app.data.Desafio>) {
    val scope = rememberCoroutineScope()
    var escolhido by remember(cat) { mutableStateOf<String?>(null) }
    var abrir by remember { mutableStateOf(false) }
    var enviando by remember { mutableStateOf(false) }
    var resposta by remember(cat) { mutableStateOf("") }
    Secao(Icons.Filled.EmojiEvents, "Avisar a turma") {
        Text(
            "Manda o aviso “Novo desafio da turma” para os atletas e responsáveis (quem ativou as notificações).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Box {
            androidx.compose.material3.OutlinedButton(onClick = { abrir = true }, modifier = Modifier.fillMaxWidth()) {
                Text(escolhido ?: "Escolha o desafio", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.material3.DropdownMenu(abrir, { abrir = false }) {
                lista.forEach { d ->
                    androidx.compose.material3.DropdownMenuItem(text = { Text(d.titulo) }, onClick = { escolhido = d.titulo; resposta = ""; abrir = false })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        com.basqueteac.app.ui.BotaoPrincipal("Enviar aviso", {
            val nome = escolhido ?: return@BotaoPrincipal
            enviando = true
            scope.launch {
                resposta = runCatching { com.basqueteac.app.data.Avisos.avisarDesafio(cat, nome) }.fold(
                    { n -> if (n > 0) "Aviso enviado para $n aparelho${if (n > 1) "s" else ""}." else "Ninguém da turma ativou os avisos ainda." },
                    { it.message ?: "Não foi possível enviar." },
                )
                enviando = false
            }
        }, Modifier.fillMaxWidth(), enabled = escolhido != null, ocupado = enviando)
        if (resposta.isNotBlank()) Text(resposta, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
    }
    Spacer(Modifier.navigationBarsPadding().height(16.dp))
}

// ---------------------------------------------------------------- Minha turma

private data class LinhaTurma(val a: Integrante, val presencas: Int, val estrelas: Int, val treinos: Int)

@Composable
internal fun TurmaScreen(state: AppState.SignedIn) {
    val nav = com.basqueteac.app.ui.LocalNav.current
    val repo = remember { GestaoRepository() }
    val (todas, minhas) = rememberCategorias(state, repo)
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var dados by remember { mutableStateOf<Pair<List<LinhaTurma>, List<Chamada>>?>(null) }
    LaunchedEffect(minhas) { if (cat == null) cat = minhas.firstOrNull()?.id }
    LaunchedEffect(cat) {
        val c = cat ?: return@LaunchedEffect
        dados = null
        val desde = LocalDate.now(ZONA).minusDays(30)
        val t = runCatching { repo.turma(listOf(c)) }.getOrDefault(emptyList())
        val uids = t.mapNotNull { it.uid }
        val ch = runCatching { repo.chamadas(listOf(c), desde) }.getOrDefault(emptyList())
        val rec = runCatching { repo.recordesDe(uids) }.getOrDefault(emptyMap())
        val tr = runCatching { repo.treinosDe(uids, desde) }.getOrDefault(emptyMap())
        dados = t.map { a ->
            LinhaTurma(a, ch.count { a.id in it.presentes }, estrelasDe(DESAFIOS, rec[a.uid].orEmpty()), tr[a.uid] ?: 0)
        }.sortedWith(compareByDescending<LinhaTurma> { it.presencas }.thenBy { it.a.nome.lowercase() }) to ch
    }

    // Toque no atleta: evolução mês a mês (presença, pontos, desafios). Jogos carregam uma vez.
    var aberto by remember { mutableStateOf<String?>(null) }
    var evolucoes by remember { mutableStateOf(mapOf<String, List<com.basqueteac.app.data.MesEvolucao>>()) }
    var grupo by remember { mutableStateOf<com.basqueteac.app.data.GroupData?>(null) }
    LaunchedEffect(aberto) {
        val id = aberto ?: return@LaunchedEffect
        val a = dados?.first?.firstOrNull { it.a.id == id }?.a ?: return@LaunchedEffect
        if (id in evolucoes) return@LaunchedEffect
        if (a.uid != null && grupo == null) grupo = runCatching { com.basqueteac.app.data.GroupRepository().load() }.getOrNull()
        evolucoes = evolucoes + (id to com.basqueteac.app.data.evolucaoMensal(a.id, a.uid, listOfNotNull(cat), grupo))
    }

    TelaInterna("Minha turma", "Comissão técnica") {
        if (todas == null) return@TelaInterna Carregando()
        if (minhas.isEmpty()) return@TelaInterna SemCategoria()
        SeletorCategoria(minhas, cat) { cat = it }
        val (linhas, chamadas) = dados ?: return@TelaInterna Carregando()
        val treinosDados = chamadas.size
        val media = if (treinosDados == 0 || linhas.isEmpty()) null else chamadas.sumOf { it.presentes.size } * 100 / (treinosDados * linhas.size)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Secao(Icons.Filled.CalendarMonth, "Últimos 30 dias") {
                    LinhaDeNumeros(
                        "${linhas.size}" to "atletas",
                        "$treinosDados" to "chamadas",
                        (media?.let { "$it%" } ?: "--") to "presença",
                        "${linhas.sumOf { it.treinos }}" to "treinos IA",
                    )
                }
            }
            if (chamadas.isNotEmpty()) item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    chamadas.take(12).reversed().forEach { c ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(c.data.substring(8) + "/" + c.data.substring(5, 7), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${c.presentes.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
                    Text("Atleta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    listOf("PRES.", "★", "IA").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(52.dp)) }
                }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
            if (linhas.isEmpty()) item { TextoVazio("Nenhum atleta nesta categoria ainda.", Modifier.padding(horizontal = 20.dp)) }
            items(linhas, key = { it.a.id }) { l ->
                Row(Modifier.fillMaxWidth().clickable { aberto = if (aberto == l.a.id) null else l.a.id }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Foto(l.a.nome, l.a.foto, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.a.nome, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(l.a.idade?.let { "$it anos" }, if (l.a.temConta) null else "sem conta").joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val pct = if (treinosDados == 0) null else l.presencas * 100 / treinosDados
                    Text(
                        pct?.let { "$it%" } ?: "--", Modifier.width(52.dp), fontWeight = FontWeight.Bold,
                        color = when { pct == null -> MaterialTheme.colorScheme.onSurfaceVariant; pct >= 75 -> Color(0xFF34C759); pct >= 50 -> Color(0xFFF59E0B); else -> MaterialTheme.colorScheme.error },
                    )
                    Text(if (l.a.temConta) "${l.estrelas}" else "–", Modifier.width(52.dp), color = Color(CORES_NIVEL[2]), fontWeight = FontWeight.Bold)
                    Text(if (l.a.temConta) "${l.treinos}" else "–", Modifier.width(52.dp))
                }
                if (aberto == l.a.id) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    val evo = evolucoes[l.a.id]
                    if (evo == null) Text("Carregando evolução...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else com.basqueteac.app.ui.EvolucaoMensal(evo, semConta = !l.a.temConta)
                    l.a.uid?.let { u -> androidx.compose.material3.TextButton(onClick = { nav.abrir("atleta/$u") }) { Text("Ver perfil do atleta") } }
                }
            }
            item {
                Text(
                    "Presença conta as chamadas dos últimos 30 dias. Toque no atleta para ver a evolução mês a mês. ★ = estrelas nos desafios; IA = treinos com câmera no período.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp).navigationBarsPadding(),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Convite (visitante)

/** Campo de código para quem ainda não é membro. */
@Composable
internal fun EntrarComConvite(state: AppState.SignedIn, onFechar: () -> Unit, onEntrou: () -> Unit) {
    val repo = remember { GestaoRepository() }
    val scope = rememberCoroutineScope()
    var codigo by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (ok != null) onEntrou() else onFechar() },
        title = { Text(if (ok != null) "Pedido enviado!" else "Tenho um convite") },
        text = {
            if (ok != null) {
                Text("Seu cadastro em $ok foi enviado. A comissão vai aprovar e você recebe acesso em seguida.")
            } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Digite o código que o técnico mandou.", style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(8); erro = null },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace, letterSpacing = 3.sp),
                    placeholder = { Text("ABCD2345") },
                    isError = erro != null,
                    supportingText = erro?.let { { Text(it) } },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters),
                )
            }
        },
        confirmButton = {
            if (ok != null) TextButton(onClick = onEntrou) { Text("Ok") }
            else TextButton(enabled = codigo.length >= 6 && !enviando, onClick = {
                enviando = true
                scope.launch {
                    when (val r = repo.usarConvite(codigo, state.uid, state.name, state.email, state.photoUrl)) {
                        is com.basqueteac.app.data.EntradaConvite.Ok -> ok = r.categoria
                        is com.basqueteac.app.data.EntradaConvite.Erro -> erro = r.mensagem
                    }
                    enviando = false
                }
            }) { Text(if (enviando) "Enviando…" else "Entrar") }
        },
        dismissButton = { if (ok == null) TextButton(onClick = onFechar) { Text("Cancelar") } },
    )
}

