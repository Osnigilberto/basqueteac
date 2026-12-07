package com.basqueteac.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Intent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.data.Category
import com.basqueteac.app.data.MemberRow
import com.basqueteac.app.data.MembersRepository
import com.basqueteac.app.data.STATUS_AGUARDANDO_RESPONSAVEL
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

private val FUNCOES = listOf("atleta", "tecnico", "responsavel", "admin")

private fun nomeFuncao(r: String) = when (r) {
    "admin" -> "Administração"
    "tecnico" -> "Técnico"
    "responsavel" -> "Responsável"
    else -> "Atleta"
}

/** Gestão → Membros: aprovar quem chegou, ajustar categoria e funções. */
@Composable
fun MembersScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val repo = remember { MembersRepository() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var membros by remember { mutableStateOf<List<MemberRow>?>(null) }
    var categorias by remember { mutableStateOf<List<Category>>(emptyList()) }
    var erro by remember { mutableStateOf<String?>(null) }
    var aba by rememberSaveable { mutableStateOf(0) }
    var editando by remember { mutableStateOf<MemberRow?>(null) }
    var candidatos by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(Unit) { candidatos = runCatching { com.basqueteac.app.data.ResponsavelRepository().candidatos() }.getOrDefault(emptyList()) }

    suspend fun carregar() {
        runCatching { repo.list() to repo.allCategories() }
            .onSuccess { (m, c) -> membros = m; categorias = c; erro = null }
            .onFailure { erro = "Não foi possível carregar os membros." }
    }
    LaunchedEffect(Unit) { carregar() }

    val pendentes = membros.orEmpty().filter { it.status == "pendente" }
    val outros = membros.orEmpty().filter { it.status != "pendente" }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().background(heroBrush()).statusBarsPadding()
                .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color(0xFFF3EBDD))
                }
                Column {
                    Text("GESTÃO", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp), color = heroLabel())
                    Text("Membros", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF3EBDD))
                }
            }
        }
        PrimaryTabRow(selectedTabIndex = aba) {
            Tab(aba == 0, onClick = { aba = 0 }, text = { Text("Pendentes (${pendentes.size})") })
            Tab(aba == 1, onClick = { aba = 1 }, text = { Text("Membros (${outros.size})") })
        }

        when {
            erro != null -> Text(erro!!, Modifier.padding(24.dp), color = MaterialTheme.colorScheme.error)
            membros == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else -> {
                val lista = if (aba == 0) pendentes else outros
                LazyColumn(Modifier.fillMaxSize().navigationBarsPadding()) {
                    if (lista.isEmpty()) item {
                        Text(
                            if (aba == 0) "Nenhum cadastro esperando aprovação." else "Ninguém aprovado ainda.",
                            Modifier.padding(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(lista, key = { it.uid }) { m ->
                        MembroLinha(m, categorias) { editando = m }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    editando?.let { m ->
        EditarMembroSheet(
            membro = m,
            categorias = categorias,
            candidatos = candidatos.filter { it.first != m.uid },
            onDismiss = { editando = null },
            onSalvar = { roles, cats, menor, filhos ->
                scope.launch {
                    val me = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    runCatching { repo.save(m.uid, roles, cats, menor, m.temConsentimento, me, filhos) }
                        .onFailure { erro = "Não foi possível salvar." }
                    editando = null
                    carregar()
                }
            },
            onEnviarAutorizacao = {
                scope.launch {
                    val me = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    runCatching { repo.criarLinkAutorizacao(m.uid, m.displayName, me) }
                        .onSuccess { token ->
                            val primeiro = m.displayName.substringBefore(' ')
                            val texto = "Olá! $primeiro foi cadastrado na Associação Antônio Carlos Farmers. " +
                                "Por ser menor de idade, precisamos da autorização do responsável para liberar o app: " +
                                "$SITE_URL/consentimento/$token"
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto),
                                    "Enviar autorização",
                                ),
                            )
                        }
                        .onFailure { erro = "Não foi possível criar o link." }
                }
            },
            onDescartar = {
                scope.launch {
                    runCatching { repo.discard(m.uid) }.onFailure { erro = "Não foi possível descartar." }
                    editando = null
                    carregar()
                }
            },
        )
    }
}

@Composable
private fun MembroLinha(m: MemberRow, categorias: List<Category>, onClick: () -> Unit) {
    val nomeCat = { id: String? -> categorias.find { it.id == id }?.name ?: id }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(m, 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(m.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val idade = m.idade?.let { "$it anos" } ?: "idade não informada"
                val detalhe = when {
                    m.status == "pendente" -> m.suggestedCategoryId?.let { "$idade · sugestão: ${nomeCat(it)}" } ?: idade
                    else -> (m.categoryIds.map { nomeCat(it) } + m.roles.filter { it != "atleta" }.map(::nomeFuncao))
                        .joinToString(" · ").ifBlank { idade }
                }
                Text(detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when {
                m.status == STATUS_AGUARDANDO_RESPONSAVEL -> Selo("Aguarda responsável")
                m.menor == true && !m.temConsentimento -> Selo("Menor")
            }
        }
    }
}

/** Foto de perfil; sem foto (ou enquanto carrega), a inicial do nome. */
@Composable
private fun Avatar(m: MemberRow, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            m.displayName.take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
        )
        if (m.photoURL.isNotBlank()) {
            AsyncImage(
                model = m.photoURL,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun Selo(texto: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
        contentColor = MaterialTheme.colorScheme.secondary,
    ) {
        Text(texto, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditarMembroSheet(
    membro: MemberRow,
    categorias: List<Category>,
    candidatos: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSalvar: (roles: List<String>, categoryIds: List<String>, menor: Boolean, filhos: List<String>) -> Unit,
    onEnviarAutorizacao: () -> Unit,
    onDescartar: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cats = remember {
        mutableStateListOf<String>().apply {
            addAll(membro.categoryIds.ifEmpty { listOfNotNull(membro.suggestedCategoryId) })
        }
    }
    val roles = remember { mutableStateListOf<String>().apply { addAll(membro.roles) } }
    var menor by remember { mutableStateOf(membro.menor ?: (membro.idade?.let { it < 18 })) }
    var confirmarDescarte by remember { mutableStateOf(false) }
    val filhos = remember { mutableStateListOf<String>().apply { addAll(membro.athleteIds) } }
    var buscaFilho by remember { mutableStateOf("") }
    val pendente = membro.status == "pendente"
    val podeSalvar = roles.isNotEmpty() && menor != null && ("atleta" !in roles || cats.isNotEmpty())

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(membro, 64.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(membro.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(membro.idade?.let { "$it anos" } ?: "Idade não informada", membro.email.ifBlank { null })
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (membro.idade == null) {
                Titulo("É menor de idade?")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(menor == false, onClick = { menor = false }, label = { Text("Não, 18 ou mais") })
                    FilterChip(menor == true, onClick = { menor = true }, label = { Text("Sim") })
                }
            }

            Titulo("Funções")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FUNCOES.forEach { r ->
                    FilterChip(
                        selected = r in roles,
                        onClick = { if (r in roles) roles.remove(r) else roles.add(r) },
                        label = { Text(nomeFuncao(r)) },
                    )
                }
            }

            Titulo(if ("tecnico" in roles && "atleta" !in roles) "Categorias que treina" else "Categoria")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categorias.forEach { c ->
                    FilterChip(
                        selected = c.id in cats,
                        onClick = { if (c.id in cats) cats.remove(c.id) else cats.add(c.id) },
                        label = { Text(if (c.active) c.name else "${c.name} (desligada)") },
                    )
                }
            }

            if ("responsavel" in roles) {
                Titulo("Filhos (${filhos.size})")
                Text(
                    "Quem este responsável acompanha em Meus filhos: presença, treinos, evolução e autorização.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(buscaFilho, { buscaFilho = it }, label = { Text("Buscar atleta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                val termo = buscaFilho.trim().lowercase()
                val lista = candidatos.filter { it.first in filhos || (termo.isNotEmpty() && it.second.lowercase().contains(termo)) }
                if (lista.isEmpty()) Text(if (termo.isEmpty()) "Digite o nome do filho para vincular." else "Nenhum atleta com esse nome.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lista.take(20).forEach { (id, nome) ->
                        FilterChip(
                            selected = id in filhos,
                            onClick = { if (id in filhos) filhos.remove(id) else filhos.add(id) },
                            label = { Text(nome) },
                        )
                    }
                }
            }

            if (menor == true) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Menor de idade: ao aprovar, o acesso só libera depois da autorização do responsável.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onSalvar(roles.toList(), cats.toList(), menor == true, filhos.toList()) },
                enabled = podeSalvar,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) { Text(if (pendente) "Aprovar" else "Salvar") }
            if (membro.status == STATUS_AGUARDANDO_RESPONSAVEL) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onEnviarAutorizacao, modifier = Modifier.fillMaxWidth()) {
                    Text("Enviar autorização ao responsável")
                }
            }
            if (pendente) {
                TextButton(onClick = { confirmarDescarte = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Descartar cadastro", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmarDescarte) {
        AlertDialog(
            onDismissRequest = { confirmarDescarte = false },
            title = { Text("Descartar ${membro.displayName}?") },
            text = { Text("Sai da lista de membros da Farmers. O perfil antigo, jogos e treinos continuam como estão.") },
            confirmButton = { TextButton(onClick = onDescartar) { Text("Descartar", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmarDescarte = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Titulo(texto: String) {
    Spacer(Modifier.height(20.dp))
    Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}
