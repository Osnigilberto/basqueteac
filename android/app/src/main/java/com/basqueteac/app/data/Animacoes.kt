package com.basqueteac.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.round
import kotlin.math.sin

// ============================================================================
// Animações dos exercícios na quadra: shared/catalog/animacoes.json (o Gradle
// copia para os assets). Espelho de web/src/lib/animacoes.js — mesma regra.
// Medidas em decímetros: x de 0 a 150; y de 0 (fundo, cesta em y=16) até 140
// (meia quadra) ou 280 (quadra inteira, outra cesta em y=264).
// ============================================================================

data class Pt(val x: Float, val y: Float)

data class AtorQuadra(val id: String, val tipo: String, val rotulo: String?)

/** Onde a bola está num quadro. */
sealed interface BolaRef {
    data class Jogador(val id: String, val esquerda: Boolean) : BolaRef
    data object Cesta : BolaRef
    data object Cesta2 : BolaRef
    data class Ponto(val p: Pt) : BolaRef
}

/** Quadro como está no arquivo: bolas/drible nulos = repete o quadro anterior. */
data class QuadroAnim(val t: Float, val pos: Map<String, Pt>, val bolas: List<BolaRef?>?, val drible: Boolean?, val txt: String?)

data class Animacao(val inteira: Boolean, val atores: List<AtorQuadra>, val quadros: List<QuadroAnim>)

data class BolaDesenho(val i: Int, val p: Pt, val drible: Boolean, val voo: Float)

val CESTA = Pt(75f, 16f)
val CESTA2 = Pt(75f, 264f)

private fun suave(u: Float) = u * u * (3 - 2 * u)
private fun arr(n: Float) = round(n * 100f) / 100f
private fun mistura(a: Pt, b: Pt, u: Float) = Pt(arr(a.x + (b.x - a.x) * u), arr(a.y + (b.y - a.y) * u))

/** Linha do tempo pronta: posição de cada ator e das bolas em qualquer instante. */
class LinhaAnimacao(val anim: Animacao) {
    private class Q(val t: Float, val bolas: List<BolaRef?>, val drible: Boolean, val txt: String?)

    private val quadros: List<Q>
    private val trilhas: Map<String, List<Pair<Float, Pt>>>
    val fim: Float

    init {
        var bolas: List<BolaRef?> = emptyList()
        var drible = false
        quadros = anim.quadros.map { q ->
            q.bolas?.let { bolas = it }
            q.drible?.let { drible = it }
            Q(q.t, bolas, drible, q.txt)
        }
        fim = anim.quadros.last().t
        val m = linkedMapOf<String, MutableList<Pair<Float, Pt>>>()
        anim.quadros.forEach { q -> q.pos.forEach { (id, p) -> m.getOrPut(id) { mutableListOf() }.add(q.t to p) } }
        trilhas = m
    }

    fun posAtor(id: String, t: Float): Pt? {
        val tr = trilhas[id] ?: return null
        if (t <= tr[0].first) return tr[0].second
        for (i in 1 until tr.size) {
            val (t1, p1) = tr[i]
            if (t <= t1) {
                val (t0, p0) = tr[i - 1]
                return mistura(p0, p1, suave(if (t1 == t0) 1f else (t - t0) / (t1 - t0)))
            }
        }
        return tr.last().second
    }

    /** Com um jogador, a bola fica na mão dele (ao lado), sem cobrir o número. */
    private fun alvo(b: BolaRef?, t: Float): Pt? = when (b) {
        null -> null
        BolaRef.Cesta -> CESTA
        BolaRef.Cesta2 -> CESTA2
        is BolaRef.Ponto -> b.p
        is BolaRef.Jogador -> posAtor(b.id, t)?.let { Pt(it.x + if (b.esquerda) -4.6f else 4.6f, it.y + 1.5f) }
    }

    /** Bolas: seguem quem está com elas; entre donos diferentes, voam em linha (passe, arremesso, rebote). */
    fun bolas(t: Float): List<BolaDesenho> {
        var k = 0
        while (k < quadros.size - 1 && quadros[k + 1].t <= t) k++
        val q = quadros[k]
        val prox = quadros.getOrNull(k + 1)
        return q.bolas.mapIndexedNotNull { i, b ->
            val b2 = if (prox == null || i >= prox.bolas.size) b else prox.bolas[i]
            if (prox == null || b == b2) {
                alvo(b, t)?.let { BolaDesenho(i, it, q.drible && b is BolaRef.Jogador, 0f) }
            } else {
                val a0 = alvo(b, q.t) ?: return@mapIndexedNotNull null
                val a1 = alvo(b2, prox.t) ?: return@mapIndexedNotNull null
                val u = (t - q.t) / (prox.t - q.t)
                val arco = b is BolaRef.Cesta || b is BolaRef.Cesta2 || b2 is BolaRef.Cesta || b2 is BolaRef.Cesta2
                BolaDesenho(i, mistura(a0, a1, u), false, if (arco) arr(sin(PI.toFloat() * u)) else 0f)
            }
        }
    }

    fun legenda(t: Float): String = quadros.lastOrNull { it.t <= t && it.txt != null }?.txt.orEmpty()

    /** Caminho de cada jogador (para o tracejado). */
    val caminhos: List<Pair<AtorQuadra, List<Pt>>> =
        anim.atores.filter { it.tipo != "cone" && (trilhas[it.id]?.size ?: 0) > 1 }.map { it to trilhas.getValue(it.id).map { p -> p.second } }
}

object Animacoes {
    @Volatile private var cache: Map<String, Animacao>? = null

    fun de(context: Context): Map<String, Animacao> = cache ?: ler(
        context.assets.open("catalog/animacoes.json").bufferedReader().use { it.readText() },
    ).also { cache = it }

    private fun pt(a: JSONArray) = Pt(a.getDouble(0).toFloat(), a.getDouble(1).toFloat())

    private fun bolaRef(v: Any?): BolaRef? = when (v) {
        null, JSONObject.NULL -> null
        is JSONArray -> BolaRef.Ponto(pt(v))
        "cesta" -> BolaRef.Cesta
        "cesta2" -> BolaRef.Cesta2
        is String -> if (v.endsWith("<")) BolaRef.Jogador(v.dropLast(1), true) else BolaRef.Jogador(v, false)
        else -> null
    }

    fun ler(json: String): Map<String, Animacao> {
        val todas = JSONObject(json).getJSONObject("animacoes")
        return todas.keys().asSequence().associateWith { id ->
            val o = todas.getJSONObject(id)
            val atores = o.getJSONArray("atores").let { a ->
                List(a.length()) { i -> a.getJSONObject(i).let { AtorQuadra(it.getString("id"), it.getString("tipo"), if (it.has("rotulo")) it.getString("rotulo") else null) } }
            }
            val quadros = o.getJSONArray("quadros").let { a ->
                List(a.length()) { i ->
                    val q = a.getJSONObject(i)
                    val pos = q.optJSONObject("pos")?.let { p -> p.keys().asSequence().associateWith { k -> pt(p.getJSONArray(k)) } }.orEmpty()
                    val bolas = when {
                        q.has("bolas") -> q.getJSONArray("bolas").let { b -> List(b.length()) { j -> bolaRef(b.get(j)) } }
                        q.has("bola") -> listOfNotNull(bolaRef(q.get("bola")))
                        else -> null
                    }
                    QuadroAnim(
                        q.getDouble("t").toFloat(), pos, bolas,
                        if (q.has("drible")) q.getBoolean("drible") else null,
                        if (q.has("txt")) q.getString("txt") else null,
                    )
                }
            }
            Animacao(o.optString("quadra") == "inteira", atores, quadros)
        }
    }
}
