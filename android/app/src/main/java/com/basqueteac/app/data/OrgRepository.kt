package com.basqueteac.app.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Papel do usuário na associação: organizations/{orgId}/members/{uid}. */
data class Member(
    val role: String,
    val categoryIds: List<String>,
    val athleteIds: List<String>,
)

/**
 * Leituras da associação no Firestore. Mesmas coleções e regras do web.
 * O Firestore do Android guarda cache offline por padrão, então o que já foi
 * aberto continua disponível no ginásio sem internet.
 */
class OrgRepository(private val context: Context) {

    private val db get() = FirebaseFirestore.getInstance()

    suspend fun member(uid: String, orgId: String = ORG_ID): Member? {
        val snap = db.document("organizations/$orgId/members/$uid").get().await()
        if (!snap.exists()) return null
        @Suppress("UNCHECKED_CAST")
        return Member(
            role = snap.getString("role") ?: "atleta",
            categoryIds = (snap.get("categoryIds") as? List<String>).orEmpty(),
            athleteIds = (snap.get("athleteIds") as? List<String>).orEmpty(),
        )
    }

    /** Categorias ativas; sem a org criada (seed) ou sem permissão, usa o catálogo. */
    suspend fun activeCategories(orgId: String = ORG_ID): List<Category> = runCatching {
        val snap = db.collection("organizations/$orgId/categories")
            .whereEqualTo("active", true)
            .get().await()
        snap.documents.map { d ->
            Category(
                id = d.id,
                name = d.getString("name") ?: d.id,
                idade = d.getString("idade").orEmpty(),
                foco = d.getString("foco").orEmpty(),
                active = true,
                order = d.getLong("order")?.toInt() ?: 0,
            )
        }.sortedBy { it.order }
    }.getOrNull()?.takeIf { it.isNotEmpty() }
        ?: Catalog.defaultCategories(context).filter { it.active }

    companion object {
        /** Por enquanto o app serve só a Farmers (igual ao web). */
        const val ORG_ID = "farmers"
    }
}
