package com.basqueteac.app.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** Um mês da evolução do atleta. `presenca` é null quando não houve chamada no mês. */
data class MesEvolucao(val mes: YearMonth, val chamadas: Int, val presenca: Int?, val jogos: Int, val pontos: Int, val desafios: Int) {
    val rotulo: String get() = MESES[mes.monthValue - 1]
}

private val MESES = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

/** Os últimos `n` meses, do mais antigo ao atual. */
fun ultimosMeses(n: Int = 6, hoje: LocalDate = LocalDate.now(ZONA)): List<YearMonth> =
    (n - 1 downTo 0).map { YearMonth.from(hoje).minusMonths(it.toLong()) }

/**
 * Junta por mês: presença nas chamadas (data "AAAA-MM-DD" → presentes), pontos dos jogos
 * e desafios feitos. `chave` é como o atleta aparece na chamada (uid ou "a:{id}").
 * Espelho de agruparPorMes em web/src/lib/evolucao.js.
 */
fun agruparPorMes(
    meses: List<YearMonth>,
    chave: String,
    chamadas: List<Pair<String, Set<String>>>,
    jogos: List<Pair<Instant, Int>>,
    desafios: List<Instant>,
): List<MesEvolucao> = meses.map { m ->
    val p = m.toString()
    val ch = chamadas.filter { it.first.startsWith(p) }
    val js = jogos.filter { YearMonth.from(it.first.atZone(ZONA)) == m }
    MesEvolucao(
        mes = m,
        chamadas = ch.size,
        presenca = if (ch.isEmpty()) null else ch.count { chave in it.second } * 100 / ch.size,
        jogos = js.size,
        pontos = js.sumOf { it.second },
        desafios = desafios.count { YearMonth.from(it.atZone(ZONA)) == m },
    )
}

/** Busca e agrupa os últimos `n` meses. Jogos e desafios só para quem tem conta (`uid`). */
suspend fun evolucaoMensal(chave: String, uid: String?, cats: List<String>, grupo: GroupData?, n: Int = 6): List<MesEvolucao> = coroutineScope {
    val meses = ultimosMeses(n)
    val chamadas = async {
        runCatching { GestaoRepository().chamadas(cats, meses.first().atDay(1)) }.getOrDefault(emptyList()).map { it.data to it.presentes }
    }
    val desafios = async {
        if (uid == null) emptyList() else runCatching {
            FirebaseFirestore.getInstance().collection("challenge_results").whereEqualTo("uid", uid).get().await()
                .documents.mapNotNull { it.getTimestamp("createdAt")?.toDate()?.toInstant() }
        }.getOrDefault(emptyList())
    }
    val jogos = if (uid == null || grupo == null) emptyList() else playerLog(grupo.finished, uid).map { it.date to (it.stats["points"] ?: 0) }
    agruparPorMes(meses, chave, chamadas.await(), jogos, desafios.await())
}
