package com.basqueteac.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState

/** destino = tela que abre; null = ainda "em breve". */
private data class Ferramenta(val icone: ImageVector, val titulo: String, val texto: String, val destino: String? = null)

private val DA_ADMINISTRACAO = listOf(
    Ferramenta(Icons.Filled.ManageAccounts, "Membros", "Aprovar cadastros, funções e categorias", "membros"),
    Ferramenta(Icons.Filled.Category, "Categorias", "Abrir turmas, dias, horário e local", "categorias"),
    Ferramenta(Icons.Filled.Link, "Convites", "Código para entrar numa categoria", "convites"),
    Ferramenta(Icons.Filled.Badge, "Atletas", "Cadastro por categoria", "atletas"),
)

private val DA_COMISSAO = listOf(
    Ferramenta(Icons.Filled.Checklist, "Chamada", "Presença dos treinos", "chamada"),
    Ferramenta(Icons.Filled.FitnessCenter, "Planejar treino", "Treino da categoria", "planos"),
    Ferramenta(Icons.Filled.EmojiEvents, "Desafios", "Ranking de estrelas da turma", "desafios-turma"),
    Ferramenta(Icons.Filled.Groups, "Minha turma", "Presença, estrelas e treinos", "turma"),
)

/** Gestão (botão no topo): ferramentas de administração e da comissão técnica, em grade 2x2. */
@Composable
internal fun GestaoScreen(state: AppState.SignedIn, pendentes: Int, onBack: () -> Unit, onOpen: (String) -> Unit) {
    BackHandler(onBack = onBack)
    val admin = state.member?.has("admin") == true
    val tecnico = state.member?.has("tecnico") == true || admin

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(heroBrush()).statusBarsPadding()
                .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color(0xFFF3EBDD))
            }
            Column {
                Text(
                    state.member?.let { rolesLabel(it) }.orEmpty().uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = heroLabel(),
                )
                Text("Gestão", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF3EBDD))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(12.dp),
        ) {
            if (admin) {
                item(span = { GridItemSpan(2) }) { Titulo("Administração") }
                items(DA_ADMINISTRACAO) { f -> Tile(f, if (f.destino == "membros") pendentes else 0, onOpen) }
            }
            if (tecnico) {
                item(span = { GridItemSpan(2) }) { Titulo("Comissão técnica") }
                items(DA_COMISSAO) { f -> Tile(f, 0, onOpen) }
            }
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun Tile(f: Ferramenta, aviso: Int, onOpen: (String) -> Unit) {
    val ativo = f.destino != null
    Card(
        onClick = { f.destino?.let(onOpen) },
        enabled = ativo,
        modifier = Modifier.padding(4.dp).aspectRatio(1.3f),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(42.dp).background(MaterialTheme.colorScheme.secondary.copy(alpha = if (ativo) 0.15f else 0.07f), androidx.compose.foundation.shape.RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        f.icone,
                        contentDescription = null,
                        tint = if (ativo) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                when {
                    aviso > 0 -> Badge { Text("$aviso") }
                    !ativo -> Text("em breve", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column {
                Text(
                    f.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (ativo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(f.texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 2, maxLines = 2)
            }
        }
    }
}
