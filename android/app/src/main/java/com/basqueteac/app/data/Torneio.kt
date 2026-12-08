package com.basqueteac.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.util.Date

// ============================================================================
// Torneios: organizations/{orgId}/tournaments/{id} (leitura pública, gestão
// pela comissão). O documento guarda só a estrutura: equipes, regras e as
// partidas com a "fonte" de cada lado. Classificação, chave e quem avança são
// calculados a partir dos resultados (jogo ao vivo ligado ou placar lançado),
// do mesmo jeito no app e no site (web/src/lib/torneio.js).
//
// Fonte de um lado da partida:
//   eq:{equipeId}   equipe fixa (grupos, pontos corridos, 1ª rodada do mata-mata)
//   pos:{G}{n}      n-º colocado do grupo G (ex.: pos:A1)
//   melhor:{n}:{k}  k-º melhor entre os n-ºs colocados dos grupos (ex.: melhores 3ºs)
//   venc:{id}       vencedor da partida id
//   perd:{id}       perdedor da partida id (disputa de 3º lugar)
//   bye             folga: o outro lado avança direto
// ============================================================================

enum class FormatoTorneio(val id: String, val titulo: String, val resumo: String) {
    GRUPOS("grupos", "Grupos + mata-mata", "Fase de grupos e os melhores vão para a chave final"),
    MATA("mata", "Só mata-mata", "Chave eliminatória direta; perdeu, está fora"),
    PONTOS("pontos", "Pontos corridos", "Todos contra todos; campeão é quem somar mais vitórias");

    companion object {
        fun de(id: String?) = entries.firstOrNull { it.id == id } ?: GRUPOS
    }
}

data class EquipeTorneio(val id: String, val nome: String, val jogadores: List<String>, val grupo: String? = null) {
    fun paraMapa() = mapOf("id" to id, "nome" to nome, "jogadores" to jogadores, "grupo" to grupo)
}

data class Partida(
    val id: String,
    /** grupos · mata · terceiro */
    val fase: String,
    val grupo: String? = null,
    /** Grupos: rodada. Mata-mata: 1 = primeira rodada da chave. */
    val rodada: Int,
    val ordem: Int = 0,
    val fonteA: String,
    val fonteB: String,
    val gameId: String? = null,
    /** Placar lançado à mão (sem jogo ao vivo). */
    val placarA: Int? = null,
    val placarB: Int? = null,
) {
    fun paraMapa() = mapOf(
        "id" to id, "fase" to fase, "grupo" to grupo, "rodada" to rodada, "ordem" to ordem,
        "fonteA" to fonteA, "fonteB" to fonteB, "gameId" to gameId, "placarA" to placarA, "placarB" to placarB,
    )
}

data class Torneio(
    val id: String,
    val nome: String,
    val modalidade: Modalidade,
    val regras: RegrasJogo,
    val formato: FormatoTorneio,
    val grupos: Int,
    /** Quantos de cada grupo vão para o mata-mata. */
    val classificam: Int,
    /** Vagas extras para os melhores da posição seguinte (ex.: 2 melhores 3ºs). */
    val extras: Int,
    /** Pontos corridos e grupos: 1 = turno único, 2 = ida e volta. */
    val turnos: Int,
    val terceiro: Boolean,
    val jogadoresPorEquipe: Int,
    val local: String,
    val data: Instant?,
    val equipes: List<EquipeTorneio>,
    val partidas: List<Partida>,
    val createdBy: String,
    val encerrado: Boolean = false,
    /** "15:00" se escolheram a hora (lembretes 3 h e 30 min antes); null = só o dia. */
    val hora: String? = null,
    /** Rua, número, bairro (opcional), para o "Como chegar". */
    val endereco: String = "",
    val localGeo: PontoMapa? = null,
) {
    fun equipe(id: String?) = equipes.firstOrNull { it.id == id }
    val nomesGrupos: List<String> get() = equipes.mapNotNull { it.grupo }.distinct().sorted()
    val temMataMata get() = formato != FormatoTorneio.PONTOS
}

/** Resultado de uma partida já com as equipes resolvidas. */
data class SituacaoPartida(
    val partida: Partida,
    val equipeA: String?,
    val equipeB: String?,
    /** Rótulo de quem ainda não está definido (ex.: "1º do Grupo A"). */
    val rotuloA: String,
    val rotuloB: String,
    val placarA: Int?,
    val placarB: Int?,
    val aoVivo: Boolean,
    val encerrada: Boolean,
    val vencedor: String?,
    val perdedor: String?,
    val folga: Boolean,
)

data class LinhaClassificacao(
    val equipe: String,
    val jogos: Int,
    val vitorias: Int,
    val derrotas: Int,
    val pontosPro: Int,
    val pontosContra: Int,
    /** Média de pontos com teto de 21 por jogo (critério do 3x3 FIBA). */
    val mediaFiba: Double,
) {
    val saldo get() = pontosPro - pontosContra
    /** Pontos de classificação FIBA 5x5: 2 por vitória, 1 por derrota. */
    val pontos get() = vitorias * 2 + derrotas
}

/** Placar de um jogo ligado a uma partida. */
data class PlacarJogo(val status: String, val a: Int, val b: Int)

// ---------------------------------------------------------------- geração

private fun letraGrupo(i: Int) = ('A' + i).toString()

/** Todos contra todos (método do círculo). Devolve rodadas de pares de índices. */
fun rodadasTodosContraTodos(n: Int, turnos: Int = 1): List<List<Pair<Int, Int>>> {
    if (n < 2) return emptyList()
    val ids = (0 until n).toMutableList<Int?>()
    if (n % 2 == 1) ids += null
    val m = ids.size
    val rodadas = mutableListOf<List<Pair<Int, Int>>>()
    var giro = ids.toList()
    repeat(m - 1) { r ->
        val pares = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until m / 2) {
            val a = giro[i]
            val b = giro[m - 1 - i]
            if (a != null && b != null) pares += if ((r + i) % 2 == 0) a to b else b to a
        }
        rodadas += pares
        giro = listOf(giro[0]) + giro.last() + giro.subList(1, m - 1)
    }
    return if (turnos >= 2) rodadas + rodadas.map { r -> r.map { (a, b) -> b to a } } else rodadas
}

/** Ordem clássica de cabeças de chave: 1x8, 4x5, 2x7, 3x6... */
fun ordemDeChave(tamanho: Int): List<Int> {
    var ordem = listOf(1)
    while (ordem.size < tamanho) {
        val n = ordem.size * 2
        ordem = ordem.flatMap { listOf(it, n + 1 - it) }
    }
    return ordem
}

fun proximaPotenciaDe2(n: Int): Int {
    var p = 1
    while (p < n) p *= 2
    return p
}

/** Nome da rodada do mata-mata pelo número de jogos nela. */
fun nomeRodadaMata(jogosNaRodada: Int): String = when (jogosNaRodada) {
    1 -> "Final"
    2 -> "Semifinal"
    4 -> "Quartas de final"
    8 -> "Oitavas de final"
    16 -> "16 avos de final"
    else -> "Rodada eliminatória"
}

fun ordinal(n: Int) = "${n}º"

/** Fontes dos cabeças de chave vindos da fase de grupos, na ordem de força. */
fun cabecasDosGrupos(grupos: Int, classificam: Int, extras: Int): List<String> {
    val lista = mutableListOf<String>()
    for (pos in 1..classificam) for (g in 0 until grupos) lista += "pos:${letraGrupo(g)}$pos"
    for (k in 1..extras) lista += "melhor:${classificam + 1}:$k"
    return lista
}

/** Monta a chave a partir das fontes dos cabeças (já em ordem de força). */
fun gerarChave(cabecas: List<String>, terceiro: Boolean): List<Partida> {
    if (cabecas.size < 2) return emptyList()
    val tamanho = proximaPotenciaDe2(cabecas.size)
    val ordem = ordemDeChave(tamanho)
    val partidas = mutableListOf<Partida>()
    var anterior = mutableListOf<String>()
    ordem.chunked(2).forEachIndexed { i, (s1, s2) ->
        val id = "m1-${i + 1}"
        partidas += Partida(id, "mata", rodada = 1, ordem = i, fonteA = cabecas[s1 - 1], fonteB = cabecas.getOrNull(s2 - 1) ?: "bye")
        anterior += id
    }
    var rodada = 2
    val semis = mutableListOf<String>()
    while (anterior.size > 1) {
        if (anterior.size == 2) semis += anterior
        val atual = mutableListOf<String>()
        anterior.chunked(2).forEachIndexed { i, (a, b) ->
            val id = "m$rodada-${i + 1}"
            partidas += Partida(id, "mata", rodada = rodada, ordem = i, fonteA = "venc:$a", fonteB = "venc:$b")
            atual += id
        }
        anterior = atual
        rodada++
    }
    if (terceiro && semis.size == 2) {
        partidas += Partida("terceiro", "terceiro", rodada = rodada - 1, ordem = 1, fonteA = "perd:${semis[0]}", fonteB = "perd:${semis[1]}")
    }
    return partidas
}

/**
 * Gera as partidas do torneio. As equipes já devem estar com o grupo definido
 * (formato grupos) e na ordem de força (mata-mata direto).
 */
fun gerarPartidas(
    formato: FormatoTorneio,
    equipes: List<EquipeTorneio>,
    classificam: Int,
    extras: Int,
    turnos: Int,
    terceiro: Boolean,
): List<Partida> = when (formato) {
    FormatoTorneio.MATA -> gerarChave(equipes.map { "eq:${it.id}" }, terceiro)
    FormatoTorneio.PONTOS -> rodadasTodosContraTodos(equipes.size, turnos).flatMapIndexed { r, pares ->
        pares.mapIndexed { i, (a, b) -> Partida("p${r + 1}-${i + 1}", "grupos", "A", r + 1, i, "eq:${equipes[a].id}", "eq:${equipes[b].id}") }
    }
    FormatoTorneio.GRUPOS -> {
        val porGrupo = equipes.groupBy { it.grupo ?: "A" }.toSortedMap()
        val fase = porGrupo.flatMap { (g, eqs) ->
            rodadasTodosContraTodos(eqs.size, turnos).flatMapIndexed { r, pares ->
                pares.mapIndexed { i, (a, b) -> Partida("g$g-${r + 1}-${i + 1}", "grupos", g, r + 1, i, "eq:${eqs[a].id}", "eq:${eqs[b].id}") }
            }
        }
        fase + gerarChave(cabecasDosGrupos(porGrupo.size, classificam, extras), terceiro)
    }
}

/**
 * Distribui as equipes (em ordem de força) nos grupos em "serpentina":
 * A B C D D C B A..., para os grupos ficarem equilibrados.
 */
fun distribuirEmGrupos(equipes: List<EquipeTorneio>, grupos: Int): List<EquipeTorneio> {
    if (grupos <= 1) return equipes.map { it.copy(grupo = "A") }
    return equipes.mapIndexed { i, e ->
        val volta = i / grupos
        val pos = i % grupos
        val g = if (volta % 2 == 0) pos else grupos - 1 - pos
        e.copy(grupo = letraGrupo(g))
    }
}

/** Monta N equipes equilibradas pela média de pontos (serpentina). */
fun sortearEquipes(uids: List<String>, quantidade: Int, notas: Map<String, Double>): List<List<String>> {
    val pool = uids.shuffled().sortedByDescending { notas[it] ?: 0.0 }
    val times = List(quantidade) { mutableListOf<String>() }
    pool.forEachIndexed { i, uid ->
        val volta = i / quantidade
        val pos = i % quantidade
        times[if (volta % 2 == 0) pos else quantidade - 1 - pos] += uid
    }
    return times
}

// ---------------------------------------------------------------- cálculo

/** Tudo o que se calcula do torneio a partir dos resultados. */
class TabelaTorneio(val t: Torneio, private val jogos: Map<String, PlacarJogo>) {

    private val fiba3x3 = t.modalidade == Modalidade.TRES || t.modalidade == Modalidade.TRES_SUB12

    val situacoes: Map<String, SituacaoPartida>
    val classificacao: Map<String, List<LinhaClassificacao>>
    val gruposCompletos: Set<String>

    init {
        val sit = mutableMapOf<String, SituacaoPartida>()
        // 1) fase de grupos / pontos corridos: equipes fixas
        t.partidas.filter { it.fase == "grupos" }.forEach { p -> sit[p.id] = situar(p, eq(p.fonteA), eq(p.fonteB), "", "") }
        val doGrupo = t.partidas.filter { it.fase == "grupos" }.groupBy { it.grupo ?: "A" }
        gruposCompletos = doGrupo.filter { (_, ps) -> ps.all { sit[it.id]?.encerrada == true } }.keys
        classificacao = t.nomesGrupos.ifEmpty { listOf("A") }.associateWith { g ->
            val ids = t.equipes.filter { (it.grupo ?: "A") == g }.map { it.id }
            ordenar(ids, doGrupo[g].orEmpty().mapNotNull { sit[it.id] })
        }
        // 2) mata-mata, rodada por rodada
        t.partidas.filter { it.fase != "grupos" }.sortedWith(compareBy({ it.rodada }, { if (it.fase == "terceiro") 1 else 0 }, { it.ordem })).forEach { p ->
            val (a, ra) = resolver(p.fonteA, sit)
            val (b, rb) = resolver(p.fonteB, sit)
            sit[p.id] = situar(p, a, b, ra, rb)
        }
        situacoes = sit
    }

    private fun eq(fonte: String) = fonte.removePrefix("eq:").takeIf { fonte.startsWith("eq:") }

    private fun situar(p: Partida, a: String?, b: String?, ra: String, rb: String): SituacaoPartida {
        val nomeA = t.equipe(a)?.nome ?: ra
        val nomeB = t.equipe(b)?.nome ?: rb
        // Folga: quem tem adversário "bye" avança direto
        if (p.fonteA == "bye" || p.fonteB == "bye") {
            val quem = if (p.fonteA == "bye") b else a
            return SituacaoPartida(p, a, b, nomeA, nomeB, null, null, false, quem != null, quem, null, true)
        }
        val jogo = p.gameId?.let { jogos[it] }
        val (pa, pb, vivo, fim) = when {
            jogo != null && jogo.status == "finished" -> Quatro(jogo.a, jogo.b, false, true)
            jogo != null && jogo.status == "live" -> Quatro(jogo.a, jogo.b, true, false)
            p.placarA != null && p.placarB != null -> Quatro(p.placarA, p.placarB, false, true)
            else -> Quatro(null, null, false, false)
        }
        val fimValido = fim && a != null && b != null
        val venc = if (fimValido && pa != pb) (if (pa!! > pb!!) a else b) else null
        val perd = if (venc != null) (if (venc == a) b else a) else null
        return SituacaoPartida(p, a, b, nomeA, nomeB, pa, pb, vivo, fimValido, venc, perd, false)
    }

    private data class Quatro(val a: Int?, val b: Int?, val vivo: Boolean, val fim: Boolean)

    /** Devolve (equipeId ou null, rótulo enquanto não está definido). */
    private fun resolver(fonte: String, sit: Map<String, SituacaoPartida>): Pair<String?, String> = when {
        fonte.startsWith("eq:") -> fonte.removePrefix("eq:") to ""
        fonte == "bye" -> null to "Folga"
        fonte.startsWith("pos:") -> {
            val g = fonte.substring(4, 5)
            val n = fonte.substring(5).toIntOrNull() ?: 1
            val r = "${ordinal(n)} do Grupo $g"
            if (g in gruposCompletos) classificacao[g]?.getOrNull(n - 1)?.equipe to r else null to r
        }
        fonte.startsWith("melhor:") -> {
            val (n, k) = fonte.removePrefix("melhor:").split(":").map { it.toIntOrNull() ?: 1 }
            val r = "${k}º melhor ${ordinal(n)} colocado"
            val todos = t.nomesGrupos.all { it in gruposCompletos }
            if (todos) melhoresDaPosicao(n).getOrNull(k - 1) to r else null to r
        }
        fonte.startsWith("venc:") -> {
            val s = sit[fonte.removePrefix("venc:")]
            (s?.vencedor) to "Vencedor ${rotuloPartida(fonte.removePrefix("venc:"))}"
        }
        fonte.startsWith("perd:") -> {
            val s = sit[fonte.removePrefix("perd:")]
            (s?.perdedor) to "Perdedor ${rotuloPartida(fonte.removePrefix("perd:"))}"
        }
        else -> null to "A definir"
    }

    /** "SF1", "QF2"... para os rótulos de quem ainda não está definido. */
    fun rotuloPartida(id: String): String {
        val p = t.partidas.firstOrNull { it.id == id } ?: return id
        val naRodada = t.partidas.count { it.fase == "mata" && it.rodada == p.rodada }
        val sigla = when (naRodada) { 1 -> "F"; 2 -> "SF"; 4 -> "QF"; 8 -> "OF"; else -> "R${p.rodada}-" }
        return if (naRodada == 1) "da final" else "$sigla${p.ordem + 1}"
    }

    private fun linhas(ids: List<String>, jogos: List<SituacaoPartida>): Map<String, LinhaClassificacao> = ids.associateWith { id ->
        val meus = jogos.filter { it.encerrada && (it.equipeA == id || it.equipeB == id) }
        var pro = 0; var contra = 0; var v = 0; var d = 0; var fiba = 0
        meus.forEach { s ->
            val (meu, dele) = if (s.equipeA == id) s.placarA!! to s.placarB!! else s.placarB!! to s.placarA!!
            pro += meu; contra += dele; fiba += minOf(meu, 21)
            if (meu > dele) v++ else if (meu < dele) d++
        }
        LinhaClassificacao(id, meus.size, v, d, pro, contra, if (meus.isEmpty()) 0.0 else fiba.toDouble() / meus.size)
    }

    /**
     * Ordem FIBA: vitórias (5x5: pontos de classificação); empatados se
     * desempatam pelo confronto direto entre eles; depois 3x3 = média de pontos
     * (até 21 por jogo), demais = saldo; por fim pontos marcados.
     */
    private fun ordenar(ids: List<String>, jogos: List<SituacaoPartida>): List<LinhaClassificacao> {
        val l = linhas(ids, jogos)
        val principal = compareByDescending<LinhaClassificacao> { if (fiba3x3) it.vitorias else it.pontos }
        val grupos = l.values.sortedWith(principal).groupBy { if (fiba3x3) it.vitorias else it.pontos }
        return grupos.values.flatMap { empatados ->
            if (empatados.size == 1) return@flatMap empatados
            val ids2 = empatados.map { it.equipe }.toSet()
            val entre = jogos.filter { it.equipeA in ids2 && it.equipeB in ids2 }
            val h2h = linhas(ids2.toList(), entre)
            empatados.sortedWith(
                compareByDescending<LinhaClassificacao> { h2h[it.equipe]?.vitorias ?: 0 }
                    .thenByDescending { if (fiba3x3) 0 else h2h[it.equipe]?.saldo ?: 0 }
                    .thenByDescending { if (fiba3x3) it.mediaFiba else it.saldo.toDouble() }
                    .thenByDescending { it.pontosPro }
                    .thenBy { t.equipe(it.equipe)?.nome.orEmpty() },
            )
        }
    }

    /** Melhores n-ºs colocados entre os grupos (ex.: melhores 3ºs). */
    fun melhoresDaPosicao(n: Int): List<String> = classificacao.values.mapNotNull { it.getOrNull(n - 1) }
        .sortedWith(
            compareByDescending<LinhaClassificacao> { if (it.jogos == 0) 0.0 else it.vitorias.toDouble() / it.jogos }
                .thenByDescending { if (fiba3x3) it.mediaFiba else it.saldo.toDouble() / maxOf(it.jogos, 1) }
                .thenByDescending { it.pontosPro.toDouble() / maxOf(it.jogos, 1) },
        ).map { it.equipe }

    /** Campeão, vice e 3º, quando já definidos. */
    val podio: List<String?> get() {
        if (!t.temMataMata) {
            val tab = classificacao["A"].orEmpty()
            val acabou = "A" in gruposCompletos
            return if (acabou) tab.take(3).map { it.equipe } else emptyList()
        }
        val ultima = t.partidas.filter { it.fase == "mata" }.maxByOrNull { it.rodada } ?: return emptyList()
        val f = situacoes[ultima.id] ?: return emptyList()
        if (f.vencedor == null) return emptyList()
        val terceiro = situacoes["terceiro"]?.vencedor
        return listOf(f.vencedor, f.perdedor, terceiro)
    }

    val totalPartidas get() = t.partidas.count { situacoes[it.id]?.folga != true }
    val encerradas get() = situacoes.values.count { it.encerrada && !it.folga }
}

// ---------------------------------------------------------------- Firestore

class TorneioRepository(private val orgId: String = OrgRepository.ORG_ID) {

    private val db get() = FirebaseFirestore.getInstance()
    private val col get() = db.collection("organizations/$orgId/tournaments")

    suspend fun lista(): List<Torneio> =
        col.orderBy("createdAt", Query.Direction.DESCENDING).get().await().documents.mapNotNull { ler(it.id, it.data) }

    suspend fun um(id: String): Torneio? = col.document(id).get().await().let { ler(it.id, it.data) }

    /** Placar dos jogos ligados às partidas (games é de leitura pública). */
    suspend fun placares(t: Torneio): Map<String, PlacarJogo> = coroutineScope {
        t.partidas.mapNotNull { it.gameId }.distinct().map { gid ->
            async {
                runCatching { db.document("games/$gid").get().await() }.getOrNull()?.takeIf { it.exists() }?.let { d ->
                    fun sc(k: String) = ((d.get(k) as? Map<*, *>)?.get("score") as? Number)?.toInt() ?: 0
                    gid to PlacarJogo(d.getString("status") ?: "scheduled", sc("teamA"), sc("teamB"))
                }
            }
        }.awaitAll().filterNotNull().toMap()
    }

    suspend fun criar(t: Torneio, uid: String): String {
        val ref = col.document()
        ref.set(paraMapa(t) + mapOf("createdBy" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
        return ref.id
    }

    suspend fun salvarPartidas(id: String, partidas: List<Partida>) {
        col.document(id).set(mapOf("partidas" to partidas.map { it.paraMapa() }, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge()).await()
    }

    /** Atualiza uma partida lendo o documento de novo (outro aparelho pode ter mexido). */
    suspend fun atualizarPartida(id: String, partidaId: String, muda: (Partida) -> Partida) {
        db.runTransaction { tx ->
            val snap = tx.get(col.document(id))
            val t = ler(snap.id, snap.data) ?: return@runTransaction
            val novas = t.partidas.map { if (it.id == partidaId) muda(it) else it }
            tx.update(col.document(id), mapOf("partidas" to novas.map { it.paraMapa() }, "updatedAt" to FieldValue.serverTimestamp()))
        }.await()
    }

    suspend fun encerrar(id: String, encerrado: Boolean) {
        col.document(id).update(mapOf("encerrado" to encerrado, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    suspend fun excluir(id: String) {
        col.document(id).delete().await()
    }

    /**
     * Cria o jogo ao vivo da partida com as duas equipes já escaladas e liga
     * os dois (o jogo guarda de qual torneio veio).
     */
    suspend fun criarJogo(t: Torneio, s: SituacaoPartida, uid: String, local: String): String {
        val a = t.equipe(s.equipeA) ?: error("Equipe A indefinida")
        val b = t.equipe(s.equipeB) ?: error("Equipe B indefinida")
        val games = GameRepository()
        val gid = games.criar(
            uid = uid, data = Instant.now(), local = local.ifBlank { t.local }, ponto = if (local.isBlank()) t.localGeo else null, alvo = t.regras.pontosVitoria,
            modalidade = t.modalidade, regras = t.regras, umContraUm = null,
            nomeA = a.nome, nomeB = b.nome, roster = a.jogadores + b.jogadores,
        )
        db.document("games/$gid").update(mapOf("torneio" to mapOf("id" to t.id, "nome" to t.nome, "partida" to s.partida.id))).await()
        if (a.jogadores.isNotEmpty() || b.jogadores.isNotEmpty()) games.confirmarTimes(gid, a.jogadores, b.jogadores)
        atualizarPartida(t.id, s.partida.id) { it.copy(gameId = gid) }
        return gid
    }

    private fun paraMapa(t: Torneio) = mapOf(
        "nome" to t.nome.trim(),
        "modalidade" to t.modalidade.id,
        "regras" to t.regras.paraMapa(),
        "formato" to t.formato.id,
        "grupos" to t.grupos,
        "classificam" to t.classificam,
        "extras" to t.extras,
        "turnos" to t.turnos,
        "terceiro" to t.terceiro,
        "jogadoresPorEquipe" to t.jogadoresPorEquipe,
        "local" to t.local.trim(),
        "endereco" to t.endereco.trim(),
        "localGeo" to t.localGeo?.paraMapa(),
        "data" to t.data?.let { Timestamp(Date.from(it)) },
        "hora" to t.hora,
        "equipes" to t.equipes.map { it.paraMapa() },
        "partidas" to t.partidas.map { it.paraMapa() },
        "encerrado" to t.encerrado,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    @Suppress("UNCHECKED_CAST")
    private fun ler(id: String, m: Map<String, Any?>?): Torneio? {
        if (m == null) return null
        fun i(k: String, padrao: Int) = (m[k] as? Number)?.toInt() ?: padrao
        val mod = Modalidade.de(m["modalidade"] as? String) ?: Modalidade.TRES
        val equipes = (m["equipes"] as? List<Map<String, Any?>>).orEmpty().map {
            EquipeTorneio(it["id"] as? String ?: "", it["nome"] as? String ?: "Equipe", (it["jogadores"] as? List<String>).orEmpty(), it["grupo"] as? String)
        }
        val partidas = (m["partidas"] as? List<Map<String, Any?>>).orEmpty().map {
            Partida(
                id = it["id"] as? String ?: "", fase = it["fase"] as? String ?: "grupos", grupo = it["grupo"] as? String,
                rodada = (it["rodada"] as? Number)?.toInt() ?: 1, ordem = (it["ordem"] as? Number)?.toInt() ?: 0,
                fonteA = it["fonteA"] as? String ?: "", fonteB = it["fonteB"] as? String ?: "",
                gameId = it["gameId"] as? String, placarA = (it["placarA"] as? Number)?.toInt(), placarB = (it["placarB"] as? Number)?.toInt(),
            )
        }
        return Torneio(
            id = id, nome = m["nome"] as? String ?: "Torneio", modalidade = mod,
            regras = RegrasJogo.deMapa(m["regras"] as? Map<*, *>) ?: mod.regras,
            formato = FormatoTorneio.de(m["formato"] as? String),
            grupos = i("grupos", 1), classificam = i("classificam", 2), extras = i("extras", 0), turnos = i("turnos", 1),
            terceiro = m["terceiro"] == true, jogadoresPorEquipe = i("jogadoresPorEquipe", mod.emQuadra?.plus(1) ?: 5),
            local = m["local"] as? String ?: "", data = (m["data"] as? Timestamp)?.toDate()?.toInstant(), hora = m["hora"] as? String, endereco = m["endereco"] as? String ?: "", localGeo = PontoMapa.de(m["localGeo"], m["endereco"] as? String),
            equipes = equipes, partidas = partidas, createdBy = m["createdBy"] as? String ?: "", encerrado = m["encerrado"] == true,
        )
    }
}
