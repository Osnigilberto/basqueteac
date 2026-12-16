package com.basqueteac.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.time.LocalDate
import java.time.Period
import java.util.Date

// ============================================================================
// Ferramentas da gestão. Tudo em organizations/{orgId}/... (ver firestore.rules):
//   categories/{id}      dias, local, horario, active
//   invites/{codigo}     categoryId, label, active, expiresAt, uses
//   athletes/{id}        atletas sem conta (crianças); private/contato
//   attendance/{cat_dia} chamada: presentes = ids da turma
//   plans/{id}           plano de treino da categoria
// Na turma, quem tem conta aparece pelo uid; atleta sem conta por "a:{id}".
// ============================================================================

data class CategoriaGestao(
    val id: String,
    val name: String,
    val idade: String,
    val foco: String,
    val active: Boolean,
    val order: Int,
    val dias: String,
    val local: String,
    val horario: String,
)

data class Convite(
    val codigo: String,
    val categoryId: String,
    val label: String,
    val active: Boolean,
    val expiresAt: Date?,
    val uses: Int,
    val createdAt: Date?,
) {
    val valido get() = active && (expiresAt == null || expiresAt.after(Date()))
}

/** Uma pessoa da turma: membro com conta ou atleta cadastrado pela comissão. */
data class Integrante(
    val id: String,
    val nome: String,
    val foto: String,
    val birthDate: String?,
    val categoryIds: List<String>,
    val temConta: Boolean,
    val uid: String?,
    val status: String,
) {
    val idade: Int? get() = birthDate?.let { runCatching { Period.between(LocalDate.parse(it.take(10)), LocalDate.now()).years }.getOrNull() }
}

data class AtletaSemConta(val id: String, val name: String, val birthDate: String, val categoryIds: List<String>, val responsavel: String, val telefone: String)

data class Chamada(val categoryId: String, val data: String, val presentes: Set<String>, val total: Int, val observacao: String)

data class BlocoTreino(val nome: String, val minutos: Int, val descricao: String)

data class PlanoTreino(
    val id: String,
    val categoryId: String,
    val data: String,
    val titulo: String,
    val objetivo: String,
    val blocos: List<BlocoTreino>,
    /** "19:00"; vazio = vale o horário da turma. */
    val hora: String = "",
    /** "realizado" depois do Finalizar treino; vazio antes. */
    val status: String = "",
    val presentes: Int? = null,
    val total: Int? = null,
) {
    val minutos get() = blocos.sumOf { it.minutos }
    val realizado get() = status == "realizado"
}

/** Resultado do convite usado por quem ainda não é membro. */
sealed interface EntradaConvite {
    data class Ok(val categoria: String) : EntradaConvite
    data class Erro(val mensagem: String) : EntradaConvite
}

private fun DocumentSnapshot.lista(campo: String): List<String> =
    (get(campo) as? List<*>)?.filterIsInstance<String>().orEmpty()

class GestaoRepository(private val orgId: String = OrgRepository.ORG_ID) {

    private val db get() = FirebaseFirestore.getInstance()
    private fun col(nome: String) = db.collection("organizations/$orgId/$nome")

    // ------------------------------------------------------------ categorias

    suspend fun categorias(): List<CategoriaGestao> = col("categories").get().await().documents.map { d ->
        CategoriaGestao(
            id = d.id,
            name = d.getString("name") ?: d.id,
            idade = d.getString("idade").orEmpty(),
            foco = d.getString("foco").orEmpty(),
            active = d.getBoolean("active") == true,
            order = d.getLong("order")?.toInt() ?: 0,
            dias = d.getString("dias").orEmpty(),
            local = d.getString("local").orEmpty(),
            horario = d.getString("horario").orEmpty(),
        )
    }.sortedBy { it.order }

    suspend fun salvarCategoria(c: CategoriaGestao) {
        col("categories").document(c.id).set(
            mapOf(
                "active" to c.active,
                "dias" to c.dias.trim().ifBlank { "A definir" },
                "local" to c.local.trim().ifBlank { "A definir" },
                "horario" to c.horario.trim(),
                "foco" to c.foco.trim(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    // ------------------------------------------------------------ convites

    suspend fun convites(): List<Convite> = col("invites").get().await().documents.map { d ->
        Convite(
            codigo = d.id,
            categoryId = d.getString("categoryId").orEmpty(),
            label = d.getString("label").orEmpty(),
            active = d.getBoolean("active") != false,
            expiresAt = d.getTimestamp("expiresAt")?.toDate(),
            uses = d.getLong("uses")?.toInt() ?: 0,
            createdAt = d.getTimestamp("createdAt")?.toDate(),
        )
    }.sortedByDescending { it.createdAt ?: Date(0) }

    /** Código curto, fácil de ditar (sem 0/O/1/I). */
    private fun novoCodigo(): String {
        val letras = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val r = SecureRandom()
        return (1..8).map { letras[r.nextInt(letras.length)] }.joinToString("")
    }

    suspend fun criarConvite(categoryId: String, label: String, dias: Int, uid: String): String {
        val codigo = novoCodigo()
        col("invites").document(codigo).set(
            mapOf(
                "categoryId" to categoryId,
                "label" to label.trim(),
                "active" to true,
                "uses" to 0,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "expiresAt" to Timestamp(Date(System.currentTimeMillis() + dias * 24L * 60 * 60 * 1000)),
            ),
        ).await()
        return codigo
    }

    suspend fun desativarConvite(codigo: String) {
        col("invites").document(codigo).update("active", false).await()
    }

    /**
     * Quem ainda não é membro entra com o código: cria o próprio cadastro como
     * 'pendente' (a administração aprova em Membros). As regras conferem o convite.
     */
    suspend fun usarConvite(codigoDigitado: String, uid: String, nome: String, email: String, foto: String): EntradaConvite {
        val codigo = codigoDigitado.trim().uppercase().filter { it.isLetterOrDigit() }
        if (codigo.length < 6) return EntradaConvite.Erro("Código incompleto.")
        val inv = runCatching { col("invites").document(codigo).get().await() }.getOrNull()
            ?: return EntradaConvite.Erro("Sem conexão. Tente de novo.")
        if (!inv.exists()) return EntradaConvite.Erro("Convite não encontrado. Confira o código.")
        val ativo = inv.getBoolean("active") != false
        val expira = inv.getTimestamp("expiresAt")?.toDate()
        if (!ativo || (expira != null && expira.before(Date()))) return EntradaConvite.Erro("Este convite expirou. Peça um novo ao técnico.")
        val cat = inv.getString("categoryId").orEmpty()
        return runCatching {
            col("members").document(uid).set(
                mapOf(
                    "name" to nome,
                    "email" to email,
                    "photoURL" to foto,
                    "roles" to listOf("atleta"),
                    "status" to "pendente",
                    "categoryIds" to emptyList<String>(),
                    "athleteIds" to emptyList<String>(),
                    "suggestedCategoryId" to cat,
                    "inviteCode" to codigo,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            runCatching { col("invites").document(codigo).update("uses", FieldValue.increment(1)).await() }
            val nomeCat = runCatching { col("categories").document(cat).get().await().getString("name") }.getOrNull() ?: cat
            EntradaConvite.Ok(nomeCat)
        }.getOrElse { EntradaConvite.Erro("Não foi possível usar o convite. Tente de novo.") }
    }

    // ------------------------------------------------------------ atletas / turma

    suspend fun atletasSemConta(): List<AtletaSemConta> = coroutineScope {
        val docs = col("athletes").get().await().documents
        docs.map { d ->
            async {
                val priv = runCatching { d.reference.collection("private").document("contato").get().await() }.getOrNull()
                AtletaSemConta(
                    id = d.id,
                    name = d.getString("name").orEmpty(),
                    birthDate = d.getString("birthDate").orEmpty(),
                    categoryIds = d.lista("categoryIds"),
                    responsavel = priv?.getString("responsavel").orEmpty(),
                    telefone = priv?.getString("telefone").orEmpty(),
                )
            }
        }.awaitAll().sortedBy { it.name.lowercase() }
    }

    suspend fun salvarAtleta(a: AtletaSemConta, uid: String): String {
        val ref = if (a.id.isBlank()) col("athletes").document() else col("athletes").document(a.id)
        val dados = mutableMapOf<String, Any?>(
            "name" to a.name.trim(),
            "birthDate" to a.birthDate,
            "categoryIds" to a.categoryIds,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (a.id.isBlank()) { dados["createdBy"] = uid; dados["createdAt"] = FieldValue.serverTimestamp() }
        ref.set(dados, SetOptions.merge()).await()
        ref.collection("private").document("contato").set(
            mapOf("responsavel" to a.responsavel.trim(), "telefone" to a.telefone.trim(), "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge(),
        ).await()
        return ref.id
    }

    suspend fun excluirAtleta(id: String) {
        val ref = col("athletes").document(id)
        runCatching { ref.collection("private").document("contato").delete().await() }
        ref.delete().await()
    }

    /** Atletas das categorias: membros (com conta) + atletas cadastrados. */
    suspend fun turma(categorias: Collection<String>): List<Integrante> = coroutineScope {
        val membros = async {
            runCatching { col("members").get().await().documents }.getOrDefault(emptyList()).mapNotNull { d ->
                val cats = d.lista("categoryIds")
                val roles = d.lista("roles").ifEmpty { listOf("atleta") }
                if ("atleta" !in roles || cats.none { it in categorias }) return@mapNotNull null
                val status = d.getString("status") ?: "pendente"
                if (status != "ativo") return@mapNotNull null
                Integrante(
                    id = d.id, nome = d.getString("name")?.ifBlank { null } ?: d.getString("nickname") ?: "Atleta",
                    foto = d.getString("photoURL").orEmpty(), birthDate = d.getString("birthDate"),
                    categoryIds = cats, temConta = true, uid = d.id, status = status,
                )
            }
        }
        val semConta = async {
            runCatching { col("athletes").get().await().documents }.getOrDefault(emptyList()).mapNotNull { d ->
                val cats = d.lista("categoryIds")
                if (cats.none { it in categorias }) return@mapNotNull null
                Integrante(
                    id = "a:" + d.id, nome = d.getString("name").orEmpty(), foto = "", birthDate = d.getString("birthDate"),
                    categoryIds = cats, temConta = false, uid = null, status = "ativo",
                )
            }
        }
        // Nome e foto do perfil (users) para quem tem conta
        val lista = membros.await()
        val perfis = runCatching { perfisDe(lista.map { it.id }.toSet()) }.getOrDefault(emptyMap())
        (lista.map { m ->
            val p = perfis[m.id]
            // Nascimento também vem do perfil: o members só guarda o do cadastro.
            m.copy(
                nome = p?.displayName ?: m.nome,
                foto = p?.photoURL?.ifBlank { null } ?: m.foto,
                birthDate = p?.birthDate ?: m.birthDate?.ifBlank { null },
            )
        } + semConta.await()).sortedBy { it.nome.lowercase() }
    }

    // ------------------------------------------------------------ chamada

    private fun idChamada(cat: String, data: String) = "${cat}_$data"

    suspend fun chamada(cat: String, data: String): Chamada? {
        val d = col("attendance").document(idChamada(cat, data)).get().await()
        if (!d.exists()) return null
        return Chamada(cat, data, d.lista("presentes").toSet(), d.getLong("total")?.toInt() ?: 0, d.getString("observacao").orEmpty())
    }

    suspend fun salvarChamada(c: Chamada, uid: String) {
        col("attendance").document(idChamada(c.categoryId, c.data)).set(
            mapOf(
                "categoryId" to c.categoryId,
                "date" to c.data,
                "presentes" to c.presentes.toList(),
                "total" to c.total,
                "observacao" to c.observacao.trim(),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).semEsperar()
    }

    /** Chamadas das categorias desde uma data (para presença da turma). */
    suspend fun chamadas(categorias: Collection<String>, desde: LocalDate): List<Chamada> {
        if (categorias.isEmpty()) return emptyList()
        return categorias.chunked(10).flatMap { parte ->
            col("attendance").whereIn("categoryId", parte).get().await().documents.mapNotNull { d ->
                val data = d.getString("date") ?: return@mapNotNull null
                if (data < desde.toString()) return@mapNotNull null
                Chamada(d.getString("categoryId").orEmpty(), data, d.lista("presentes").toSet(), d.getLong("total")?.toInt() ?: 0, d.getString("observacao").orEmpty())
            }
        }.sortedByDescending { it.data }
    }

    // ------------------------------------------------------------ planos

    suspend fun planos(categorias: Collection<String>): List<PlanoTreino> {
        if (categorias.isEmpty()) return emptyList()
        return categorias.chunked(10).flatMap { parte ->
            col("plans").whereIn("categoryId", parte).get().await().documents.map { it.toPlano() }
        }.sortedByDescending { it.data }
    }

    suspend fun plano(id: String): PlanoTreino? =
        col("plans").document(id).get().await().takeIf { it.exists() }?.toPlano()

    private fun DocumentSnapshot.toPlano(): PlanoTreino {
        @Suppress("UNCHECKED_CAST")
        val blocos = (get("blocos") as? List<Map<String, Any?>>).orEmpty().map {
            BlocoTreino(it["nome"] as? String ?: "", (it["minutos"] as? Number)?.toInt() ?: 0, it["descricao"] as? String ?: "")
        }
        return PlanoTreino(
            id, getString("categoryId").orEmpty(), getString("date").orEmpty(), getString("titulo").orEmpty(), getString("objetivo").orEmpty(), blocos,
            hora = getString("hora").orEmpty(),
            status = getString("status").orEmpty(), presentes = getLong("presentes")?.toInt(), total = getLong("total")?.toInt(),
        )
    }

    /** Finalizar treino: a chamada (presença) e o plano marcado como realizado. */
    suspend fun finalizarTreino(p: PlanoTreino, presentes: Set<String>, total: Int, observacao: String, uid: String) {
        salvarChamada(Chamada(p.categoryId, p.data, presentes, total, observacao), uid)
        col("plans").document(p.id).update(
            mapOf(
                "status" to "realizado",
                "realizadoEm" to FieldValue.serverTimestamp(),
                "presentes" to presentes.size,
                "total" to total,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).semEsperar()
    }

    /** Dias em que a pessoa estava na chamada de alguma das turmas dela (contam na sequência). */
    suspend fun diasDePresenca(uid: String, categorias: Collection<String>): List<LocalDate> =
        chamadas(categorias, LocalDate.now(ZONA).minusDays(400))
            .filter { uid in it.presentes }
            .mapNotNull { runCatching { LocalDate.parse(it.data) }.getOrNull() }

    suspend fun salvarPlano(p: PlanoTreino, uid: String): String {
        val ref = if (p.id.isBlank()) col("plans").document() else col("plans").document(p.id)
        val dados = mutableMapOf<String, Any?>(
            "categoryId" to p.categoryId,
            "date" to p.data,
            "hora" to p.hora,
            "titulo" to p.titulo.trim(),
            "objetivo" to p.objetivo.trim(),
            "blocos" to p.blocos.filter { it.nome.isNotBlank() }.map { mapOf("nome" to it.nome.trim(), "minutos" to it.minutos, "descricao" to it.descricao.trim()) },
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (p.id.isBlank()) { dados["createdBy"] = uid; dados["createdAt"] = FieldValue.serverTimestamp() }
        ref.set(dados, SetOptions.merge()).semEsperar()
        return ref.id
    }

    suspend fun excluirPlano(id: String) {
        col("plans").document(id).delete().await()
    }

    // ------------------------------------------------------------ desafios e treinos da turma

    /** Recordes de desafio por uid (challenge_results é de leitura pública). */
    suspend fun recordesDe(uids: Collection<String>): Map<String, Map<String, Recorde>> {
        val res = mutableMapOf<String, Map<String, Recorde>>()
        uids.toList().chunked(30).forEach { parte ->
            val docs = db.collection("challenge_results").whereIn("uid", parte).get().await().documents
            docs.groupBy { it.getString("uid").orEmpty() }.forEach { (uid, lista) ->
                var best = emptyMap<String, Recorde>()
                lista.forEach { d ->
                    val des = desafio(d.getString("challengeId")) ?: return@forEach
                    best = mesclar(best, des, d.getLong("value")?.toInt(), d.getLong("stars")?.toInt() ?: 0)
                }
                res[uid] = best
            }
        }
        return res
    }

    /** Treinos com câmera nos últimos dias, por uid. */
    suspend fun treinosDe(uids: Collection<String>, desde: LocalDate): Map<String, Int> {
        val limite = Timestamp(Date.from(desde.atStartOfDay(ZONA).toInstant()))
        val res = mutableMapOf<String, Int>()
        uids.toList().chunked(30).forEach { parte ->
            db.collection("training_sessions").whereIn("uid", parte).get().await().documents.forEach { d ->
                if (d.getString("mode") == MODO_GUIADO) return@forEach
                val quando = d.getTimestamp("createdAt") ?: d.getTimestamp("timestamp")
                if (quando != null && quando < limite) return@forEach
                val u = d.getString("uid").orEmpty()
                res[u] = (res[u] ?: 0) + 1
            }
        }
        return res
    }

}

/** Próximo treino planejado (hoje ou depois) das turmas do atleta, com a turma (horário e local). */
suspend fun proximoTreinoDe(categorias: Collection<String>, orgId: String = OrgRepository.ORG_ID): Pair<PlanoTreino, CategoriaGestao?>? {
    if (categorias.isEmpty()) return null
    val repo = GestaoRepository(orgId)
    val hoje = java.time.LocalDate.now(ZONA).toString()
    val plano = repo.planos(categorias).filter { it.data >= hoje }.minByOrNull { it.data } ?: return null
    val turma = runCatching { repo.categorias().firstOrNull { it.id == plano.categoryId } }.getOrNull()
    return plano to turma
}

/** "19h", "19:30", "19h30 às 21h" → "19:00" / "19:30"; senão null. Espelho de web/src/lib/hora.js. */
fun horaDoTexto(t: String?): String? {
    val m = Regex("""(\d{1,2})\s*(?:h|:)\s*(\d{2})?""", RegexOption.IGNORE_CASE).find(t.orEmpty()) ?: return null
    val h = m.groupValues[1].toInt()
    if (h > 23) return null
    return "%02d:%s".format(h, m.groupValues[2].ifBlank { "00" })
}

/** Quando é o treino: "às 19:00" se o plano tem hora; senão o horário da turma. */
fun horaDoPlano(p: PlanoTreino, horarioTurma: String?): String? =
    if (p.hora.isNotBlank()) "às ${p.hora}" else horarioTurma?.takeIf { it.isNotBlank() }
