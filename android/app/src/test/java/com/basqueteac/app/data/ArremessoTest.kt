package com.basqueteac.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Mesma simulação do web (corpo sintético quadro a quadro): os números esperados
 * são os que o createShotTracker/summarizeSession do site dá para os mesmos quadros.
 */
class ArremessoTest {
    private fun corpo(cotovelo: Int, bracoAlto: Boolean, hipY: Double, coxa: Int = 170): List<Ponto> {
        val lm = MutableList(33) { Ponto(0.5f, 0.5f, 0.1f) }
        val sx = 0.5; val sy = 0.4
        val ux = 0.03; val uy = if (bracoAlto) -0.09 else 0.09
        val ex = sx + ux; val ey = sy + uy
        val a = atan2(sy - ey, sx - ex) + cotovelo * PI / 180
        val wx = ex + 0.09 * cos(a); val wy = ey + 0.09 * sin(a)
        fun v(x: Double, y: Double) = Ponto(x.toFloat(), y.toFloat(), 1f)
        lm[12] = v(sx, sy); lm[14] = v(ex, ey); lm[16] = v(wx, wy)
        lm[24] = v(0.5, hipY); lm[26] = v(0.5, hipY + 0.15); lm[28] = v(0.5, hipY + 0.3)
        lm[11] = v(0.5, 0.4); lm[23] = v(0.5, hipY)
        val c = coxa * PI / 180
        lm[25] = v(0.5 + 0.15 * sin(PI - c), hipY + 0.15 * cos(PI - c))
        return lm
    }

    private class Saida(val soltos: MutableList<Arremesso> = mutableListOf(), val completos: MutableList<Arremesso> = mutableListOf(), var t: Long = 0)

    private fun arremesso(tr: RastreadorArremesso, t0: Long, cotSet: Int, hold: Int, salto: Double): Saida {
        val s = Saida(t = t0)
        fun f(lm: List<Ponto>) {
            val r = tr.update(lm, s.t, 1.0)
            r.solto?.let { s.soltos += it }; r.completo?.let { s.completos += it }
            s.t += 33
        }
        repeat(30) { f(corpo(170, false, 0.7)) }
        repeat(8) { f(corpo(60, false, 0.72)) }
        repeat(8) { i -> f(corpo(cotSet, true, 0.7 - salto * i / 8)) }
        repeat((hold / 33.0).roundToInt()) { i -> f(corpo(175, true, 0.7 - salto + 0.002 * i)) }
        repeat(30) { f(corpo(170, false, 0.7)) }
        return s
    }

    @Test
    fun cotoveloAbertoContaComFollowESalto() {
        val s = arremesso(RastreadorArremesso("right"), 1000, 120, 500, 0.06)
        assertEquals(1, s.soltos.size)
        val c = s.completos.single()
        assertEquals(120, c.elbowAngle)
        assertEquals(74, c.releaseAngle)
        assertEquals(462, c.followThrough)
        assertEquals(13, c.jump)
        assertEquals(0, c.peakTiming)
        assertEquals("Cotovelo aberto: aponte o cotovelo para o aro", dicaArremesso("free_shooting", c).texto)
    }

    @Test
    fun semFollowThroughPedeMaoNaCesta() {
        val c = arremesso(RastreadorArremesso("right"), 1000, 90, 60, 0.0).completos.single()
        assertEquals(90, c.elbowAngle)
        assertEquals(33, c.followThrough)
        assertEquals(0, c.jump)
        assertNull(c.peakTiming)
        assertEquals("Segure o follow-through: mão na cesta", dicaArremesso("free_shooting", c).texto)
    }

    @Test
    fun cotoveloFechadoContaEDaDica() {
        val c = arremesso(RastreadorArremesso("right"), 1000, 55, 300, 0.03).completos.single()
        assertEquals(55, c.elbowAngle)
        assertEquals(264, c.followThrough)
        assertEquals(6, c.jump)
        assertEquals("Cotovelo fechado: abra um pouco o braço", dicaArremesso("free_shooting", c).texto)
    }

    @Test
    fun resumoIgualAoWeb() {
        val tr = RastreadorArremesso("right")
        var t = 1000L
        val lista = mutableListOf<Arremesso>()
        for (cot in listOf(92, 95, 118)) {
            val r = arremesso(tr, t, cot, 450, 0.04)
            t = r.t + 500
            lista += r.completos
        }
        val r = resumir(drill("free_shooting"), lista, emptyList(), 0, 0)
        assertEquals(3, r.totalReps)
        assertEquals(2, r.idealReps)
        assertEquals(1485, r.avgReleaseTime)
        assertEquals(102, r.avgElbowAngle)
        assertEquals(8, r.maxJump)
        assertEquals(0, r.perfectShots)
        assertEquals(82, r.repeatScore)
        assertEquals(429, r.avgFollowThrough)
        assertEquals(100, r.followIdealPct)
        assertEquals(100, r.peakIdealPct)
        assertEquals(170, r.avgKneeDrive)
        assertEquals(0, r.kneeIdealPct)
        val corr = r.mainCorrection
        assertNotNull(corr)
        assertEquals("release", corr!!.chave)
        assertEquals("Soltura lenta: do dip à soltura num movimento só", corr.texto)
        assertEquals(2, corr.vezes)
        // vai para o Firestore com os nomes do web
        assertEquals(mapOf("key" to "release", "text" to corr.texto, "count" to 2), r.campos()["mainCorrection"])
    }

    @Test
    fun dicaSegueOFocoDeCadaTreino() {
        val a = Arremesso(1, 0, elbowAngle = 92, releaseTime = 480, legAngle = 118, releaseAngle = 62, jump = 20, followThrough = 450, peakTiming = 300, kneeDrive = 160)
        assertNull(dicaArremesso("free_shooting", a).chave)
        assertEquals("Soltou caindo: solte no topo do salto", dicaArremesso("mid_range", a).texto)
        assertEquals("Suba o joelho da frente na bandeja", dicaArremesso("layup", a).texto)
        assertEquals("No lance livre, pés no chão", dicaArremesso("free_throw", a).texto)
        assertEquals("Perfeito! Repita esse movimento", dicaArremesso("three_pointer", a).texto)
    }

    @Test
    fun cartaoDoResumoComoNoWeb() {
        val campos = mapOf("avgReleaseTime" to 480, "peakIdealPct" to 45, "avgElbowAngle" to 120)
        val ler: (String) -> Int? = { campos[it] }
        assertEquals(CartaoMedida("Tempo de soltura", "0.48s", "Rápida", VERDE), cartaoMedida("release", ler))
        assertEquals(CartaoMedida("Soltura no topo", "45%", "dos arremessos", AMBAR), cartaoMedida("peak", ler))
        assertEquals(CartaoMedida("Cotovelo (set point)", "120°", "Muito aberto", VERMELHO), cartaoMedida("elbow", ler))
        assertTrue(cartaoMedida("follow", ler).valor == "--")
    }
}
