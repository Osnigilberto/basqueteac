package com.basqueteac.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Versão publicada no site (web/public/app-android.json). Ao lançar uma versão nova do app:
 * suba versionCode/versionName no build.gradle.kts, envie o APK e atualize esse arquivo.
 */
private const val URL_VERSAO = "https://basqueteac.vercel.app/app-android.json"

private data class VersaoPublicada(val versionCode: Long, val versao: String, val pagina: String, val novidades: String)

private suspend fun versaoPublicada(): VersaoPublicada? = withContext(Dispatchers.IO) {
    runCatching {
        val con = URL(URL_VERSAO).openConnection() as HttpURLConnection
        con.connectTimeout = 8000
        con.readTimeout = 8000
        con.useCaches = false
        try {
            val o = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
            VersaoPublicada(o.getLong("versionCode"), o.getString("versao"), o.getString("pagina"), o.optString("novidades"))
        } finally {
            con.disconnect()
        }
    }.getOrNull()
}

private fun versaoInstalada(ctx: Context): Long =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode }.getOrDefault(Long.MAX_VALUE)

/** Avisa quando há uma versão nova do app no site, com o botão para baixar. Uma vez por abertura do app. */
@Composable
fun AvisoAtualizacao() {
    val ctx = LocalContext.current
    var nova by remember { mutableStateOf<VersaoPublicada?>(null) }
    LaunchedEffect(Unit) {
        val v = versaoPublicada() ?: return@LaunchedEffect
        if (v.versionCode > versaoInstalada(ctx)) nova = v
    }
    val v = nova ?: return
    AlertDialog(
        onDismissRequest = { nova = null },
        title = { Text("Nova versão do app") },
        text = {
            Text(
                "A versão ${v.versao} está disponível." +
                    (if (v.novidades.isNotBlank()) "\n\n${v.novidades}" else "") +
                    "\n\nBaixe e instale por cima desta: seus dados continuam salvos.",
            )
        },
        confirmButton = {
            TextButton(onClick = {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(v.pagina)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                nova = null
            }) { Text("Baixar") }
        },
        dismissButton = { TextButton(onClick = { nova = null }) { Text("Depois") } },
    )
}
