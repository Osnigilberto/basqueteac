package com.basqueteac.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.Normalizer

private const val CIDADE = "Antônio Carlos - SC"

/** Endereço para o mapa a partir do texto livre do "Local" (mesma regra do site, web/src/lib/local.js). */
internal fun enderecoCompleto(local: String): String {
    val s = local.trim()
    if (s.isEmpty() || s.equals("A definir", ignoreCase = true)) return ""
    val n = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()
    if ("antonio carlos" in n || "santa catarina" in n || Regex("[-,/]\\s*[a-z]{2}\\s*$").containsMatchIn(n)) return s
    return "$s, $CIDADE"
}

/**
 * Mapa pequeno do local de um jogo ou torneio e botões para abrir a rota
 * no Google Maps ou no Waze. Usa o mapa embutido público (sem chave de API).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ComoChegar(local: String, rua: String = "", ponto: com.basqueteac.app.data.PontoMapa? = null, titulo: String = "Como chegar") {
    // o pin do mapa é o mais exato; sem ele, o endereço; sem os dois, o nome do local
    val geo = ponto?.let { "${it.lat},${it.lng}" }
    val endereco = geo ?: enderecoCompleto(rua.ifBlank { local })
    if (endereco.isEmpty()) return
    val ctx = LocalContext.current
    val q = Uri.encode(endereco)
    fun abrir(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }

    Secao(Icons.Filled.Place, titulo) {
        Text(listOf(local, rua).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        AndroidView(
            factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // O mapa embutido precisa dos cookies do Google dentro do iframe e de altura definida.
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    webViewClient = object : WebViewClient() {
                        // "Abrir no Maps" dentro do mapa: abre o app de mapas em vez de navegar no cartão.
                        override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                            if (!req.isForMainFrame) return false
                            abrir(req.url.toString())
                            return true
                        }
                    }
                    // O mapa público do Google só abre dentro de um iframe.
                    val html = "<html><body style=\"margin:0;height:100vh\"><iframe src=\"https://maps.google.com/maps?q=$q&z=15&hl=pt-BR&output=embed\" style=\"border:0;width:100%;height:100%;display:block\"></iframe></body></html>"
                    loadDataWithBaseURL("https://basqueteac.vercel.app", html, "text/html", "utf-8", null)
                }
            },
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { abrir("https://www.google.com/maps/dir/?api=1&destination=$q") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) {
                Icon(Icons.Filled.Directions, null)
                Spacer(Modifier.width(6.dp))
                Text("Abrir rota")
            }
            OutlinedButton(onClick = { abrir(if (geo != null) "https://waze.com/ul?ll=$q&navigate=yes" else "https://waze.com/ul?q=$q&navigate=yes") }) { Text("Waze") }
        }
    }
}
