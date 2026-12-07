package com.basqueteac.app.ui.treino

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.basqueteac.app.ui.Confirmar
import com.basqueteac.app.ui.Secao
import com.basqueteac.app.ui.TextoVazio
import com.basqueteac.app.ui.avisar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Preferências do treino lembradas no aparelho (mesmas do site): mão dominante e gravar vídeo. */
internal object PrefsTreino {
    private fun p(ctx: Context) = ctx.getSharedPreferences("treinos", Context.MODE_PRIVATE)
    fun mao(ctx: Context): String = p(ctx).getString("mao", "right") ?: "right"
    fun salvarMao(ctx: Context, mao: String) = p(ctx).edit().putString("mao", mao).apply()
    fun gravar(ctx: Context): Boolean = p(ctx).getBoolean("gravar_video", true)
    fun salvarGravar(ctx: Context, sim: Boolean) = p(ctx).edit().putBoolean("gravar_video", sim).apply()
    fun modoHandles(ctx: Context): String = p(ctx).getString("modo_handles", "livre") ?: "livre"
    fun salvarModoHandles(ctx: Context, modo: String) = p(ctx).edit().putString("modo_handles", modo).apply()
}

/** Vídeo de treino guardado no aparelho: o .mp4 e um .json ao lado com os dados para a lista. */
internal data class VideoSalvo(val arquivo: File, val uid: String, val titulo: String, val reps: Int, val criadoEm: Long) {
    val tamanho get() = arquivo.length()
}

/**
 * Vídeos dos treinos. Ficam só no aparelho (pasta privada do app): o atleta assiste,
 * compartilha ou salva na galeria quando quiser. Nada vai para a internet.
 */
internal object VideosTreino {
    private fun pasta(ctx: Context) = File(ctx.filesDir, "videos").apply { mkdirs() }

    /** Arquivo novo para a próxima gravação. */
    fun novoArquivo(ctx: Context) =
        File(pasta(ctx), "treino-farmers-${java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))}.mp4")

    private fun dados(f: File) = File(f.parentFile, f.nameWithoutExtension + ".json")

    /** Liga o vídeo ao treino salvo (só então ele aparece em "Meus vídeos"). */
    fun guardar(f: File, uid: String, titulo: String, reps: Int) {
        dados(f).writeText(
            JSONObject().put("uid", uid).put("titulo", titulo).put("reps", reps).put("criadoEm", f.lastModified()).toString(),
        )
    }

    fun listar(ctx: Context, uid: String): List<VideoSalvo> {
        val agora = System.currentTimeMillis()
        return pasta(ctx).listFiles { f -> f.extension == "mp4" }.orEmpty().mapNotNull { f ->
            val j = dados(f)
            if (!j.exists()) {
                // Gravação de um treino que não foi salvo (app fechado no meio): limpa depois de um dia
                if (agora - f.lastModified() > 86_400_000L) f.delete()
                return@mapNotNull null
            }
            runCatching {
                val o = JSONObject(j.readText())
                VideoSalvo(f, o.getString("uid"), o.optString("titulo", "Treino"), o.optInt("reps"), o.optLong("criadoEm", f.lastModified()))
            }.getOrNull()?.takeIf { it.uid == uid }
        }.sortedByDescending { it.criadoEm }
    }

    fun apagar(f: File) {
        dados(f).delete()
        f.delete()
    }

    private fun uri(ctx: Context, f: File) = FileProvider.getUriForFile(ctx, "${ctx.packageName}.arquivos", f)

    fun assistir(ctx: Context, f: File) {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri(ctx, f), "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }

    fun compartilhar(ctx: Context, f: File) {
        val uri = uri(ctx, f)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Meu treino no Farmers 🏀")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(envio, "Compartilhar vídeo do treino"))
    }

    /** Copia para a galeria (pasta Filmes/Farmers). Android 10+ não pede permissão. */
    val podeSalvarNaGaleria get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    suspend fun salvarNaGaleria(ctx: Context, f: File): Boolean = withContext(Dispatchers.IO) {
        if (!podeSalvarNaGaleria) return@withContext false
        runCatching {
            val valores = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, f.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Farmers")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, valores) ?: return@runCatching false
            ctx.contentResolver.openOutputStream(uri)?.use { out -> f.inputStream().use { it.copyTo(out) } }
            true
        }.getOrDefault(false)
    }
}

internal fun tamanhoLegivel(bytes: Long): String =
    if (bytes >= 1_000_000_000) String.format(Locale.US, "%.1f GB", bytes / 1e9)
    else String.format(Locale.US, "%.1f MB", maxOf(0.1, bytes / 1e6))

private val QUANDO = DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale.forLanguageTag("pt-BR"))
private fun quando(v: VideoSalvo) = QUANDO.format(Instant.ofEpochMilli(v.criadoEm).atZone(ZoneId.systemDefault()))

/** Miniatura do vídeo; tocar abre no player de vídeo do celular (com tela cheia, pausa e avanço). */
@Composable
internal fun PlayerVideo(arquivo: File, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val aviso = avisar()
    var capa by remember(arquivo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(arquivo) {
        capa = withContext(Dispatchers.IO) {
            runCatching {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(arquivo.absolutePath)
                    r.getFrameAtTime(500_000)?.asImageBitmap()
                } finally {
                    r.release()
                }
            }.getOrNull()
        }
    }
    Box(
        modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp)).background(Color.Black)
            .clickable { runCatching { VideosTreino.assistir(ctx, arquivo) }.onFailure { aviso("Nenhum app de vídeo encontrado para abrir.") } },
        contentAlignment = Alignment.Center,
    ) {
        capa?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Row(
            Modifier.background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
            Text(" Assistir", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

/** Player + compartilhar + salvar na galeria (+ apagar, na lista). */
@Composable
internal fun CartaoVideo(arquivo: File?, gerando: Boolean, legenda: String, escuro: Boolean = false, onApagar: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val aviso = avisar()
    val scope = rememberCoroutineScope()
    val corTexto = if (escuro) Color.White else MaterialTheme.colorScheme.onSurface
    Column(
        Modifier.fillMaxWidth()
            .background(if (escuro) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (gerando || arquivo == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = corTexto)
                Spacer(Modifier.width(10.dp))
                Text("Preparando o vídeo do treino…", color = corTexto)
            }
            return@Column
        }
        PlayerVideo(arquivo)
        Text("$legenda · ${tamanhoLegivel(arquivo.length())}", color = corTexto.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { runCatching { VideosTreino.compartilhar(ctx, arquivo) }.onFailure { aviso("Não foi possível compartilhar.") } },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
            ) {
                Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                Text(" Compartilhar")
            }
            if (VideosTreino.podeSalvarNaGaleria) {
                OutlinedButton(onClick = {
                    scope.launch { aviso(if (VideosTreino.salvarNaGaleria(ctx, arquivo)) "Salvo na galeria (Filmes › Farmers)." else "Não foi possível salvar na galeria.") }
                }) {
                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp), tint = corTexto)
                    Text(" Galeria", color = corTexto)
                }
            }
            if (onApagar != null) IconButton(onClick = onApagar) { Icon(Icons.Filled.Delete, "Apagar vídeo", tint = corTexto) }
        }
    }
}

/** Seção "Meus vídeos" da aba Treinos. `versao` muda para recarregar a lista. */
@Composable
internal fun MeusVideos(uid: String, versao: Int = 0) {
    val ctx = LocalContext.current
    var lista by remember { mutableStateOf<List<VideoSalvo>?>(null) }
    var aberto by remember { mutableStateOf<File?>(null) }
    var apagando by remember { mutableStateOf<VideoSalvo?>(null) }
    LaunchedEffect(uid, versao) { lista = withContext(Dispatchers.IO) { VideosTreino.listar(ctx, uid) } }

    Secao(Icons.Filled.PlayArrow, "Meus vídeos") {
        val l = lista
        when {
            l == null -> TextoVazio("Carregando vídeos…")
            l.isEmpty() -> TextoVazio("Os treinos gravados aparecem aqui. Deixe \"Gravar vídeo\" ligado antes de começar.")
            else -> {
                Text(
                    "${l.size} ${if (l.size == 1) "vídeo" else "vídeos"} · ${tamanhoLegivel(l.sumOf { it.tamanho })} neste celular. " +
                        "Eles não vão para a internet: compartilhe ou salve na galeria os que quiser guardar.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                l.forEach { v ->
                    val legenda = "${v.titulo} · ${quando(v)}"
                    if (aberto == v.arquivo) {
                        CartaoVideo(v.arquivo, gerando = false, legenda = legenda, onApagar = { apagando = v })
                    } else {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { aberto = v.arquivo }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow, null, tint = Color.White,
                                modifier = Modifier.size(40.dp).background(Color(0xFF111111), RoundedCornerShape(10.dp)).padding(8.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(v.titulo, fontWeight = FontWeight.SemiBold)
                                Text("${quando(v)} · ${v.reps} reps · ${tamanhoLegivel(v.tamanho)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    apagando?.let { v ->
        Confirmar(
            titulo = "Apagar vídeo?",
            texto = "O vídeo sai deste celular e não dá para desfazer. O treino continua no histórico.",
            confirmar = "Apagar",
            perigo = true,
            onConfirm = {
                VideosTreino.apagar(v.arquivo)
                lista = lista?.filter { it.arquivo != v.arquivo }
                if (aberto == v.arquivo) aberto = null
                apagando = null
            },
            onDismiss = { apagando = null },
        )
    }
}
