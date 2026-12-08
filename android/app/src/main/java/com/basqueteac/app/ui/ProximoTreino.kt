package com.basqueteac.app.ui

import com.basqueteac.app.data.GestaoRepository
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.basqueteac.app.data.Animacoes
import com.basqueteac.app.data.BancoExercicios
import com.basqueteac.app.data.CategoriaGestao
import com.basqueteac.app.data.Exercicio
import com.basqueteac.app.data.PlanoTreino
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.proximoTreinoDe
import com.basqueteac.app.ui.gestao.JanelaQuadra
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** "Hoje", "Amanhã" ou "Quinta, 11/12" (igual ao site). */
internal fun quandoTreino(iso: String): String {
    val dia = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return iso
    val hoje = LocalDate.now(ZONA)
    return when (dia) {
        hoje -> "Hoje"
        hoje.plusDays(1) -> "Amanhã"
        else -> dia.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")).substringBefore('-')
            .replaceFirstChar { it.uppercase() } + ", %02d/%02d".format(dia.dayOfMonth, dia.monthValue)
    }
}

/** Próximo treino planejado pela comissão, no Início do atleta. Some se não houver. */
@Composable
internal fun ProximoTreino(categorias: List<String>) {
    var dados by remember { mutableStateOf<Pair<PlanoTreino, CategoriaGestao?>?>(null) }
    LaunchedEffect(categorias) { dados = runCatching { proximoTreinoDe(categorias) }.getOrNull() }
    dados?.let { (p, t) -> CartaoProximoTreino(p, t) }
}

/** O cartão: data, turma, objetivo e, tocando, os blocos com os exercícios animados. */
@Composable
internal fun CartaoProximoTreino(p: PlanoTreino, turma: CategoriaGestao?, titulo: String = "Próximo treino", abertoAntes: Boolean = false) {
    val ctx = LocalContext.current
    var aberto by remember(p.id) { mutableStateOf(abertoAntes) }
    var vendo by remember { mutableStateOf<Exercicio?>(null) }
    val banco = remember { BancoExercicios.de(ctx) }
    val anims = remember { Animacoes.de(ctx) }
    val cor = MaterialTheme.colorScheme.secondary

    Secao(
        Icons.Filled.FitnessCenter, titulo,
        extra = { turma?.name?.takeIf { it.isNotBlank() }?.let { Selinho(it, cor) } },
        onClick = { aberto = !aberto },
    ) {
        Text(
            listOfNotNull(quandoTreino(p.data), turma?.horario?.takeIf { it.isNotBlank() }).joinToString(" · "),
            color = cor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
        )
        Text(p.titulo.ifBlank { "Treino" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (p.objetivo.isNotBlank()) Text(p.objetivo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                listOfNotNull(
                    turma?.local?.takeIf { it.isNotBlank() },
                    p.minutos.takeIf { it > 0 }?.let { "$it min" },
                    "${p.blocos.size} " + if (p.blocos.size == 1) "bloco" else "blocos",
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
            )
            Icon(if (aberto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = if (aberto) "Fechar blocos" else "Ver blocos")
        }
        if (aberto) {
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                p.blocos.forEach { b ->
                    Column(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(10.dp),
                    ) {
                        Row {
                            Text(b.nome, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (b.minutos > 0) Text("${b.minutos} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (b.descricao.isNotBlank()) Text(b.descricao, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        // Mesma regra do Planejar treino: exercícios do banco citados como "Nome ("
                        banco.exercicios.filter { it.id in anims && b.descricao.contains("${it.nome} (") }.forEach { e ->
                            TextButton(onClick = { vendo = e }) {
                                Icon(Icons.Filled.PlayCircle, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("${e.nome} na quadra")
                            }
                        }
                    }
                }
            }
        }
    }
    vendo?.let { e -> anims[e.id]?.let { JanelaQuadra(e, it) { vendo = null } } }
}

/**
 * Aba Treinos → "Do time": os planos da comissão (próximos e os 10 anteriores).
 * Técnico/admin veem todas as turmas ativas e têm o atalho para o Planejar treino.
 */
@Composable
internal fun TreinosDoTime(gestor: Boolean, minhas: List<String>) {
    val nav = LocalNav.current
    var dados by remember { mutableStateOf<Pair<List<PlanoTreino>, Map<String, CategoriaGestao>>?>(null) }
    LaunchedEffect(gestor, minhas) {
        dados = runCatching {
            val repo = GestaoRepository()
            val cats = repo.categorias()
            val ids = if (gestor) (cats.filter { it.active }.map { it.id } + minhas).distinct() else minhas
            repo.planos(ids) to cats.associateBy { it.id }
        }.getOrDefault(emptyList<PlanoTreino>() to emptyMap())
    }
    val hoje = LocalDate.now(ZONA).toString()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
        if (gestor) item {
            OutlinedButton(onClick = { nav.abrir("planos") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Planejar treino")
            }
        }
        val d = dados
        if (d == null) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            return@LazyColumn
        }
        val (planos, turmas) = d
        val proximos = planos.filter { it.data >= hoje }.sortedBy { it.data }
        val passados = planos.filter { it.data < hoje }.sortedByDescending { it.data }.take(10)
        if (planos.isEmpty()) item {
            TextoVazio(
                if (gestor) "Nenhum treino planejado ainda. Toque em Planejar treino para montar o primeiro."
                else "A comissão ainda não planejou treinos para a sua turma.",
                Modifier.padding(horizontal = 20.dp),
            )
        }
        if (proximos.isNotEmpty()) item { RotuloGrupo("Próximos") }
        itemsIndexed(proximos, key = { _, p -> p.id }) { i, p ->
            CartaoProximoTreino(p, turmas[p.categoryId], titulo = if (i == 0) "Próximo treino" else "Treino", abertoAntes = i == 0)
        }
        if (passados.isNotEmpty()) item { RotuloGrupo("Anteriores") }
        items(passados, key = { it.id }) { p -> CartaoProximoTreino(p, turmas[p.categoryId], titulo = "Treino anterior") }
    }
}
