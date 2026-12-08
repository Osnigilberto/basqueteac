package com.basqueteac.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.basqueteac.app.data.PontoMapa
import org.json.JSONObject

private const val PAGINA = "https://basqueteac.vercel.app/mapa/escolher"

/**
 * "Marcar no mapa": abre a página do site com o mapa (busca com sugestões e pin que arrasta),
 * a mesma do site (web/src/components/MapaPin). A página devolve a escolha por FarmersApp.escolher(json).
 */
@Composable
internal fun EscolherNoMapa(valor: PontoMapa?, onMudar: (PontoMapa?) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    if (valor != null) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Filled.Place, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(valor.endereco.ifBlank { "Local marcado no mapa" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                TextButton(onClick = { aberto = true }) { Text("Mudar") }
                IconButton(onClick = { onMudar(null) }) { Icon(Icons.Filled.Close, "Tirar o local do mapa", Modifier.size(18.dp)) }
            }
        }
    } else {
        OutlinedButton(onClick = { aberto = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Place, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Marcar no mapa")
        }
    }
    if (aberto) MapaDialogo(valor, onFechar = { aberto = false }, onEscolher = { onMudar(it); aberto = false })
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MapaDialogo(valor: PontoMapa?, onFechar: () -> Unit, onEscolher: (PontoMapa) -> Unit) {
    // "Estou aqui" no mapa pede a localização: a WebView pergunta e o app pede a permissão do Android.
    var pendente by remember { mutableStateOf<Pair<String, GeolocationPermissions.Callback>?>(null) }
    val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val ok = r.values.any { it }
        pendente?.let { (origem, cb) -> cb.invoke(origem, ok, false) }
        pendente = null
    }
    val principal = remember { Handler(Looper.getMainLooper()) }
    val url = remember(valor) {
        Uri.parse(PAGINA).buildUpon().apply {
            if (valor != null) {
                appendQueryParameter("lat", valor.lat.toString())
                appendQueryParameter("lng", valor.lng.toString())
                appendQueryParameter("endereco", valor.endereco)
            }
        }.build().toString()
    }
    Dialog(onDismissRequest = onFechar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { c ->
                    WebView(c).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.setGeolocationEnabled(true)
                        webViewClient = WebViewClient()
                        webChromeClient = object : WebChromeClient() {
                            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                                pendente = origin to callback
                                permissao.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }
                        }
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun escolher(json: String) {
                                val j = runCatching { JSONObject(json) }.getOrNull() ?: return
                                val p = PontoMapa(j.optDouble("lat"), j.optDouble("lng"), j.optString("endereco"))
                                if (p.lat.isNaN() || p.lng.isNaN()) return
                                principal.post { onEscolher(p) }
                            }

                            @JavascriptInterface
                            fun fechar() { principal.post { onFechar() } }
                        }, "FarmersApp")
                        loadUrl(url)
                    }
                },
            )
        }
    }
}
