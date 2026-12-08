package com.basqueteac.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.R
import com.basqueteac.app.data.Category
import com.basqueteac.app.data.Member
import com.basqueteac.app.ui.theme.Basquete
import com.basqueteac.app.ui.theme.Farmers

@Composable
fun AppRoot(
    state: AppState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onRetry: () -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (state) {
            AppState.SetupMissing -> SetupMissingScreen(onRetry)
            AppState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AppState.SignedOut -> LoginScreen(state, onSignIn)
            is AppState.SignedIn -> {
                MainShell(state, onSignOut, onReload = onRetry)
            }
        }
        AvisoSincronizando()
        AvisoAtualizacao()
    }
}

/** Faixa do topo: verde Farmers no claro, grafite no escuro (igual ao /app do web). */
@Composable
internal fun heroBrush(): Brush = if (isSystemInDarkTheme()) {
    Brush.verticalGradient(listOf(Basquete.Superficie, Basquete.Fundo))
} else {
    Brush.verticalGradient(listOf(Farmers.VerdeMedio, Farmers.Verde, Farmers.VerdeEscuro))
}

@Composable
private fun heroAccent(): Color = if (isSystemInDarkTheme()) Basquete.Laranja else Color(0xFFFF4D4F)

@Composable
internal fun heroLabel(): Color = if (isSystemInDarkTheme()) Basquete.LaranjaClaro else Farmers.Caramelo

@Composable
private fun LoginScreen(state: AppState.SignedOut, onSignIn: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(heroBrush())
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                "BASQUETE · ANTÔNIO CARLOS/SC",
                style = MaterialTheme.typography.labelSmall,
                color = heroLabel(),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "ENTRE NA",
                style = MaterialTheme.typography.displaySmall,
                color = Color(0xFFF3EBDD),
            )
            Text(
                "QUADRA",
                style = MaterialTheme.typography.displaySmall,
                color = heroAccent(),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Atletas, famílias, comissão técnica e diretoria da Antônio Carlos Farmers.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFF3EBDD).copy(alpha = 0.85f),
            )
        }

        Image(
            painter = painterResource(R.drawable.farmers_circular),
            contentDescription = "Selo do Antônio Carlos Farmers",
            modifier = Modifier.fillMaxWidth(0.62f).aspectRatio(1f).align(Alignment.CenterHorizontally),
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onSignIn,
                enabled = !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Farmers.Texto),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Farmers.Verde)
                } else {
                    Text("Entrar com Google", style = MaterialTheme.typography.labelLarge)
                }
            }
            state.error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = Color(0xFFFFB4A9), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Atletas menores entram depois da autorização do responsável.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFF3EBDD).copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val ORDEM_FUNCOES = listOf("admin", "tecnico", "responsavel", "atleta")

private fun roleLabel(role: String) = when (role) {
    "admin" -> "Administração"
    "tecnico" -> "Comissão técnica"
    "responsavel" -> "Responsável"
    else -> "Atleta"
}

/** "Administração · Atleta" — funções na ordem de importância. */
internal fun rolesLabel(member: Member) =
    member.roles.sortedBy { ORDEM_FUNCOES.indexOf(it).let { i -> if (i < 0) 99 else i } }
        .joinToString(" · ") { roleLabel(it) }

internal const val SITE_URL = "https://basqueteac.vercel.app"

@Composable
internal fun VisitanteCard(state: AppState.SignedIn) {
    val uri = LocalUriHandler.current
    val recarregar = LocalRecarregar.current
    var convite by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    if (convite) com.basqueteac.app.ui.gestao.EntrarComConvite(state, onFechar = { convite = false }, onEntrou = { convite = false; recarregar() })
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Ainda não está numa categoria", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "Se você já treina com a gente, peça o código de convite ao técnico. " +
                    "Se quer começar, faça a pré-inscrição e a comissão entra em contato.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { convite = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) { Text("Tenho um convite") }
            OutlinedButton(
                onClick = { uri.openUri("$SITE_URL/inscricao") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Fazer pré-inscrição") }
            OutlinedButton(
                onClick = { uri.openUri("$SITE_URL/turmas") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Conhecer as turmas") }
        }
    }
}

@Composable
internal fun AvisoCard(titulo: String, texto: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SetupMissingScreen(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.farmers_circular), contentDescription = null, modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(20.dp))
        Text("Firebase ainda não configurado", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            "Adicione o app Android no Console do Firebase (projeto basqueteac), baixe o " +
                "google-services.json para android/app/ e rode de novo.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        OutlinedButton(onClick = onRetry) { Text("Tentar de novo") }
    }
}
