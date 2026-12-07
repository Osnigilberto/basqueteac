package com.basqueteac.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TorneioTest {

    private fun eqs(n: Int) = (1..n).map { EquipeTorneio("e$it", "Equipe $it", emptyList()) }

    private fun torneio(formato: FormatoTorneio, equipes: List<EquipeTorneio>, partidas: List<Partida>, mod: Modalidade = Modalidade.TRES, classificam: Int = 2, extras: Int = 0) =
        Torneio("t", "T", mod, mod.regras, formato, equipes.mapNotNull { it.grupo }.distinct().size.coerceAtLeast(1), classificam, extras, 1, true, 4, "", null, equipes, partidas, "u")

    @Test fun todosContraTodos() {
        for (n in 2..9) {
            val r = rodadasTodosContraTodos(n)
            val pares = r.flatten().map { setOf(it.first, it.second) }
            assertEquals(n * (n - 1) / 2, pares.size)
            assertEquals(pares.size, pares.toSet().size)
            r.forEach { rod -> val usados = rod.flatMap { listOf(it.first, it.second) }; assertEquals(usados.size, usados.toSet().size) }
        }
        assertEquals(2 * 6, rodadasTodosContraTodos(4, 2).flatten().size)
    }

    @Test fun chaveComFolgas() {
        val p = gerarChave((1..6).map { "eq:e$it" }, terceiro = true)
        val r1 = p.filter { it.rodada == 1 }
        assertEquals(4, r1.size)
        assertEquals(2, r1.count { it.fonteB == "bye" })
        // cabeças 1 e 2 folgam
        assertTrue(r1.any { it.fonteA == "eq:e1" && it.fonteB == "bye" })
        assertTrue(r1.any { it.fonteA == "eq:e2" && it.fonteB == "bye" })
        assertEquals(1, p.count { it.fase == "terceiro" })
        assertEquals(listOf(1, 4, 2, 3), ordemDeChave(4))
    }

    @Test fun gruposMataMataCompleto() {
        val equipes = distribuirEmGrupos(eqs(8), 2)
        assertEquals(listOf("A", "B", "B", "A", "A", "B", "B", "A"), equipes.map { it.grupo })
        var partidas = gerarPartidas(FormatoTorneio.GRUPOS, equipes, 2, 0, 1, true)
        assertEquals(12 + 2 + 1 + 1, partidas.size)
        // resultado: equipe de número menor sempre vence 21 x 10
        partidas = partidas.map { p ->
            if (p.fase != "grupos") p else {
                val a = p.fonteA.removePrefix("eq:e").toInt(); val b = p.fonteB.removePrefix("eq:e").toInt()
                if (a < b) p.copy(placarA = 21, placarB = 10) else p.copy(placarA = 10, placarB = 21)
            }
        }
        var t = torneio(FormatoTorneio.GRUPOS, equipes, partidas)
        var tab = TabelaTorneio(t, emptyMap())
        assertEquals(setOf("A", "B"), tab.gruposCompletos)
        assertEquals(listOf("e1", "e4", "e5", "e8"), tab.classificacao["A"]!!.map { it.equipe })
        // semi 1: 1º A x 2º B
        val semi1 = tab.situacoes["m1-1"]!!
        assertEquals("e1", semi1.equipeA); assertEquals("e3", semi1.equipeB)
        assertNull(tab.situacoes["m2-1"]!!.equipeA)
        // semis e final
        partidas = partidas.map { if (it.fase == "mata" && it.rodada == 1) it.copy(placarA = 15, placarB = 12) else it }
        t = t.copy(partidas = partidas)
        tab = TabelaTorneio(t, emptyMap())
        assertEquals("e1", tab.situacoes["m2-1"]!!.equipeA)
        assertEquals("e3", tab.situacoes["terceiro"]!!.equipeA)
        partidas = partidas.map { if (it.fase != "grupos" && it.rodada == 2) it.copy(placarA = 9, placarB = 11) else it }
        tab = TabelaTorneio(t.copy(partidas = partidas), emptyMap())
        assertEquals(tab.situacoes["m2-1"]!!.equipeB, tab.podio[0])
        assertEquals(3, tab.podio.filterNotNull().size)
    }

    @Test fun confrontoDiretoDesempata() {
        val e = eqs(3).map { it.copy(grupo = "A") }
        // triângulo 1>2, 2>3, 3>1 — todos 1 vitória; com 5x5 decide saldo entre eles
        val ps = listOf(
            Partida("a", "grupos", "A", 1, 0, "eq:e1", "eq:e2", placarA = 50, placarB = 40),
            Partida("b", "grupos", "A", 2, 0, "eq:e2", "eq:e3", placarA = 50, placarB = 49),
            Partida("c", "grupos", "A", 3, 0, "eq:e3", "eq:e1", placarA = 60, placarB = 58),
        )
        val tab = TabelaTorneio(torneio(FormatoTorneio.PONTOS, e, ps, Modalidade.CINCO), emptyMap())
        assertEquals(listOf("e1", "e3", "e2"), tab.classificacao["A"]!!.map { it.equipe })
    }

    @Test fun melhoresTerceiros() {
        val equipes = distribuirEmGrupos(eqs(9), 3)
        val partidas = gerarPartidas(FormatoTorneio.GRUPOS, equipes, 2, 2, 1, false)
        val r1 = partidas.filter { it.fase == "mata" && it.rodada == 1 }
        assertEquals(4, r1.size) // 8 vagas: 6 + 2 melhores 3ºs
        assertTrue(r1.any { it.fonteB.startsWith("melhor:3:") })
    }
}
