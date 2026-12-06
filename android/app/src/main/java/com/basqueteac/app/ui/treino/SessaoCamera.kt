package com.basqueteac.app.ui.treino

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.basqueteac.app.data.Acerto
import com.basqueteac.app.data.Alvo
import com.basqueteac.app.data.Arremesso
import com.basqueteac.app.data.CORES_NIVEL
import com.basqueteac.app.data.Desafio
import com.basqueteac.app.data.Drill
import com.basqueteac.app.data.Idx
import com.basqueteac.app.data.JogoDeAlvos
import com.basqueteac.app.data.NOMES_NIVEL
import com.basqueteac.app.data.Ponto
import com.basqueteac.app.data.RastreadorArremesso
import com.basqueteac.app.data.arremessoLimpo
import com.basqueteac.app.data.avaliaArco
import com.basqueteac.app.data.avaliaCotovelo
import com.basqueteac.app.data.avaliaJoelho
import com.basqueteac.app.data.avaliaPernas
import com.basqueteac.app.data.avaliaSoltura
import com.basqueteac.app.data.resumir
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.Executors

/** O que a sessão devolve ao terminar. */
data class Bruto(val arremessos: List<Arremesso>, val acertos: List<Acerto>, val perdidos: Int, val duracaoMs: Long)

private val OSSOS = listOf(
    11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16, 11 to 23, 12 to 24, 23 to 24,
    23 to 25, 25 to 27, 24 to 26, 26 to 28,
)
private val LARANJA = Color(0xFFF4541B)
private val AZUL = Color(0xFF3B82F6)
private val VERDE_OK = Color(0xFF34C759)

/** Sons curtos de feedback (sem arquivos). */
private class Bipes {
    private val tom = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull()
    fun acerto() { tom?.startTone(ToneGenerator.TONE_PROP_ACK, 150) }
    fun erro() { tom?.startTone(ToneGenerator.TONE_PROP_NACK, 200) }
    fun conta(final: Boolean) { tom?.startTone(if (final) ToneGenerator.TONE_DTMF_D else ToneGenerator.TONE_PROP_BEEP, if (final) 350 else 120) }
    fun soltar() { tom?.release() }
}

/** Estado do quadro atual (desenho por cima da câmera). */
private class Quadro(val pontos: List<Ponto>?, val largura: Int, val altura: Int)

/**
 * Treino ao vivo em tela cheia: câmera + detecção de pose do ML Kit + HUD.
 * Etapas: carregando → enquadrar → contagem → ativo. Tudo roda no aparelho.
 */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
internal fun SessaoCamera(
    drill: Drill,
    mao: String,
    metaReps: Int?, // null = livre
    frontal: Boolean,
    zona: String?,
    desafio: Desafio?,
    onFim: (Bruto) -> Unit,
    onCancelar: () -> Unit,
) {
    val ctx = LocalContext.current
    val dono = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val regras = desafio?.regras

    var permitido by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var negado by remember { mutableStateOf(false) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> permitido = ok; negado = !ok }
    LaunchedEffect(Unit) { if (!permitido) pedir.launch(Manifest.permission.CAMERA) }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val bipes = remember { Bipes() }
    DisposableEffect(Unit) { onDispose { bipes.soltar() } }

    var etapa by remember { mutableStateOf("carregando") }
    var corpoOk by remember { mutableStateOf(false) }
    var podePular by remember { mutableStateOf(false) }
    var contagem by remember { mutableIntStateOf(3) }
    var inicio by remember { mutableLongStateOf(0L) }
    var decorrido by remember { mutableLongStateOf(0L) }
    var quadro by remember { mutableStateOf(Quadro(null, 480, 640)) }
    var fase by remember { mutableStateOf("IDLE") }
    var cotoveloAoVivo by remember { mutableStateOf<Int?>(null) }
    var joelhoAoVivo by remember { mutableStateOf<Int?>(null) }
    var arremessos by remember { mutableStateOf(listOf<Arremesso>()) }
    var acertos by remember { mutableStateOf(listOf<Acerto>()) }
    var perdidos by remember { mutableIntStateOf(0) }
    var alvo by remember { mutableStateOf<Alvo?>(null) }
    var estouros by remember { mutableStateOf(listOf<Pair<Alvo, Long>>()) }
    var terminou by remember { mutableStateOf(false) }

    val rastreador = remember { RastreadorArremesso(mao) }
    val jogo = remember {
        JogoDeAlvos(
            if (regras?.maoFraca == true) (if (mao == "left") Idx.MAOS_DIR else Idx.MAOS_ESQ) else Idx.MAOS,
        )
    }
    var prontoDesde by remember { mutableStateOf<Long?>(null) }

    fun finalizar() {
        if (terminou) return
        terminou = true
        onFim(Bruto(arremessos, acertos, perdidos, if (inicio > 0) SystemClock.elapsedRealtime() - inicio else 0))
    }

    fun depois(ms: Long, f: () -> Unit) { scope.launch { delay(ms); f() } }

    fun comecarContagem() {
        if (etapa != "enquadrar") return
        etapa = "contagem"
        scope.launch {
            for (n in 3 downTo 0) {
                contagem = n
                bipes.conta(n == 0)
                delay(800)
            }
            delay(300)
            inicio = SystemClock.elapsedRealtime()
            etapa = "ativo"
        }
    }

    fun necessarios(): List<Int> = if (drill.alvos) listOf(11, 12, 23, 24) else Idx.lado(mao).values.toList()

    fun bateuMeta(n: Int) = metaReps != null && n >= metaReps

    // Cada quadro processado pelo ML Kit (chega na thread principal)
    fun aoQuadro(pts: List<Ponto>?, w: Int, h: Int) {
        if (terminou) return
        quadro = Quadro(pts, w, h)
        val t = SystemClock.elapsedRealtime()
        val aspect = w.toDouble() / h
        when (etapa) {
            "carregando" -> {
                etapa = "enquadrar"
                depois(5000) { podePular = true }
            }
            "enquadrar" -> {
                val ok = pts != null && necessarios().all { (pts.getOrNull(it)?.v ?: 0f) > 0.6f }
                corpoOk = ok
                if (!ok) prontoDesde = null
                else if (prontoDesde == null) prontoDesde = t
                else if (t - prontoDesde!! > 800) comecarContagem()
            }
            "ativo" -> {
                if (pts == null) return
                if (drill.alvos) {
                    val r = jogo.update(pts, t, aspect)
                    alvo = r.alvo
                    r.acerto?.let { a ->
                        acertos = acertos + a
                        estouros = estouros + (a.alvo to t)
                        bipes.acerto()
                        if (bateuMeta(acertos.size)) depois(500) { finalizar() }
                    }
                    if (r.perdeu) {
                        perdidos += 1
                        bipes.erro()
                        if (regras?.acabaAoPerder == true) depois(400) { finalizar() }
                    }
                } else {
                    val r = rastreador.update(pts, t, aspect)
                    fase = r.fase
                    cotoveloAoVivo = r.cotovelo
                    joelhoAoVivo = r.joelho
                    r.solto?.let { a ->
                        arremessos = arremessos + a
                        if (regras?.acabaAoErrarMecanica == true && !arremessoLimpo(a)) {
                            bipes.erro(); depois(700) { finalizar() }
                        } else {
                            bipes.acerto()
                            if (bateuMeta(arremessos.size)) depois(700) { finalizar() }
                        }
                    }
                    r.completo?.let { c -> arremessos = arremessos.map { if (it.id == c.id) it.copy(jump = c.jump) else it } }
                }
            }
        }
    }

    // Cronômetro (regressivo quando o desafio tem tempo limite)
    LaunchedEffect(etapa) {
        if (etapa != "ativo") return@LaunchedEffect
        var ultimoBipe = -1L
        while (!terminou) {
            decorrido = SystemClock.elapsedRealtime() - inicio
            val limite = regras?.tempoMs
            if (limite != null) {
                val resta = (limite - decorrido + 999) / 1000
                if (resta in 1..5 && resta != ultimoBipe) { ultimoBipe = resta; bipes.conta(false) }
                if (decorrido >= limite) { bipes.conta(true); finalizar() }
            }
            delay(100)
        }
    }

    val reps = if (drill.alvos) acertos.size else arremessos.size
    BackHandler { if (reps > 0) finalizar() else onCancelar() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (permitido) {
            CameraComPose(frontal, ::aoQuadro)
            Canvas(Modifier.fillMaxSize()) {
                val q = quadro
                val s = maxOf(size.width / q.largura, size.height / q.altura)
                val dx = (size.width - q.largura * s) / 2
                val dy = (size.height - q.altura * s) / 2
                fun mapa(x: Double, y: Double) = Offset(dx + (if (frontal) 1 - x else x).toFloat() * q.largura * s, dy + y.toFloat() * q.altura * s)
                val pts = q.pontos
                if (pts != null) desenharEsqueleto(pts, ::mapa, etapa, corpoOk, drill, mao, cotoveloAoVivo, joelhoAoVivo)
                alvo?.let { a ->
                    val c = mapa(a.x, a.y)
                    val r = (a.r * q.altura * s).toFloat()
                    val pulso = 1f + 0.08f * kotlin.math.sin((SystemClock.elapsedRealtime() - a.nasceu) / 120.0).toFloat()
                    drawCircle(AZUL.copy(alpha = 0.25f), r * pulso, c)
                    drawCircle(AZUL, r * pulso, c, style = Stroke(6f))
                    drawCircle(Color.White, r * 0.25f, c)
                }
                val agora = SystemClock.elapsedRealtime()
                estouros.filter { agora - it.second < 400 }.forEach { (a, t0) ->
                    val p = (agora - t0) / 400f
                    drawCircle(VERDE_OK.copy(alpha = 1 - p), (a.r * q.altura * s).toFloat() * (1 + p), mapa(a.x, a.y), style = Stroke(8f))
                }
            }
        }

        // Barra superior
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (reps > 0) finalizar() else onCancelar() }, modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))) {
                Icon(Icons.Filled.Close, "Sair do treino", tint = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(8.dp).background(Color.Red, RoundedCornerShape(50)))
            Text(" ${desafio?.titulo ?: drill.curto}", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            val limite = regras?.tempoMs
            val mostrar = if (limite != null) maxOf(0, limite - (if (etapa == "ativo") decorrido else 0)) + 999 else if (etapa == "ativo") decorrido else 0
            Row(
                Modifier.background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Timer, null, Modifier.size(16.dp), tint = if (limite != null && mostrar <= 5999 && etapa == "ativo") Color.Red else Color.White)
                Text(" " + relogio(mostrar), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Placar
        if (etapa == "ativo") {
            Column(Modifier.align(Alignment.TopCenter).padding(top = 90.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (drill.alvos) "ALVOS" else "ARREMESSOS", color = Color.White.copy(alpha = 0.8f), style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp))
                Text(
                    reps.toString().padStart(2, '0') + (metaReps?.let { "/$it" } ?: ""),
                    color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold,
                )
                if (!drill.alvos && arremessos.any { it.made != null }) {
                    val c = arremessos.count { it.made == true }
                    Text("${zona ?: ""} $c-${arremessos.size}", color = Color.White)
                }
                if (drill.alvos && perdidos > 0) Text("$perdidos perdidos", color = Color.White.copy(alpha = 0.85f))
                if (!drill.alvos) {
                    Text(
                        when (fase) { "SET_POINT" -> "SET POINT"; "RELEASE" -> "SOLTURA!"; else -> "PRONTO" },
                        color = Color.White, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                            .background(if (fase == "RELEASE") VERDE_OK else if (fase == "SET_POINT") Color(0xFFF59E0B) else Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Enquadramento, contagem, erros
        when {
            !permitido -> Sobreposicao(
                "Câmera necessária",
                if (negado) "Libere a câmera para o app Farmers nas configurações do Android." else "Permita o uso da câmera para treinar.",
            ) {
                OutlinedButton(onClick = { pedir.launch(Manifest.permission.CAMERA) }) { Text("Permitir câmera", color = Color.White) }
                OutlinedButton(onClick = onCancelar) { Text("Voltar", color = Color.White) }
            }
            etapa == "carregando" -> Sobreposicao("Ligando a IA…", "Carregando câmera e modelo de pose.")
            etapa == "enquadrar" -> Sobreposicao(
                if (corpoOk) "Perfeito, segure!" else "Entre no quadro",
                if (drill.alvos) "Fique de frente para a câmera, com tronco e quadril visíveis."
                else "Afaste-se até o corpo inteiro aparecer, da cabeça aos pés.",
                cor = if (corpoOk) VERDE_OK else Color.White,
            ) {
                if (podePular && !corpoOk) OutlinedButton(onClick = ::comecarContagem) { Text("Começar mesmo assim", color = Color.White) }
            }
            etapa == "contagem" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (contagem > 0) "$contagem" else "VAI!", color = Color.White, fontSize = 120.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // HUD inferior
        if (etapa == "ativo") {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .navigationBarsPadding().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (desafio != null) MetaAoVivo(desafio, drill, arremessos, acertos, perdidos, decorrido)
                if (drill.alvos) {
                    val ultima = acertos.lastOrNull()?.reacao
                    val media = acertos.takeIf { it.isNotEmpty() }?.let { l -> l.sumOf { it.reacao } / l.size }
                    Row {
                        Medida("Última", ultima?.let { seg(it) }, "s", AZUL, Modifier.weight(1f))
                        Medida("Reação média", media?.let { seg(it) }, "s", AZUL, Modifier.weight(1f))
                        Medida("Ritmo", if (decorrido > 1000) "${(acertos.size * 60000.0 / decorrido).toInt()}" else null, "/min", AZUL, Modifier.weight(1f))
                    }
                } else {
                    val u = arremessos.lastOrNull()
                    Row {
                        Medida("Soltura", u?.releaseTime?.let { seg(it) }, "s", Color(avaliaSoltura(u?.releaseTime).cor), Modifier.weight(1f))
                        Medida("Pernas", u?.legAngle?.toString(), "°", Color(avaliaPernas(u?.legAngle).cor), Modifier.weight(1f))
                        Medida("Arco", u?.releaseAngle?.toString(), "°", Color(avaliaArco(u?.releaseAngle).cor), Modifier.weight(1f))
                        Medida("Salto", u?.jump?.toString(), "cm", Color(0xFF8E8E93), Modifier.weight(1f))
                    }
                    val semMarca = arremessos.any { it.made == null }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        fun marcar(cesta: Boolean) {
                            val i = arremessos.indexOfLast { it.made == null }
                            if (i >= 0) {
                                arremessos = arremessos.toMutableList().also { it[i] = it[i].copy(made = cesta) }
                                if (cesta) bipes.acerto()
                            }
                        }
                        Button(
                            onClick = { marcar(false) }, enabled = semMarca, modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3A3A3C)),
                        ) { Icon(Icons.Filled.Close, null); Text(" Errou") }
                        Button(
                            onClick = { marcar(true) }, enabled = semMarca, modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VERDE_OK),
                        ) { Icon(Icons.Filled.Check, null); Text(" Cesta") }
                    }
                }
                Button(
                    onClick = ::finalizar, modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LARANJA),
                ) { Text("Finalizar treino", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private fun seg(ms: Int) = String.format(Locale.US, "%.2f", ms / 1000.0)

private fun relogio(ms: Long): String {
    val s = ms / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

private fun DrawScope.desenharEsqueleto(
    pts: List<Ponto>, mapa: (Double, Double) -> Offset, etapa: String, corpoOk: Boolean,
    drill: Drill, mao: String, cotovelo: Int?, joelho: Int?,
) {
    val idx = Idx.lado(mao)
    val corBase = when {
        etapa == "enquadrar" -> if (corpoOk) VERDE_OK else LARANJA
        drill.alvos -> AZUL
        else -> Color.White.copy(alpha = 0.85f)
    }
    val braco = setOf(idx.getValue("shoulder") to idx.getValue("elbow"), idx.getValue("elbow") to idx.getValue("wrist"))
    val corBraco = Color(avaliaCotovelo(cotovelo).cor)
    OSSOS.forEach { (a, b) ->
        val pa = pts.getOrNull(a); val pb = pts.getOrNull(b)
        if (pa != null && pb != null && pa.v > 0.4f && pb.v > 0.4f) {
            val destaque = etapa == "ativo" && !drill.alvos && (a to b) in braco
            drawLine(if (destaque) corBraco else corBase, mapa(pa.x.toDouble(), pa.y.toDouble()), mapa(pb.x.toDouble(), pb.y.toDouble()), strokeWidth = if (destaque) 12f else 7f)
        }
    }
    pts.forEachIndexed { i, p -> if (i >= 11 && p.v > 0.4f) drawCircle(Color.White, 7f, mapa(p.x.toDouble(), p.y.toDouble())) }
    if (etapa == "ativo" && !drill.alvos) {
        fun rotulo(i: Int, valor: Int?, cor: Long) {
            val p = pts.getOrNull(i) ?: return
            if (valor == null || p.v < 0.5f) return
            val o = mapa(p.x.toDouble(), p.y.toDouble())
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE; textSize = 44f; isFakeBoldText = true; isAntiAlias = true
            }
            val fundo = android.graphics.Paint().apply { color = cor.toInt() }
            drawContext.canvas.nativeCanvas.apply {
                drawRoundRect(o.x + 16, o.y - 44, o.x + 130, o.y + 12, 20f, 20f, fundo)
                drawText("$valor°", o.x + 26, o.y, paint)
            }
        }
        rotulo(idx.getValue("elbow"), cotovelo, avaliaCotovelo(cotovelo).cor)
        rotulo(idx.getValue("knee"), joelho, avaliaJoelho(joelho).cor)
    }
}

@Composable
private fun Sobreposicao(titulo: String, texto: String, cor: Color = Color.White, acoes: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(32.dp)) {
            Text(titulo, color = cor, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(texto, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
            acoes()
        }
    }
}

@Composable
private fun Medida(rotulo: String, valor: String?, unidade: String, cor: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(rotulo.uppercase(), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(valor ?: "--", color = if (valor == null) Color.White else cor, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            if (valor != null) Text(unidade, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

/** Estrelas já garantidas e a próxima meta do desafio, ao vivo. */
@Composable
private fun MetaAoVivo(d: Desafio, drill: Drill, arremessos: List<Arremesso>, acertos: List<Acerto>, perdidos: Int, decorrido: Long) {
    val r = resumir(drill, arremessos, acertos, perdidos, decorrido)
    val v = d.ler(r)
    val tem = v != null && (if (drill.alvos) acertos.isNotEmpty() else arremessos.isNotEmpty())
    val estrelas = if (tem) d.estrelas(v) else 0
    Row(
        Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        (0..2).forEach { i -> Text("★", color = if (i < estrelas) Color(CORES_NIVEL[i]) else Color.White.copy(alpha = 0.3f), fontSize = 20.sp) }
        Spacer(Modifier.width(8.dp))
        Text(
            (if (tem) d.formatar(v) else "--") + " · " + if (estrelas < 3) "${NOMES_NIVEL[estrelas]} ${d.formatarNivel(d.niveis[estrelas])}" else "Ouro garantido!",
            color = Color.White, fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Prévia da câmera + análise de pose a cada quadro. */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraComPose(frontal: Boolean, aoQuadro: (List<Ponto>?, Int, Int) -> Unit) {
    val ctx = LocalContext.current
    val dono = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detector = remember {
        PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
    }
    val previewView = remember {
        PreviewView(ctx).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val callback = androidx.compose.runtime.rememberUpdatedState(aoQuadro)

    DisposableEffect(frontal) {
        val futuro = ProcessCameraProvider.getInstance(ctx)
        var provider: ProcessCameraProvider? = null
        futuro.addListener({
            val p = futuro.get()
            provider = p
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val analise = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analise.setAnalyzer(executor) { proxy ->
                val media = proxy.image
                if (media == null) { proxy.close(); return@setAnalyzer }
                val rot = proxy.imageInfo.rotationDegrees
                val w = if (rot == 90 || rot == 270) proxy.height else proxy.width
                val h = if (rot == 90 || rot == 270) proxy.width else proxy.height
                detector.process(InputImage.fromMediaImage(media, rot))
                    .addOnSuccessListener { pose ->
                        val todos = pose.allPoseLandmarks
                        val pts = if (todos.isEmpty()) null else List(33) { i ->
                            val l = pose.getPoseLandmark(i)
                            if (l == null) Ponto(0f, 0f, 0f) else Ponto(l.position.x / w, l.position.y / h, l.inFrameLikelihood)
                        }
                        callback.value(pts, w, h)
                    }
                    .addOnCompleteListener { proxy.close() }
            }
            val seletor = if (frontal) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            runCatching {
                p.unbindAll()
                p.bindToLifecycle(dono, seletor, preview, analise)
            }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose { provider?.unbindAll() }
    }
    DisposableEffect(Unit) { onDispose { detector.close(); executor.shutdown() } }

    AndroidView({ previewView }, Modifier.fillMaxSize())
}
