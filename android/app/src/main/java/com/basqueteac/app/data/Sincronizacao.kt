package com.basqueteac.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task

/**
 * Gravações que ainda não chegaram ao servidor (ginásio sem internet).
 * O Firestore guarda no aparelho e envia quando a conexão volta; esperar o `await()`
 * deixava a tela travada. Quem grava chama `semEsperar()` e a faixa "Sincronizando"
 * (AvisoSincronizando) aparece enquanto houver pendências. Espelho de web/src/lib/sincronizar.js.
 */
object Sincronizacao {
    var pendentes by mutableIntStateOf(0)
        private set
    var erro by mutableStateOf<String?>(null)

    fun acompanhar(t: Task<*>) {
        pendentes++
        t.addOnCompleteListener {
            pendentes = (pendentes - 1).coerceAtLeast(0)
            if (!it.isSuccessful) erro = "Uma alteração não foi salva. Confira se você tem permissão e tente de novo."
        }
    }
}

/** Grava sem esperar o servidor (vale offline); a pendência aparece na faixa "Sincronizando". */
fun Task<*>.semEsperar() = Sincronizacao.acompanhar(this)
