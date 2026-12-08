package com.basqueteac.app.data

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

// Treino com câmera e desafios: port de web/src/lib/biomechanics.js,
// challenges.js e trainingStore.js. Mesmas regras, mesmas coleções.

// ============================================================ drills

data class Drill(
    val id: String,
    val modo: String, // "shooting" | "targets"
    val zona: String?,
    val camera: String, // "user" (frontal) | "environment" (traseira)
    val titulo: String,
    val curto: String,
    val selo: String,
    val cor: Long,
    val emoji: String,
    val descricao: String,
    val dica: String,
    val medidas: List<String>,
    val repsPadrao: Int,
    val repsOpcoes: List<Int>,
    val frases: Triple<String, String, String>, // alta, média, baixa
) {
    val alvos get() = modo == "targets"
}

val DRILLS = listOf(
    Drill(
        "free_shooting", "shooting", null, "environment", "Arremesso Livre", "Livre", "Any Spot", 0xFF14B8A6, "🏀",
        "Arremesse de onde quiser, no seu ritmo. A IA mede cada bola, não importa a distância.",
        "Varie as posições à vontade, mas repita sempre a mesma mecânica: dip, set point e extensão completa.",
        listOf("Cotovelo", "Arco", "Follow-through"), 20, listOf(10, 20, 30),
        Triple(
            "“Não importa de onde, a mecânica foi a mesma em cada bola. É isso que transforma treino em cesta no jogo!”",
            "“Boa sessão! Agora busque repetir o mesmo movimento em todas as posições, a consistência vem daí.”",
            "“Cada posição pedia um arremesso diferente e você mudou a mecânica. Volte ao básico: pernas, set point e extensão!”",
        ),
    ),
    Drill(
        "three_pointer", "shooting", "3PT", "environment", "Arremesso de 3 Pontos", "3 Pontos", "Long Range", 0xFFD94315, "🎯",
        "Foco na transferência de energia das pernas (The Dip) e arco alto de parábola.",
        "Flexione os joelhos (~100°) e empurre a bola para cima criando uma parábola alta.",
        listOf("Pernas", "Arco", "Soltura"), 15, listOf(10, 15, 25),
        Triple(
            "“A bola de 3 não se arremessa só com os braços, se arremessa com a força que sobe do chão. Esse arco alto foi cirúrgico!”",
            "“Bom esforço! Flexione um pouco mais os joelhos antes de subir para a bola não perder força no final.”",
            "“Sem pernas, o arremesso de 3 é só um tiro no escuro. Agache, concentre o impulso e suba em um só movimento!”",
        ),
    ),
    Drill(
        "mid_range", "shooting", "2PT", "environment", "Mid-Range (Meia Distância)", "Mid-Range", "Quick Release", 0xFFF59E0B, "⚡",
        "Subida rápida e soltura no ponto mais alto para fugir de tocos na zona pintada.",
        "Mantenha o cotovelo apontado para o aro e solte a bola no ápice do salto com agilidade.",
        listOf("Soltura", "Topo do salto", "Cotovelo"), 15, listOf(10, 15, 20),
        Triple(
            "“A meia distância é a marca dos mestres da quadra. Subida rápida, ponto alto de soltura e zero chances para o toco!”",
            "“Mantenha a compostura na parada. Não apresse a soltura antes de atingir o topo do salto.”",
            "“Equilíbrio é tudo na meia distância. Plante os pés, suba vertical e estenda o braço com firmeza!”",
        ),
    ),
    Drill(
        "layup", "shooting", "2PT", "environment", "Bandeja & Passada", "Bandeja", "Passada 1-2", 0xFF34C759, "🏃",
        "Sincronia de passadas, elevação do joelho guia e mão suave no aro.",
        "Dê as duas passadas e eleve bem o joelho correspondente ao braço da bandeja.",
        listOf("Joelho", "Salto", "Topo do salto"), 10, listOf(10, 16, 20),
        Triple(
            "“Bandeja impecável! Joelho alto para proteger a bola e toque suave de vidro. Dois pontos fáceis!”",
            "“Atenção ao joelho guia: eleve mais a perna no segundo tempo para ganhar impulsão vertical!”",
            "“Uma bandeja perdida pode custar um campeonato. Concentre-se nas duas passadas e coloque a bola suave na tabela!”",
        ),
    ),
    Drill(
        "handles", "targets", null, "user", "Handles & Drible", "Handles", "Alvos AR", 0xFF3B82F6, "🔥",
        "Drible sem parar e toque os alvos que aparecem na tela com a mão livre. Escolha um modo: cada um treina uma coisa.",
        "Base baixa, cabeça erguida e olhos na tela, não na bola. Quem olha para a bola não vê a quadra.",
        listOf("Alvos", "Tempo de reação", "Ritmo"), 30, listOf(20, 30, 50),
        Triple(
            "“Controle de bola de elite! Postura baixa, cabeça erguida e visão periférica total. Você manda no jogo!”",
            "“Bom ritmo de drible! Mas não deixe seu olhar cair para o chão. Olhos na quadra!”",
            "“Quem olha para a bola não vê o companheiro livre. Abaixe a base e sinta a bola na ponta dos dedos!”",
        ),
    ),
    Drill(
        "free_throw", "shooting", "LL", "environment", "Lance Livre", "Lance Livre", "Mecânica Pura", 0xFF8B5CF6, "🎖️",
        "Rotina idêntica, equilíbrio estático e consistência milimétrica do cotovelo.",
        "Pés plantados na linha, respiração profunda e a mesma mecânica exata a cada arremesso.",
        listOf("Cotovelo", "Equilíbrio", "Follow-through"), 10, listOf(10, 20, 30),
        Triple(
            "“O lance livre é foco mental e disciplina pura. Silêncio na mente e repetição no corpo. Nota 10!”",
            "“Mantenha a rotina idêntica a cada bola. Respire antes de soltar e mantenha a mão na cesta.”",
            "“Sem desculpas na linha do lance livre: ninguém está te marcando. Volte à base e confie na repetição!”",
        ),
    ),
)

fun drill(id: String?) = DRILLS.firstOrNull { it.id == id } ?: DRILLS.first()

val ZONAS = listOf("3PT" to "3 pontos", "2PT" to "2 pontos", "LL" to "Lance livre")

// ============================================================ avaliação

const val VERDE = 0xFF34C759
const val AMBAR = 0xFFF59E0B
const val VERMELHO = 0xFFFF3B30
const val CINZA = 0xFF8E8E93

data class Avaliacao(val status: String, val rotulo: String, val cor: Long)

fun avaliaCotovelo(a: Int?): Avaliacao = when {
    a == null -> Avaliacao("unknown", "--", CINZA)
    a in 80..105 -> Avaliacao("ideal", "Excelente (~90°)", VERDE)
    a < 80 -> Avaliacao("closed", "Muito fechado", AMBAR)
    else -> Avaliacao("open", "Muito aberto", VERMELHO)
}

fun avaliaJoelho(a: Int?): Avaliacao = when {
    a == null -> Avaliacao("unknown", "--", CINZA)
    a in 90..130 -> Avaliacao("ideal", "Boa base atlética", VERDE)
    a > 150 -> Avaliacao("standing", "Muito em pé", VERMELHO)
    else -> Avaliacao("deep", "Muito agachado", AMBAR)
}

fun avaliaSoltura(ms: Int?): Avaliacao = when {
    ms == null -> Avaliacao("unknown", "--", CINZA)
    ms <= 550 -> Avaliacao("ideal", "Rápida", VERDE)
    ms <= 800 -> Avaliacao("ok", "Média", AMBAR)
    else -> Avaliacao("slow", "Lenta", VERMELHO)
}

fun avaliaPernas(a: Int?): Avaliacao = when {
    a == null -> Avaliacao("unknown", "--", CINZA)
    a in 95..135 -> Avaliacao("ideal", "Boa flexão", VERDE)
    a < 95 -> Avaliacao("deep", "Muito agachado", AMBAR)
    else -> Avaliacao("shallow", "Pouca flexão", VERMELHO)
}

fun avaliaArco(a: Int?): Avaliacao = when {
    a == null -> Avaliacao("unknown", "--", CINZA)
    a in 55..80 -> Avaliacao("ideal", "Arco alto", VERDE)
    a < 55 -> Avaliacao("flat", "Arco baixo", VERMELHO)
    else -> Avaliacao("vertical", "Muito vertical", AMBAR)
}

/** Follow-through: quanto tempo o braço ficou estendido depois da soltura ("mão na cesta"). */
fun avaliaFollow(ms: Int?): Avaliacao = when {
    ms == null -> Avaliacao("unknown", "--", CINZA)
    ms >= 400 -> Avaliacao("ideal", "Mão na cesta", VERDE)
    ms >= 200 -> Avaliacao("ok", "Curto", AMBAR)
    else -> Avaliacao("short", "Sem follow-through", VERMELHO)
}

/** Soltura em relação ao topo do salto (ms): + depois do topo, - antes. */
fun avaliaTopo(ms: Int?): Avaliacao = when {
    ms == null -> Avaliacao("unknown", "--", CINZA)
    abs(ms) <= 120 -> Avaliacao("ideal", "No topo", VERDE)
    ms < 0 -> Avaliacao("rising", "Subindo", AMBAR)
    else -> Avaliacao("falling", "Caindo", VERMELHO)
}

/** Joelho da frente na bandeja: ângulo ombro-quadril-joelho (menor = coxa mais alta). */
fun avaliaJoelhoFrente(a: Int?): Avaliacao = when {
    a == null -> Avaliacao("unknown", "--", CINZA)
    a <= 115 -> Avaliacao("ideal", "Joelho alto", VERDE)
    a <= 145 -> Avaliacao("ok", "Suba mais", AMBAR)
    else -> Avaliacao("low", "Joelho baixo", VERMELHO)
}

/** Lance livre: pés no chão (salto até 5 cm). */
fun avaliaEquilibrio(cm: Int?): Avaliacao = when {
    cm == null -> Avaliacao("unknown", "--", CINZA)
    cm <= 5 -> Avaliacao("ideal", "Pés no chão", VERDE)
    cm <= 12 -> Avaliacao("ok", "Pulou um pouco", AMBAR)
    else -> Avaliacao("jumped", "Pulou", VERMELHO)
}

/** Bandeja: subida (cm estimados). */
fun avaliaSalto(cm: Int?): Avaliacao = when {
    cm == null -> Avaliacao("unknown", "--", CINZA)
    cm >= 25 -> Avaliacao("ideal", "Subida forte", VERDE)
    cm >= 12 -> Avaliacao("ok", "Pode subir mais", AMBAR)
    else -> Avaliacao("low", "Subida baixa", VERMELHO)
}

/** Repetição do movimento (0–100). */
fun avaliaRepeticao(n: Int?): Avaliacao = when {
    n == null -> Avaliacao("unknown", "--", CINZA)
    n >= 80 -> Avaliacao("ideal", "Movimento repetido", VERDE)
    n >= 55 -> Avaliacao("ok", "Varia um pouco", AMBAR)
    else -> Avaliacao("varies", "Cada bola de um jeito", VERMELHO)
}

/**
 * Uma medida do arremesso: como ler, avaliar e a dica quando não está ideal (por status).
 * Mesmos textos do SHOT_MEASURES do web.
 */
class Medida(
    val chave: String,
    val rotulo: String,
    val titulo: String,
    val unidade: String,
    val ler: (Arremesso) -> Int?,
    val avalia: (Int?) -> Avaliacao,
    val dicas: Map<String, String>,
) {
    /** Valor pronto para mostrar ("0.52", "92", "No topo") */
    fun formata(a: Arremesso?): String {
        val v = a?.let(ler) ?: return "--"
        return when {
            chave == "peak" -> avalia(v).rotulo
            unidade == "s" -> String.format(java.util.Locale.US, "%.2f", v / 1000.0)
            else -> "$v"
        }
    }
}

val MEDIDAS: Map<String, Medida> = listOf(
    Medida("elbow", "Cotovelo", "Cotovelo (set point)", "°", { it.elbowAngle }, ::avaliaCotovelo,
        mapOf("open" to "Cotovelo aberto: aponte o cotovelo para o aro", "closed" to "Cotovelo fechado: abra um pouco o braço")),
    Medida("arc", "Arco", "Ângulo de soltura", "°", { it.releaseAngle }, ::avaliaArco,
        mapOf("flat" to "Arco baixo: solte a bola mais para cima", "vertical" to "Muito vertical: empurre a bola para a cesta")),
    Medida("legs", "Pernas", "Ângulo das pernas", "°", { it.legAngle }, ::avaliaPernas,
        mapOf("shallow" to "Use as pernas: flexione mais os joelhos", "deep" to "Agachou demais: dip mais curto")),
    Medida("release", "Soltura", "Tempo de soltura", "s", { it.releaseTime }, ::avaliaSoltura,
        mapOf("slow" to "Soltura lenta: do dip à soltura num movimento só", "ok" to "Soltura média: solte mais rápido")),
    Medida("follow", "Follow", "Follow-through", "s", { it.followThrough }, ::avaliaFollow,
        mapOf("short" to "Segure o follow-through: mão na cesta", "ok" to "Segure a mão lá em cima um pouco mais")),
    Medida("peak", "Topo", "Soltura no topo", "", { it.peakTiming }, ::avaliaTopo,
        mapOf("rising" to "Soltou subindo: espere o topo do salto", "falling" to "Soltou caindo: solte no topo do salto")),
    Medida("knee", "Joelho", "Joelho da frente", "°", { it.kneeDrive }, ::avaliaJoelhoFrente,
        mapOf("low" to "Suba o joelho da frente na bandeja", "ok" to "Joelho da frente mais alto")),
    Medida("jump", "Salto", "Salto médio", "cm", { it.jump }, ::avaliaSalto,
        mapOf("low" to "Suba mais forte na bandeja", "ok" to "Dá para subir mais")),
    Medida("balance", "Equilíbrio", "Equilíbrio", "cm", { it.jump }, ::avaliaEquilibrio,
        mapOf("jumped" to "No lance livre, pés no chão", "ok" to "Fique firme: não pule no lance livre")),
).associateBy { it.chave }

/**
 * Medidas de cada treino, na ordem de importância: as 4 primeiras aparecem
 * ao vivo e a dica de cada arremesso corrige a primeira que não estiver ideal.
 */
val FOCO_DRILL = mapOf(
    "free_shooting" to listOf("elbow", "arc", "follow", "release", "legs"),
    "three_pointer" to listOf("legs", "arc", "release", "follow", "elbow"),
    "mid_range" to listOf("release", "peak", "elbow", "arc", "follow"),
    "layup" to listOf("knee", "jump", "peak", "arc"),
    "free_throw" to listOf("elbow", "balance", "arc", "follow", "legs"),
)

fun focoDrill(id: String?): List<String> = FOCO_DRILL[id] ?: FOCO_DRILL.getValue("free_shooting")

/** Dica de um arremesso: a correção mais importante do treino. chave null = perfeito. */
data class Dica(val chave: String?, val status: String, val texto: String, val cor: Long)

fun dicaArremesso(drillId: String?, a: Arremesso): Dica {
    for (k in focoDrill(drillId)) {
        val m = MEDIDAS.getValue(k)
        val v = m.ler(a) ?: continue
        val ev = m.avalia(v)
        val texto = m.dicas[ev.status]
        if (ev.status != "ideal" && texto != null) return Dica(k, ev.status, texto, ev.cor)
    }
    return Dica(null, "ideal", "Perfeito! Repita esse movimento", VERDE)
}

/** Desvio padrão arredondado (quanto o movimento muda de um arremesso para outro). */
private fun espalhamento(v: List<Int?>): Int? {
    val x = v.filterNotNull()
    if (x.size < 2) return null
    val m = x.average()
    return sqrt(x.sumOf { (it - m) * (it - m) } / x.size).roundToInt()
}

/** Repetição (0–100): variação de até 3° no cotovelo e no arco vale 100; cada grau a mais tira 6. */
fun notaRepeticao(arremessos: List<Arremesso>): Int? {
    val e = espalhamento(arremessos.map { it.elbowAngle })
    val a = espalhamento(arremessos.map { it.releaseAngle })
    if (e == null && a == null) return null
    val d = ((e ?: a!!) + (a ?: e!!)) / 2.0
    return (100 - maxOf(0.0, d - 3) * 6).roundToInt().coerceIn(0, 100)
}

/** Correção que mais apareceu na sessão. */
data class Correcao(val chave: String, val texto: String, val vezes: Int)

fun principalCorrecao(drillId: String?, arremessos: List<Arremesso>): Correcao? {
    val conta = LinkedHashMap<String, Correcao>()
    for (a in arremessos) {
        val d = dicaArremesso(drillId, a)
        val k = d.chave ?: continue
        val id = "$k:${d.status}"
        conta[id] = conta[id]?.let { it.copy(vezes = it.vezes + 1) } ?: Correcao(k, d.texto, 1)
    }
    return conta.values.maxByOrNull { it.vezes }
}

// ============================================================ pose

/** Ponto do corpo normalizado (0..1 na largura/altura da imagem) e confiança. */
data class Ponto(val x: Float, val y: Float, val v: Float)

/** Índices do BlazePose (iguais no ML Kit e no MediaPipe). */
object Idx {
    val DIREITA = mapOf("shoulder" to 12, "elbow" to 14, "wrist" to 16, "hip" to 24, "knee" to 26, "ankle" to 28)
    val ESQUERDA = mapOf("shoulder" to 11, "elbow" to 13, "wrist" to 15, "hip" to 23, "knee" to 25, "ankle" to 27)
    fun lado(mao: String) = if (mao == "left") ESQUERDA else DIREITA
    val MAOS_ESQ = listOf(15, 19)
    val MAOS_DIR = listOf(16, 20)
    val MAOS = listOf(15, 16, 19, 20)
}

private const val VISIVEL = 0.5f
private const val TRONCO_CM = 50.0

private fun visivel(p: Ponto?, min: Float = VISIVEL) = p != null && p.v > min

private data class P2(val x: Double, val y: Double)

private fun angulo(a: P2, b: P2, c: P2): Int {
    val r = atan2(c.y - b.y, c.x - b.x) - atan2(a.y - b.y, a.x - b.x)
    var g = abs(Math.toDegrees(r))
    if (g > 180) g = 360 - g
    return g.roundToInt()
}

/**
 * Um arremesso detectado. `made` é marcado pelo atleta (cesta/erro).
 * jump, peakTiming, followThrough e kneeDrive chegam ~600 ms depois (no `completo`).
 */
data class Arremesso(
    val id: Int,
    val t: Long,
    val elbowAngle: Int?,
    val releaseTime: Int?,
    val legAngle: Int?,
    val releaseAngle: Int,
    val made: Boolean? = null,
    val jump: Int? = null,
    /** + = soltou depois do topo do salto (caindo), - = antes (subindo). Só com salto ≥ 5 cm. */
    val peakTiming: Int? = null,
    /** Quanto tempo (ms) o braço ficou estendido depois da soltura. */
    val followThrough: Int? = null,
    /** Bandeja: menor ângulo ombro-quadril-joelho do lado oposto (menor = joelho mais alto). */
    val kneeDrive: Int? = null,
)

data class Leitura(val fase: String, val cotovelo: Int?, val joelho: Int?, val solto: Arremesso?, val completo: Arremesso?)

// Set point: faixa larga de propósito (cotovelo aberto ou fechado também conta e a dica corrige)
private const val SET_MIN = 50
private const val SET_MAX = 130
private const val SOLTURA_COTOVELO = 140
// Depois da soltura, observa o corpo por mais este tempo (salto, topo, follow-through)
private const val DEPOIS_MS = 600L

/** Rastreador de arremessos quadro a quadro (Shot Science) — mesmas regras do createShotTracker do web. */
class RastreadorArremesso(mao: String) {
    private val idx = Idx.lado(mao)
    // Perna de impulsão da bandeja: o joelho que sobe é o do lado oposto à mão
    private val oposto = Idx.lado(if (mao == "left") "right" else "left")
    private var fase = "IDLE"
    private data class Quadro(val t: Long, val pulsoY: Double, val joelho: Int?, val quadrilY: Double?, val coxa: Int?)
    private val buffer = ArrayDeque<Quadro>()
    private var cotoveloSet: Int? = null
    private var setEm = 0L
    private var esperaAte = 0L
    private var pendente: Arremesso? = null
    private var pendMinQuadril: Double? = null
    private var pendMinQuadrilEm: Long? = null
    private var pendTronco: Double? = null
    private var pendMinCoxa: Int? = null
    private var pendSegura = 0L
    private var pendSegurando = false
    private var pendFim = 0L
    private var baseQuadril: Double? = null
    private var contador = 0

    fun update(lm: List<Ponto>?, t: Long, aspect: Double): Leitura {
        if (lm == null) return Leitura(fase, null, null, null, null)
        fun p(k: String) = lm.getOrNull(idx.getValue(k))
        fun o(k: String) = lm.getOrNull(oposto.getValue(k))
        val sh = p("shoulder"); val el = p("elbow"); val wr = p("wrist")
        val hp = p("hip"); val kn = p("knee"); val an = p("ankle")
        if (!visivel(sh) || !visivel(el) || !visivel(wr)) return Leitura(fase, null, null, null, null)
        fun q(pt: Ponto) = P2(pt.x * aspect, pt.y.toDouble())
        val ombro = q(sh!!); val cot = q(el!!); val pulso = q(wr!!)
        val cotovelo = angulo(ombro, cot, pulso)
        val temPerna = visivel(hp) && visivel(kn) && visivel(an)
        val joelho = if (temPerna) angulo(q(hp!!), q(kn!!), q(an!!)) else null
        val quadrilY = if (visivel(hp)) hp!!.y.toDouble() else null
        val tronco = if (visivel(hp)) hypot(ombro.x - hp!!.x * aspect, ombro.y - hp.y) else null
        val oSh = o("shoulder"); val oHp = o("hip"); val oKn = o("knee")
        // Joelho da frente na bandeja: ângulo ombro-quadril-joelho (menor = coxa mais alta)
        val coxa = if (visivel(oSh, 0.3f) && visivel(oHp, 0.3f) && visivel(oKn, 0.3f)) angulo(q(oSh!!), q(oHp!!), q(oKn!!)) else null
        val estendido = cotovelo >= SOLTURA_COTOVELO && pulso.y < ombro.y

        var solto: Arremesso? = null
        var completo: Arremesso? = null

        buffer.addLast(Quadro(t, pulso.y, joelho, quadrilY, coxa))
        while (buffer.isNotEmpty() && t - buffer.first().t > 2000) buffer.removeFirst()

        // Linha de base do quadril: só atualiza parado e em pé
        if (fase == "IDLE" && pendente == null && quadrilY != null && (joelho == null || joelho >= 160)) {
            baseQuadril = baseQuadril?.let { it * 0.9 + quadrilY * 0.1 } ?: quadrilY
        }

        // Depois da soltura: topo do salto, joelho da bandeja e quanto tempo o braço ficou estendido
        pendente?.let { pend ->
            if (quadrilY != null && (pendMinQuadril == null || quadrilY < pendMinQuadril!!)) {
                pendMinQuadril = quadrilY; pendMinQuadrilEm = t
            }
            if (tronco != null && pendTronco == null) pendTronco = tronco
            if (coxa != null) pendMinCoxa = minOf(pendMinCoxa ?: coxa, coxa)
            if (pendSegurando) {
                if (estendido) pendSegura = t - pend.t else pendSegurando = false
            }
            if (t >= pendFim) {
                val base = baseQuadril; val min = pendMinQuadril; val tl = pendTronco
                val salto = if (base != null && min != null && tl != null && tl > 0) {
                    val cm = (base - min) / tl * TRONCO_CM
                    if (cm < 3) 0 else minOf(120, cm.roundToInt())
                } else null
                val topo = pendMinQuadrilEm
                completo = pend.copy(
                    jump = salto,
                    peakTiming = if (salto != null && salto >= 5 && topo != null) (pend.t - topo).toInt() else null,
                    followThrough = pendSegura.toInt(),
                    kneeDrive = pendMinCoxa,
                )
                pendente = null
            }
        }

        if (fase == "RELEASE") {
            if (t >= esperaAte) fase = "IDLE"
            return Leitura(fase, cotovelo, joelho, null, completo)
        }

        val bracoAlto = pulso.y < ombro.y + 0.1
        // O ângulo do set point vale só com o pulso acima do ombro (no dip o cotovelo fica bem mais fechado)
        val acimaOmbro = pulso.y < ombro.y
        if (cotovelo in SET_MIN..SET_MAX && bracoAlto) {
            if (fase == "IDLE") {
                fase = "SET_POINT"; setEm = t; cotoveloSet = if (acimaOmbro) cotovelo else null
            } else if (fase == "SET_POINT" && acimaOmbro) {
                cotoveloSet = minOf(cotoveloSet ?: cotovelo, cotovelo)
            }
        }
        if (fase == "SET_POINT" && t - setEm > 2500) {
            fase = "IDLE"; cotoveloSet = null
        }
        if (fase == "SET_POINT" && estendido) {
            val janela = buffer.filter { t - it.t <= 1500 }
            val dip = janela.maxByOrNull { it.pulsoY }
            val soltura = dip?.let { (t - it.t).toInt().coerceIn(150, 1500) }
            val pernas = janela.mapNotNull { it.joelho }.minOrNull()
            val coxas = buffer.filter { t - it.t <= 800 }.mapNotNull { it.coxa }
            val arco = Math.toDegrees(atan2(ombro.y - pulso.y, abs(pulso.x - ombro.x))).roundToInt()
            val a = Arremesso(++contador, t, cotoveloSet, soltura, pernas, arco)
            pendente = a; pendMinQuadril = quadrilY; pendMinQuadrilEm = if (quadrilY != null) t else null
            pendTronco = tronco; pendMinCoxa = coxas.minOrNull(); pendSegura = 0L; pendSegurando = true
            pendFim = t + DEPOIS_MS
            solto = a
            fase = "RELEASE"; esperaAte = t + 900; cotoveloSet = null
        }
        return Leitura(fase, cotovelo, joelho, solto, completo)
    }
}

/** Modo do Handles. `como` é a explicação mostrada antes de começar (igual ao web). */
data class ModoHandles(val id: String, val icone: String, val titulo: String, val foco: String, val como: String)

val MODOS_HANDLES = listOf(
    ModoHandles(
        "livre", "🎯", "Livre", "Reação",
        "Um alvo amarelo aparece de cada vez, ora de um lado, ora do outro. Continue driblando e toque nele com a mão livre o mais rápido que puder. O anel em volta mostra o tempo que falta.",
    ),
    ModoHandles(
        "cruzado", "🔀", "Troca de mão", "Crossover",
        "Cada alvo diz a mão: E azul é a esquerda, D laranja é a direita. Passe a bola para a outra mão (crossover) e toque com a mão pedida. Mão errada não conta.",
    ),
    ModoHandles(
        "baixo", "⬇️", "Base baixa", "Postura",
        "Os alvos aparecem entre o quadril e os joelhos. Abaixe a base e mantenha o drible baixo para alcançar. Deixe o corpo aparecer até os joelhos.",
    ),
    ModoHandles(
        "combo", "🔢", "Combo 1-2-3", "Coordenação",
        "Três alvos numerados aparecem juntos. Toque na ordem 1, 2, 3 sem parar o drible. Você tem 6 segundos para fechar o combo.",
    ),
    ModoHandles(
        "acelera", "⚡", "Acelera", "Velocidade",
        "Cada acerto seguido deixa o próximo alvo mais rápido: começa com 3 segundos e chega a 1,2. Se um alvo escapar, a velocidade volta ao começo.",
    ),
)

fun modoHandles(id: String?) = MODOS_HANDLES.firstOrNull { it.id == id } ?: MODOS_HANDLES.first()

fun outraMao(mao: String) = if (mao == "left") "right" else "left"

/**
 * Alvo do drible, em coordenadas normalizadas.
 * `mao` = mão pedida ("left"/"right"; null = qualquer); `ordem` = número no combo.
 */
data class Alvo(
    val id: Int,
    val x: Double,
    val y: Double,
    val r: Double,
    val nasceu: Long,
    val ttl: Long = 4000,
    val mao: String? = null,
    val lado: String = "left",
    val ordem: Int? = null,
)

/** Acerto: `mao` é a mão que tocou; `sequencia` é quantos seguidos sem perder. */
data class Acerto(val alvo: Alvo, val reacao: Int, val em: Long, val mao: String? = null, val sequencia: Int = 0)

/**
 * Jogo de alvos do Handles — port do createTargetGame do web, mesmas regras.
 *  modo:   livre | cruzado | baixo | combo | acelera
 *  soMao:  todos os alvos pedem esta mão (desafio de mão fraca)
 */
class JogoDeAlvos(
    private val modo: String = "livre",
    private val soMao: String? = null,
    private val random: Random = Random.Default,
) {
    companion object {
        const val RAIO = 0.075
        const val TEMPO = 4000L
        const val RESPAWN = 300L
        const val TEMPO_COMBO = 6000L
        const val ACELERA_INICIO = 3000L
        const val ACELERA_PASSO = 150L
        const val ACELERA_MIN = 1200L
        private val MAO_DO_PONTO = mapOf(15 to "left", 19 to "left", 16 to "right", 20 to "right")
        fun pontosDa(mao: String?) = when (mao) { "left" -> Idx.MAOS_ESQ; "right" -> Idx.MAOS_DIR; else -> Idx.MAOS }
    }

    private var alvos = listOf<Alvo>()
    private var ultimoEvento = 0L
    private var ultimaMao = if (random.nextDouble() < 0.5) "left" else "right"
    private var repetidas = 0
    private var contador = 0
    private var sequencia = 0
    private var ultimoAcerto = 0L
    private val errouMao = mutableSetOf<Int>()

    /**
     * Resultado de um quadro. `alvos` na tela (o primeiro é o próximo a tocar),
     * `maoErrada` = tocou com a mão errada (uma vez por alvo).
     */
    data class Resultado(
        val alvos: List<Alvo>,
        val acerto: Acerto?,
        val perdeu: Boolean,
        val maoErrada: Alvo? = null,
        val sequencia: Int = 0,
    ) {
        val alvo get() = alvos.firstOrNull()
    }

    /** Alterna a mão, mas às vezes repete (no máximo 2 seguidas) para não ficar previsível. */
    private fun proximaMao(): String {
        soMao?.let { return it }
        val repete = repetidas < 1 && random.nextDouble() < 0.3
        val mao = if (repete) ultimaMao else outraMao(ultimaMao)
        repetidas = if (mao == ultimaMao) repetidas + 1 else 0
        ultimaMao = mao
        return mao
    }

    private fun ttlAgora() = if (modo == "acelera") maxOf(ACELERA_MIN, ACELERA_INICIO - sequencia * ACELERA_PASSO) else TEMPO

    private data class Faixa(val topo: Double, val base: Double)

    private fun posicao(lm: List<Ponto>, mao: String, f: Faixa): Pair<Double, Double> {
        val ls = lm[11]; val rs = lm[12]
        val largura = maxOf(0.08, abs(ls.x - rs.x).toDouble())
        val proprio = if (mao == "left") ls else rs
        val outro = if (mao == "left") rs else ls
        val sinal = Math.signum((proprio.x - outro.x).toDouble())
        val fora = if (sinal != 0.0) sinal else if (mao == "left") 1.0 else -1.0
        val x = (proprio.x + fora * largura * (0.35 + random.nextDouble() * 0.75)).coerceIn(0.08, 0.92)
        val y = (f.topo + random.nextDouble() * (f.base - f.topo)).coerceIn(0.08, 0.92)
        return x to y
    }

    private fun nascer(lm: List<Ponto>, t: Long): List<Alvo> {
        val ls = lm.getOrNull(11); val rs = lm.getOrNull(12)
        if (!visivel(ls) || !visivel(rs)) return emptyList()
        val lh = lm.getOrNull(23); val rh = lm.getOrNull(24)
        val topo = minOf(ls!!.y, rs!!.y) - 0.05
        val quadril = if (visivel(lh, 0.3f) && visivel(rh, 0.3f)) maxOf(lh!!.y, rh!!.y).toDouble() else topo + 0.3
        val lk = lm.getOrNull(25); val rk = lm.getOrNull(26)
        val joelho = if (visivel(lk, 0.3f) && visivel(rk, 0.3f)) maxOf(lk!!.y, rk!!.y).toDouble() else quadril + 0.22
        val alto = Faixa(topo, quadril + 0.05)
        val baixo = Faixa(quadril, maxOf(quadril + 0.08, joelho))
        val cima = Faixa(topo, (topo + quadril) / 2)

        if (modo == "combo") {
            // 3 de 4 posições (cada lado, alto e baixo), em ordem embaralhada
            val vagas = mutableListOf("left" to cima, "left" to baixo, "right" to cima, "right" to baixo)
            for (i in vagas.size - 1 downTo 1) {
                val j = (random.nextDouble() * (i + 1)).toInt()
                val tmp = vagas[i]; vagas[i] = vagas[j]; vagas[j] = tmp
            }
            return vagas.take(3).mapIndexed { i, (lado, faixa) ->
                val (x, y) = posicao(lm, soMao ?: lado, faixa)
                Alvo(++contador, x, y, RAIO, t, TEMPO_COMBO, soMao, lado, i + 1)
            }
        }

        val lado = proximaMao()
        val (x, y) = posicao(lm, lado, if (modo == "baixo") baixo else alto)
        val mao = if (modo == "cruzado" || soMao != null) lado else null
        return listOf(Alvo(++contador, x, y, RAIO, t, ttlAgora(), mao, lado))
    }

    private fun tocando(lm: List<Ponto>, a: Alvo, aspect: Double, pontos: List<Int>): Int? {
        for (i in pontos) {
            val p = lm.getOrNull(i) ?: continue
            if (!visivel(p)) continue
            if (hypot((p.x - a.x) * aspect, p.y - a.y) < a.r) return i
        }
        return null
    }

    fun update(lm: List<Ponto>?, t: Long, aspect: Double): Resultado {
        if (lm == null) return Resultado(alvos, null, false, sequencia = sequencia)
        if (alvos.isEmpty()) {
            if (t - ultimoEvento < RESPAWN) return Resultado(alvos, null, false, sequencia = sequencia)
            alvos = nascer(lm, t)
            ultimoAcerto = t
            return Resultado(alvos, null, false, sequencia = sequencia)
        }

        // No combo só vale o próximo da ordem; nos outros, o único alvo da tela
        val alvo = alvos.first()
        val ponto = tocando(lm, alvo, aspect, pontosDa(alvo.mao))
        if (ponto != null) {
            sequencia += 1
            val inicio = if ((alvo.ordem ?: 1) > 1) ultimoAcerto else alvo.nasceu
            val acerto = Acerto(alvo, (t - inicio).toInt(), t, MAO_DO_PONTO[ponto], sequencia)
            ultimoAcerto = t
            alvos = alvos.drop(1)
            if (alvos.isEmpty()) ultimoEvento = t
            return Resultado(alvos, acerto, false, sequencia = sequencia)
        }

        var errada: Alvo? = null
        if (alvo.mao != null && alvo.id !in errouMao && tocando(lm, alvo, aspect, pontosDa(outraMao(alvo.mao))) != null) {
            errouMao += alvo.id
            errada = alvo
        }

        if (t - alvo.nasceu > alvo.ttl) {
            alvos = emptyList()
            sequencia = 0
            ultimoEvento = t
            return Resultado(alvos, null, true, errada, sequencia)
        }
        return Resultado(alvos, null, false, errada, sequencia)
    }
}

// ============================================================ resumo

data class Resumo(
    val modo: String,
    val totalReps: Int,
    val misses: Int = 0,
    val avgReaction: Int? = null,
    val bestReaction: Int? = null,
    val idealReps: Int = 0,
    val consistencyScore: Int = 0,
    val makes: Int = 0,
    val attempts: Int = 0,
    val avgReleaseTime: Int? = null,
    val avgLegAngle: Int? = null,
    val avgReleaseAngle: Int? = null,
    val avgElbowAngle: Int? = null,
    val maxJump: Int? = null,
    val avgJump: Int? = null,
    val releaseIdealPct: Int = 0,
    val legIdealPct: Int = 0,
    val cleanStreak: Int = 0,
    val durationMs: Long = 0,
    // Handles
    val handlesMode: String = "livre",
    val wrongHand: Int = 0,
    val bestStreak: Int = 0,
    val leftHits: Int = 0,
    val rightHits: Int = 0,
    val leftAvgReaction: Int? = null,
    val rightAvgReaction: Int? = null,
    // Análise por treino (arremesso)
    val perfectShots: Int = 0,
    val perfectPct: Int = 0,
    val repeatScore: Int? = null,
    val avgFollowThrough: Int? = null,
    val followIdealPct: Int = 0,
    val peakIdealPct: Int? = null,
    val avgKneeDrive: Int? = null,
    val kneeIdealPct: Int? = null,
    val mainCorrection: Correcao? = null,
) {
    /** Campos gravados no Firestore (mesmos nomes do web). */
    fun campos(): Map<String, Any?> = if (modo == "targets") mapOf(
        "mode" to modo, "totalReps" to totalReps, "misses" to misses, "avgReaction" to avgReaction,
        "bestReaction" to bestReaction, "durationMs" to durationMs, "consistencyScore" to consistencyScore,
        "handlesMode" to handlesMode, "wrongHand" to wrongHand, "bestStreak" to bestStreak,
        "leftHits" to leftHits, "rightHits" to rightHits, "leftAvgReaction" to leftAvgReaction, "rightAvgReaction" to rightAvgReaction,
    ) else mapOf(
        "mode" to modo, "totalReps" to totalReps, "idealReps" to idealReps, "consistencyScore" to consistencyScore,
        "makes" to makes, "attempts" to attempts, "avgReleaseTime" to avgReleaseTime, "avgLegAngle" to avgLegAngle,
        "avgReleaseAngle" to avgReleaseAngle, "avgElbowAngle" to avgElbowAngle, "maxJump" to maxJump, "avgJump" to avgJump,
        "releaseIdealPct" to releaseIdealPct, "legIdealPct" to legIdealPct, "cleanStreak" to cleanStreak, "durationMs" to durationMs,
        "perfectShots" to perfectShots, "perfectPct" to perfectPct, "repeatScore" to repeatScore,
        "avgFollowThrough" to avgFollowThrough, "followIdealPct" to followIdealPct, "peakIdealPct" to peakIdealPct,
        "avgKneeDrive" to avgKneeDrive, "kneeIdealPct" to kneeIdealPct,
        "mainCorrection" to mainCorrection?.let { mapOf("key" to it.chave, "text" to it.texto, "count" to it.vezes) },
    )
}

private fun media(v: List<Int?>): Int? = v.filterNotNull().takeIf { it.isNotEmpty() }?.let { (it.sum().toDouble() / it.size).roundToInt() }

fun arremessoLimpo(a: Arremesso) = avaliaCotovelo(a.elbowAngle).status == "ideal" && avaliaArco(a.releaseAngle).status == "ideal"

fun resumir(
    d: Drill, arremessos: List<Arremesso>, acertos: List<Acerto>, perdidos: Int, duracao: Long,
    maoErrada: Int = 0, modoHandles: String = "livre",
): Resumo {
    if (d.alvos) {
        val reacoes = acertos.map { it.reacao }
        val total = acertos.size + perdidos
        val esq = acertos.filter { it.mao == "left" }
        val dir = acertos.filter { it.mao == "right" }
        return Resumo(
            modo = "targets", totalReps = acertos.size, misses = perdidos,
            avgReaction = media(reacoes), bestReaction = reacoes.minOrNull(), durationMs = duracao,
            consistencyScore = if (total > 0) (acertos.size * 100.0 / total).roundToInt() else 0,
            handlesMode = modoHandles, wrongHand = maoErrada,
            bestStreak = acertos.maxOfOrNull { it.sequencia } ?: 0,
            leftHits = esq.size, rightHits = dir.size,
            leftAvgReaction = media(esq.map { it.reacao }), rightAvgReaction = media(dir.map { it.reacao }),
        )
    }
    val n = arremessos.size
    fun pct(c: Int) = if (n > 0) (c * 100.0 / n).roundToInt() else 0
    val ideais = arremessos.count { avaliaCotovelo(it.elbowAngle).status == "ideal" }
    val saltos = arremessos.mapNotNull { it.jump }
    val primeiroRuim = arremessos.indexOfFirst { !arremessoLimpo(it) }
    val perfeitos = arremessos.count { dicaArremesso(d.id, it).chave == null }
    fun pctDe(lista: List<Arremesso>, ler: (Arremesso) -> Int?, avalia: (Int?) -> Avaliacao): Int =
        if (lista.isEmpty()) 0 else (lista.count { ler(it) != null && avalia(ler(it)).status == "ideal" } * 100.0 / lista.size).roundToInt()
    val comTopo = arremessos.filter { it.peakTiming != null }
    val comJoelho = arremessos.filter { it.kneeDrive != null }
    return Resumo(
        modo = "shooting", totalReps = n, idealReps = ideais, consistencyScore = pct(ideais),
        makes = arremessos.count { it.made == true },
        attempts = if (arremessos.any { it.made != null }) n else 0,
        avgReleaseTime = media(arremessos.map { it.releaseTime }),
        avgLegAngle = media(arremessos.map { it.legAngle }),
        avgReleaseAngle = media(arremessos.map { it.releaseAngle }),
        avgElbowAngle = media(arremessos.map { it.elbowAngle }),
        maxJump = saltos.maxOrNull(), avgJump = media(saltos),
        releaseIdealPct = pct(arremessos.count { avaliaArco(it.releaseAngle).status == "ideal" }),
        legIdealPct = pct(arremessos.count { avaliaPernas(it.legAngle).status == "ideal" }),
        cleanStreak = if (primeiroRuim == -1) n else primeiroRuim,
        durationMs = duracao,
        perfectShots = perfeitos, perfectPct = pct(perfeitos),
        repeatScore = notaRepeticao(arremessos),
        avgFollowThrough = media(arremessos.map { it.followThrough }),
        followIdealPct = pctDe(arremessos, { it.followThrough }, ::avaliaFollow),
        peakIdealPct = if (comTopo.isEmpty()) null else pctDe(comTopo, { it.peakTiming }, ::avaliaTopo),
        avgKneeDrive = media(arremessos.map { it.kneeDrive }),
        kneeIdealPct = if (comJoelho.isEmpty()) null else pctDe(comJoelho, { it.kneeDrive }, ::avaliaJoelhoFrente),
        mainCorrection = principalCorrecao(d.id, arremessos),
    )
}

// ============================================================ desafios

val NOMES_NIVEL = listOf("Bronze", "Prata", "Ouro")
val CORES_NIVEL = listOf(0xFFCD7F32, 0xFFC0C7D0, 0xFFFFC53D)

data class Fundamento(val id: String, val titulo: String, val icone: String)

val FUNDAMENTOS = listOf(
    Fundamento("handles", "Handles", "🔥"),
    Fundamento("three_pointer", "3 Pontos", "🎯"),
    Fundamento("mid_range", "Mid-Range", "⚡"),
    Fundamento("free_throw", "Lance Livre", "🎖️"),
    Fundamento("layup", "Bandeja", "🏃"),
)

/** metrica: como ler do resumo; unidade; maior é melhor? */
private data class Metrica(val ler: (Resumo) -> Int?, val unidade: String, val maior: Boolean)

private val METRICAS = mapOf(
    "hits" to Metrica({ it.totalReps }, "alvos", true),
    "shots" to Metrica({ it.totalReps }, "arremessos", true),
    "avgReaction" to Metrica({ it.avgReaction }, "s", false),
    "avgReleaseTime" to Metrica({ it.avgReleaseTime }, "s", false),
    "elbowIdealPct" to Metrica({ it.consistencyScore }, "%", true),
    "releaseIdealPct" to Metrica({ it.releaseIdealPct }, "%", true),
    "legIdealPct" to Metrica({ it.legIdealPct }, "%", true),
    "cleanStreak" to Metrica({ it.cleanStreak }, "seguidos", true),
    "makes" to Metrica({ it.makes }, "cestas", true),
    "avgJump" to Metrica({ it.avgJump }, "cm", true),
)

data class Regras(
    val reps: Int? = null,
    val tempoMs: Long? = null,
    val acabaAoPerder: Boolean = false,
    val maoFraca: Boolean = false,
    val acabaAoErrarMecanica: Boolean = false,
    val modoHandles: String? = null,
)

data class Desafio(
    val id: String,
    val fundamento: String,
    val icone: String,
    val titulo: String,
    val descricao: String,
    val regras: Regras,
    val metrica: String,
    val niveis: List<Int>,
    val minReps: Int? = null,
) {
    private val m get() = METRICAS.getValue(metrica)
    val maiorMelhor get() = m.maior
    fun ler(r: Resumo) = m.ler(r)
    fun formatar(v: Int?): String = when {
        v == null -> "--"
        m.unidade == "s" -> String.format(java.util.Locale.US, "%.2fs", v / 1000.0)
        m.unidade == "%" -> "$v%"
        m.unidade == "cm" -> "${v}cm"
        else -> "$v"
    }
    fun formatarNivel(n: Int): String {
        val s = if (m.maior) "≥" else "≤"
        return when (m.unidade) {
            "s" -> "$s " + String.format(java.util.Locale.US, "%.2fs", n / 1000.0)
            "%", "cm" -> "$s $n${m.unidade}"
            else -> "$s $n ${m.unidade}"
        }
    }
    fun estrelas(v: Int?): Int = if (v == null) 0 else niveis.count { if (m.maior) v >= it else v <= it }
    fun melhor(a: Int?, b: Int?): Boolean = when {
        a == null -> false
        b == null -> true
        m.maior -> a > b
        else -> a < b
    }
}

val DESAFIOS = listOf(
    Desafio("first_targets", "handles", "🎯", "Primeiros Alvos", "Acerte o máximo de alvos que conseguir em 60 segundos, driblando sem parar.", Regras(tempoMs = 60000), "hits", listOf(15, 25, 35)),
    Desafio("crossover", "handles", "🔀", "Troca de Mão", "Cada alvo pede uma mão (E ou D). Passe a bola de mão e toque com a certa. 45 segundos.", Regras(tempoMs = 45000, modoHandles = "cruzado"), "hits", listOf(12, 20, 28)),
    Desafio("reaction", "handles", "⚡", "Reação", "20 alvos. Quanto mais rápido você chegar em cada um, melhor a sua média.", Regras(reps = 20), "avgReaction", listOf(1200, 1000, 800), 20),
    Desafio("low_base", "handles", "⬇️", "Base Baixa", "Alvos na altura dos joelhos: abaixe a base e mantenha o drible baixo. 45 segundos.", Regras(tempoMs = 45000, modoHandles = "baixo"), "hits", listOf(10, 17, 24)),
    Desafio("perfect_sequence", "handles", "🔗", "Sequência Perfeita", "Alvos seguidos sem deixar nenhum escapar. Perdeu um, acabou.", Regras(acabaAoPerder = true), "hits", listOf(10, 20, 30)),
    Desafio("combo_123", "handles", "🔢", "Combo 1-2-3", "Três alvos de uma vez: toque na ordem 1, 2, 3 sem parar o drible. Quantos em 60 segundos?", Regras(tempoMs = 60000, modoHandles = "combo"), "hits", listOf(12, 21, 30)),
    Desafio("weak_hand", "handles", "🤚", "Mão Fraca", "45 segundos em que só a sua mão não dominante acerta os alvos.", Regras(tempoMs = 45000, maoFraca = true), "hits", listOf(10, 18, 25)),
    Desafio("accelerate", "handles", "⚡", "Acelera", "Cada acerto deixa o próximo alvo mais rápido. Deixou um escapar, acabou.", Regras(acabaAoPerder = true, modoHandles = "acelera"), "hits", listOf(10, 18, 26)),
    Desafio("blitz_30", "handles", "💥", "Blitz 30s", "Só 30 segundos. Todos os alvos que der, sem respirar.", Regras(tempoMs = 30000), "hits", listOf(15, 22, 28)),
    Desafio("lightning", "handles", "🌩️", "Relâmpago", "20 alvos com reação de elite. A média precisa ficar abaixo de 1 segundo.", Regras(reps = 20), "avgReaction", listOf(900, 750, 600), 20),
    Desafio("use_legs", "three_pointer", "🦵", "Pernas de 3", "10 bolas de 3. Conta quantas tiveram a flexão de joelhos ideal no dip.", Regras(reps = 10), "legIdealPct", listOf(50, 70, 90), 10),
    Desafio("high_arc", "three_pointer", "🌈", "Arco de 3", "10 bolas de 3. Conta quantas saíram com o braço bem inclinado para cima.", Regras(reps = 10), "releaseIdealPct", listOf(50, 70, 90), 10),
    Desafio("three_rhythm", "three_pointer", "⏱️", "Ritmo de 3", "10 bolas de 3 com soltura fluida: do dip à soltura num só movimento.", Regras(reps = 10), "avgReleaseTime", listOf(900, 800, 700), 10),
    Desafio("hot_three", "three_pointer", "🌧️", "Chuva de 3", "10 bolas de 3 valendo cesta. No final, toque nas que caíram.", Regras(reps = 10), "makes", listOf(3, 5, 7), 10),
    Desafio("shot_rhythm", "mid_range", "⏱️", "Soltura Rápida", "10 arremessos de meia distância com soltura rápida para fugir do toco.", Regras(reps = 10), "avgReleaseTime", listOf(800, 700, 600), 10),
    Desafio("elbow_90", "mid_range", "📐", "Cotovelo 90°", "10 arremessos. Conta quantos chegaram ao set point com o cotovelo perto de 90°.", Regras(reps = 10), "elbowIdealPct", listOf(50, 70, 90), 10),
    Desafio("machine", "mid_range", "🤖", "Máquina", "Arremessos seguidos com cotovelo e arco ideais. Errou a mecânica, acabou.", Regras(reps = 20, acabaAoErrarMecanica = true), "cleanStreak", listOf(5, 8, 12)),
    Desafio("mid_hot", "mid_range", "🔥", "Zona Quente", "10 arremessos de meia distância valendo cesta. No final, toque nos que caíram.", Regras(reps = 10), "makes", listOf(4, 6, 8), 10),
    Desafio("ft_routine", "free_throw", "🧘", "Rotina", "10 lances livres com o cotovelo no mesmo lugar em todos. Repetição é tudo.", Regras(reps = 10), "elbowIdealPct", listOf(60, 80, 100), 10),
    Desafio("ft_clean", "free_throw", "🎖️", "Mecânica Pura", "Lances livres seguidos com cotovelo e arco ideais. Errou a mecânica, acabou.", Regras(reps = 15, acabaAoErrarMecanica = true), "cleanStreak", listOf(5, 8, 10)),
    Desafio("ft_makes", "free_throw", "🧊", "Linha Fria", "10 lances livres valendo cesta. No final, toque nos que caíram.", Regras(reps = 10), "makes", listOf(6, 8, 10), 10),
    Desafio("layup_jump", "layup", "🚀", "Subida", "10 bandejas subindo o máximo que der. Vale a média do salto (estimado pela câmera).", Regras(reps = 10), "avgJump", listOf(20, 30, 40), 10),
    Desafio("layup_tempo", "layup", "🔁", "Ritmo de Bandeja", "Bandeja, pega o rebote, volta e repete. Quantas cabem em 60 segundos?", Regras(tempoMs = 60000), "shots", listOf(6, 9, 12)),
    Desafio("layup_makes", "layup", "🏀", "Bandeja Certa", "10 bandejas valendo cesta. No final, toque nas que caíram.", Regras(reps = 10), "makes", listOf(6, 8, 10), 10),
)

val TOTAL_ESTRELAS = DESAFIOS.size * 3

fun desafio(id: String?) = DESAFIOS.firstOrNull { it.id == id }
fun desafiosDe(fundamento: String) = DESAFIOS.filter { it.fundamento == fundamento }

/** Melhor resultado de cada desafio. */
data class Recorde(val valor: Int?, val estrelas: Int)

/** Trilha: pede bronze no anterior. Desafio que já tem estrela continua aberto se um novo entrar antes dele. */
fun liberado(d: Desafio, recordes: Map<String, Recorde>): Boolean {
    val lista = desafiosDe(d.fundamento)
    val i = lista.indexOf(d)
    return i <= 0 || (recordes[lista[i - 1].id]?.estrelas ?: 0) >= 1 || (recordes[d.id]?.estrelas ?: 0) >= 1
}

fun proximoDe(fundamento: String, recordes: Map<String, Recorde>) =
    desafiosDe(fundamento).firstOrNull { liberado(it, recordes) && (recordes[it.id]?.estrelas ?: 0) < 3 }

fun estrelasDe(lista: List<Desafio>, recordes: Map<String, Recorde>) = lista.sumOf { recordes[it.id]?.estrelas ?: 0 }

fun liberaAgora(d: Desafio, recordes: Map<String, Recorde>, estrelas: Int): Desafio? {
    val lista = desafiosDe(d.fundamento)
    val prox = lista.getOrNull(lista.indexOf(d) + 1) ?: return null
    if (liberado(prox, recordes) || estrelas < 1) return null
    return prox
}

fun mesclar(recordes: Map<String, Recorde>, d: Desafio, valor: Int?, estrelas: Int): Map<String, Recorde> {
    val ant = recordes[d.id]
    val melhor = d.melhor(valor, ant?.valor)
    return recordes + (d.id to Recorde(if (melhor) valor else ant?.valor, maxOf(estrelas, ant?.estrelas ?: 0)))
}

/** Desafio sugerido do dia: rodízio entre os fundamentos que ainda têm próximo desafio. */
fun sugestaoDoDia(recordes: Map<String, Recorde>, hoje: LocalDate = LocalDate.now(ZONA)): Desafio? {
    val opcoes = FUNDAMENTOS.mapNotNull { proximoDe(it.id, recordes) }
    if (opcoes.isEmpty()) return null
    return opcoes[(hoje.toEpochDay() % opcoes.size).toInt()]
}

data class Pontuacao(val valor: Int?, val estrelas: Int, val incompleto: Boolean)

fun pontuar(d: Desafio, r: Resumo): Pontuacao {
    val v = d.ler(r)
    val incompleto = d.minReps != null && r.totalReps < d.minReps
    return Pontuacao(if (incompleto) null else v, if (incompleto) 0 else d.estrelas(v), incompleto)
}

// ============================================================ gravação

/**
 * Exercício do plano do time feito em casa (modo guiado, sem câmera). Fica em training_sessions
 * só para contar na sequência de dias: não entra no histórico nem nas médias.
 */
const val MODO_GUIADO = "guiado"

/** Treino com IA que corresponde a um fundamento do banco de exercícios (Treinar em casa). */
fun drillDoFundamento(fundamento: String): String? = when (fundamento) {
    "drible" -> "handles"
    "arremesso" -> "mid_range"
    "bandeja" -> "layup"
    else -> null
}

/** Treino salvo (training_sessions). */
data class TreinoSalvo(
    val drillId: String,
    val zona: String?,
    val modo: String,
    val totalReps: Int,
    val consistencia: Int,
    val makes: Int,
    val attempts: Int,
    val avgReaction: Int?,
    val avgReleaseTime: Int?,
    val idealReps: Int,
    val desafioTitulo: String?,
    val quando: Instant?,
    /** Todos os campos gravados (para o detalhe do histórico). */
    val campos: Map<String, Any?> = emptyMap(),
) {
    fun int(k: String): Int? = (campos[k] as? Number)?.toInt()
    fun texto(k: String): String? = campos[k] as? String
    /** Principal correção gravada (treinos novos): texto e quantas vezes apareceu. */
    fun correcao(): Pair<String, Int>? = (campos["mainCorrection"] as? Map<*, *>)?.let { m ->
        val t = m["text"] as? String ?: return null
        t to ((m["count"] as? Number)?.toInt() ?: 0)
    }
}

data class HistoricoTreino(val recentes: List<TreinoSalvo>, val total: Int, val reps: Int, val mediaConsistencia: Int?, val zonas: Map<String, Pair<Int, Int>>)

class TreinoStore(private val context: Context, private val uid: String) {
    private val db get() = FirebaseFirestore.getInstance()
    private val prefs get() = context.getSharedPreferences("treinos", Context.MODE_PRIVATE)

    fun recordesLocais(): Map<String, Recorde> = runCatching {
        val o = JSONObject(prefs.getString("recordes_$uid", "{}")!!)
        o.keys().asSequence().associateWith { k ->
            val r = o.getJSONObject(k)
            Recorde(if (r.isNull("v")) null else r.getInt("v"), r.optInt("s"))
        }
    }.getOrDefault(emptyMap())

    private fun gravarLocais(r: Map<String, Recorde>) {
        val o = JSONObject()
        r.forEach { (k, v) -> o.put(k, JSONObject().put("v", v.valor ?: JSONObject.NULL).put("s", v.estrelas)) }
        prefs.edit().putString("recordes_$uid", o.toString()).apply()
    }

    /** Recordes do Firestore mesclados com os do aparelho. */
    suspend fun recordes(): Map<String, Recorde> {
        var best = recordesLocais()
        runCatching {
            db.collection("challenge_results").whereEqualTo("uid", uid).get().await().documents.forEach { d ->
                val des = desafio(d.getString("challengeId")) ?: return@forEach
                best = mesclar(best, des, d.getLong("value")?.toInt(), d.getLong("stars")?.toInt() ?: 0)
            }
            gravarLocais(best)
        }
        return best
    }

    suspend fun historico(): HistoricoTreino? = runCatching {
        val docs = db.collection("training_sessions").whereEqualTo("uid", uid).get().await().documents
            .filter { it.getString("mode") != MODO_GUIADO }
        val lista = docs.map { d ->
            fun i(k: String) = d.getLong(k)?.toInt()
            TreinoSalvo(
                drillId = d.getString("drillId").orEmpty(),
                zona = d.getString("zone") ?: DRILLS.firstOrNull { it.id == d.getString("drillId") }?.zona,
                modo = d.getString("mode") ?: "shooting",
                totalReps = i("totalReps") ?: 0,
                consistencia = i("consistencyScore") ?: 0,
                makes = i("makes") ?: 0,
                attempts = i("attempts") ?: 0,
                avgReaction = i("avgReaction"),
                avgReleaseTime = i("avgReleaseTime"),
                idealReps = i("idealReps") ?: 0,
                desafioTitulo = d.getString("challengeTitle"),
                quando = d.getTimestamp("createdAt")?.toDate()?.toInstant(),
                campos = d.data.orEmpty(),
            )
        }.sortedByDescending { it.quando ?: Instant.EPOCH }
        val zonas = mutableMapOf<String, Pair<Int, Int>>()
        lista.forEach { s ->
            if (s.zona != null && s.attempts > 0) {
                val z = zonas[s.zona] ?: (0 to 0)
                zonas[s.zona] = (z.first + s.makes) to (z.second + s.attempts)
            }
        }
        HistoricoTreino(
            recentes = lista.take(10),
            total = lista.size,
            reps = lista.sumOf { it.totalReps },
            mediaConsistencia = if (lista.isEmpty()) null else (lista.sumOf { it.consistencia }.toDouble() / lista.size).roundToInt(),
            zonas = zonas,
        )
    }.getOrNull()

    suspend fun salvarTreino(d: Drill, mao: String, zona: String?, r: Resumo, des: Desafio?, estrelas: Int?) {
        val dados = mutableMapOf<String, Any?>(
            "uid" to uid, "drillId" to d.id, "drillTitle" to d.titulo, "drillBadge" to d.selo,
            "dominantHand" to mao, "createdAt" to FieldValue.serverTimestamp(),
        )
        if (zona != null) dados["zone"] = zona
        if (des != null) {
            dados["challengeId"] = des.id; dados["challengeTitle"] = des.titulo; dados["challengeStars"] = estrelas
        }
        dados.putAll(r.campos())
        // Não espera o servidor: sem internet na quadra o Firestore guarda no aparelho e envia
        // quando a conexão voltar (antes o "Salvando…" ficava rodando para sempre).
        db.collection("training_sessions").add(dados)
    }

    /** Exercício do treino do time feito em casa (conta na sequência). */
    fun salvarGuiado(exercicioId: String, nome: String, segundos: Int) {
        db.collection("training_sessions").add(
            mapOf(
                "uid" to uid, "mode" to MODO_GUIADO, "drillId" to "casa", "exerciseId" to exercicioId, "exerciseName" to nome,
                "durationMs" to segundos * 1000L, "createdAt" to FieldValue.serverTimestamp(),
            ),
        )
    }

    suspend fun salvarDesafio(d: Desafio, valor: Int?, estrelas: Int): Map<String, Recorde> {
        val best = mesclar(recordesLocais(), d, valor, estrelas)
        gravarLocais(best)
        // Mesmo motivo do salvarTreino: o Firestore envia quando tiver internet
        runCatching {
            db.collection("challenge_results").add(
                mapOf("uid" to uid, "challengeId" to d.id, "value" to valor, "stars" to estrelas, "createdAt" to FieldValue.serverTimestamp()),
            )
        }
        return best
    }
}

// ============================================================ cartões do resumo por treino

/** Cartão de uma medida no resumo/histórico: título, valor com unidade, nota e cor (null = sem avaliação). */
data class CartaoMedida(val titulo: String, val valor: String, val nota: String?, val cor: Long?)

/** Média de cada medida no resumo (mesmos nomes gravados no Firestore). */
private val CAMPO_MEDIA = mapOf(
    "elbow" to "avgElbowAngle", "arc" to "avgReleaseAngle", "legs" to "avgLegAngle", "release" to "avgReleaseTime",
    "follow" to "avgFollowThrough", "knee" to "avgKneeDrive", "jump" to "avgJump", "balance" to "avgJump",
)

/** Igual ao summaryTile do web. `campo` lê um número do resumo pelo nome (Resumo.campos() ou TreinoSalvo). */
fun cartaoMedida(k: String, campo: (String) -> Int?): CartaoMedida {
    val m = MEDIDAS.getValue(k)
    if (k == "peak") {
        val pct = campo("peakIdealPct")
        val cor = when { pct == null -> null; pct >= 60 -> VERDE; pct >= 30 -> AMBAR; else -> VERMELHO }
        return CartaoMedida(m.titulo, pct?.let { "$it%" } ?: "--", pct?.let { "dos arremessos" }, cor)
    }
    val v = campo(CAMPO_MEDIA.getValue(k))
    val valor = when {
        v == null -> "--"
        m.unidade == "s" -> String.format(java.util.Locale.US, "%.2fs", v / 1000.0)
        else -> "$v${m.unidade}"
    }
    val ev = v?.let { m.avalia(it) }
    return CartaoMedida(m.titulo, valor, ev?.rotulo, ev?.cor)
}
