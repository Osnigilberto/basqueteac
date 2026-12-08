package com.basqueteac.app.ui.treino

import com.basqueteac.app.ui.gestor
import com.basqueteac.app.ui.TreinosDoTime
import com.basqueteac.app.ui.PedidoTreinos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.CORES_NIVEL
import com.basqueteac.app.data.DESAFIOS
import com.basqueteac.app.data.DRILLS
import com.basqueteac.app.data.Desafio
import com.basqueteac.app.data.Drill
import com.basqueteac.app.data.FUNDAMENTOS
import com.basqueteac.app.data.HistoricoTreino
import com.basqueteac.app.data.TreinoSalvo
import com.basqueteac.app.data.MODOS_HANDLES
import com.basqueteac.app.data.modoHandles
import com.basqueteac.app.data.NOMES_NIVEL
import com.basqueteac.app.data.Recorde
import com.basqueteac.app.data.Resumo
import com.basqueteac.app.data.TOTAL_ESTRELAS
import com.basqueteac.app.data.TreinoStore
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.ZONAS
import com.basqueteac.app.data.avaliaRepeticao
import com.basqueteac.app.data.cartaoMedida
import com.basqueteac.app.data.dicaArremesso
import com.basqueteac.app.data.focoDrill
import com.basqueteac.app.data.desafio
import com.basqueteac.app.data.desafiosDe
import com.basqueteac.app.data.drill
import com.basqueteac.app.data.estrelasDe
import com.basqueteac.app.data.liberaAgora
import com.basqueteac.app.data.liberado
import com.basqueteac.app.data.proximoDe
import com.basqueteac.app.data.pontuar
import com.basqueteac.app.data.resumir
import com.basqueteac.app.data.trainingStreak
import com.basqueteac.app.ui.Chip
import com.basqueteac.app.ui.DadosDoGrupo
import com.basqueteac.app.ui.LinhaDeNumeros
import com.basqueteac.app.ui.LocalNav
import com.basqueteac.app.ui.RotuloGrupo
import com.basqueteac.app.ui.Secao
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import com.basqueteac.app.ui.diaCurto
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

// ---------------------------------------------------------------- configuração (rota)

/** Rota "treino/drill|mao|reps|cam|zona|desafio" ("-" = vazio). */
internal data class ConfigTreino(val drill: String, val mao: String, val reps: Int?, val frontal: Boolean, val zona: String?, val desafio: String?) {
    fun rota() = "treino/" + listOf(drill, mao, reps?.toString() ?: "-", if (frontal) "f" else "t", zona ?: "-", desafio ?: "-").joinToString("|")

    companion object {
        fun de(s: String): ConfigTreino {
            val p = s.split("|")
            fun v(i: Int) = p.getOrNull(i)?.takeIf { it != "-" && it.isNotEmpty() }
            return ConfigTreino(v(0) ?: "free_shooting", v(1) ?: "right", v(2)?.toIntOrNull(), v(3) == "f", v(4), v(5))
        }
    }
}

// ---------------------------------------------------------------- aba Treinos

/**
 * Aba Treinos: "Do time" (planos da comissão) e "Com IA" (treino com câmera).
 * Quem não está em turma (e não é da comissão) vê só "Com IA".
 */
@Composable
internal fun TreinosTab(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val gestor = state.gestor()
    val minhas = state.member?.takeIf { it.isActive }?.categoryIds.orEmpty()
    if (!gestor && minhas.isEmpty()) return TreinosComIA(state, dados)
    val aba = PedidoTreinos.aba
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = aba, containerColor = Color.Transparent) {
            val fora = MaterialTheme.colorScheme.onSurfaceVariant
            Tab(aba == 0, { PedidoTreinos.aba = 0 }, text = { Text("Do time") }, unselectedContentColor = fora)
            Tab(aba == 1, { PedidoTreinos.aba = 1 }, text = { Text("Com IA") }, unselectedContentColor = fora)
        }
        if (aba == 0) TreinosDoTime(state) else TreinosComIA(state, dados)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TreinosComIA(state: AppState.SignedIn, dados: DadosDoGrupo) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val store = remember(state.uid) { TreinoStore(ctx.applicationContext, state.uid) }
    var historico by remember { mutableStateOf<HistoricoTreino?>(null) }
    var carregou by remember { mutableStateOf(false) }
    var recordes by remember { mutableStateOf(store.recordesLocais()) }
    LaunchedEffect(Unit) {
        recordes = store.recordes()
        historico = store.historico()
        carregou = true
    }

    var drillId by rememberSaveable { mutableStateOf(PedidoTreinos.drill ?: "free_shooting") }
    val d = drill(drillId)
    var mao by rememberSaveable { mutableStateOf(PrefsTreino.mao(ctx)) }
    var gravar by rememberSaveable { mutableStateOf(PrefsTreino.gravar(ctx)) }
    var modoH by rememberSaveable { mutableStateOf(PrefsTreino.modoHandles(ctx)) }
    var reps by rememberSaveable { mutableStateOf<Int?>(d.repsPadrao) }
    var frontal by rememberSaveable { mutableStateOf(d.camera == "user") }
    var zonaLivre by rememberSaveable { mutableStateOf("2PT") }
    // "Treinar em casa" no treino do time já deixa o treino com IA escolhido
    LaunchedEffect(PedidoTreinos.drill) {
        PedidoTreinos.drill?.let { id -> val x = drill(id); drillId = x.id; reps = x.repsPadrao; frontal = x.camera == "user"; PedidoTreinos.drill = null }
    }
    // Treino do histórico aberto no detalhe
    var aberto by remember { mutableStateOf<TreinoSalvo?>(null) }
    aberto?.let { DetalheTreino(it, state.uid) { aberto = null } }

    val hoje = LocalDate.now(ZONA)
    val sequencia = trainingStreak(dados.diasDeTreino, hoje)
    val noMes = dados.diasDeTreino.count { YearMonth.from(it) == YearMonth.from(hoje) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
        item {
            Secao(Icons.Filled.LocalFireDepartment, "Seu treino com IA") {
                LinhaDeNumeros(
                    "$sequencia" to "seguidos",
                    "${historico?.total ?: 0}" to "treinos",
                    "${historico?.reps ?: 0}" to "reps",
                    (historico?.mediaConsistencia?.let { "$it%" } ?: "--") to "técnica",
                )
                val zonas = ZONAS.filter { (historico?.zonas?.get(it.first)?.second ?: 0) > 0 }
                Spacer(Modifier.height(10.dp))
                if (zonas.isEmpty()) {
                    Text(
                        "Marque suas cestas no fim de cada treino para ver seu aproveitamento: 3PT, 2PT e lance livre. $noMes dias de treino neste mês.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        zonas.forEach { (id, _) ->
                            val (c, t) = historico!!.zonas.getValue(id)
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(when (id) { "LL" -> "Lance livre"; "3PT" -> "3 pontos"; "2PT" -> "2 pontos"; else -> id }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    Text("$c-$t", style = MaterialTheme.typography.titleLarge)
                                    Text("${c * 100 / t}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val total = estrelasDe(DESAFIOS, recordes)
            Secao(Icons.Filled.EmojiEvents, "Desafios", onClick = { nav.abrir("desafios") }, extra = {
                Text("★ $total/$TOTAL_ESTRELAS", color = Color(CORES_NIVEL[2]), fontWeight = FontWeight.Bold)
            }) {
                Text("${FUNDAMENTOS.size} fundamentos · metas bronze, prata e ouro", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { total.toFloat() / TOTAL_ESTRELAS }, modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = Color(CORES_NIVEL[2]), drawStopIndicator = {},
                )
            }
        }
        item { RotuloGrupo("Treino livre · ${DRILLS.size} drills") }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DRILLS.forEach { x ->
                    CartaoDrill(x, x.id == drillId) {
                        drillId = x.id; reps = x.repsPadrao; frontal = x.camera == "user"
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(2.dp, Color(d.cor)),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(d.titulo, style = MaterialTheme.typography.titleLarge)
                    Text(d.descricao, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ConfigSessao(
                        d = d, frontal = frontal, onFrontal = { frontal = it },
                        mao = mao, onMao = { mao = it; PrefsTreino.salvarMao(ctx, it) }, mostrarMao = !d.alvos,
                        reps = reps, onReps = { reps = it }, mostrarReps = true,
                        zona = zonaLivre, onZona = if (!d.alvos && d.zona == null) ({ zonaLivre = it }) else null,
                        gravar = gravar, onGravar = { gravar = it; PrefsTreino.salvarGravar(ctx, it) },
                        modoHandles = if (d.alvos) modoH else null,
                        onModoHandles = { modoH = it; PrefsTreino.salvarModoHandles(ctx, it) },
                    )
                    Button(
                        onClick = {
                            nav.abrir(ConfigTreino(d.id, mao, reps, frontal, if (d.alvos) null else d.zona ?: zonaLivre, null).rota())
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(d.cor)),
                    ) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Text(" Começar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        item { RotuloGrupo("Histórico") }
        val lista = historico?.recentes.orEmpty()
        if (lista.isEmpty()) item {
            TextoVazio(if (carregou) "Nenhum treino gravado ainda." else "Carregando histórico…", Modifier.padding(horizontal = 20.dp))
        }
        items(lista) { s ->
            val x = DRILLS.firstOrNull { it.id == s.drillId }
            val detalhe = if (s.modo == "targets") listOfNotNull(
                s.texto("handlesMode")?.let { modoHandles(it).titulo },
                s.avgReaction?.let { "Reação ${seg(it)}s" },
            ).joinToString(" · ")
            else listOfNotNull(
                if (s.attempts > 0) "${s.zona ?: "Cestas"} ${s.makes}-${s.attempts}" else null,
                s.avgReleaseTime?.let { "Soltura ${seg(it)}s" },
            ).joinToString(" · ").ifBlank { "${s.idealReps} perfeitos" }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp)).clickable { aberto = s }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.basqueteac.app.ui.IconeEmCaixa(com.basqueteac.app.ui.iconeDrill(s.drillId), x?.let { Color(it.cor) } ?: MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        (s.desafioTitulo?.let { "$it · " } ?: "") + "${s.totalReps} ${if (s.modo == "targets") "alvos" else "arremessos"} · ${x?.curto ?: "Treino"}",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text((s.quando?.diaCurto() ?: "") + " · $detalhe", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${s.consistencia}%", fontWeight = FontWeight.ExtraBold, color = if (s.consistencia >= 80) Color(0xFF34C759) else MaterialTheme.colorScheme.secondary)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
        item { MeusVideos(state.uid) }
    }
}

private fun seg(ms: Int) = String.format(Locale.US, "%.2f", ms / 1000.0)

@Composable
private fun CartaoDrill(d: Drill, ativo: Boolean, onClick: () -> Unit) {
    val cor = Color(d.cor)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (ativo) cor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (ativo) 2.dp else 1.dp, if (ativo) cor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.width(150.dp).height(150.dp).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp)) {
            com.basqueteac.app.ui.IconeEmCaixa(com.basqueteac.app.ui.iconeDrill(d.id), cor, 36.dp, cheio = ativo)
            Spacer(Modifier.height(8.dp))
            Text(d.selo, style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.sp), color = cor, fontWeight = FontWeight.SemiBold)
            Text(d.curto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(d.medidas.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Mão, zona, meta e câmera (usado no treino livre e nos desafios). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConfigSessao(
    d: Drill,
    frontal: Boolean, onFrontal: (Boolean) -> Unit,
    mao: String, onMao: (String) -> Unit, mostrarMao: Boolean, rotuloMao: String = "Mão de arremesso",
    reps: Int?, onReps: (Int?) -> Unit, mostrarReps: Boolean,
    zona: String?, onZona: ((String) -> Unit)?,
    gravar: Boolean = false, onGravar: ((Boolean) -> Unit)? = null,
    modoHandles: String? = null, onModoHandles: ((String) -> Unit)? = null, avisoHandles: String? = null,
) {
    @Composable
    fun Rotulo(t: String) = Text(t, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

    // Handles: modos (treino livre) e a explicação de como funciona
    if (modoHandles != null) {
        val modo = modoHandles(modoHandles)
        val cor = Color(d.cor)
        if (onModoHandles != null) {
            Rotulo("Modo")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MODOS_HANDLES.forEach { m ->
                    val ativo = m.id == modo.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ativo) cor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(if (ativo) 2.dp else 0.dp, if (ativo) cor else Color.Transparent),
                        modifier = Modifier.width(100.dp).clickable { onModoHandles(m.id) },
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(m.icone, fontSize = 20.sp)
                            Text(m.titulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, lineHeight = 16.sp, minLines = 2, maxLines = 2)
                            Text(m.foco, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(cor.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .border(1.dp, cor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Como funciona · ${modo.icone} ${modo.titulo}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(modo.como, style = MaterialTheme.typography.bodyMedium)
            if (avisoHandles != null) Text(avisoHandles, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFE0A100))
            Row(verticalAlignment = Alignment.CenterVertically) {
                listOf(null to "qualquer mão", "left" to "E esquerda", "right" to "D direita").forEach { (m, nome) ->
                    Box(Modifier.size(10.dp).background(corDaMao(m), RoundedCornerShape(50)))
                    Text(" $nome   ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.PhoneAndroid, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(
            if (frontal) "Câmera frontal: apoie o celular de pé no chão ou numa garrafa, a uns 2 metros, virado para você."
            else "Câmera traseira: tripé ou apoio a 4–6 metros, de lado para o arremessador, com o corpo inteiro no quadro.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (mostrarMao) {
        Rotulo(rotuloMao)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(mao == "right", "Direita") { onMao("right") }
            Chip(mao == "left", "Esquerda") { onMao("left") }
        }
    }
    if (onZona != null) {
        Rotulo("De onde você vai arremessar?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZONAS.forEach { (id, nome) -> Chip(zona == id, if (id == "LL") nome else id) { onZona(id) } }
        }
    }
    if (mostrarReps) {
        Rotulo(if (d.alvos) "Alvos" else "Meta de arremessos")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            d.repsOpcoes.forEach { r -> Chip(reps == r, "$r") { onReps(r) } }
            Chip(reps == null, "Livre") { onReps(null) }
        }
    }
    Rotulo("Câmera")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(frontal, "Frontal") { onFrontal(true) }
        Chip(!frontal, "Traseira") { onFrontal(false) }
    }
    if (onGravar != null) {
        Rotulo("Gravar vídeo do treino")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(gravar, "Sim") { onGravar(true) }
            Chip(!gravar, "Não") { onGravar(false) }
        }
    }
    Surface(shape = RoundedCornerShape(12.dp), color = Color(d.cor).copy(alpha = 0.1f)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("Coach Carter", style = MaterialTheme.typography.labelLarge, color = Color(d.cor))
            Text(d.dica, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ---------------------------------------------------------------- sessão → resumo → salvar

@Composable
internal fun TreinoRunner(state: AppState.SignedIn, cfgTexto: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val cfg = remember(cfgTexto) { ConfigTreino.de(cfgTexto) }
    val d = drill(cfg.drill)
    val des = desafio(cfg.desafio)
    val store = remember(state.uid) { TreinoStore(ctx.applicationContext, state.uid) }
    var rodada by remember { mutableStateOf(0) }
    // Recordes de antes desta tentativa (no "Tentar de novo" o recorde novo já conta)
    val recordesAntes = remember(rodada) { store.recordesLocais() }
    var bruto by remember { mutableStateOf<Bruto?>(null) }
    var salvando by remember { mutableStateOf(false) }
    val gravar = remember { PrefsTreino.gravar(ctx) }
    val modoH = remember { PrefsTreino.modoHandles(ctx) }
    // Vídeo do treino: espera o CameraX terminar de gravar o arquivo
    var video by remember { mutableStateOf<java.io.File?>(null) }
    var gerandoVideo by remember { mutableStateOf(false) }
    LaunchedEffect(bruto) {
        val pend = bruto?.video
        video = null
        gerandoVideo = pend != null
        if (pend != null) { video = pend.await(); gerandoVideo = false }
    }
    fun descartarVideo() { video?.let { VideosTreino.apagar(it) }; video = null }

    val b = bruto
    if (b == null) {
        androidx.compose.runtime.key(rodada) {
            SessaoCamera(
                drill = d, mao = cfg.mao, metaReps = des?.regras?.reps ?: cfg.reps, frontal = cfg.frontal,
                zona = cfg.zona, desafio = des, gravar = gravar, modoHandles = modoH,
                onFim = { bruto = it }, onCancelar = nav.voltar,
            )
        }
        return
    }

    val resumo = resumir(d, b.arremessos, b.acertos, b.perdidos, b.duracaoMs, b.maoErrada, b.modoHandles)
    val pont = des?.let { pontuar(it, resumo) }

    fun salvar(denovo: Boolean) {
        salvando = true
        scope.launch {
            runCatching {
                if (des != null && pont != null && !pont.incompleto) store.salvarDesafio(des, pont.valor, pont.estrelas)
                if (resumo.totalReps > 0) store.salvarTreino(d, cfg.mao, cfg.zona, resumo, des, pont?.estrelas)
                // O vídeo entra em "Meus vídeos" junto com o treino salvo
                video?.let { VideosTreino.guardar(it, state.uid, des?.titulo ?: d.titulo, resumo.totalReps) }
            }.onSuccess { aviso(if (video != null) "Treino e vídeo salvos!" else "Treino salvo!") }.onFailure { aviso("Não foi possível salvar o treino.") }
            salvando = false
            video = null
            if (denovo) { bruto = null; rodada++ } else nav.voltar()
        }
    }

    ResumoTreino(
        d = d, resumo = resumo, bruto = b, zona = cfg.zona, desafio = des, recordesAntes = recordesAntes,
        salvando = salvando, video = video, gerandoVideo = gerandoVideo,
        onMarcar = { id -> bruto = b.copy(arremessos = b.arremessos.map { if (it.id == id) it.copy(made = it.made != true) else it }) },
        onSalvar = { salvar(false) },
        onDescartar = { descartarVideo(); nav.voltar() },
        onRepetir = { salvar(true) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResumoTreino(
    d: Drill, resumo: Resumo, bruto: Bruto, zona: String?, desafio: Desafio?, recordesAntes: Map<String, Recorde>,
    salvando: Boolean, video: java.io.File?, gerandoVideo: Boolean, onMarcar: (Int) -> Unit, onSalvar: () -> Unit, onDescartar: () -> Unit, onRepetir: () -> Unit,
) {
    val cor = Color(d.cor)
    val score = resumo.consistencyScore
    val frase = when {
        resumo.totalReps == 0 -> if (d.alvos) "Nenhum alvo foi tocado. Fique de corpo inteiro no quadro e tente de novo." else "Nenhum arremesso foi detectado. Confira o enquadramento: corpo inteiro, de lado para a câmera, com boa luz."
        score >= 80 -> d.frases.first
        score >= 55 -> d.frases.second
        else -> d.frases.third
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF111111))) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).statusBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = cor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (desafio != null) "Desafio concluído" else "Treino concluído", color = cor, style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.sp), fontWeight = FontWeight.Bold)
            }
            Text(desafio?.titulo ?: d.titulo, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            val s = resumo.durationMs / 1000
            val modoTxt = if (d.alvos) modoHandles(resumo.handlesMode).let { " · ${it.icone} ${it.titulo}" } else ""
            Text("${s / 60}min ${"%02d".format(s % 60)}s de treino$modoTxt", color = Color.White.copy(alpha = 0.7f))

            if (desafio != null) BannerDesafio(desafio, resumo, recordesAntes)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Grande("${resumo.totalReps}", if (d.alvos) "Alvos" else "Arremessos", Color.White, Modifier.weight(1f))
                Grande("$score%", if (d.alvos) "Precisão" else "Consistência", if (score >= 80) Color(0xFF34C759) else Color(0xFFF4541B), Modifier.weight(1f))
                if (!d.alvos && resumo.attempts > 0) {
                    Grande("${resumo.makes}-${resumo.attempts}", "${zona ?: "Cestas"} · ${resumo.makes * 100 / resumo.attempts}%", Color.White, Modifier.weight(1f))
                }
            }

            if (!d.alvos && bruto.arremessos.isNotEmpty()) {
                Text("CESTAS${zona?.let { " · $it" } ?: ""}", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                Text("Toque nos arremessos que caíram. Os não marcados contam como erro.", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    bruto.arremessos.forEachIndexed { i, a ->
                        Box(
                            Modifier.size(44.dp)
                                .background(if (a.made == true) Color(0xFF34C759) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(50))
                                .clickable { onMarcar(a.id) },
                            contentAlignment = Alignment.Center,
                        ) { Text(if (a.made == true) "✓" else "${i + 1}", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            if (!d.alvos && resumo.totalReps > 0) {
                val corr = resumo.mainCorrection
                val corFix = if (corr != null) Color(0xFFF59E0B) else Color(0xFF34C759)
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(corFix.copy(alpha = 0.12f), RoundedCornerShape(14.dp))) {
                    Box(Modifier.width(4.dp).fillMaxHeight().background(corFix, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)))
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (corr != null) "PRINCIPAL CORREÇÃO" else "MECÂNICA", color = corFix, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(corr?.texto ?: "Nenhuma correção: repita esse movimento!", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        if (corr != null) Text("apareceu em ${corr.vezes} de ${resumo.totalReps} arremessos", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                }
            }

            Text(if (d.alvos) "Desempenho" else "Ciência do arremesso", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val tiles: List<Triple<String, String, Pair<String?, Long?>>> = if (d.alvos) listOf(
                Triple("Reação média", resumo.avgReaction?.let { seg(it) + "s" } ?: "--", null to null),
                Triple("Melhor reação", resumo.bestReaction?.let { seg(it) + "s" } ?: "--", null to null),
                Triple("Maior sequência", "${resumo.bestStreak}", null to null),
                Triple("Perdidos", "${resumo.misses}", null to null),
                Triple("Mão esquerda", resumo.leftAvgReaction?.let { seg(it) + "s" } ?: "--", "${resumo.leftHits} alvos" to 0xFF3B82F6),
                Triple("Mão direita", resumo.rightAvgReaction?.let { seg(it) + "s" } ?: "--", "${resumo.rightHits} alvos" to 0xFFF4541B),
                Triple("Ritmo", if (resumo.durationMs > 1000) "${(resumo.totalReps * 60000.0 / resumo.durationMs).toInt()}/min" else "--", null to null),
            ) + (if (resumo.wrongHand > 0) listOf(Triple("Mão errada", "${resumo.wrongHand}", null to null)) else emptyList()) else {
                // As medidas deste treino (mesmas do web), repetição, perfeitos e salto
                val campos = resumo.campos()
                val foco = focoDrill(d.id)
                foco.map { k -> cartaoMedida(k) { (campos[it] as? Number)?.toInt() }.let { c -> Triple(c.titulo, c.valor, c.nota to c.cor) } } +
                    listOf(
                        Triple("Repetição", resumo.repeatScore?.toString() ?: "--", avaliaRepeticao(resumo.repeatScore).let { (if (resumo.repeatScore == null) "precisa de 2+ arremessos" else it.rotulo) to (if (resumo.repeatScore == null) null else it.cor) }),
                        Triple("Arremessos perfeitos", "${resumo.perfectShots}", "${resumo.perfectPct}% da sessão" to null),
                    ) +
                    (if ("jump" in foco) emptyList() else listOf(Triple("Maior salto", resumo.maxJump?.let { "${it}cm" } ?: "--", "estimado" to null)))
            }
            tiles.chunked(2).forEach { par ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    par.forEach { (rot, valor, av) ->
                        Column(
                            Modifier.weight(1f).background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp)).padding(12.dp),
                        ) {
                            Text(rot, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(valor, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            if (av.first != null && (valor != "--" || av.second == null || d.alvos)) {
                                Text(av.first!!, color = av.second?.let { Color(it) } ?: Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (par.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Handles: barras na cor da mão que tocou (azul esquerda, laranja direita)
            val barras = if (d.alvos) bruto.acertos.map { it.reacao to corDaMao(it.mao ?: "left") }
            else bruto.arremessos.map { (it.releaseTime ?: 0) to Color(dicaArremesso(d.id, it).cor) }
            if (barras.isNotEmpty()) {
                Text(
                    if (d.alvos) "Tempo de reação por alvo" else "Tempo de soltura por arremesso",
                    color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                )
                val max = maxOf(1, barras.maxOf { it.first })
                Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                    barras.forEach { (v, c) ->
                        Box(Modifier.weight(1f).fillMaxHeight(maxOf(0.06f, v.toFloat() / max)).background(c, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)))
                    }
                }
                if (!d.alvos) Text("● Perfeito   ● Ajuste   ● Corrigir", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(corDaMao("left"), RoundedCornerShape(50)))
                    Text(" Mão esquerda   ", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                    Box(Modifier.size(10.dp).background(corDaMao("right"), RoundedCornerShape(50)))
                    Text(" Mão direita", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                }
            }

            if (video != null || gerandoVideo) {
                Text("Vídeo do treino", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                CartaoVideo(video, gerando = gerandoVideo, legenda = d.titulo, escuro = true)
            }

            Column(Modifier.fillMaxWidth().background(cor.copy(alpha = 0.15f), RoundedCornerShape(14.dp)).padding(14.dp)) {
                Text("Coach Carter", color = cor, fontWeight = FontWeight.Bold)
                Text(frase, color = Color.White)
            }
        }
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF1C1C1E)).navigationBarsPadding().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(onClick = if (desafio != null) onRepetir else onDescartar, enabled = !salvando, modifier = Modifier.weight(1f).height(50.dp)) {
                Text(if (desafio != null) "Tentar de novo" else "Descartar", color = Color.White)
            }
            Button(
                onClick = onSalvar, enabled = !salvando && resumo.totalReps > 0, modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cor),
            ) { Text(if (salvando) "Salvando…" else if (video != null) "Salvar treino e vídeo" else "Salvar treino", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun Grande(valor: String, rotulo: String, cor: Color, modifier: Modifier) {
    Column(modifier.background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, color = cor, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(rotulo, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun BannerDesafio(d: Desafio, r: Resumo, antes: Map<String, Recorde>) {
    val p = pontuar(d, r)
    val recorde = !p.incompleto && d.melhor(p.valor, antes[d.id]?.valor)
    val libera = if (p.incompleto) null else liberaAgora(d, antes, p.estrelas)
    Column(
        Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row { (0..2).forEach { i -> Text("★", fontSize = 44.sp, color = if (i < p.estrelas) Color(CORES_NIVEL[i]) else Color.White.copy(alpha = 0.2f)) } }
        Text(d.formatar(p.valor), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        if (p.incompleto) {
            Text("Desafio incompleto: faltaram repetições para valer estrelas.", color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                d.niveis.forEachIndexed { i, n ->
                    Column(
                        Modifier.weight(1f).background(if (i < p.estrelas) Color(CORES_NIVEL[i]).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp)).padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(NOMES_NIVEL[i], color = Color(CORES_NIVEL[i]), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(d.formatarNivel(n), color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (recorde) Text("Novo recorde!", color = Color(CORES_NIVEL[2]), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        if (libera != null) Text("Liberou: ${libera.titulo}!", color = Color(0xFF34C759), fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- Desafios

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesafiosScreen(state: AppState.SignedIn, inicial: String? = null) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val store = remember(state.uid) { TreinoStore(ctx.applicationContext, state.uid) }
    var recordes by remember { mutableStateOf(store.recordesLocais()) }
    LaunchedEffect(Unit) { recordes = store.recordes() }

    val desafioInicial = desafio(inicial)
    var fundamento by rememberSaveable { mutableStateOf(desafioInicial?.fundamento ?: FUNDAMENTOS.first().id) }
    var aberto by rememberSaveable { mutableStateOf(desafioInicial?.id) }
    val d = drill(fundamento)
    val total = estrelasDe(DESAFIOS, recordes)

    TelaInterna(
        titulo = "Desafios",
        rotulo = "Treinos",
        acoes = { Text("★ $total/$TOTAL_ESTRELAS", color = Color(CORES_NIVEL[2]), fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp)) },
    ) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FUNDAMENTOS.forEach { f ->
                        val cor = Color(drill(f.id).cor)
                        val lista = desafiosDe(f.id)
                        val ativo = f.id == fundamento
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ativo) cor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (ativo) 2.dp else 1.dp, if (ativo) cor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { fundamento = f.id; aberto = null },
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(com.basqueteac.app.ui.iconeDrill(f.id), contentDescription = null, tint = cor, modifier = Modifier.size(24.dp))
                                Text(f.titulo, style = MaterialTheme.typography.labelLarge)
                                Text("★ ${estrelasDe(lista, recordes)}/${lista.size * 3}", style = MaterialTheme.typography.bodySmall, color = cor)
                            }
                        }
                    }
                }
            }
            item {
                val lista = desafiosDe(fundamento)
                val prox = proximoDe(fundamento, recordes)
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(d.descricao, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { estrelasDe(lista, recordes).toFloat() / (lista.size * 3) },
                        modifier = Modifier.fillMaxWidth().height(6.dp), color = Color(d.cor), drawStopIndicator = {},
                    )
                    Text(
                        prox?.let { "Próximo: ${it.titulo}" } ?: "Todas as estrelas deste fundamento!",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    )
                }
            }
            items(desafiosDe(fundamento), key = { it.id }) { des ->
                CartaoDesafio(des, recordes, aberto == des.id, { aberto = if (aberto == des.id) null else des.id }) { mao, frontal ->
                    nav.abrir(ConfigTreino(des.fundamento, mao, des.regras.reps, frontal, drill(des.fundamento).zona, des.id).rota())
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun CartaoDesafio(des: Desafio, recordes: Map<String, Recorde>, aberto: Boolean, onToggle: () -> Unit, onComecar: (String, Boolean) -> Unit) {
    val d = drill(des.fundamento)
    val livre = liberado(des, recordes)
    val r = recordes[des.id]
    val ctx = LocalContext.current
    var mao by rememberSaveable(des.id) { mutableStateOf(PrefsTreino.mao(ctx)) }
    var gravar by rememberSaveable { mutableStateOf(PrefsTreino.gravar(ctx)) }
    var frontal by rememberSaveable(des.id) { mutableStateOf(d.camera == "user") }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (aberto) BorderStroke(2.dp, Color(d.cor)) else null,
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = livre, onClick = onToggle).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.basqueteac.app.ui.IconeEmCaixa(if (livre) com.basqueteac.app.ui.iconeDesafio(des.id) else Icons.Filled.Lock, if (livre) Color(d.cor) else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(des.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (livre) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (!livre) "Tire bronze no anterior para liberar" else r?.valor?.let { "Recorde: ${des.formatar(it)}" } ?: "Ainda sem resultado",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row { (0..2).forEach { i -> Text("★", fontSize = 18.sp, color = if (i < (r?.estrelas ?: 0)) Color(CORES_NIVEL[i]) else MaterialTheme.colorScheme.outline) } }
            if (livre) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            else Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (aberto && livre) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(des.descricao, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    des.niveis.forEachIndexed { i, n ->
                        Column(
                            Modifier.weight(1f).background(Color(CORES_NIVEL[i]).copy(alpha = 0.14f), RoundedCornerShape(10.dp)).padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(NOMES_NIVEL[i], color = Color(CORES_NIVEL[i]), style = MaterialTheme.typography.labelLarge)
                            Text(des.formatarNivel(n), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        }
                    }
                }
                ConfigSessao(
                    d = d, frontal = frontal, onFrontal = { frontal = it },
                    mao = mao, onMao = { mao = it; PrefsTreino.salvarMao(ctx, it) }, mostrarMao = !d.alvos || des.regras.maoFraca,
                    rotuloMao = if (d.alvos) "Sua mão dominante" else "Mão de arremesso",
                    reps = null, onReps = {}, mostrarReps = false, zona = null, onZona = null,
                    gravar = gravar, onGravar = { gravar = it; PrefsTreino.salvarGravar(ctx, it) },
                    modoHandles = if (d.alvos) des.regras.modoHandles ?: "livre" else null,
                    avisoHandles = when {
                        des.regras.maoFraca -> "Neste desafio só vale a sua mão mais fraca: os alvos mostram a letra dela."
                        des.regras.acabaAoPerder -> "Se um alvo escapar, o desafio acaba."
                        else -> null
                    },
                )
                Button(
                    onClick = { onComecar(mao, frontal) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(d.cor)),
                ) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Text(" Começar desafio", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
