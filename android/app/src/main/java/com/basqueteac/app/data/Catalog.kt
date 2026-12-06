package com.basqueteac.app.data

import android.content.Context
import org.json.JSONObject

/** Categoria da associação (faixa × gênero), igual ao web. */
data class Category(
    val id: String,
    val name: String,
    val idade: String,
    val foco: String,
    val active: Boolean,
    val order: Int,
)

/**
 * Lê shared/catalog/categories.json, que o Gradle copia para os assets.
 * É a mesma fonte usada pelo web, então os dois apps nunca divergem.
 */
object Catalog {
    fun defaultCategories(context: Context): List<Category> {
        val json = context.assets.open("catalog/categories.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val groups = root.getJSONArray("ageGroups")
        val genders = root.getJSONArray("genders")
        val initiallyActive = root.getJSONArray("initiallyActive").let { arr -> List(arr.length()) { arr.getString(it) }.toSet() }

        val list = mutableListOf<Category>()
        for (gi in 0 until groups.length()) {
            val group = groups.getJSONObject(gi)
            for (gj in 0 until genders.length()) {
                val gender = genders.getJSONObject(gj)
                val id = "${group.getString("id")}-${gender.getString("id")}"
                list += Category(
                    id = id,
                    name = "${group.getString("name")} ${gender.getString("name")}",
                    idade = group.getString("idade"),
                    foco = group.getString("foco"),
                    active = id in initiallyActive,
                    order = gi * genders.length() + gj,
                )
            }
        }
        return list
    }
}
