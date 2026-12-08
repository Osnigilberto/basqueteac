package com.basqueteac.app.ui

import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.basqueteac.app.AppState
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter

/** Posições (iguais às do web). */
internal val POSICOES = listOf(
    Triple("PG", "Armador", "Organiza o ataque, fica com a bola na mão na maior parte do tempo e inicia as jogadas."),
    Triple("SG", "Ala-Armador", "Versátil pela quadra, costuma ser bom arremessador e também ajuda a armar jogadas."),
    Triple("SF", "Ala", "Equilíbrio entre ataque e defesa, joga tanto por dentro quanto por fora."),
    Triple("PF", "Ala-Pivô", "Joga mais próximo da cesta, disputa rebotes e ajuda no garrafão."),
    Triple("C", "Pivô", "Fica perto da cesta, disputa rebotes e ajuda a proteger o garrafão."),
)

/** Recorta no centro em quadrado de 480px e comprime em JPEG (como o web). */
private suspend fun prepararFoto(ctx: android.content.Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val original = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, _, _ ->
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    val lado = minOf(original.width, original.height)
    val quadrado = Bitmap.createBitmap(original, (original.width - lado) / 2, (original.height - lado) / 2, lado, lado)
    val final = Bitmap.createScaledBitmap(quadrado, 480, 480, true)
    ByteArrayOutputStream().also { final.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}

@Composable
internal fun EditarPerfilScreen(state: AppState.SignedIn) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val doc = remember { FirebaseFirestore.getInstance().document("users/${state.uid}") }

    var carregado by remember { mutableStateOf(false) }
    var nome by rememberSaveable { mutableStateOf("") }
    var apelido by rememberSaveable { mutableStateOf("") }
    var numero by rememberSaveable { mutableStateOf("") }
    var usoDeImagem by rememberSaveable { mutableStateOf(false) }
    var cidade by rememberSaveable { mutableStateOf("") }
    var nascimento by rememberSaveable { mutableStateOf("") }
    var altura by rememberSaveable { mutableStateOf("") }
    var peso by rememberSaveable { mutableStateOf("") }
    var posicoes by rememberSaveable { mutableStateOf(listOf<String>()) }
    var foto by rememberSaveable { mutableStateOf("") }
    var enviandoFoto by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var ajuda by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val d = runCatching { doc.get().await() }.getOrNull()
        if (d != null && !carregado) {
            nome = d.getString("name") ?: state.name
            apelido = d.getString("nickname").orEmpty()
            numero = d.getLong("numero")?.toString().orEmpty()
            usoDeImagem = d.getBoolean("usoDeImagem") == true
            cidade = d.getString("city").orEmpty()
            nascimento = d.getString("birthDate").orEmpty()
            altura = d.get("height")?.let { (it as? Number)?.toInt()?.toString() ?: it.toString() }.orEmpty()
            peso = d.get("weight")?.let { (it as? Number)?.toInt()?.toString() ?: it.toString() }.orEmpty()
            @Suppress("UNCHECKED_CAST")
            posicoes = (d.get("positions") as? List<String>).orEmpty()
            foto = d.getString("photoURL")?.takeIf { it.isNotBlank() } ?: state.photoUrl
        }
        carregado = true
    }

    // A foto é salva assim que o envio termina (como no web), sem esperar o "Salvar"
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        enviandoFoto = true
        scope.launch {
            runCatching {
                val bytes = prepararFoto(ctx, uri)
                val ref = FirebaseStorage.getInstance().reference.child("avatars/${state.uid}/profile.jpg")
                ref.putBytes(bytes, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
                val url = ref.downloadUrl.await().toString()
                doc.set(mapOf("photoURL" to url, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge()).await()
                url
            }.onSuccess { foto = it; aviso("Foto atualizada!") }
                .onFailure { aviso("Não foi possível enviar a foto. Tente de novo.") }
            enviandoFoto = false
        }
    }

    fun salvar() {
        salvando = true
        scope.launch {
            runCatching {
                doc.set(
                    mapOf(
                        "name" to nome.trim(),
                        "nickname" to apelido.trim(),
                        "numero" to numero.toIntOrNull()?.coerceIn(0, 99),
                        "usoDeImagem" to (usoDeImagem && (runCatching { Period.between(LocalDate.parse(nascimento), LocalDate.now()).years }.getOrDefault(0) >= 18)),
                        "city" to cidade.trim(),
                        "birthDate" to nascimento,
                        "height" to altura.toIntOrNull(),
                        "weight" to peso.toIntOrNull(),
                        "positions" to posicoes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                ).await()
            }.onSuccess {
                aviso("Perfil salvo!")
                nav.voltar()
            }.onFailure {
                aviso("Não foi possível salvar. Confira a conexão.")
                salvando = false
            }
        }
    }

    TelaInterna(
        titulo = "Editar perfil",
        rotulo = "Perfil",
        rodape = { BotaoPrincipal(if (salvando) "Salvando…" else "Salvar perfil", ::salvar, enabled = carregado, ocupado = salvando) },
    ) {
        if (!carregado) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@TelaInterna
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    Foto(apelido.ifBlank { nome }, foto, 84.dp)
                    if (enviandoFoto) CircularProgressIndicator(Modifier.size(84.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    OutlinedButton(
                        onClick = { escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !enviandoFoto,
                    ) {
                        Icon(Icons.Filled.PhotoCamera, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (enviandoFoto) "Enviando…" else "Alterar foto")
                    }
                    Text("Recortada em quadrado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            Campo(nome, { nome = it }, "Nome completo")
            Spacer(Modifier.height(8.dp))
            Campo(apelido, { apelido = it }, "Apelido", placeholder = "Como te chamam na quadra")
            Campo(numero, { v -> numero = v.filter { it.isDigit() }.take(2) }, "Número da camisa", placeholder = "23", numerico = true)
            Spacer(Modifier.height(8.dp))
            Campo(cidade, { cidade = it }, "Cidade")
            Spacer(Modifier.height(8.dp))
            val data = runCatching { LocalDate.parse(nascimento) }.getOrNull()
            OutlinedButton(
                onClick = {
                    val d = data ?: LocalDate.now().minusYears(20)
                    DatePickerDialog(ctx, { _, y, m, dia -> nascimento = LocalDate.of(y, m + 1, dia).toString() }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    data?.let { "Nascimento: ${it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))} · ${Period.between(it, LocalDate.now()).years} anos" }
                        ?: "Data de nascimento",
                    modifier = Modifier.weight(1f),
                )
            }
            // Uso de imagem: adulto decide aqui; menor, só o responsável (consentimento).
            val anos = data?.let { Period.between(it, LocalDate.now()).years }
            Spacer(Modifier.height(8.dp))
            Text("Uso de imagem", style = MaterialTheme.typography.labelLarge)
            if (anos != null && anos >= 18) {
                Row(Modifier.fillMaxWidth().clickable { usoDeImagem = !usoDeImagem }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(usoDeImagem, { usoDeImagem = it })
                    Text(
                        "Autorizo o uso da minha foto em jogos e treinos nas redes sociais da associação (ex.: cartão de MVP). Posso desmarcar quando quiser.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else {
                Text(
                    if (anos == null) "Preencha a data de nascimento." else "Como você é menor de idade, quem autoriza o uso da sua foto é o seu responsável.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(altura, { altura = it.filter(Char::isDigit).take(3) }, "Altura (cm)", Modifier.weight(1f), placeholder = "178", numerico = true)
                Campo(peso, { peso = it.filter(Char::isDigit).take(3) }, "Peso (kg)", Modifier.weight(1f), placeholder = "75", numerico = true)
            }
            Spacer(Modifier.height(16.dp))
            Text("Posições", style = MaterialTheme.typography.labelLarge)
            POSICOES.forEach { (id, rotulo, descricao) ->
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable { posicoes = if (id in posicoes) posicoes - id else posicoes + id },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(id in posicoes, { posicoes = if (id in posicoes) posicoes - id else posicoes + id })
                        Text("$rotulo ($id)", Modifier.weight(1f))
                        IconButton(onClick = { ajuda = if (ajuda == id) null else id }) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, "O que faz $rotulo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (ajuda == id) {
                        Text(
                            descricao,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 48.dp, end = 12.dp, bottom = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
