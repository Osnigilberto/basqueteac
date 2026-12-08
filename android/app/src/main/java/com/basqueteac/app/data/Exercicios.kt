package com.basqueteac.app.data

import android.content.Context
import org.json.JSONObject

// ============================================================================
// Banco de exercícios do Planejar treino: shared/catalog/exercicios.json
// (o Gradle copia para os assets). Espelho de web/src/lib/exercicios.js.
// ============================================================================

data class Exercicio(
    val id: String,
    val nome: String,
    /** aquecimento, fundamentos, jogo ou calma. */
    val bloco: String,
    val fundamento: String,
    val niveis: List<String>,
    val minutos: Int,
    val material: String,
    val descricao: String,
    val dica: String,
    /** Dá para fazer sozinho em casa (Treinar em casa sem IA). */
    val casa: Boolean = false,
) {
    /** Texto que entra na descrição do bloco do plano. */
    val texto get() = "$nome ($minutos min): $descricao" + if (dica.isNotBlank()) " Dica: $dica" else ""
}

data class NivelTreino(val id: String, val nome: String, val faixas: List<String>)
data class FundamentoTreino(val id: String, val nome: String)
data class EtapaTreino(val id: String, val nome: String)

/** As 4 etapas do treino, na ordem. Cada uma vira um bloco do plano. */
val ETAPAS = listOf(
    EtapaTreino("aquecimento", "Aquecimento"),
    EtapaTreino("fundamentos", "Fundamentos"),
    EtapaTreino("jogo", "Jogo coletivo"),
    EtapaTreino("calma", "Volta à calma"),
)

/** Exercícios marcados na grade, por etapa e na ordem do treino (ids). */
typealias Escolhas = Map<String, List<String>>

fun escolhasVazias(): Escolhas = ETAPAS.associate { it.id to emptyList() }

/** Treino sugerido: título, objetivo e a grade já marcada. */
data class Sugestao(val titulo: String, val objetivo: String, val escolhas: Escolhas)

class BancoExercicios(val niveis: List<NivelTreino>, val fundamentos: List<FundamentoTreino>, val exercicios: List<Exercicio>) {

    private val porId = exercicios.associateBy { it.id }
    fun exercicio(id: String) = porId[id]

    /** Fundamentos que servem de foco do treino sugerido. */
    val focos get() = fundamentos.filter { it.id != "fisico" && it.id != "coletivo" }

    fun nomeFundamento(id: String) = fundamentos.firstOrNull { it.id == id }?.nome ?: id

    /** Nível da turma pelo id da categoria ("sub13-m" → iniciacao). */
    fun nivelDaCategoria(categoryId: String): String {
        val faixa = categoryId.substringBefore('-')
        return niveis.firstOrNull { faixa in it.faixas }?.id ?: "adulto"
    }

    fun para(nivel: String, bloco: String?, fundamento: String? = null) =
        exercicios.filter { nivel in it.niveis && (bloco == null || it.bloco == bloco) && (fundamento == null || it.fundamento == fundamento) }

    /**
     * Lê os blocos de um plano salvo e volta para a grade.
     * Bloco feito só de exercícios do banco vira escolhas; bloco com texto livre
     * (planos antigos) fica nos extras e é salvo do jeito que estava.
     */
    fun escolhasDe(blocos: List<BlocoTreino>): Pair<Escolhas, List<BlocoTreino>> {
        val escolhas = ETAPAS.associate { it.id to mutableListOf<String>() }
        val extras = mutableListOf<BlocoTreino>()
        blocos.forEach { b ->
            val texto = b.descricao.trim()
            val achados = exercicios.map { texto.indexOf("${it.nome} (") to it }.filter { it.first >= 0 }.sortedBy { it.first }.map { it.second }
            val soBanco = achados.isNotEmpty() && achados.joinToString("\n\n") { it.texto } == texto
            if (!soBanco) {
                if (b.nome.isNotBlank() || texto.isNotEmpty()) extras += b
                return@forEach
            }
            achados.forEach { e -> escolhas[e.bloco]?.let { if (e.id !in it) it += e.id } }
        }
        return escolhas to extras
    }

    /** Marca ou desmarca um exercício (desmarcado sai da ordem). */
    fun alternar(escolhas: Escolhas, e: Exercicio): Escolhas {
        val l = escolhas[e.bloco].orEmpty()
        return escolhas + (e.bloco to if (e.id in l) l - e.id else l + e.id)
    }

    /** Minutos de uma etapa (ou do treino todo, sem etapa). */
    fun minutos(escolhas: Escolhas, etapa: String? = null): Int =
        (if (etapa != null) escolhas[etapa].orEmpty() else ETAPAS.flatMap { escolhas[it.id].orEmpty() }).sumOf { exercicio(it)?.minutos ?: 0 }

    /** Grade → blocos do plano: um por etapa (formato antigo "Nome (8 min): descrição") + os extras. */
    fun montar(escolhas: Escolhas, extras: List<BlocoTreino> = emptyList()): List<BlocoTreino> =
        ETAPAS.mapNotNull { et ->
            val l = escolhas[et.id].orEmpty().mapNotNull { exercicio(it) }
            if (l.isEmpty()) null else BlocoTreino(et.nome, l.sumOf { it.minutos }, l.joinToString("\n\n") { it.texto })
        } + extras

    /** Treino sugerido para a turma, com foco no fundamento do dia: já marca a grade. */
    fun treinoSugerido(nivel: String, foco: String): Sugestao {
        fun pega(bloco: String, n: Int, preferir: String?): List<String> {
            val todos = para(nivel, bloco).shuffled()
            val primeiro = if (preferir != null) todos.filter { it.fundamento == preferir } else emptyList()
            return (primeiro + todos.filter { it !in primeiro }).take(n).map { it.id }
        }
        val nome = nomeFundamento(foco)
        return Sugestao(
            nome,
            "Melhorar ${nome.lowercase()} com exercícios e levar para o jogo.",
            mapOf(
                "aquecimento" to pega("aquecimento", 1, foco),
                "fundamentos" to pega("fundamentos", 3, foco),
                "jogo" to pega("jogo", 1, foco),
                "calma" to pega("calma", 1, null),
            ),
        )
    }

    companion object {
        @Volatile private var cache: BancoExercicios? = null

        fun de(context: Context): BancoExercicios = cache ?: ler(
            context.assets.open("catalog/exercicios.json").bufferedReader().use { it.readText() },
        ).also { cache = it }

        fun ler(json: String): BancoExercicios {
            val r = JSONObject(json)
            fun lista(o: JSONObject, k: String) = o.getJSONArray(k).let { a -> List(a.length()) { a.getString(it) } }
            val niveis = r.getJSONArray("niveis").let { a -> List(a.length()) { i -> a.getJSONObject(i).let { NivelTreino(it.getString("id"), it.getString("nome"), lista(it, "faixas")) } } }
            val funds = r.getJSONArray("fundamentos").let { a -> List(a.length()) { i -> a.getJSONObject(i).let { FundamentoTreino(it.getString("id"), it.getString("nome")) } } }
            val ex = r.getJSONArray("exercicios").let { a ->
                List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    Exercicio(
                        o.getString("id"), o.getString("nome"), o.getString("bloco"), o.getString("fundamento"), lista(o, "niveis"),
                        o.getInt("minutos"), o.optString("material"), o.getString("descricao"), o.optString("dica"), o.optBoolean("casa"),
                    )
                }
            }
            return BancoExercicios(niveis, funds, ex)
        }
    }
}
