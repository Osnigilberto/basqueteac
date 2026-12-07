package com.basqueteac.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HandlesTest {
    // Corpo de frente; ombro esquerdo (11) à direita da imagem, como na câmera sem espelho
    private fun corpo(): MutableList<Ponto> = MutableList(33) { Ponto(0.5f, 0.5f, 0.1f) }.also {
        it[11] = Ponto(0.6f, 0.35f, 1f); it[12] = Ponto(0.4f, 0.35f, 1f)
        it[23] = Ponto(0.57f, 0.6f, 1f); it[24] = Ponto(0.43f, 0.6f, 1f)
        it[25] = Ponto(0.57f, 0.78f, 1f); it[26] = Ponto(0.43f, 0.78f, 1f)
    }

    private fun toca(lm: MutableList<Ponto>, ponto: Int, a: Alvo) { lm[ponto] = Ponto(a.x.toFloat(), a.y.toFloat(), 1f) }

    @Test
    fun cruzadoPedeMaoDoLadoCertoEMaoErradaNaoConta() {
        val jogo = JogoDeAlvos("cruzado", random = Random(1))
        var t = 1000L
        var acertos = 0
        repeat(20) {
            var r = jogo.update(corpo(), t, 1.0)
            if (r.alvo == null) { t += 400; r = jogo.update(corpo(), t, 1.0) }
            val a = r.alvo!!
            assertTrue("alvo da mão ${a.mao} no lado certo", (a.mao == "left") == (a.x > 0.5))
            // mão errada: avisa e não conta
            val lm = corpo()
            toca(lm, if (a.mao == "left") 16 else 15, a)
            r = jogo.update(lm, t + 10, 1.0)
            assertNull(r.acerto)
            assertEquals(a.id, r.maoErrada?.id)
            // mão certa
            val ok = corpo(); toca(ok, if (a.mao == "left") 15 else 16, a)
            r = jogo.update(ok, t + 20, 1.0)
            assertEquals(a.mao, r.acerto?.mao)
            acertos++
            t += 400
        }
        assertEquals(20, acertos)
    }

    @Test
    fun comboVaiNaOrdemEContaTres() {
        val jogo = JogoDeAlvos("combo", random = Random(2))
        val r0 = jogo.update(corpo(), 1000, 1.0)
        assertEquals(listOf(1, 2, 3), r0.alvos.map { it.ordem })
        // tocar o 3 antes do 1 não conta
        val fora = corpo(); toca(fora, 15, r0.alvos[2]); toca(fora, 16, r0.alvos[2])
        assertNull(jogo.update(fora, 1100, 1.0).acerto)
        var t = 1200L
        for (k in 0..2) {
            val alvo = jogo.update(corpo(), t, 1.0).alvo!!
            val lm = corpo(); toca(lm, 15, alvo); toca(lm, 16, alvo)
            val r = jogo.update(lm, t + 10, 1.0)
            assertEquals(k + 1, r.acerto?.alvo?.ordem)
            t += 100
        }
    }

    @Test
    fun aceleraDiminuiOTempoEVoltaAoPerder() {
        val jogo = JogoDeAlvos("acelera", random = Random(3))
        var t = 1000L
        val ttls = mutableListOf<Long>()
        repeat(4) {
            var r = jogo.update(corpo(), t, 1.0)
            if (r.alvo == null) { t += 400; r = jogo.update(corpo(), t, 1.0) }
            val a = r.alvo!!; ttls += a.ttl
            val lm = corpo(); toca(lm, 15, a); toca(lm, 16, a)
            jogo.update(lm, t + 10, 1.0); t += 400
        }
        assertEquals(listOf(3000L, 2850L, 2700L, 2550L), ttls)
        // deixa escapar: sequência zera e o tempo volta a 3s
        val a = jogo.update(corpo(), t, 1.0).alvo!!
        val perdeu = jogo.update(corpo(), t + a.ttl + 1, 1.0)
        assertTrue(perdeu.perdeu)
        assertEquals(0, perdeu.sequencia)
        assertEquals(3000L, jogo.update(corpo(), t + a.ttl + 400, 1.0).alvo!!.ttl)
    }

    @Test
    fun baseBaixaFicaEntreQuadrilEJoelho() {
        val jogo = JogoDeAlvos("baixo", random = Random(4))
        var t = 0L
        repeat(30) {
            val a = jogo.update(corpo(), t, 1.0).alvo
            if (a != null) assertTrue("y=${a.y}", a.y in 0.6..0.78)
            t += 4500
        }
    }

    @Test
    fun maoFracaSoPedeAMaoDada() {
        val jogo = JogoDeAlvos("livre", soMao = "left", random = Random(5))
        var t = 0L
        repeat(20) {
            val a = jogo.update(corpo(), t, 1.0).alvo
            if (a != null) assertEquals("left", a.mao)
            t += 4500
        }
    }

    @Test
    fun resumoSeparaAsMaos() {
        val a = Alvo(1, 0.5, 0.5, 0.075, 0)
        val acertos = listOf(Acerto(a, 800, 1, "left", 1), Acerto(a, 600, 2, "right", 2), Acerto(a, 1000, 3, "left", 3))
        val r = resumir(drill("handles"), emptyList(), acertos, 1, 10000, maoErrada = 2, modoHandles = "cruzado")
        assertEquals(2, r.leftHits); assertEquals(1, r.rightHits)
        assertEquals(900, r.leftAvgReaction); assertEquals(600, r.rightAvgReaction)
        assertEquals(3, r.bestStreak); assertEquals(2, r.wrongHand); assertEquals("cruzado", r.handlesMode)
    }

    @Test
    fun desafioComEstrelaContinuaAbertoMesmoComNovoAntes() {
        // weak_hand agora vem depois de combo_123; quem já tinha estrela nele não perde o acesso
        val recordes = mapOf("weak_hand" to Recorde(12, 1))
        assertTrue(liberado(desafio("weak_hand")!!, recordes))
        assertTrue(!liberado(desafio("combo_123")!!, recordes))
    }
}
