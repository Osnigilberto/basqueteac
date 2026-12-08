package com.basqueteac.app

import com.basqueteac.app.data.agruparPorMes
import com.basqueteac.app.data.ultimosMeses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class EvolucaoTest {
    private fun dia(s: String) = LocalDate.parse(s).atTime(12, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant()

    @Test
    fun seisMesesAteOAtual() {
        val m = ultimosMeses(6, LocalDate.parse("2026-12-08"))
        assertEquals(YearMonth.of(2026, 7), m.first())
        assertEquals(YearMonth.of(2026, 12), m.last())
        assertEquals(6, m.size)
    }

    @Test
    fun agrupaPresencaPontosEDesafios() {
        val meses = ultimosMeses(3, LocalDate.parse("2026-12-08"))
        val r = agruparPorMes(
            meses, "u",
            chamadas = listOf("2026-11-03" to setOf("u"), "2026-11-10" to setOf("x"), "2026-12-01" to setOf("u", "x")),
            jogos = listOf(dia("2026-11-20") to 12, dia("2026-11-27") to 8, dia("2026-12-02") to 5),
            desafios = listOf(dia("2026-10-15"), dia("2026-12-05"), dia("2026-12-06")),
        )
        assertNull(r[0].presenca) // outubro sem chamada
        assertEquals(1, r[0].desafios)
        assertEquals(50, r[1].presenca)
        assertEquals(20, r[1].pontos)
        assertEquals(2, r[1].jogos)
        assertEquals(100, r[2].presenca)
        assertEquals(2, r[2].desafios)
        assertEquals("dez", r[2].rotulo)
    }
}
