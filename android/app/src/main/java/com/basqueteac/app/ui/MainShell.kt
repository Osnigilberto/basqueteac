package com.basqueteac.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.R
import com.basqueteac.app.data.GroupData
import com.basqueteac.app.data.GroupRepository
import com.basqueteac.app.data.MembersRepository
import com.basqueteac.app.ui.jogo.JogoScreen
import com.basqueteac.app.ui.jogo.NovoJogoScreen
import kotlinx.coroutines.launch
import java.time.LocalDate

internal enum class Aba(val rotulo: String, val icone: ImageVector) {
    Inicio("Início", Icons.Filled.Home),
    Jogos("Jogos", Icons.Filled.CalendarMonth),
    Treinos("Treinos", Icons.Filled.SportsBasketball),
    Stats("Stats", Icons.Filled.TrendingUp),
    Perfil("Perfil", Icons.Filled.Person),
}

/** Quem vê o botão de gestão no topo. */
internal fun AppState.SignedIn.gestor() =
    member?.isActive == true && (member.has("admin") || member.has("tecnico"))

/** Dados do grupo carregados uma vez e divididos entre as abas. */
internal class DadosDoGrupo(val grupo: GroupData?, val diasDeTreino: List<LocalDate>, val erro: Boolean)

/**
 * Navegação do app: uma pilha de rotas em texto (sobrevive à rotação).
 *   jogo/novo · jogo/{id} · perfil/editar · desafios · treino/{config}
 *   gestao · membros · categorias · convites · atletas · chamada · planos · desafios-turma · turma
 *   treino-time/{planoId} (Treino em andamento)
 */
internal class Nav(val abrir: (String) -> Unit, val voltar: () -> Unit, val trocar: (String) -> Unit)

internal val LocalNav = staticCompositionLocalOf<Nav> { error("Nav fora do MainShell") }

/** Recarrega o estado do app (ex.: depois de entrar com convite). */
internal val LocalRecarregar = staticCompositionLocalOf<() -> Unit> { {} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainShell(state: AppState.SignedIn, onSignOut: () -> Unit, onReload: () -> Unit) {
    RegistrarAvisos(state.uid)
    var pilha by rememberSaveable { mutableStateOf(listOf<String>()) }
    var aba by rememberSaveable { mutableStateOf(Aba.Inicio) }

    val repo = remember { GroupRepository() }
    val scope = rememberCoroutineScope()
    var dados by remember { mutableStateOf(DadosDoGrupo(null, emptyList(), false)) }
    var atualizando by remember { mutableStateOf(false) }
    var pendentes by remember { mutableIntStateOf(0) }

    fun carregar() {
        scope.launch {
            atualizando = true
            val grupo = runCatching { repo.load() }.getOrNull()
            // Sequência: treinos com IA/em casa + presença na chamada do treino do time
            val cats = state.member?.takeIf { it.isActive }?.categoryIds.orEmpty()
            val presenca = runCatching { com.basqueteac.app.data.GestaoRepository().diasDePresenca(state.uid, cats) }.getOrDefault(emptyList())
            val dias = (runCatching { repo.trainingDays(state.uid) }.getOrDefault(emptyList()) + presenca).distinct()
            dados = DadosDoGrupo(grupo ?: dados.grupo, dias, grupo == null)
            if (state.member?.has("admin") == true && state.member.isActive) {
                pendentes = runCatching { MembersRepository().list().count { it.status == "pendente" } }.getOrDefault(0)
            }
            atualizando = false
        }
    }
    LaunchedEffect(Unit) { carregar() }

    val nav = remember {
        Nav(
            abrir = { r -> pilha = pilha + r },
            voltar = {
                pilha = pilha.dropLast(1)
                carregar() // o que mudou lá dentro (jogo, treino, membros) aparece nas abas
            },
            trocar = { r -> pilha = pilha.dropLast(1) + r },
        )
    }

    CompositionLocalProvider(LocalNav provides nav, LocalRecarregar provides onReload) {
        val rota = pilha.lastOrNull()
        if (rota != null) {
            BackHandler { nav.voltar() }
            Rota(rota, state, dados, pendentes)
            return@CompositionLocalProvider
        }

        BackHandler(enabled = aba != Aba.Inicio) { aba = Aba.Inicio }
        Scaffold(
            topBar = {
                Topo(
                    state = state,
                    titulo = if (aba == Aba.Inicio) null else aba.rotulo,
                    foto = dados.grupo?.profiles?.get(state.uid)?.photoURL?.ifBlank { null } ?: state.photoUrl,
                    nome = dados.grupo?.profiles?.get(state.uid)?.displayName ?: state.name,
                    pendentes = pendentes,
                    onGestao = { nav.abrir("gestao") },
                    onPerfil = { aba = Aba.Perfil },
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    Aba.entries.forEach { a ->
                        NavigationBarItem(
                            selected = aba == a,
                            onClick = { aba = a },
                            icon = { Icon(a.icone, contentDescription = null) },
                            label = { Text(a.rotulo, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            },
        ) { pad ->
            PullToRefreshBox(
                isRefreshing = atualizando,
                onRefresh = { carregar(); onReload() },
                modifier = Modifier.fillMaxSize().padding(pad),
            ) {
                when (aba) {
                    Aba.Inicio -> InicioTab(state, dados, onAba = { aba = it })
                    Aba.Jogos -> JogosTab(state, dados)
                    Aba.Treinos -> com.basqueteac.app.ui.treino.TreinosTab(state, dados)
                    Aba.Stats -> StatsTab(state, dados)
                    Aba.Perfil -> PerfilTab(state, dados, onSignOut)
                }
            }
        }
    }
}

@Composable
private fun Rota(rota: String, state: AppState.SignedIn, dados: DadosDoGrupo, pendentes: Int) {
    val nav = LocalNav.current
    when {
        rota == "gestao" -> GestaoScreen(state, pendentes, onBack = nav.voltar, onOpen = nav.abrir)
        rota == "membros" -> MembersScreen(onBack = nav.voltar)
        rota == "regras" -> RegrasScreen(null)
        rota.startsWith("regras/") -> RegrasScreen(rota.removePrefix("regras/"))
        rota == "jogo/novo" -> NovoJogoScreen(state, dados)
        rota == "torneios" -> com.basqueteac.app.ui.torneio.TorneiosScreen(state)
        rota == "torneio/novo" -> com.basqueteac.app.ui.torneio.NovoTorneioScreen(state, dados)
        rota.startsWith("torneio/") -> com.basqueteac.app.ui.torneio.TorneioScreen(state, dados, rota.removePrefix("torneio/"))
        rota.startsWith("jogo/") -> JogoScreen(state, rota.removePrefix("jogo/"))
        rota == "perfil/editar" -> EditarPerfilScreen(state)
        rota.startsWith("filho/") -> FilhoScreen(state, dados, rota.removePrefix("filho/"))
        rota.startsWith("atleta/") -> AtletaScreen(state, dados, rota.removePrefix("atleta/"))
        rota == "categorias" -> com.basqueteac.app.ui.gestao.CategoriasScreen(state)
        rota == "convites" -> com.basqueteac.app.ui.gestao.ConvitesScreen(state)
        rota == "atletas" -> com.basqueteac.app.ui.gestao.AtletasScreen(state)
        rota == "chamada" -> com.basqueteac.app.ui.gestao.ChamadaScreen(state)
        rota == "planos" -> com.basqueteac.app.ui.gestao.PlanosScreen(state)
        rota.startsWith("treino-time/") -> com.basqueteac.app.ui.gestao.TreinoEmAndamento(state, rota.removePrefix("treino-time/"))
        rota == "desafios-turma" -> com.basqueteac.app.ui.gestao.DesafiosTurmaScreen(state)
        rota == "turma" -> com.basqueteac.app.ui.gestao.TurmaScreen(state)
        rota == "desafios" -> com.basqueteac.app.ui.treino.DesafiosScreen(state)
        rota.startsWith("desafios/") -> com.basqueteac.app.ui.treino.DesafiosScreen(state, rota.removePrefix("desafios/"))
        rota.startsWith("treino/") -> com.basqueteac.app.ui.treino.TreinoRunner(state, rota.removePrefix("treino/"))
        else -> LaunchedEffect(rota) { nav.voltar() }
    }
}

/** Faixa do topo: selo + nome, botão de gestão (admin/técnico) e foto do perfil. */
@Composable
private fun Topo(
    state: AppState.SignedIn,
    titulo: String?,
    foto: String,
    nome: String,
    pendentes: Int,
    onGestao: () -> Unit,
    onPerfil: () -> Unit,
) {
    val creme = Color(0xFFF3EBDD)
    Row(
        Modifier.fillMaxWidth().background(heroBrush()).statusBarsPadding()
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.farmers_circular), contentDescription = null, modifier = Modifier.size(36.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            (titulo ?: "Farmers").uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = creme,
            modifier = Modifier.weight(1f),
        )
        if (state.gestor()) {
            IconButton(onClick = onGestao) {
                BadgedBox(badge = { if (pendentes > 0) Badge { Text("$pendentes") } }) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Gestão", tint = creme)
                }
            }
        }
        IconButton(onClick = onPerfil) {
            Foto(nome, foto, 32.dp, Modifier.clip(CircleShape))
        }
    }
}

/** Abre uma tela do /app do web (o que ainda não é nativo). */
internal const val WEB_APP = "$SITE_URL/app"

@Composable
internal fun abrirNoWeb(): (String) -> Unit {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val nav = LocalNav.current
    return { caminho -> when {
        caminho == "/game/new" -> nav.abrir("jogo/novo")
        caminho.startsWith("/game/") -> nav.abrir("jogo/" + caminho.removePrefix("/game/"))
        else -> uri.openUri("$WEB_APP$caminho")
    } }
}
