package com.basqueteac.app.ui

import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.basqueteac.app.data.DESAFIOS
import com.basqueteac.app.data.Filho
import com.basqueteac.app.data.ResponsavelRepository
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.averages
import com.basqueteac.app.data.playerLog
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val VERDE_OK = Color(0xFF1F8A3A)
private val DIA_SEMANA = DateTimeFormatter.ofPattern("EEE, d/MM", PT_BR)
private val DATA_COMPLETA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR)

private fun dia(iso: String) = runCatching { LocalDate.parse(iso).format(DIA_SEMANA).replaceFirstChar { it.uppercase() } }.getOrDefault(iso)

/** Resumo dos filhos no Perfil do responsável. */
@Composable
internal fun MeusFilhos(state: AppState.SignedIn) {
    val nav = LocalNav.current
    val ids = state.member?.athleteIds.orEmpty()
    var filhos by remember { mutableStateOf<List<Filho>?>(null) }
    LaunchedEffect(ids) { filhos = runCatching { ResponsavelRepository().filhos(ids) }.getOrDefault(emptyList()) }

    Secao(Icons.Filled.FamilyRestroom, "Meus filhos") {
        val l = filhos
        when {
            ids.isEmpty() -> TextoVazio("Nenhum filho vinculado ainda. Peça à administração da associação para ligar o cadastro do seu filho ao seu.")
            l == null -> Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp)) }
            l.isEmpty() -> TextoVazio("Não foi possível carregar os cadastros agora.")
            else -> l.forEachIndexed { i, f ->
                if (i > 0) HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().clickable { nav.abrir("filho/${f.id}") }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Foto(f.nome, f.foto, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            listOfNotNull(f.idade?.let { "$it anos" }, f.turmas.joinToString(", ") { it.nome }.ifBlank { null }, f.presencaPct?.let { "presença $it%" }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        if (f.aguardandoAutorizacao) Text("Aguardando sua autorização", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilhoScreen(state: AppState.SignedIn, dados: DadosDoGrupo, id: String) {
    val nav = LocalNav.current
    var filho by remember { mutableStateOf<Filho?>(null) }
    var carregando by remember { mutableStateOf(true) }
    var trocandoImagem by remember { mutableStateOf(false) }
    val escopo = androidx.compose.runtime.rememberCoroutineScope()
    val aviso = avisar()
    LaunchedEffect(id) {
        filho = runCatching { ResponsavelRepository().filho(id) }.getOrNull()
        carregando = false
    }
    val f = filho
    TelaInterna(titulo = f?.nome ?: "Meu filho", rotulo = "Meus filhos") {
        if (f == null) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
                if (carregando) CircularProgressIndicator() else TextoVazio("Não foi possível abrir este cadastro. Ele pode não estar vinculado ao seu.")
            }
            return@TelaInterna
        }
        var evolucao by remember { mutableStateOf<List<com.basqueteac.app.data.MesEvolucao>?>(null) }
        LaunchedEffect(f, dados.grupo) {
            evolucao = com.basqueteac.app.data.evolucaoMensal(if (f.temConta) f.id else "a:${f.id}", f.id.takeIf { f.temConta }, f.turmas.map { it.id }, dados.grupo)
        }
        val carreira = remember(dados.grupo, f) { if (f.temConta) dados.grupo?.let { averages(playerLog(it.finished, f.id)) } else null }
        val ultimos = remember(dados.grupo, f) { if (f.temConta) dados.grupo?.let { playerLog(it.finished, f.id).take(5) }.orEmpty() else emptyList() }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Foto(f.nome, f.foto, 84.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(f.nome, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(f.idade?.let { "$it anos" }, if (f.temConta) "tem acesso ao app" else "cadastrado pela comissão").joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Autorização
            item {
                Secao(Icons.Filled.VerifiedUser, "Autorização") {
                    when {
                        f.autorizadoEm != null -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).background(VERDE_OK, RoundedCornerShape(50)))
                                Spacer(Modifier.width(8.dp))
                                Text("Autorizado em ${f.autorizadoEm.toInstant().atZone(ZONA).format(DATA_COMPLETA)}", style = MaterialTheme.typography.bodyLarge)
                            }
                            val imagem = f.usoDeImagem == true
                            Text(
                                if (imagem) "Uso de imagem autorizado (fotos e vídeos nas redes da associação)." else "Uso de imagem não autorizado (a foto não aparece no cartão de MVP).",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                            )
                            androidx.compose.material3.TextButton(
                                enabled = !trocandoImagem,
                                onClick = {
                                    trocandoImagem = true
                                    escopo.launch {
                                        runCatching { com.basqueteac.app.data.Avisos.autorizarImagem(f.id, !imagem) }
                                            .onSuccess { filho = f.copy(usoDeImagem = it) }
                                            .onFailure { aviso(it.message ?: "Não foi possível salvar.") }
                                        trocandoImagem = false
                                    }
                                },
                            ) { Text(if (trocandoImagem) "Salvando..." else if (imagem) "Retirar autorização de imagem" else "Autorizar uso de imagem") }
                        }
                        f.aguardandoAutorizacao -> TextoVazio("Aguardando sua autorização. A associação envia um link pelo WhatsApp; ao confirmar, o acesso ao app é liberado.")
                        else -> TextoVazio("Cadastro ativo na associação.")
                    }
                }
            }
            // Turma e próximo treino
            item {
                Secao(Icons.Filled.CalendarMonth, "Turma e treinos") {
                    if (f.turmas.isEmpty()) TextoVazio("Ainda sem categoria definida.")
                    f.turmas.forEach { t ->
                        Text(t.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val quando = listOf(t.dias, t.horario).filter { it.isNotBlank() }.joinToString(" · ")
                        if (quando.isNotBlank()) Text(quando, style = MaterialTheme.typography.bodyMedium)
                        if (t.local.isNotBlank()) Text(t.local, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                    }
                    f.proximoPlano?.let { p ->
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        Text("Próximo treino planejado · ${dia(p.data)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Text(p.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                        if (p.objetivo.isNotBlank()) Text(p.objetivo, style = MaterialTheme.typography.bodyMedium)
                        if (p.blocos.isNotEmpty()) Text(
                            p.blocos.joinToString(" · ") { "${it.nome} (${it.minutos} min)" },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            // Presença
            item {
                Secao(Icons.Filled.EventAvailable, "Presença · últimos 90 dias") {
                    val pct = f.presencaPct
                    if (pct == null) {
                        TextoVazio("Nenhuma chamada registrada nesse período.")
                    } else {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("$pct%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = if (pct >= 75) VERDE_OK else MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text("${f.presencas.count { it.presente }} de ${f.presencas.size} treinos", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
                        }
                        LinearProgressIndicator(progress = { pct / 100f }, Modifier.fillMaxWidth().height(8.dp), color = if (pct >= 75) VERDE_OK else MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(10.dp))
                        f.presencas.take(10).forEach { p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(dia(p.data), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Selinho(if (p.presente) "Presente" else "Faltou", if (p.presente) VERDE_OK else MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
            item {
                Secao(Icons.Filled.CalendarMonth, "Evolução · últimos 6 meses") {
                    if (evolucao == null) TextoVazio("Carregando...") else EvolucaoMensal(evolucao!!, semConta = !f.temConta)
                }
            }
            if (f.temConta) {
                item {
                    Secao(Icons.Filled.SportsBasketball, "Jogos", onClick = { nav.abrir("atleta/${f.id}") }) {
                        if (carreira == null) TextoVazio("Ainda não jogou nenhum jogo registrado.")
                        else LinhaDeNumeros(
                            "${carreira.games}" to "jogos", "${carreira.wins}" to "vitórias",
                            carreira.perGame.getValue("points").umaCasa() to "ppg", carreira.perGame.getValue("rebounds").umaCasa() to "rpg",
                        )
                        ultimos.forEach { g ->
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Selinho(if (g.won) "V" else if (g.tied) "E" else "D", if (g.won) VERDE_OK else MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(8.dp))
                                Text("${g.ownTeam} ${g.ownScore} x ${g.oppScore} ${g.oppTeam}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${g.stats["points"] ?: 0} pts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item {
                    Secao(Icons.Filled.FitnessCenter, "Treinos e desafios") {
                        LinhaDeNumeros("${f.treinos30}" to "treinos (30 dias)", "${f.estrelas}" to "estrelas", "${f.recordes.size}" to "desafios")
                        if (f.recordes.isNotEmpty()) Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DESAFIOS.filter { f.recordes.containsKey(it.id) }.forEach { d ->
                                val r = f.recordes.getValue(d.id)
                                Selinho("${d.icone} ${d.titulo} " + "★".repeat(r.estrelas), MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            } else {
                item {
                    Secao(Icons.Filled.Star, "Evolução") {
                        TextoVazio("Seu filho ainda não tem login próprio no app. Com acesso, aparecem aqui os jogos, os treinos com câmera e os desafios. Fale com a comissão.")
                    }
                }
            }
        }
    }
}
