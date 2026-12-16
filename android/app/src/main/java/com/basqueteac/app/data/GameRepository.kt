package com.basqueteac.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.util.Date
import kotlin.random.Random

// Jogo ao vivo: as mesmas coleções e operações do web
// (web/src/app/(app)/app/game/[id]/page.jsx e lib/gameActions.js).

/** Linha de um jogador no jogo ao vivo (games/{id}/stats/{uid}). */
data class LiveLine(
    val uid: String,
    val team: String,
    val points: Int,
    val rebounds: Int,
    val assists: Int,
    val blocks: Int,
    val steals: Int,
    val threePointers: Int,
    val switchedTeams: Boolean,
    val fouls: Int = 0,
) {
    fun get(field: String) = when (field) {
        "points" -> points
        "rebounds" -> rebounds
        "assists" -> assists
        "blocks" -> blocks
        "steals" -> steals
        "fouls" -> fouls
        else -> 0
    }
    val total get() = points + rebounds + assists + blocks + steals
}

data class LiveTeam(val name: String, val score: Int, val players: List<String>, val fouls: Int = 0, val timeouts: Int = 0)

data class LiveGame(
    val id: String,
    val date: Instant,
    val status: String,
    val location: String,
    val gameType: String,
    val targetScore: Int?,
    val createdBy: String,
    val roster: List<String>,
    val teamA: LiveTeam,
    val teamB: LiveTeam,
    val modalidade: Modalidade? = null,
    val regrasSalvas: RegrasJogo? = null,
    /** Período atual (1..periodos; acima disso é prorrogação). */
    val periodo: Int = 1,
    /** Placar no início da prorrogação por pontos (3x3). */
    val baseProrrogacao: Pair<Int, Int>? = null,
    /** Nome do torneio, quando o jogo é de um. */
    val torneio: String? = null,
    /** Rua, número, bairro (opcional): o "Como chegar" usa no mapa. */
    val endereco: String = "",
    /** Pin marcado no mapa (o mais exato para o "Como chegar"). */
    val localGeo: PontoMapa? = null,
) {
    /** Regras do jogo (jogos antigos: só o alvo de pontos). */
    val regras: RegrasJogo get() = regrasSalvas ?: modalidade?.regras ?: RegrasJogo(pontosVitoria = targetScore, posse = 24)
    val emProrrogacao get() = periodo > regras.periodos
    val isLive get() = status == "live"
    val isScheduled get() = status == "scheduled"
    val isFinished get() = status == "finished"
    val needsTeamSetup get() = gameType == "teams" && teamA.players.isEmpty() && teamB.players.isEmpty()
    fun team(t: String) = if (t == "A") teamA else teamB
}

/** Ações marcadas neste aparelho, para "Desfazer". */
sealed interface Acao {
    val uid: String
    data class Pontos(override val uid: String, val team: String, val value: Int) : Acao
    data class TiraTres(override val uid: String, val team: String) : Acao
    data class Stat(override val uid: String, val field: String, val value: Int) : Acao
    data class Falta(override val uid: String, val team: String, val value: Int) : Acao
}

val ROTULO_STAT = mapOf("rebounds" to "REB", "assists" to "AST", "blocks" to "BLO", "steals" to "ROU", "fouls" to "FAL")

fun Acao.inversa(): Acao = when (this) {
    is Acao.Pontos -> if (value == 3) Acao.TiraTres(uid, team) else copy(value = -value)
    is Acao.TiraTres -> Acao.Pontos(uid, team, 3)
    is Acao.Stat -> copy(value = -value)
    is Acao.Falta -> copy(value = -value)
}

fun Acao.descricao(): String {
    fun sinal(v: Int) = if (v > 0) "+$v" else "−${-v}"
    return when (this) {
        is Acao.TiraTres -> "−3"
        is Acao.Pontos -> sinal(value)
        is Acao.Stat -> "${sinal(value)} ${ROTULO_STAT[field] ?: field}"
        is Acao.Falta -> "${sinal(value)} falta"
    }
}

const val LIMITE_DESFAZER = 20

/**
 * Sorteia os times (mesma quantidade ±1). Com notas (PPG) usa "snake draft":
 * A, B, B, A, A... alternando os melhores; sem notas é só aleatório.
 */
fun sortearTimes(uids: List<String>, notas: Map<String, Double> = emptyMap(), random: Random = Random.Default): Pair<List<String>, List<String>> {
    val pool = uids.shuffled(random).toMutableList()
    val comNotas = pool.any { (notas[it] ?: 0.0) > 0 }
    if (comNotas) pool.sortByDescending { notas[it] ?: 0.0 } // estável: empates ficam embaralhados
    val (primeiro, segundo) = if (random.nextDouble() < 0.5) "A" to "B" else "B" to "A"
    val a = mutableListOf<String>()
    val b = mutableListOf<String>()
    pool.forEachIndexed { i, uid ->
        val pick = if (comNotas) (if (i % 4 == 0 || i % 4 == 3) primeiro else segundo) else (if (i % 2 == 0) primeiro else segundo)
        if (pick == "A") a += uid else b += uid
    }
    return a to b
}

class GameRepository {

    private val db get() = FirebaseFirestore.getInstance()
    private fun gameRef(id: String) = db.document("games/$id")
    private fun statRef(id: String, uid: String) = db.document("games/$id/stats/$uid")

    @Suppress("UNCHECKED_CAST")
    fun observarJogo(id: String): Flow<LiveGame?> = callbackFlow {
        val reg = gameRef(id).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            if (!snap.exists()) {
                trySend(null)
                return@addSnapshotListener
            }
            fun team(key: String): LiveTeam {
                val m = snap.get(key) as? Map<String, Any?> ?: emptyMap()
                return LiveTeam(
                    name = m["name"] as? String ?: if (key == "teamA") "Time A" else "Time B",
                    score = (m["score"] as? Number)?.toInt() ?: 0,
                    players = (m["players"] as? List<String>).orEmpty(),
                    fouls = (m["fouls"] as? Number)?.toInt() ?: 0,
                    timeouts = (m["timeouts"] as? Number)?.toInt() ?: 0,
                )
            }
            val base = snap.get("baseProrrogacao") as? Map<String, Any?>
            trySend(
                LiveGame(
                    id = snap.id,
                    date = (snap.getTimestamp("date") ?: Timestamp.now()).toDate().toInstant(),
                    status = snap.getString("status") ?: "scheduled",
                    location = snap.getString("location").orEmpty(),
                    gameType = snap.getString("gameType") ?: "teams",
                    targetScore = snap.getLong("targetScore")?.toInt(),
                    createdBy = snap.getString("createdBy").orEmpty(),
                    roster = (snap.get("roster") as? List<String>).orEmpty(),
                    teamA = team("teamA"),
                    teamB = team("teamB"),
                    modalidade = Modalidade.de(snap.getString("modalidade")),
                    regrasSalvas = RegrasJogo.deMapa(snap.get("regras") as? Map<*, *>),
                    periodo = snap.getLong("periodo")?.toInt() ?: 1,
                    torneio = (snap.get("torneio") as? Map<*, *>)?.get("nome") as? String,
                    endereco = snap.getString("endereco").orEmpty(),
                    localGeo = PontoMapa.de(snap.get("localGeo"), snap.getString("endereco")),
                    baseProrrogacao = base?.let { ((it["A"] as? Number)?.toInt() ?: 0) to ((it["B"] as? Number)?.toInt() ?: 0) },
                ),
            )
        }
        awaitClose { reg.remove() }
    }

    fun observarLinhas(id: String): Flow<List<LiveLine>> = callbackFlow {
        val reg = db.collection("games/$id/stats").addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            trySend(
                snap.documents.map { d ->
                    fun n(k: String) = (d.getLong(k) ?: 0L).toInt()
                    LiveLine(
                        uid = d.getString("uid") ?: d.id,
                        team = d.getString("team") ?: "A",
                        points = n("points"),
                        rebounds = n("rebounds"),
                        assists = n("assists"),
                        blocks = n("blocks"),
                        steals = n("steals"),
                        threePointers = n("threePointers"),
                        switchedTeams = d.getBoolean("switchedTeams") == true,
                        fouls = n("fouls"),
                    )
                },
            )
        }
        awaitClose { reg.remove() }
    }

    /** Marca pontos: placar do time e total do jogador juntos (cesta de 3 também conta à parte). */
    suspend fun pontos(id: String, uid: String, team: String, value: Int) {
        val b = db.batch()
        b.update(gameRef(id), mapOf("team$team.score" to FieldValue.increment(value.toLong()), "updatedAt" to FieldValue.serverTimestamp()))
        val st = mutableMapOf<String, Any>("points" to FieldValue.increment(value.toLong()))
        if (value == 3) st["threePointers"] = FieldValue.increment(1)
        b.update(statRef(id, uid), st)
        b.commit().semEsperar()
    }

    /** Desfaz uma cesta de 3: placar e contador de cestas de 3 juntos. */
    suspend fun tiraTres(id: String, uid: String, team: String) {
        val b = db.batch()
        b.update(gameRef(id), mapOf("team$team.score" to FieldValue.increment(-3), "updatedAt" to FieldValue.serverTimestamp()))
        b.update(statRef(id, uid), mapOf("points" to FieldValue.increment(-3), "threePointers" to FieldValue.increment(-1)))
        b.commit().semEsperar()
    }

    suspend fun stat(id: String, uid: String, field: String, value: Int) {
        statRef(id, uid).update(field, FieldValue.increment(value.toLong())).semEsperar()
    }

    /** Falta pessoal: conta para o jogador e para o time. */
    suspend fun falta(id: String, uid: String, team: String, value: Int) {
        val b = db.batch()
        b.update(gameRef(id), mapOf("team$team.fouls" to FieldValue.increment(value.toLong()), "updatedAt" to FieldValue.serverTimestamp()))
        b.update(statRef(id, uid), mapOf("fouls" to FieldValue.increment(value.toLong())))
        b.commit().semEsperar()
    }

    suspend fun aplicar(id: String, a: Acao) = when (a) {
        is Acao.Pontos -> pontos(id, a.uid, a.team, a.value)
        is Acao.TiraTres -> tiraTres(id, a.uid, a.team)
        is Acao.Stat -> stat(id, a.uid, a.field, a.value)
        is Acao.Falta -> falta(id, a.uid, a.team, a.value)
    }

    /** Pedido de tempo (+1) ou correção (−1). */
    suspend fun pedidoDeTempo(id: String, team: String, value: Int) =
        atualizar(id, mapOf("team$team.timeouts" to FieldValue.increment(value.toLong())))

    /**
     * Avança o período. Zera faltas coletivas quando a regra manda (5x5) e os
     * pedidos de tempo quando muda a fase. Na prorrogação por pontos guarda o placar de partida.
     */
    suspend fun mudarPeriodo(j: LiveGame, novo: Int) {
        val r = j.regras
        val campos = mutableMapOf<String, Any?>("periodo" to novo)
        if (r.faltasPorPeriodo && novo <= r.periodos) { campos["teamA.fouls"] = 0; campos["teamB.fouls"] = 0 }
        if (fasePedidos(novo, r) != fasePedidos(j.periodo, r)) { campos["teamA.timeouts"] = 0; campos["teamB.timeouts"] = 0 }
        if (novo > r.periodos && r.pontosProrrogacao != null) campos["baseProrrogacao"] = mapOf("A" to j.teamA.score, "B" to j.teamB.score)
        atualizar(j.id, campos)
    }

    private suspend fun atualizar(id: String, campos: Map<String, Any?>) {
        gameRef(id).update(campos + ("updatedAt" to FieldValue.serverTimestamp())).semEsperar()
    }

    suspend fun iniciar(id: String) = atualizar(id, mapOf("status" to "live"))
    suspend fun encerrar(id: String) = atualizar(id, mapOf("status" to "finished"))
    suspend fun alvo(id: String, valor: Int?, temRegras: Boolean = false) =
        atualizar(id, mapOf("targetScore" to valor) + if (temRegras) mapOf("regras.pontosVitoria" to valor) else emptyMap())
    suspend fun nomes(id: String, a: String, b: String) = atualizar(id, mapOf("teamA.name" to a, "teamB.name" to b))

    /** Troca o jogador de time. Os pontos já marcados ficam no placar do time antigo. */
    suspend fun trocarDeTime(id: String, uid: String, de: String) {
        val para = if (de == "A") "B" else "A"
        val b = db.batch()
        b.update(
            gameRef(id),
            mapOf(
                "team$de.players" to FieldValue.arrayRemove(uid),
                "team$para.players" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        b.update(statRef(id, uid), mapOf("team" to para, "switchedTeams" to true))
        b.commit().semEsperar()
    }

    suspend fun confirmarTimes(id: String, a: List<String>, b: List<String>) {
        val batch = db.batch()
        batch.update(gameRef(id), mapOf("teamA.players" to a, "teamB.players" to b, "updatedAt" to FieldValue.serverTimestamp()))
        (a.map { it to "A" } + b.map { it to "B" }).forEach { (uid, t) -> batch.set(statRef(id, uid), linhaVazia(uid, t)) }
        batch.commit().semEsperar()
    }

    /** Exclui um jogo que ainda não começou (as regras só deixam quem criou). */
    suspend fun excluir(id: String, uids: List<String>) {
        val b = db.batch()
        uids.forEach { b.delete(statRef(id, it)) }
        b.delete(gameRef(id))
        b.commit().await()
    }

    /** Locais usados nos últimos jogos (sugestões na criação). */
    /** Locais já usados (nome to endereço), o mais recente primeiro. */
    suspend fun locaisRecentes(): List<Pair<String, PontoMapa?>> {
        val vistos = LinkedHashMap<String, PontoMapa?>()
        db.collection("games").orderBy("date", Query.Direction.DESCENDING).limit(20).get().await().documents.forEach { d ->
            val nome = d.getString("location")?.takeIf { it.isNotBlank() } ?: return@forEach
            val p = PontoMapa.de(d.get("localGeo"), d.getString("endereco"))
            if (nome !in vistos || (vistos[nome] == null && p != null)) vistos[nome] = p
        }
        return vistos.toList()
    }

    /** Cria o jogo e devolve o id. 1×1 já nasce com as duas linhas de stats. */
    suspend fun criar(
        uid: String,
        data: Instant,
        local: String,
        ponto: PontoMapa? = null,
        alvo: Int?,
        modalidade: Modalidade,
        regras: RegrasJogo,
        umContraUm: Pair<Pair<String, String>, Pair<String, String>>?,
        nomeA: String,
        nomeB: String,
        roster: List<String>,
    ): String {
        val ref = db.collection("games").document()
        val base = mapOf(
            "date" to Timestamp(Date.from(data)),
            "location" to local,
            "endereco" to ponto?.endereco.orEmpty(),
            "localGeo" to ponto?.paraMapa(),
            "status" to "scheduled",
            "targetScore" to alvo,
            "modalidade" to modalidade.id,
            "regras" to regras.paraMapa(),
            "periodo" to 1,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val b = db.batch()
        if (umContraUm != null) {
            val (p1, p2) = umContraUm // (uid, nome)
            b.set(
                ref,
                base + mapOf(
                    "gameType" to "1v1",
                    "teamA" to mapOf("name" to p1.second, "score" to 0, "players" to listOf(p1.first)),
                    "teamB" to mapOf("name" to p2.second, "score" to 0, "players" to listOf(p2.first)),
                ),
            )
            b.set(statRef(ref.id, p1.first), linhaVazia(p1.first, "A"))
            b.set(statRef(ref.id, p2.first), linhaVazia(p2.first, "B"))
        } else {
            b.set(
                ref,
                base + mapOf(
                    "gameType" to "teams",
                    "roster" to roster,
                    "teamA" to mapOf("name" to nomeA, "score" to 0, "players" to emptyList<String>()),
                    "teamB" to mapOf("name" to nomeB, "score" to 0, "players" to emptyList<String>()),
                ),
            )
        }
        b.commit().semEsperar()
        return ref.id
    }

    private fun linhaVazia(uid: String, team: String) = mapOf(
        "uid" to uid, "team" to team,
        "points" to 0, "rebounds" to 0, "assists" to 0, "blocks" to 0, "steals" to 0, "threePointers" to 0, "fouls" to 0,
    )
}

/** Perfis (users/{uid}) de uma lista de jogadores. */
suspend fun perfisDe(uids: Collection<String>): Map<String, Profile> {
    val db = FirebaseFirestore.getInstance()
    return kotlinx.coroutines.coroutineScope {
        val escopo = this
        uids.distinct().map { uid ->
            escopo.async {
                uid to runCatching { db.document("users/$uid").get().await() }.getOrNull().let { d ->
                    Profile(
                        name = d?.getString("name").orEmpty(),
                        nickname = d?.getString("nickname").orEmpty(),
                        photoURL = d?.getString("photoURL").orEmpty(),
                        birthDate = d?.getString("birthDate")?.ifBlank { null },
                    )
                }
            }
        }.map { it.await() }.toMap()
    }
}

/** MVP do jogo ao vivo: maior soma de stats (empates dividem). */
fun mvpAoVivo(linhas: List<LiveLine>): Pair<Set<String>, Int>? {
    val max = linhas.maxOfOrNull { it.total } ?: return null
    if (max == 0) return null
    return linhas.filter { it.total == max }.map { it.uid }.toSet() to max
}
