package com.basqueteac.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.basqueteac.app.data.Sincronizacao
import kotlinx.coroutines.delay

/**
 * Faixa "Sincronizando…" no rodapé enquanto houver gravações que ainda não chegaram ao
 * servidor (ex.: súmula e chamada no ginásio sem sinal). Só aparece após 1,5 s pendente,
 * para não piscar quando a internet está boa. Erros de gravação viram um aviso curto.
 */
@Composable
fun AvisoSincronizando() {
    val pendentes = Sincronizacao.pendentes
    var mostrar by remember { mutableStateOf(false) }
    LaunchedEffect(pendentes > 0) {
        if (pendentes > 0) { delay(1500); mostrar = true } else mostrar = false
    }
    val aviso = avisar()
    val erro = Sincronizacao.erro
    LaunchedEffect(erro) { if (erro != null) { aviso(erro); Sincronizacao.erro = null } }
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 88.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(mostrar, enter = fadeIn(), exit = fadeOut()) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.inverseSurface, shadowElevation = 4.dp) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(14.dp), color = MaterialTheme.colorScheme.inverseOnSurface, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Sincronizando… salvo no aparelho",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
            }
        }
    }
}

/**
 * Logado: registra o aparelho para os avisos push e, no Android 13+, pede a permissão
 * de notificação uma vez (a resposta fica com o sistema).
 */
@Composable
internal fun RegistrarAvisos(uid: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pedir = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { com.basqueteac.app.data.Avisos.registrar(ctx) }
    LaunchedEffect(uid) {
        val precisa = android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (precisa) pedir.launch(android.Manifest.permission.POST_NOTIFICATIONS) else com.basqueteac.app.data.Avisos.registrar(ctx)
    }
}
