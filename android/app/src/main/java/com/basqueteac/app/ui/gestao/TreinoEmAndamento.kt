package com.basqueteac.app.ui.gestao

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.Animacoes
import com.basqueteac.app.data.BancoExercicios
import com.basqueteac.app.data.Exercicio
import com.basqueteac.app.data.GestaoRepository
import com.basqueteac.app.data.Integrante
import com.basqueteac.app.data.PlanoTreino
import com.basqueteac.app.ui.BotaoPrincipal
import com.basqueteac.app.ui.Campo
import com.basqueteac.app.ui.Foto
import com.basqueteac.app.ui.LocalNav
import com.basqueteac.app.ui.RotuloGrupo
import com.basqueteac.app.ui.TelaInterna
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import com.basqueteac.app.ui.ler
import com.basqueteac.app.ui.quandoTreino
import com.basqueteac.app.ui.tituloDe
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val VERDE = Color(0xFF34C759)

/**
 * Treino em andamento (comissão): os exercícios do plano em sequência com cronômetro,
 * a presença da turma e a observação. "Finalizar treino" salva a chamada do dia e marca
 * o plano como realizado (status, realizadoEm, presentes, total).
 */
@Composable
internal fun TreinoEmAndamento(state: AppState.SignedIn, planoId: String) {
    val repo = remember { GestaoRepository() }
    val ctx = LocalContext.current
    val nav = LocalNav.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val banco = remember { BancoExercicios.de(ctx) }
    val anims = remember { Animacoes.de(ctx) }
    var plano by remember { mutableStateOf<PlanoTreino?>(null) }
    var erro by remember { mutableStateOf(false) }
    var nomeTurma by remember { mutableStateOf("") }
    var turma by remember { mutableStateOf<List<Integrante>?>(null) }
    var presentes by remember { mutableStateOf(setOf<String>()) }
    var obs by remember { mutableStateOf("") }
    var salvando by remember { mutableStateOf(false) }
    LaunchedEffect(planoId) {
        val p = runCatching { repo.plano(planoId) }.getOrNull()
        if (p == null) { erro = true; return@LaunchedEffect }
        plano = p
        nomeTurma = runCatching { repo.categorias().firstOrNull { it.id == p.categoryId }?.name }.getOrNull().orEmpty()
        runCatching { repo.chamada(p.categoryId, p.data) }.getOrNull()?.let { presentes = it.presentes; obs = it.observacao }
        turma = runCatching { repo.turma(listOf(p.categoryId)) }.getOrDefault(emptyList())
    }
    val p = plano
    val passos = remember(p) { p?.let { banco.ler(it).etapas.flatMap { (et, l) -> l.map { et to it } } }.orEmpty() }

    TelaInterna(
        "Treino em andamento", nomeTurma.ifBlank { "Comissão técnica" },
        rodape = {
            BotaoPrincipal("Finalizar treino", {
                val pl = plano ?: return@BotaoPrincipal
                salvando = true
                scope.launch {
                    runCatching { repo.finalizarTreino(pl, presentes, turma.orEmpty().size, obs, state.uid) }
                        .onSuccess { aviso("Treino finalizado: ${presentes.size} presentes"); nav.voltar() }
                        .onFailure { aviso("Não foi possível salvar. Confira a conexão.") }
                    salvando = false
                }
            }, enabled = p != null && turma != null, ocupado = salvando, icone = Icons.Filled.CheckCircle)
        },
    ) {
        if (erro) return@TelaInterna TextoVazio("Plano não encontrado.", Modifier.padding(20.dp))
        if (p == null) return@TelaInterna Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val t = turma
        LazyColumn(Modifier.weight(1f)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(quandoTreino(p.data), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    Text(banco.tituloDe(p, banco.ler(p)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (p.objetivo.isNotBlank()) Text(p.objetivo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (passos.isNotEmpty()) item { PainelExercicios(passos, anims) }
            item {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RotuloGrupo("Presença · ${presentes.size}/${t?.size ?: 0}", Modifier.weight(1f))
                    if (!t.isNullOrEmpty()) TextButton(onClick = { presentes = if (presentes.size == t.size) emptySet() else t.map { it.id }.toSet() }) {
                        Text(if (presentes.size == t.size) "Limpar" else "Todos")
                    }
                }
            }
            if (t == null) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            else if (t.isEmpty()) item { TextoVazio("Nenhum atleta nesta turma. Aprove membros ou cadastre atletas em Atletas.", Modifier.padding(horizontal = 20.dp)) }
            else items(t, key = { it.id }) { a ->
                val marcado = a.id in presentes
                Row(
                    Modifier.fillMaxWidth().clickable { presentes = if (marcado) presentes - a.id else presentes + a.id }
                        .background(if (marcado) VERDE.copy(alpha = 0.08f) else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Foto(a.nome, a.foto, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(a.nome, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Checkbox(marcado, { presentes = if (marcado) presentes - a.id else presentes + a.id })
                }
            }
            item { Campo(obs, { obs = it }, "Observação do treino (opcional)", Modifier.padding(16.dp), linhas = 2) }
        }
    }
}

/** Exercício atual com cronômetro (minutos do exercício), anterior/próximo e a animação. */
@Composable
private fun PainelExercicios(passos: List<Pair<String, Exercicio>>, anims: Map<String, com.basqueteac.app.data.Animacao>) {
    var i by remember { mutableIntStateOf(0) }
    val (etapa, e) = passos[i]
    val total = e.minutos.coerceAtLeast(1) * 60
    var resta by remember(i) { mutableIntStateOf(total) }
    var rodando by remember(i) { mutableStateOf(false) }
    var vendo by remember { mutableStateOf(false) }
    LaunchedEffect(i, rodando) {
        while (rodando && resta > 0) { delay(1000); resta-- }
        if (resta == 0) rodando = false
    }
    val cor = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Exercício ${i + 1} de ${passos.size} · $etapa", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(e.nome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(e.descricao, style = MaterialTheme.typography.bodyMedium)
            if (e.dica.isNotBlank()) Text("Dica: ${e.dica}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "%d:%02d".format(resta / 60, resta % 60),
                style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                color = if (resta == 0) VERDE else MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { i-- }, enabled = i > 0) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Exercício anterior") }
                FilledTonalButton(onClick = { if (resta == 0) resta = total; rodando = !rodando }) {
                    Icon(if (rodando) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (rodando) "Pausar" else if (resta in 1 until total) "Continuar" else "Começar")
                }
                IconButton(onClick = { i++ }, enabled = i < passos.size - 1) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próximo exercício") }
            }
            if (e.id in anims) TextButton(onClick = { vendo = true }) {
                Icon(Icons.Filled.PlayCircle, null, Modifier.size(18.dp), tint = cor); Spacer(Modifier.width(6.dp)); Text("Ver na quadra", color = cor)
            }
        }
    }
    if (vendo) anims[e.id]?.let { JanelaQuadra(e, it) { vendo = false } }
}
