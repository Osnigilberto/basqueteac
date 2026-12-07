package com.basqueteac.app.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.Period
import java.util.Date

// ============================================================================
// Área do responsável ("Meus filhos"). O cadastro do responsável
// (members/{uid}) tem athleteIds: ids de atletas sem conta (athletes/{id}) ou
// uids de atletas com conta (members/{uid}). As regras deixam o responsável
// ler esses cadastros, o contato e a chamada da categoria.
// ============================================================================

data class TurmaInfo(val id: String, val nome: String, val dias: String, val horario: String, val local: String)

data class PresencaDia(val data: String, val presente: Boolean)

data class Filho(
    val id: String,
    val nome: String,
    val foto: String,
    val birthDate: String?,
    /** Tem login próprio (uid) — aí também tem jogos, treinos e desafios. */
    val temConta: Boolean,
    val status: String,
    val turmas: List<TurmaInfo>,
    val autorizadoEm: Date?,
    /** Autorizou o uso de imagem (fotos e vídeos da associação). */
    val usoDeImagem: Boolean?,
    /** Precisa de autorização (menor com conta ainda não autorizado). */
    val aguardandoAutorizacao: Boolean,
    val presencas: List<PresencaDia>,
    val proximoPlano: PlanoTreino?,
    val recordes: Map<String, Recorde>,
    val treinos30: Int,
) {
    val idade: Int? get() = birthDate?.let { runCatching { Period.between(LocalDate.parse(it.take(10)), LocalDate.now(ZONA)).years }.getOrNull() }
    val presencaPct: Int? get() = if (presencas.isEmpty()) null else presencas.count { it.presente } * 100 / presencas.size
    val estrelas get() = recordes.values.sumOf { it.estrelas }
}

private fun DocumentSnapshot.lista(campo: String): List<String> =
    (get(campo) as? List<*>)?.filterIsInstance<String>().orEmpty()

class ResponsavelRepository(private val orgId: String = OrgRepository.ORG_ID) {

    private val db get() = FirebaseFirestore.getInstance()
    private fun col(nome: String) = db.collection("organizations/$orgId/$nome")

    suspend fun filhos(ids: List<String>): List<Filho> = coroutineScope {
        ids.distinct().map { id -> async { runCatching { filho(id) }.getOrNull() } }.awaitAll().filterNotNull()
    }

    suspend fun filho(id: String): Filho? = coroutineScope {
        // Atleta sem conta (athletes/{id}) ou com conta (members/{uid})
        val atleta = runCatching { col("athletes").document(id).get().await() }.getOrNull()?.takeIf { it.exists() }
        val membro = if (atleta == null) runCatching { col("members").document(id).get().await() }.getOrNull()?.takeIf { it.exists() } else null
        val doc = atleta ?: membro ?: return@coroutineScope null
        val temConta = membro != null
        val perfil = if (temConta) runCatching { perfisDe(listOf(id))[id] }.getOrNull() else null
        val cats = doc.lista("categoryIds")
        val consent = doc.get("consent") as? Map<*, *>
        val autorizadoEm = (consent?.get("aceitoEm") as? com.google.firebase.Timestamp)?.toDate()

        val turmas = async {
            cats.mapNotNull { c ->
                runCatching { col("categories").document(c).get().await() }.getOrNull()?.takeIf { it.exists() }?.let { d ->
                    TurmaInfo(d.id, d.getString("name") ?: d.id, d.getString("dias").orEmpty(), d.getString("horario").orEmpty(), d.getString("local").orEmpty())
                }
            }
        }
        val presencas = async {
            val desde = LocalDate.now(ZONA).minusDays(90).toString()
            val chave = if (temConta) id else "a:$id"
            if (cats.isEmpty()) emptyList() else runCatching {
                cats.chunked(10).flatMap { parte ->
                    col("attendance").whereIn("categoryId", parte).get().await().documents.mapNotNull { d ->
                        val data = d.getString("date") ?: return@mapNotNull null
                        if (data < desde) null else PresencaDia(data, chave in d.lista("presentes"))
                    }
                }.sortedByDescending { it.data }
            }.getOrDefault(emptyList())
        }
        val plano = async {
            if (cats.isEmpty()) null else runCatching {
                val hoje = LocalDate.now(ZONA).toString()
                GestaoRepository(orgId).planos(cats).filter { it.data >= hoje }.minByOrNull { it.data }
            }.getOrNull()
        }
        val recordes = async { if (temConta) runCatching { GestaoRepository(orgId).recordesDe(listOf(id))[id].orEmpty() }.getOrDefault(emptyMap()) else emptyMap() }
        val treinos = async { if (temConta) runCatching { GestaoRepository(orgId).treinosDe(listOf(id), LocalDate.now(ZONA).minusDays(30))[id] ?: 0 }.getOrDefault(0) else 0 }

        val status = doc.getString("status") ?: "ativo"
        Filho(
            id = id,
            nome = perfil?.displayName?.takeIf { it != "Jogador" } ?: doc.getString("name")?.ifBlank { null } ?: "Atleta",
            foto = perfil?.photoURL.orEmpty().ifBlank { doc.getString("photoURL").orEmpty() },
            birthDate = doc.getString("birthDate"),
            temConta = temConta,
            status = status,
            turmas = turmas.await(),
            autorizadoEm = autorizadoEm,
            usoDeImagem = consent?.get("usoDeImagem") as? Boolean,
            aguardandoAutorizacao = status == STATUS_AGUARDANDO_RESPONSAVEL || (doc.getBoolean("menor") == true && consent == null),
            presencas = presencas.await(),
            proximoPlano = plano.await(),
            recordes = recordes.await(),
            treinos30 = treinos.await(),
        )
    }

    /** Candidatos a filho (para a administração vincular): atletas com e sem conta. */
    suspend fun candidatos(): List<Pair<String, String>> = coroutineScope {
        val semConta = async { runCatching { col("athletes").get().await().documents.map { it.id to (it.getString("name") ?: "Atleta") } }.getOrDefault(emptyList()) }
        val comConta = async {
            runCatching {
                col("members").get().await().documents
                    .filter { "atleta" in it.lista("roles").ifEmpty { listOf("atleta") } }
                    .map { it.id to (it.getString("name")?.ifBlank { null } ?: it.getString("email")?.substringBefore('@') ?: "Atleta") }
            }.getOrDefault(emptyList())
        }
        (semConta.await() + comConta.await()).sortedBy { it.second.lowercase() }
    }
}
