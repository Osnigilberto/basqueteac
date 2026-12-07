package com.basqueteac.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AnimacoesTest {

    // A passa para B; B dribla para frente e arremessa.
    private val simples = Animacao(
        inteira = false,
        atores = listOf(AtorQuadra("A", "ataque", "1"), AtorQuadra("B", "ataque", "2")),
        quadros = listOf(
            QuadroAnim(0f, mapOf("A" to Pt(40f, 100f), "B" to Pt(110f, 100f)), listOf(BolaRef.Jogador("A", false)), null, "Passe"),
            QuadroAnim(1f, emptyMap(), listOf(BolaRef.Jogador("B", false)), null, null),
            QuadroAnim(2f, mapOf("B" to Pt(110f, 100f)), null, true, "Dribla"),
            QuadroAnim(3f, mapOf("B" to Pt(110f, 60f)), null, false, null),
            QuadroAnim(4f, emptyMap(), listOf(BolaRef.Cesta), null, null),
        ),
    )

    private fun perto(esperado: Pt, real: Pt?) {
        assertEquals(esperado.x, real!!.x, 0.01f)
        assertEquals(esperado.y, real.y, 0.01f)
    }

    @Test fun posicoesInterpoladas() {
        val l = LinhaAnimacao(simples)
        perto(Pt(40f, 100f), l.posAtor("A", 3f)) // quem não aparece fica onde estava
        perto(Pt(110f, 80f), l.posAtor("B", 2.5f)) // meio do caminho (a suavização é simétrica)
        perto(Pt(110f, 60f), l.posAtor("B", 10f))
        assertEquals(4f, l.fim)
    }

    @Test fun bolaSegueDonoEVoaNoPasse() {
        val l = LinhaAnimacao(simples)
        perto(Pt(44.6f, 101.5f), l.bolas(0f).single().p) // na mão direita do A
        perto(Pt(79.6f, 101.5f), l.bolas(0.5f).single().p) // meio do passe
        assertFalse(l.bolas(1.5f).single().drible)
        assertTrue(l.bolas(2.5f).single().drible) // "drible" vale até um quadro mudar
        assertEquals("Passe", l.legenda(0.9f))
        assertEquals("Dribla", l.legenda(3.5f))
    }

    @Test fun arremessoFazArcoEMaoEsquerda() {
        val l = LinhaAnimacao(simples)
        assertTrue(l.bolas(3.5f).single().voo > 0.9f)
        perto(CESTA, l.bolas(4f).single().p)
        val esq = LinhaAnimacao(simples.copy(quadros = listOf(QuadroAnim(0f, mapOf("A" to Pt(40f, 100f), "B" to Pt(0f, 0f)), listOf(BolaRef.Jogador("A", true)), null, null), QuadroAnim(1f, emptyMap(), null, null, null))))
        perto(Pt(35.4f, 101.5f), esq.bolas(0.5f).single().p)
    }

    @Test fun todosOsExerciciosTemAnimacaoQueRoda() {
        val shared = File("../../shared/catalog")
        val anims = Animacoes.ler(File(shared, "animacoes.json").readText())
        val ex = JSONObject(File(shared, "exercicios.json").readText()).getJSONArray("exercicios")
        val ids = List(ex.length()) { ex.getJSONObject(it).getString("id") }
        assertEquals(ids.toSet(), anims.keys)
        anims.forEach { (id, a) ->
            val l = LinhaAnimacao(a)
            assertTrue("$id sem duração", l.fim > 0f)
            var t = 0f
            while (t <= l.fim) {
                a.atores.forEach { ator -> assertTrue("$id: ${ator.id} sem posição", l.posAtor(ator.id, t) != null) }
                l.bolas(t).forEach { b -> assertTrue("$id: bola fora da quadra em $t", b.p.x in -10f..160f && b.p.y in -10f..290f) }
                t += 0.1f
            }
        }
    }
}
