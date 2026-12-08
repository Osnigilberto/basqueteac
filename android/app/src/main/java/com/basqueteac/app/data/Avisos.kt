package com.basqueteac.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.basqueteac.app.MainActivity
import com.basqueteac.app.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Avisos push (FCM). O token do aparelho vai para o servidor do site
 * (web/src/app/api/notificacoes/dispositivo), que guarda em organizations/farmers/dispositivos/{uid}
 * e envia: "Treino marcado/remarcado", lembretes 3 h e 30 min antes (cron no GitHub Actions),
 * "Saiu o resultado do jogo" e "Novo desafio da turma".
 * Espelho de web/src/lib/notificacoes.js.
 */
object Avisos {
    const val CANAL = "avisos"
    private const val SITE = "https://basqueteac.vercel.app"
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun criarCanal(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Avisos da Farmers", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Treino de amanhã, resultado do jogo e novo desafio da turma"
            },
        )
    }

    /** Registra o aparelho para a pessoa logada (em segundo plano; sem internet, tenta na próxima abertura). */
    fun registrar(ctx: Context) {
        criarCanal(ctx)
        escopo.launch {
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                chamar("/api/notificacoes/dispositivo", "POST", JSONObject().put("token", token).put("plataforma", "android"))
            }.onFailure { Log.w("Farmers", "Avisos: registro falhou", it) }
        }
    }

    /**
     * Depois de criar/editar treino, jogo ou torneio: o servidor avisa a turma/os jogadores se for
     * novo ou remarcado (nada muda → não manda). Espera a gravação chegar ao Firestore (vale offline:
     * sai quando a internet voltar, se o app continuar aberto).
     */
    fun avisarEvento(tipo: String, id: String) {
        if (id.isBlank()) return
        escopo.launch {
            runCatching {
                com.google.firebase.firestore.FirebaseFirestore.getInstance().waitForPendingWrites().await()
                chamar("/api/notificacoes/evento", "POST", JSONObject().put("tipo", tipo).put("id", id))
            }.onFailure { Log.w("Farmers", "Avisos: evento falhou", it) }
        }
    }

    /** Antes de sair da conta: este aparelho deixa de receber os avisos dela. */
    suspend fun remover() = runCatching {
        val token = FirebaseMessaging.getInstance().token.await()
        chamar("/api/notificacoes/dispositivo", "DELETE", JSONObject().put("token", token))
    }

    /** Encerra o jogo pelo servidor (avisa os jogadores). false se não deu (ex.: sem internet). */
    suspend fun finalizarJogo(id: String): Boolean = runCatching { chamar("/api/jogos/$id/finalizar", "POST", JSONObject()) }.isSuccess

    /** "Novo desafio da turma". Devolve quantos aparelhos receberam. */
    suspend fun avisarDesafio(categoryId: String, nome: String): Int =
        chamar("/api/notificacoes/desafio", "POST", JSONObject().put("categoryId", categoryId).put("nome", nome)).optInt("enviados")

    /** Responsável autoriza ou retira o uso de imagem do filho (só o servidor grava o consentimento). */
    suspend fun autorizarImagem(atletaId: String, autorizado: Boolean): Boolean =
        chamar("/api/imagem", "POST", JSONObject().put("atletaId", atletaId).put("autorizado", autorizado)).optBoolean("usoDeImagem", autorizado)

    private suspend fun chamar(caminho: String, metodo: String, corpo: JSONObject): JSONObject {
        val user = FirebaseAuth.getInstance().currentUser ?: error("sem login")
        val idToken = user.getIdToken(false).await().token ?: error("sem token")
        return withContext(Dispatchers.IO) {
            val con = URL(SITE + caminho).openConnection() as HttpURLConnection
            try {
                con.requestMethod = metodo
                con.connectTimeout = 8000
                con.readTimeout = 15000
                con.doOutput = true
                con.setRequestProperty("content-type", "application/json")
                con.setRequestProperty("authorization", "Bearer $idToken")
                con.outputStream.use { it.write(corpo.toString().toByteArray()) }
                val ok = con.responseCode in 200..299
                val txt = (if (ok) con.inputStream else con.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val j = runCatching { JSONObject(txt) }.getOrDefault(JSONObject())
                if (!ok) error(j.optString("erro").ifBlank { "erro ${con.responseCode}" })
                j
            } finally {
                con.disconnect()
            }
        }
    }
}

/** Recebe os avisos com o app aberto (fechado, o sistema mostra sozinho) e o token novo. */
class AvisosService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        if (FirebaseAuth.getInstance().currentUser != null) Avisos.registrar(applicationContext)
    }

    override fun onMessageReceived(msg: RemoteMessage) {
        val titulo = msg.notification?.title ?: msg.data["titulo"] ?: return
        val corpo = msg.notification?.body ?: msg.data["corpo"].orEmpty()
        Avisos.criarCanal(this)
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(this, Avisos.CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setColor(0xFF0E3A1E.toInt())
            .setContentTitle(titulo)
            .setContentText(corpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(corpo))
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        runCatching { NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), n) }
    }
}
