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
) {
    fun get(field: String) = when (field) {
        "points" -> points
        "rebounds" -> rebounds
        "assists" -> assists
        "blocks" -> blocks
        "steals" -> steals
        else -> 0
    }
    val total get() = points + rebounds + assists + blocks + steals
}

data class LiveTeam(val name: String, val score: Int, val players: List<String>)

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
) {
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
}

val ROTULO_STAT = mapOf("rebounds" to "REB", "assists" to "AST", "blocks" to "BLO", "steals" to "ROU")

fun Acao.inversa(): Acao = when (this) {
    is Acao.Pontos -> if (value == 3) Acao.TiraTres(uid, team) else copy(value = -value)
    is Acao.TiraTres -> Acao.Pontos(uid, team, 3)
    is Acao.Stat -> copy(value = -value)
}

fun Acao.descricao(): String {
    fun sinal(v: Int) = if (v > 0) "+$v" else "−${-v}"
    return when (this) {
        is Acao.TiraTres -> "−3"
        is Acao.Pontos -> sinal(value)
        is Acao.Stat -> "${sinal(value)} ${ROTULO_STAT[field] ?: field}"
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
                )
            }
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
        b.commit().await()
    }

    /** Desfaz uma cesta de 3: placar e contador de cestas de 3 juntos. */
    suspend fun tiraTres(id: String, uid: String, team: String) {
        val b = db.batch()
        b.update(gameRef(id), mapOf("team$team.score" to FieldValue.increment(-3), "updatedAt" to FieldValue.serverTimestamp()))
        b.update(statRef(id, uid), mapOf("points" to FieldValue.increment(-3), "threePointers" to FieldValue.increment(-1)))
        b.commit().await()
    }

    suspend fun stat(id: String, uid: String, field: String, value: Int) {
        statRef(id, uid).update(field, FieldValue.increment(value.toLong())).await()
    }

    suspend fun aplicar(id: String, a: Acao) = when (a) {
        is Acao.Pontos -> pontos(id, a.uid, a.team, a.value)
        is Acao.TiraTres -> tiraTres(id, a.uid, a.team)
        is Acao.Stat -> stat(id, a.uid, a.field, a.value)
    }

    private suspend fun atualizar(id: String, campos: Map<String, Any?>) {
        gameRef(id).update(campos + ("updatedAt" to FieldValue.serverTimestamp())).await()
    }

    suspend fun iniciar(id: String) = atualizar(id, mapOf("status" to "live"))
    suspend fun encerrar(id: String) = atualizar(id, mapOf("status" to "finished"))
    suspend fun alvo(id: String, valor: Int?) = atualizar(id, mapOf("targetScore" to valor))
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
        b.commit().await()
    }

    suspend fun confirmarTimes(id: String, a: List<String>, b: List<String>) {
        val batch = db.batch()
        batch.update(gameRef(id), mapOf("teamA.players" to a, "teamB.players" to b, "updatedAt" to FieldValue.serverTimestamp()))
        (a.map { it to "A" } + b.map { it to "B" }).forEach { (uid, t) -> batch.set(statRef(id, uid), linhaVazia(uid, t)) }
        batch.commit().await()
    }

    /** Exclui um jogo que ainda não começou (as regras só deixam quem criou). */
    suspend fun excluir(id: String, uids: List<String>) {
        val b = db.batch()
        uids.forEach { b.delete(statRef(id, it)) }
        b.delete(gameRef(id))
        b.commit().await()
    }

    /** Locais usados nos últimos jogos (sugestões na criação). */
    suspend fun locaisRecentes(): List<String> =
        db.collection("games").orderBy("date", Query.Direction.DESCENDING).limit(20).get().await()
            .documents.mapNotNull { it.getString("location")?.takeIf { l -> l.isNotBlank() } }

    /** Cria o jogo e devolve o id. 1×1 já nasce com as duas linhas de stats. */
    suspend fun criar(
        uid: String,
        data: Instant,
        local: String,
        alvo: Int?,
        umContraUm: Pair<Pair<String, String>, Pair<String, String>>?,
        nomeA: String,
        nomeB: String,
        roster: List<String>,
    ): String {
        val ref = db.collection("games").document()
        val base = mapOf(
            "date" to Timestamp(Date.from(data)),
            "location" to local,
            "status" to "scheduled",
            "targetScore" to alvo,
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
        b.commit().await()
        return ref.id
    }

    private fun linhaVazia(uid: String, team: String) = mapOf(
        "uid" to uid, "team" to team,
        "points" to 0, "rebounds" to 0, "assists" to 0, "blocks" to 0, "steals" to 0, "threePointers" to 0,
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
