package com.basqueteac.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ComoChegarTest {
    @Test
    fun completaComACidadeQuandoOLocalEVago() {
        assertEquals("Ginásio Municipal, Antônio Carlos - SC", enderecoCompleto("Ginásio Municipal"))
        assertEquals("Rua Dr. Daniel Rech, Antônio Carlos", enderecoCompleto("Rua Dr. Daniel Rech, Antônio Carlos"))
        assertEquals("Ginásio do Sesc, Biguaçu - SC", enderecoCompleto("Ginásio do Sesc, Biguaçu - SC"))
        assertEquals("", enderecoCompleto("A definir"))
        assertEquals("", enderecoCompleto("  "))
    }
}
