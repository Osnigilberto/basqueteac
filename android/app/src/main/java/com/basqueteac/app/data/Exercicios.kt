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
) {
    /** Texto que entra na descrição do bloco do plano. */
    val texto get() = "$nome ($minutos min): $descricao" + if (dica.isNotBlank()) " Dica: $dica" else ""
}

data class NivelTreino(val id: String, val nome: String, val faixas: List<String>)
data class FundamentoTreino(val id: String, val nome: String)

class BancoExercicios(val niveis: List<NivelTreino>, val fundamentos: List<FundamentoTreino>, val exercicios: List<Exercicio>) {

    fun nomeFundamento(id: String) = fundamentos.firstOrNull { it.id == id }?.nome ?: id

    /** Nível da turma pelo id da categoria ("sub13-m" → iniciacao). */
    fun nivelDaCategoria(categoryId: String): String {
        val faixa = categoryId.substringBefore('-')
        return niveis.firstOrNull { faixa in it.faixas }?.id ?: "adulto"
    }

    fun para(nivel: String, bloco: String?, fundamento: String? = null) =
        exercicios.filter { nivel in it.niveis && (bloco == null || it.bloco == bloco) && (fundamento == null || it.fundamento == fundamento) }

    /** Treino completo com foco no fundamento do dia. */
    fun treinoSugerido(nivel: String, fundamento: String): Triple<String, String, List<BlocoTreino>> {
        fun pega(bloco: String, n: Int, preferir: String?): List<Exercicio> {
            val todos = para(nivel, bloco).shuffled()
            val primeiro = if (preferir != null) todos.filter { it.fundamento == preferir } else emptyList()
            return (primeiro + todos.filter { it !in primeiro }).take(n)
        }
        fun bloco(nome: String, l: List<Exercicio>) = BlocoTreino(nome, l.sumOf { it.minutos }, l.joinToString("\n\n") { it.texto })
        val nome = nomeFundamento(fundamento)
        return Triple(
            nome,
            "Melhorar ${nome.lowercase()} com exercícios e levar para o jogo.",
            listOf(
                bloco("Aquecimento", pega("aquecimento", 1, fundamento)),
                bloco("Fundamentos", pega("fundamentos", 2, fundamento)),
                bloco("Jogo coletivo", pega("jogo", 1, null)),
                bloco("Volta à calma", pega("calma", 1, null)),
            ).filter { it.descricao.isNotBlank() },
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
                        o.getInt("minutos"), o.optString("material"), o.getString("descricao"), o.optString("dica"),
                    )
                }
            }
            return BancoExercicios(niveis, funds, ex)
        }

        /** Tipo do bloco pelo nome que o técnico deu. */
        fun tipoDoBloco(nome: String): String {
            val n = nome.lowercase()
            return when {
                "aquec" in n -> "aquecimento"
                "calma" in n || "along" in n -> "calma"
                "jogo" in n || "coletivo" in n -> "jogo"
                else -> "fundamentos"
            }
        }
    }
}
