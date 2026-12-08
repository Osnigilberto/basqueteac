package com.basqueteac.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciciosTest {

    private val banco = BancoExercicios.ler(File("../../shared/catalog/exercicios.json").readText())

    @Test fun catalogoTemIdsENomesUnicos() {
        assertEquals(200, banco.exercicios.size)
        assertEquals(banco.exercicios.size, banco.exercicios.map { it.id }.toSet().size)
        assertEquals(banco.exercicios.size, banco.exercicios.map { it.nome.lowercase() }.toSet().size)
        assertTrue(banco.exercicios.all { it.bloco in ETAPAS.map { e -> e.id } })
    }

    @Test fun gradeVaiEVoltaDoPlano() {
        val aq = banco.para("formacao", "aquecimento").take(2)
        val fu = banco.para("formacao", "fundamentos").take(3)
        var e = escolhasVazias()
        (aq + fu).forEach { e = banco.alternar(e, it) }
        e = banco.alternar(e, fu[1]) // desmarca o do meio
        assertEquals(listOf(fu[0].id, fu[2].id), e["fundamentos"])

        val livre = BlocoTreino("Conversa", 5, "Explicar a regra do dia")
        val blocos = banco.montar(e, listOf(livre))
        assertEquals(listOf("Aquecimento", "Fundamentos", "Conversa"), blocos.map { it.nome })
        assertEquals(aq.sumOf { it.minutos }, blocos[0].minutos)

        val (de, extras) = banco.escolhasDe(blocos)
        assertEquals(e["aquecimento"], de["aquecimento"])
        assertEquals(e["fundamentos"], de["fundamentos"])
        assertEquals(listOf(livre), extras)
        assertEquals(blocos, banco.montar(de, extras))
    }

    @Test fun blocoAntigoComTextoLivreNaoSePerde() {
        val antigo = BlocoTreino("Fundamentos", 25, "Arremesso de 5 pontos e depois 1x1")
        val (e, extras) = banco.escolhasDe(listOf(antigo))
        assertTrue(e.values.all { it.isEmpty() })
        assertEquals(listOf(antigo), extras)
    }

    @Test fun sugestaoMarcaTodasAsEtapas() {
        banco.niveis.forEach { n ->
            banco.focos.forEach { f ->
                val s = banco.treinoSugerido(n.id, f.id)
                assertEquals(1, s.escolhas["aquecimento"]!!.size)
                assertEquals(3, s.escolhas["fundamentos"]!!.size)
                assertEquals(1, s.escolhas["jogo"]!!.size)
                assertEquals(1, s.escolhas["calma"]!!.size)
            }
        }
    }

    @Test fun treinarEmCasa() {
        val casa = banco.exercicios.filter { it.casa }
        assertEquals(20, casa.size)
        assertTrue(casa.none { it.bloco == "jogo" })
        assertEquals("handles", drillDoFundamento("drible"))
        assertEquals("mid_range", drillDoFundamento("arremesso"))
        assertEquals("layup", drillDoFundamento("bandeja"))
        assertEquals(null, drillDoFundamento("passe"))
    }
}
