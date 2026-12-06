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
        listOf("Tempo de soltura", "Ângulo de soltura", "Cotovelo"), 20, listOf(10, 20, 30),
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
        listOf("Tempo de soltura", "Ângulo das pernas", "Salto"), 15, listOf(10, 15, 25),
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
        listOf("Tempo de soltura", "Ângulo de soltura", "Salto"), 15, listOf(10, 15, 20),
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
        listOf("Salto", "Ângulo de soltura", "Cotovelo"), 10, listOf(10, 16, 20),
        Triple(
            "“Bandeja impecável! Joelho alto para proteger a bola e toque suave de vidro. Dois pontos fáceis!”",
            "“Atenção ao joelho guia: eleve mais a perna no segundo tempo para ganhar impulsão vertical!”",
            "“Uma bandeja perdida pode custar um campeonato. Concentre-se nas duas passadas e coloque a bola suave na tabela!”",
        ),
    ),
    Drill(
        "handles", "targets", null, "user", "Handles & Drible", "Handles", "Alvos AR", 0xFF3B82F6, "🔥",
        "Alvos aparecem na tela: drible com uma mão e acerte-os com a outra o mais rápido possível.",
        "Base baixa, cabeça erguida e olhos na tela. Toque os alvos com a mão livre sem parar o drible.",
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
        listOf("Cotovelo", "Tempo de soltura", "Ângulo das pernas"), 10, listOf(10, 20, 30),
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

/** Um arremesso detectado. `made` é marcado pelo atleta (cesta/erro). */
data class Arremesso(
    val id: Int,
    val t: Long,
    val elbowAngle: Int?,
    val releaseTime: Int?,
    val legAngle: Int?,
    val releaseAngle: Int,
    val made: Boolean? = null,
    val jump: Int? = null,
)

data class Leitura(val fase: String, val cotovelo: Int?, val joelho: Int?, val solto: Arremesso?, val completo: Arremesso?)

/** Rastreador de arremessos quadro a quadro (Shot Science). */
class RastreadorArremesso(mao: String) {
    private val idx = Idx.lado(mao)
    private var fase = "IDLE"
    private data class Quadro(val t: Long, val pulsoY: Double, val joelho: Int?, val quadrilY: Double?)
    private val buffer = ArrayDeque<Quadro>()
    private var cotoveloSet: Int? = null
    private var setEm = 0L
    private var esperaAte = 0L
    private var pendente: Arremesso? = null
    private var pendMinQuadril: Double? = null
    private var pendTronco: Double? = null
    private var pendFim = 0L
    private var baseQuadril: Double? = null
    private var contador = 0

    fun update(lm: List<Ponto>?, t: Long, aspect: Double): Leitura {
        if (lm == null) return Leitura(fase, null, null, null, null)
        fun p(k: String) = lm.getOrNull(idx.getValue(k))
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

        var solto: Arremesso? = null
        var completo: Arremesso? = null

        buffer.addLast(Quadro(t, pulso.y, joelho, quadrilY))
        while (buffer.isNotEmpty() && t - buffer.first().t > 2000) buffer.removeFirst()

        if (fase == "IDLE" && quadrilY != null && (joelho == null || joelho >= 160)) {
            baseQuadril = baseQuadril?.let { it * 0.9 + quadrilY * 0.1 } ?: quadrilY
        }

        pendente?.let { pend ->
            if (quadrilY != null && (pendMinQuadril == null || quadrilY < pendMinQuadril!!)) pendMinQuadril = quadrilY
            if (tronco != null && pendTronco == null) pendTronco = tronco
            if (t >= pendFim) {
                val base = baseQuadril; val min = pendMinQuadril; val tl = pendTronco
                val salto = if (base != null && min != null && tl != null && tl > 0) {
                    val cm = (base - min) / tl * TRONCO_CM
                    if (cm < 3) 0 else minOf(120, cm.roundToInt())
                } else null
                completo = pend.copy(jump = salto)
                pendente = null
            }
        }

        if (fase == "RELEASE") {
            if (t >= esperaAte) fase = "IDLE"
            return Leitura(fase, cotovelo, joelho, null, completo)
        }

        val bracoAlto = pulso.y < ombro.y + 0.1
        if (cotovelo in 70..115 && bracoAlto) {
            if (fase == "IDLE") {
                fase = "SET_POINT"; setEm = t; cotoveloSet = cotovelo
            } else if (fase == "SET_POINT") {
                cotoveloSet = minOf(cotoveloSet ?: cotovelo, cotovelo)
            }
        }
        if (fase == "SET_POINT" && t - setEm > 2500) {
            fase = "IDLE"; cotoveloSet = null
        }
        if (fase == "SET_POINT" && cotovelo >= 145 && pulso.y < ombro.y) {
            val janela = buffer.filter { t - it.t <= 1500 }
            val dip = janela.maxByOrNull { it.pulsoY }
            val soltura = dip?.let { (t - it.t).toInt().coerceIn(150, 1500) }
            val pernas = janela.mapNotNull { it.joelho }.minOrNull()
            val arco = Math.toDegrees(atan2(ombro.y - pulso.y, abs(pulso.x - ombro.x))).roundToInt()
            val a = Arremesso(++contador, t, cotoveloSet, soltura, pernas, arco)
            pendente = a; pendMinQuadril = quadrilY; pendTronco = tronco; pendFim = t + 450
            solto = a
            fase = "RELEASE"; esperaAte = t + 900; cotoveloSet = null
        }
        return Leitura(fase, cotovelo, joelho, solto, completo)
    }
}

/** Alvo do drible, em coordenadas normalizadas. */
data class Alvo(val id: Int, val x: Double, val y: Double, val r: Double, val nasceu: Long)
data class Acerto(val alvo: Alvo, val reacao: Int, val em: Long)

class JogoDeAlvos(private val maos: List<Int>, private val random: Random = Random.Default) {
    private var alvo: Alvo? = null
    private var ultimoEvento = 0L
    private var lado = if (random.nextBoolean()) -1 else 1
    private var contador = 0

    data class Resultado(val alvo: Alvo?, val acerto: Acerto?, val perdeu: Boolean)

    private fun nascer(lm: List<Ponto>, t: Long): Alvo? {
        val ls = lm.getOrNull(11); val rs = lm.getOrNull(12); val lh = lm.getOrNull(23); val rh = lm.getOrNull(24)
        if (!visivel(ls) || !visivel(rs)) return null
        val cx = (ls!!.x + rs!!.x) / 2.0
        val largura = maxOf(0.08, abs(ls.x - rs.x).toDouble())
        val topo = minOf(ls.y, rs.y) - 0.05
        val base = if (visivel(lh, 0.3f) && visivel(rh, 0.3f)) maxOf(lh!!.y, rh!!.y) + 0.05 else topo + 0.35
        lado = -lado
        val desvio = largura * (0.9 + random.nextDouble() * 0.8)
        val x = (cx + lado * desvio).coerceIn(0.08, 0.92)
        val y = (topo + random.nextDouble() * (base - topo)).coerceIn(0.1, 0.9)
        return Alvo(++contador, x, y, 0.075, t)
    }

    fun update(lm: List<Ponto>?, t: Long, aspect: Double): Resultado {
        if (lm == null) return Resultado(alvo, null, false)
        val atual = alvo
        if (atual == null) {
            if (t - ultimoEvento < 300) return Resultado(null, null, false)
            alvo = nascer(lm, t)
            return Resultado(alvo, null, false)
        }
        for (i in maos) {
            val p = lm.getOrNull(i) ?: continue
            if (!visivel(p)) continue
            val d = hypot((p.x - atual.x) * aspect, p.y - atual.y)
            if (d < atual.r) {
                alvo = null; ultimoEvento = t
                return Resultado(null, Acerto(atual, (t - atual.nasceu).toInt(), t), false)
            }
        }
        if (t - atual.nasceu > 4000) {
            alvo = null; ultimoEvento = t
            return Resultado(null, null, true)
        }
        return Resultado(atual, null, false)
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
) {
    /** Campos gravados no Firestore (mesmos nomes do web). */
    fun campos(): Map<String, Any?> = if (modo == "targets") mapOf(
        "mode" to modo, "totalReps" to totalReps, "misses" to misses, "avgReaction" to avgReaction,
        "bestReaction" to bestReaction, "durationMs" to durationMs, "consistencyScore" to consistencyScore,
    ) else mapOf(
        "mode" to modo, "totalReps" to totalReps, "idealReps" to idealReps, "consistencyScore" to consistencyScore,
        "makes" to makes, "attempts" to attempts, "avgReleaseTime" to avgReleaseTime, "avgLegAngle" to avgLegAngle,
        "avgReleaseAngle" to avgReleaseAngle, "avgElbowAngle" to avgElbowAngle, "maxJump" to maxJump, "avgJump" to avgJump,
        "releaseIdealPct" to releaseIdealPct, "legIdealPct" to legIdealPct, "cleanStreak" to cleanStreak, "durationMs" to durationMs,
    )
}

private fun media(v: List<Int?>): Int? = v.filterNotNull().takeIf { it.isNotEmpty() }?.let { (it.sum().toDouble() / it.size).roundToInt() }

fun arremessoLimpo(a: Arremesso) = avaliaCotovelo(a.elbowAngle).status == "ideal" && avaliaArco(a.releaseAngle).status == "ideal"

fun resumir(d: Drill, arremessos: List<Arremesso>, acertos: List<Acerto>, perdidos: Int, duracao: Long): Resumo {
    if (d.alvos) {
        val reacoes = acertos.map { it.reacao }
        val total = acertos.size + perdidos
        return Resumo(
            modo = "targets", totalReps = acertos.size, misses = perdidos,
            avgReaction = media(reacoes), bestReaction = reacoes.minOrNull(), durationMs = duracao,
            consistencyScore = if (total > 0) (acertos.size * 100.0 / total).roundToInt() else 0,
        )
    }
    val n = arremessos.size
    fun pct(c: Int) = if (n > 0) (c * 100.0 / n).roundToInt() else 0
    val ideais = arremessos.count { avaliaCotovelo(it.elbowAngle).status == "ideal" }
    val saltos = arremessos.mapNotNull { it.jump }
    val primeiroRuim = arremessos.indexOfFirst { !arremessoLimpo(it) }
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
    Desafio("reaction", "handles", "⚡", "Reação", "20 alvos. Quanto mais rápido você chegar em cada um, melhor a sua média.", Regras(reps = 20), "avgReaction", listOf(1200, 1000, 800), 20),
    Desafio("perfect_sequence", "handles", "🔗", "Sequência Perfeita", "Alvos seguidos sem deixar nenhum escapar. Perdeu um, acabou.", Regras(acabaAoPerder = true), "hits", listOf(10, 20, 30)),
    Desafio("weak_hand", "handles", "🤚", "Mão Fraca", "45 segundos em que só a sua mão não dominante acerta os alvos.", Regras(tempoMs = 45000, maoFraca = true), "hits", listOf(10, 18, 25)),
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

fun liberado(d: Desafio, recordes: Map<String, Recorde>): Boolean {
    val lista = desafiosDe(d.fundamento)
    val i = lista.indexOf(d)
    return i <= 0 || (recordes[lista[i - 1].id]?.estrelas ?: 0) >= 1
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
)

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
        db.collection("training_sessions").add(dados).await()
    }

    suspend fun salvarDesafio(d: Desafio, valor: Int?, estrelas: Int): Map<String, Recorde> {
        val best = mesclar(recordesLocais(), d, valor, estrelas)
        gravarLocais(best)
        runCatching {
            db.collection("challenge_results").add(
                mapOf("uid" to uid, "challengeId" to d.id, "value" to valor, "stars" to estrelas, "createdAt" to FieldValue.serverTimestamp()),
            ).await()
        }
        return best
    }
}
