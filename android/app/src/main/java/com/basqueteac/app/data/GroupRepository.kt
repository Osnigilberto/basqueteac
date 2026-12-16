package com.basqueteac.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

// Jogos, estatísticas e treinos do grupo — as mesmas coleções e cálculos do
// /app do web (web/src/lib/gameStats.js e trainingStore.js).

val STAT_KEYS = listOf("points", "rebounds", "assists", "blocks", "steals")

val STAT_LABELS = mapOf(
    "points" to "Pontos",
    "rebounds" to "Rebotes",
    "assists" to "Assistências",
    "blocks" to "Tocos",
    "steals" to "Roubos",
)

data class Team(val name: String, val score: Int, val players: Int)

data class PlayerLine(val uid: String, val team: String, val stats: Map<String, Int>) {
    val total get() = STAT_KEYS.sumOf { stats[it] ?: 0 }
}

data class Game(
    val id: String,
    val date: Instant,
    val status: String,
    val location: String,
    val teamA: Team,
    val teamB: Team,
    val players: List<PlayerLine> = emptyList(),
    val modalidade: Modalidade? = null,
) {
    val isLive get() = status == "live"

    /** Agendado para um dia que já passou (ninguém fechou o jogo). */
    val atrasado get() = status == "scheduled" && date.atZone(ZONA).toLocalDate().isBefore(LocalDate.now(ZONA))
    val month: YearMonth get() = YearMonth.from(date.atZone(ZONA))
}

data class Profile(val name: String, val nickname: String, val photoURL: String, val birthDate: String? = null) {
    val displayName get() = nickname.ifBlank { name.ifBlank { "Jogador" } }
}

/** Um jogo do ponto de vista de um jogador. */
data class GameLogEntry(
    val gameId: String,
    val date: Instant,
    val ownTeam: String,
    val oppTeam: String,
    val ownScore: Int,
    val oppScore: Int,
    val stats: Map<String, Int>,
    val isMvp: Boolean,
) {
    val won get() = ownScore > oppScore
    val tied get() = ownScore == oppScore
}

data class Averages(val games: Int, val perGame: Map<String, Double>, val wins: Int, val mvps: Int)

data class RankEntry(val uid: String, val name: String, val photoURL: String, val value: Int, val rank: Int)

data class GroupData(
    val finished: List<Game>,
    val upcoming: List<Game>,
    val profiles: Map<String, Profile>,
)

val ZONA: ZoneId = ZoneId.of("America/Sao_Paulo")

class GroupRepository {

    private val db get() = FirebaseFirestore.getInstance()

    /** Jogos finalizados com as stats, jogos ao vivo/agendados e perfis. */
    suspend fun load(): GroupData = coroutineScope {
        val gamesQ = async { db.collection("games").get().await() }
        val statsQ = async { db.collectionGroup("stats").get().await() }
        val usersQ = async { db.collection("users").get().await() }

        val all = gamesQ.await().documents.mapNotNull { it.toGame() }
        val linesByGame = statsQ.await().documents
            .filter { it.reference.parent.parent?.parent?.id == "games" }
            .mapNotNull { d ->
                val uid = d.getString("uid") ?: return@mapNotNull null
                val gameId = d.reference.parent.parent?.id ?: return@mapNotNull null
                gameId to PlayerLine(
                    uid = uid,
                    team = d.getString("team") ?: "A",
                    stats = (STAT_KEYS + "threePointers").associateWith { k -> (d.getLong(k) ?: 0L).toInt() },
                )
            }
            .groupBy({ it.first }, { it.second })

        val profiles = usersQ.await().documents.associate { d ->
            d.id to Profile(
                name = d.getString("name").orEmpty(),
                nickname = d.getString("nickname").orEmpty(),
                photoURL = d.getString("photoURL").orEmpty(),
            )
        }

        GroupData(
            finished = all.filter { it.status == "finished" }
                .map { it.copy(players = linesByGame[it.id].orEmpty()) }
                .sortedByDescending { it.date },
            upcoming = all.filter { it.status == "live" || it.status == "scheduled" }
                .sortedWith(compareBy<Game> { !it.isLive }.thenBy { it.date }),
            profiles = profiles,
        )
    }

    /** Dias (AAAA-MM-DD) em que a pessoa treinou com a câmera. */
    suspend fun trainingDays(uid: String): List<LocalDate> =
        db.collection("training_sessions").whereEqualTo("uid", uid).get().await().documents
            .mapNotNull { it.getTimestamp("createdAt")?.toDate()?.toInstant()?.atZone(ZONA)?.toLocalDate() }
            .distinct()

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toGame(): Game? {
        val date = getTimestamp("date") ?: return null
        fun team(key: String): Team {
            val m = get(key) as? Map<String, Any?> ?: emptyMap()
            return Team(
                name = m["name"] as? String ?: if (key == "teamA") "Time A" else "Time B",
                score = (m["score"] as? Number)?.toInt() ?: 0,
                players = (m["players"] as? List<*>)?.size ?: 0,
            )
        }
        return Game(
            id = id,
            date = date.toInstant(),
            status = getString("status") ?: "scheduled",
            location = getString("location").orEmpty(),
            teamA = team("teamA"),
            teamB = team("teamB"),
            modalidade = Modalidade.de(getString("modalidade")),
        )
    }
}

private fun Timestamp.toInstant(): Instant = toDate().toInstant()

// ---- cálculos (iguais aos do web) ----

/** MVP do jogo: quem teve a maior soma de stats. */
fun mvpUids(players: List<PlayerLine>): Set<String> {
    val max = players.maxOfOrNull { it.total } ?: return emptySet()
    if (max == 0) return emptySet()
    return players.filter { it.total == max }.map { it.uid }.toSet()
}

/** Histórico do jogador, do mais recente ao mais antigo. */
fun playerLog(games: List<Game>, uid: String): List<GameLogEntry> = games.mapNotNull { g ->
    val me = g.players.firstOrNull { it.uid == uid } ?: return@mapNotNull null
    val own = if (me.team == "A") g.teamA else g.teamB
    val opp = if (me.team == "A") g.teamB else g.teamA
    GameLogEntry(g.id, g.date, own.name, opp.name, own.score, opp.score, me.stats, uid in mvpUids(g.players))
}

fun averages(log: List<GameLogEntry>): Averages? {
    if (log.isEmpty()) return null
    return Averages(
        games = log.size,
        perGame = STAT_KEYS.associateWith { k -> log.sumOf { it.stats[k] ?: 0 }.toDouble() / log.size },
        wins = log.count { it.won },
        mvps = log.count { it.isMvp },
    )
}

/** Ranking denso por stat (empate divide a posição: 1, 2, 2, 3). */
fun rankings(games: List<Game>, profiles: Map<String, Profile>, limit: Int? = null): Map<String, List<RankEntry>> {
    val totals = mutableMapOf<String, MutableMap<String, Int>>()
    games.forEach { g ->
        g.players.forEach { p ->
            val t = totals.getOrPut(p.uid) { STAT_KEYS.associateWith { 0 }.toMutableMap() }
            STAT_KEYS.forEach { k -> t[k] = t.getValue(k) + (p.stats[k] ?: 0) }
        }
    }
    return STAT_KEYS.associateWith { k ->
        val sorted = totals.map { (uid, t) -> uid to t.getValue(k) }.filter { it.second > 0 }.sortedByDescending { it.second }
        val ranked = mutableListOf<RankEntry>()
        sorted.forEachIndexed { i, (uid, v) ->
            val rank = when {
                i == 0 -> 1
                sorted[i - 1].second == v -> ranked[i - 1].rank
                else -> i + 1 // empate divide a posição e a próxima pula (1º, 2º, 2º, 4º)
            }
            val p = profiles[uid]
            ranked += RankEntry(uid, p?.displayName ?: "Jogador", p?.photoURL.orEmpty(), v, rank)
        }
        if (limit != null) ranked.take(limit) else ranked
    }
}

/** Quem foi MVP mais vezes: (nomes, vezes). */
fun periodMvp(games: List<Game>, profiles: Map<String, Profile>): Pair<List<String>, Int>? {
    val count = mutableMapOf<String, Int>()
    games.forEach { g -> mvpUids(g.players).forEach { count[it] = (count[it] ?: 0) + 1 } }
    val max = count.values.maxOrNull() ?: return null
    return count.filter { it.value == max }.keys.map { profiles[it]?.displayName ?: "Jogador" } to max
}

/** Mês do ranking do Início: o atual se teve jogo; senão o do jogo mais recente. */
fun latestActiveMonth(games: List<Game>, hoje: YearMonth = YearMonth.now(ZONA)): Pair<YearMonth, Boolean> {
    if (games.isEmpty() || games.any { it.month == hoje }) return hoje to true
    return games.maxBy { it.date }.month to false
}

/** Dias seguidos de treino terminando hoje (ou ontem, para não quebrar antes do treino do dia). */
fun trainingStreak(days: List<LocalDate>, hoje: LocalDate = LocalDate.now(ZONA)): Int {
    val set = days.toSet()
    var cursor = if (hoje in set) hoje else hoje.minusDays(1)
    var streak = 0
    while (cursor in set) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}
