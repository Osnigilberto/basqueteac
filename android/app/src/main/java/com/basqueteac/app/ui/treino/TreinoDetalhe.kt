package com.basqueteac.app.ui.treino

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basqueteac.app.data.CORES_NIVEL
import com.basqueteac.app.data.DRILLS
import com.basqueteac.app.data.TreinoSalvo
import com.basqueteac.app.data.avaliaRepeticao
import com.basqueteac.app.data.cartaoMedida
import com.basqueteac.app.data.focoDrill
import com.basqueteac.app.data.modoHandles
import com.basqueteac.app.ui.Confirmar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** O vídeo é guardado logo depois do treino: o mais próximo em até 3 minutos é o dele. */
private const val JANELA_VIDEO_MS = 3 * 60 * 1000L

private fun seg(ms: Int?) = ms?.let { String.format(Locale.US, "%.2fs", it / 1000.0) } ?: "--"

/** Um número do detalhe: rótulo, valor, nota embaixo (avaliação ou dica) e cor da nota. */
private data class Bloco(val rotulo: String, val valor: String, val nota: String? = null, val cor: Long? = null)

/** Detalhe de um treino do histórico (igual ao do site): todos os números e o vídeo, se houver. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetalheTreino(s: TreinoSalvo, uid: String, onFechar: () -> Unit) {
    val ctx = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val drill = DRILLS.firstOrNull { it.id == s.drillId }
    val cor = drill?.let { Color(it.cor) } ?: MaterialTheme.colorScheme.primary
    val alvos = s.modo == "targets"
    val score = s.consistencia

    // null = procurando; Optional vazio = sem vídeo
    var video by remember { mutableStateOf<VideoSalvo?>(null) }
    var procurou by remember { mutableStateOf(false) }
    var confirmarApagar by remember { mutableStateOf(false) }
    LaunchedEffect(s) {
        val em = s.quando?.toEpochMilli()
        video = if (em == null) null else withContext(Dispatchers.IO) {
            VideosTreino.listar(ctx, uid)
                .filter { (it.criadoEm - em) in -30_000L..JANELA_VIDEO_MS }
                .minByOrNull { abs(it.criadoEm - em) }
        }
        procurou = true
    }

    val blocos: List<Bloco> = if (alvos) listOfNotNull(
        Bloco("Reação média", seg(s.avgReaction)),
        Bloco("Melhor reação", seg(s.int("bestReaction"))),
        Bloco("Maior sequência", s.int("bestStreak")?.toString() ?: "--"),
        Bloco("Perdidos", "${s.int("misses") ?: 0}"),
        s.int("leftHits")?.let { Bloco("Mão esquerda", seg(s.int("leftAvgReaction")), "$it alvos", 0xFF3B82F6) },
        s.int("rightHits")?.let { Bloco("Mão direita", seg(s.int("rightAvgReaction")), "$it alvos", 0xFFF4541B) },
        s.int("durationMs")?.takeIf { it > 1000 }?.let { Bloco("Ritmo", "${(s.totalReps * 60000.0 / it).toInt()}/min") },
        s.int("wrongHand")?.takeIf { it > 0 }?.let { Bloco("Mão errada", "$it") },
    ) else focoDrill(s.drillId)
        // Treinos antigos não têm as medidas novas: só mostra as que existem
        .map { k -> cartaoMedida(k) { s.int(it) } }
        .filter { it.valor != "--" }
        .map { Bloco(it.titulo, it.valor, it.nota, it.cor) } + listOfNotNull(
        s.int("repeatScore")?.let { n -> avaliaRepeticao(n).let { Bloco("Repetição", "$n", it.rotulo, it.cor) } },
        s.int("perfectShots")?.let { Bloco("Arremessos perfeitos", "$it de ${s.totalReps}") },
        Bloco("Cotovelo ideal", "${s.idealReps} de ${s.totalReps}"),
        s.int("releaseIdealPct")?.let { Bloco("Arco ideal", "$it%") },
        s.int("legIdealPct")?.let { Bloco("Pernas ideais", "$it%") },
        s.int("cleanStreak")?.let { Bloco("Mecânica limpa seguida", "$it") },
        s.int("maxJump")?.let { Bloco("Maior salto", "${it}cm", "estimado") },
    )

    ModalBottomSheet(onDismissRequest = onFechar, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            s.quando?.let {
                Text(
                    DateTimeFormatter.ofPattern("EEE, dd MMM · HH:mm", Locale.forLanguageTag("pt-BR")).format(it.atZone(ZoneId.systemDefault())).uppercase(),
                    color = cor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                )
            }
            Text(s.desafioTitulo ?: drill?.titulo ?: "Treino", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            val modo = if (alvos) modoHandles(s.texto("handlesMode")) else null
            val meta = listOfNotNull(
                s.desafioTitulo?.let { drill?.curto },
                modo?.let { "${it.icone} ${it.titulo}" },
                s.int("durationMs")?.let { val t = it / 1000; "${t / 60}min ${"%02d".format(t % 60)}s" },
                if (!alvos) s.texto("dominantHand")?.let { "mão " + if (it == "left") "esquerda" else "direita" } else null,
            ).joinToString(" · ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            s.int("challengeStars")?.let { e ->
                Row { (0..2).forEach { i -> Text("★", fontSize = 26.sp, color = if (i < e) Color(CORES_NIVEL[i]) else MaterialTheme.colorScheme.outline) } }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Numero("${s.totalReps}", if (alvos) "Alvos" else "Arremessos", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                Numero(
                    "$score%", if (alvos) "Precisão" else "Técnica",
                    Color(if (score >= 80) 0xFF34C759 else if (score >= 55) 0xFFF59E0B else 0xFFFF3B30), Modifier.weight(1f),
                )
                if (!alvos && s.attempts > 0) {
                    Numero("${s.makes}-${s.attempts}", "${s.zona ?: "Cestas"} · ${s.makes * 100 / s.attempts}%", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                }
            }

            if (!alvos) s.correcao()?.let { (texto, vezes) ->
                val laranja = Color(0xFFF59E0B)
                Column(
                    Modifier.fillMaxWidth().background(laranja.copy(alpha = 0.14f), RoundedCornerShape(12.dp)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("PRINCIPAL CORREÇÃO", color = laranja, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(texto, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text("em $vezes de ${s.totalReps} arremessos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            blocos.chunked(2).forEach { par ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    par.forEach { b ->
                        Column(
                            Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(10.dp),
                        ) {
                            Text(b.rotulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(b.valor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            if (b.nota != null && (b.valor != "--" || b.cor == null || alvos)) {
                                Text(b.nota, style = MaterialTheme.typography.bodySmall, color = b.cor?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (par.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Text("Vídeo do treino", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            val v = video
            when {
                !procurou -> Text("Procurando o vídeo…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                v == null -> Text(
                    "Sem vídeo neste aparelho. Os vídeos ficam só no celular em que o treino foi gravado.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> CartaoVideo(v.arquivo, gerando = false, legenda = v.titulo, onApagar = { confirmarApagar = true })
            }

            drill?.let { d ->
                val frase = if (score >= 80) d.frases.first else if (score >= 55) d.frases.second else d.frases.third
                Column(Modifier.fillMaxWidth().background(cor.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).padding(12.dp)) {
                    Text("Coach Carter", color = cor, fontWeight = FontWeight.Bold)
                    Text(frase, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (confirmarApagar) {
        Confirmar(
            "Apagar vídeo?", "O vídeo sai deste aparelho e não dá para desfazer. O treino continua no histórico.", "Apagar",
            perigo = true,
            onConfirm = { video?.let { VideosTreino.apagar(it.arquivo) }; video = null; confirmarApagar = false },
            onDismiss = { confirmarApagar = false },
        )
    }
}

@Composable
private fun Numero(valor: String, rotulo: String, cor: Color, modifier: Modifier) {
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        Text(valor, color = cor, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1)
    }
}
