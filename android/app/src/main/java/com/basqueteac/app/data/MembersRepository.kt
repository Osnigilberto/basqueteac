package com.basqueteac.app.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.Period

/** Um membro como a administração vê (lista de Membros). */
data class MemberRow(
    val uid: String,
    val name: String,
    val nickname: String,
    val email: String,
    val photoURL: String,
    val birthDate: String?,
    /** null = idade não informada. */
    val menor: Boolean?,
    val roles: List<String>,
    val status: String,
    val categoryIds: List<String>,
    val suggestedCategoryId: String?,
) {
    val idade: Int? get() = birthDate?.let {
        runCatching { Period.between(LocalDate.parse(it.take(10)), LocalDate.now()).years }.getOrNull()
    }
    val displayName get() = name.ifBlank { nickname.ifBlank { email.substringBefore('@') } }
}

/** Status de quem foi aprovado mas é menor: só libera com a autorização do responsável. */
const val STATUS_AGUARDANDO_RESPONSAVEL = "aguardando_responsavel"

/**
 * Leitura e aprovação de membros. As regras do Firestore só deixam a
 * administração gravar aqui (isAdmin), então nada disso funciona para os demais.
 */
class MembersRepository(private val orgId: String = OrgRepository.ORG_ID) {

    private val db get() = FirebaseFirestore.getInstance()
    private val col get() = db.collection("organizations/$orgId/members")

    @Suppress("UNCHECKED_CAST")
    suspend fun list(): List<MemberRow> = col.get().await().documents.map { d ->
        MemberRow(
            uid = d.id,
            name = d.getString("name").orEmpty(),
            nickname = d.getString("nickname").orEmpty(),
            email = d.getString("email").orEmpty(),
            photoURL = d.getString("photoURL").orEmpty(),
            birthDate = d.getString("birthDate"),
            menor = d.getBoolean("menor"),
            roles = (d.get("roles") as? List<String>).orEmpty().ifEmpty { listOf("atleta") },
            status = d.getString("status") ?: "pendente",
            categoryIds = (d.get("categoryIds") as? List<String>).orEmpty(),
            suggestedCategoryId = d.getString("suggestedCategoryId"),
        )
    }.sortedBy { it.displayName.lowercase() }

    /** Todas as categorias (ligadas e desligadas), para escolher na aprovação. */
    suspend fun allCategories(): List<Category> =
        db.collection("organizations/$orgId/categories").get().await().documents.map { d ->
            Category(
                id = d.id,
                name = d.getString("name") ?: d.id,
                idade = d.getString("idade").orEmpty(),
                foco = d.getString("foco").orEmpty(),
                active = d.getBoolean("active") == true,
                order = d.getLong("order")?.toInt() ?: 0,
            )
        }.sortedBy { it.order }

    /**
     * Aprova (ou atualiza) um membro. Menor de idade fica aguardando a
     * autorização do responsável e ainda não ganha acesso.
     */
    suspend fun save(uid: String, roles: List<String>, categoryIds: List<String>, menor: Boolean, approverUid: String) {
        val status = if (menor) STATUS_AGUARDANDO_RESPONSAVEL else "ativo"
        col.document(uid).set(
            mapOf(
                "roles" to roles,
                "categoryIds" to categoryIds,
                "menor" to menor,
                "status" to status,
                "approvedBy" to approverUid,
                "approvedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    /** Descarta um cadastro (não mexe no perfil antigo em `users`). */
    suspend fun discard(uid: String) {
        col.document(uid).delete().await()
    }
}
