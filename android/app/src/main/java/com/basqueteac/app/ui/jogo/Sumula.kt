package com.basqueteac.app.ui.jogo

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.basqueteac.app.data.LiveGame
import com.basqueteac.app.data.LiveLine
import com.basqueteac.app.data.Profile
import com.basqueteac.app.data.ZONA
import com.basqueteac.app.data.mvpAoVivo
import com.basqueteac.app.data.nomePeriodo
import com.basqueteac.app.ui.PT_BR
import com.basqueteac.app.ui.SITE_URL
import java.io.File
import java.time.Instant
import java.time.format.DateTimeFormatter

// Súmula do jogo em PDF (A4), no estilo da súmula FIBA: cabeçalho, placar,
// estatísticas por equipe com totais, faltas, pedidos de tempo e assinaturas.
// Serve para qualquer jogo, inclusive os já encerrados.

private const val L = 595f
private const val A = 842f
private const val M = 36f

private val VERDE = Color.rgb(0x0E, 0x3A, 0x1E)
private val FOLHA = Color.rgb(0x1F, 0x8A, 0x3A)
private val VERMELHO = Color.rgb(0xD7, 0x08, 0x0A)
private val CREME = Color.rgb(0xF3, 0xEB, 0xDD)
private val CINZA = Color.rgb(0x4D, 0x5A, 0x52)
private val LINHA = Color.rgb(0xDD, 0xD3, 0xC0)

private val DATA = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy · HH'h'mm", PT_BR)
private val GERADO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", PT_BR)

private fun texto(tam: Float, cor: Int = Color.BLACK, negrito: Boolean = false, alinhar: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = tam
    color = cor
    typeface = Typeface.create(Typeface.SANS_SERIF, if (negrito) Typeface.BOLD else Typeface.NORMAL)
    textAlign = alinhar
}

private fun cheio(cor: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor; style = Paint.Style.FILL }
private fun traco(cor: Int, w: Float = 0.8f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor; style = Paint.Style.STROKE; strokeWidth = w }

/** Corta o texto para caber na largura. */
private fun caber(p: Paint, s: String, largura: Float): String {
    if (p.measureText(s) <= largura) return s
    var t = s
    while (t.isNotEmpty() && p.measureText("$t…") > largura) t = t.dropLast(1)
    return "$t…"
}

/** Gera o PDF da súmula no cache e devolve o arquivo. */
fun gerarSumula(ctx: Context, j: LiveGame, linhas: List<LiveLine>, perfis: Map<String, Profile>): File {
    val doc = PdfDocument()
    val pagina = doc.startPage(PdfDocument.PageInfo.Builder(L.toInt(), A.toInt(), 1).create())
    val c = pagina.canvas
    val r = j.regras
    fun nome(uid: String) = perfis[uid]?.let { p -> p.name.ifBlank { p.displayName } } ?: "Jogador"

    // ---- faixa do topo
    c.drawRect(0f, 0f, L, 92f, cheio(VERDE))
    c.drawRect(0f, 92f, L, 96f, cheio(VERMELHO))
    c.drawText("SÚMULA DE JOGO", M, 40f, texto(22f, CREME, true))
    c.drawText("Farmers Basquete · Associação", M, 60f, texto(11f, CREME))
    val tipo = listOfNotNull(j.modalidade?.titulo ?: "Racha", j.torneio).joinToString(" · ")
    c.drawText(caber(texto(11f), tipo, 300f), M, 78f, texto(11f, CREME, true))
    c.drawText(
        when (j.status) { "finished" -> "ENCERRADO"; "live" -> "EM ANDAMENTO"; else -> "AGENDADO" },
        L - M, 40f, texto(12f, CREME, true, Paint.Align.RIGHT),
    )
    c.drawText("Nº ${j.id.take(8).uppercase()}", L - M, 58f, texto(10f, CREME, alinhar = Paint.Align.RIGHT))

    // ---- data e local
    var y = 120f
    c.drawText(DATA.format(j.date.atZone(ZONA)).replaceFirstChar { it.uppercase() }, M, y, texto(11f, CINZA))
    c.drawText(caber(texto(11f), "Local: ${j.location.ifBlank { "—" }}", 220f), L - M, y, texto(11f, CINZA, alinhar = Paint.Align.RIGHT))

    // ---- placar
    y += 16f
    val caixa = RectF(M, y, L - M, y + 78f)
    c.drawRoundRect(caixa, 10f, 10f, cheio(Color.rgb(0xFA, 0xF6, 0xEF)))
    c.drawRoundRect(caixa, 10f, 10f, traco(LINHA))
    val venceA = j.isFinished && j.teamA.score > j.teamB.score
    val venceB = j.isFinished && j.teamB.score > j.teamA.score
    c.drawText(caber(texto(15f), j.teamA.name, 170f), M + 16f, y + 32f, texto(15f, VERDE, true))
    c.drawText(caber(texto(15f), j.teamB.name, 170f), L - M - 16f, y + 32f, texto(15f, VERDE, true, Paint.Align.RIGHT))
    if (venceA) c.drawText("VENCEDOR", M + 16f, y + 52f, texto(9f, FOLHA, true))
    if (venceB) c.drawText("VENCEDOR", L - M - 16f, y + 52f, texto(9f, FOLHA, true, Paint.Align.RIGHT))
    c.drawText("${j.teamA.score}", L / 2 - 26f, y + 50f, texto(40f, if (venceA) VERMELHO else Color.BLACK, true, Paint.Align.RIGHT))
    c.drawText("x", L / 2, y + 46f, texto(18f, CINZA, alinhar = Paint.Align.CENTER))
    c.drawText("${j.teamB.score}", L / 2 + 26f, y + 50f, texto(40f, if (venceB) VERMELHO else Color.BLACK, true))
    val fase = if (j.emProrrogacao) nomePeriodo(j.periodo, r) else if (r.periodos > 1) "${r.periodos} períodos" else null
    if (fase != null) c.drawText(fase, L / 2, y + 68f, texto(9f, CINZA, alinhar = Paint.Align.CENTER))

    // ---- regras aplicadas
    y += 96f
    val regras = listOfNotNull(
        r.pontosVitoria?.let { "Vence quem chegar a $it" },
        r.minutos?.let { if (r.periodos > 1) "${r.periodos} x $it min" else "$it min" },
        r.posse?.let { "Posse ${it}s" },
        r.faltaBonus?.let { "Lances livres a partir da ${it}ª falta coletiva" },
        r.limiteFaltas?.let { "$it faltas excluem" },
    ).joinToString(" · ")
    if (regras.isNotBlank()) {
        c.drawText(caber(texto(9.5f), "Regras: $regras", L - 2 * M), M, y, texto(9.5f, CINZA))
        y += 18f
    }

    // ---- tabela de cada equipe
    val mvp = mvpAoVivo(linhas)?.first.orEmpty()
    val colunas = listOf("PTS", "3PT", "REB", "AST", "ROU", "TOC", "FAL")
    val largCol = 40f
    val xNome = M + 8f
    val xCols = L - M - colunas.size * largCol
    // Altura da linha: cabe tudo numa página (5x5 com 12 por equipe aperta um pouco)
    val linhasTotal = maxOf(1, linhas.count { it.team == "A" }) + maxOf(1, linhas.count { it.team == "B" })
    val livre = A - 130f - y - 2 * (22f + 18f + 30f) - 20f
    val alt = (livre / linhasTotal).coerceIn(12f, 18f)
    val fonte = if (alt < 15f) 8.5f else 10f

    fun equipe(t: String) {
        val time = j.team(t)
        val minhas = linhas.filter { it.team == t }.sortedByDescending { it.points }
        // título
        c.drawRect(M, y, L - M, y + 22f, cheio(VERDE))
        c.drawText(caber(texto(11f), time.name.uppercase(), 230f), xNome, y + 15f, texto(11f, CREME, true))
        val extra = listOfNotNull(
            if (j.modalidade != null) "Faltas coletivas: ${time.fouls}" else null,
            if (r.pedidosTempo != null && r.pedidosTempo > 0) "Pedidos de tempo: ${time.timeouts}" else null,
        ).joinToString("   ")
        c.drawText(extra, L - M - 8f, y + 15f, texto(9f, CREME, alinhar = Paint.Align.RIGHT))
        y += 22f
        // cabeçalho
        c.drawRect(M, y, L - M, y + 18f, cheio(CREME))
        c.drawText("JOGADOR", xNome, y + 12.5f, texto(8.5f, CINZA, true))
        colunas.forEachIndexed { i, col -> c.drawText(col, xCols + i * largCol + largCol / 2, y + 12.5f, texto(8.5f, CINZA, true, Paint.Align.CENTER)) }
        y += 18f
        if (minhas.isEmpty()) {
            c.drawText("Sem estatísticas individuais registradas.", xNome, y + 14f, texto(9.5f, CINZA))
            y += 22f
        }
        minhas.forEachIndexed { idx, l ->
            if (idx % 2 == 1) c.drawRect(M, y, L - M, y + alt, cheio(Color.rgb(0xFB, 0xF9, 0xF5)))
            val base = y + alt / 2 + fonte / 2.8f
            val estrela = if (l.uid in mvp) "  ★ MVP" else ""
            val excluido = r.limiteFaltas != null && l.fouls >= r.limiteFaltas
            c.drawText(caber(texto(fonte), nome(l.uid), xCols - xNome - 60f) + estrela + if (excluido) "  (excluído)" else "", xNome, base, texto(fonte))
            val vals = listOf(l.points, l.threePointers, l.rebounds, l.assists, l.steals, l.blocks, l.fouls)
            vals.forEachIndexed { i, v -> c.drawText("$v", xCols + i * largCol + largCol / 2, base, texto(fonte, if (i == 0) Color.BLACK else CINZA, i == 0, Paint.Align.CENTER)) }
            y += alt
        }
        // totais
        c.drawLine(M, y, L - M, y, traco(VERDE, 1f))
        c.drawText("TOTAL", xNome, y + 13f, texto(9.5f, VERDE, true))
        val tot = listOf(
            time.score, minhas.sumOf { it.threePointers }, minhas.sumOf { it.rebounds }, minhas.sumOf { it.assists },
            minhas.sumOf { it.steals }, minhas.sumOf { it.blocks }, minhas.sumOf { it.fouls },
        )
        tot.forEachIndexed { i, v -> c.drawText("$v", xCols + i * largCol + largCol / 2, y + 13f, texto(10f, VERDE, true, Paint.Align.CENTER)) }
        y += 30f
    }
    equipe("A")
    equipe("B")

    // ---- legenda
    c.drawText("PTS pontos · 3PT cestas de 3 · REB rebotes · AST assistências · ROU roubos · TOC tocos · FAL faltas pessoais", M, y, texto(8f, CINZA))
    if (linhas.any { it.switchedTeams }) {
        y += 12f
        c.drawText("Obs.: jogador que trocou de equipe aparece na equipe atual; os pontos ficam no placar da equipe em que foram feitos.", M, y, texto(8f, CINZA))
    }

    // ---- assinaturas (no rodapé da página)
    val ys = maxOf(y + 50f, A - 110f)
    val larg = (L - 2 * M - 30f) / 2
    listOf("Árbitro", "Mesário / apontador", "Capitão — ${j.teamA.name}", "Capitão — ${j.teamB.name}").forEachIndexed { i, rot ->
        val x = M + (i % 2) * (larg + 30f)
        val yy = ys + (i / 2) * 40f
        c.drawLine(x, yy, x + larg, yy, traco(CINZA))
        c.drawText(caber(texto(8.5f), rot, larg), x, yy + 11f, texto(8.5f, CINZA))
    }
    c.drawText("Gerado pelo app Farmers em ${GERADO.format(Instant.now().atZone(ZONA))} · $SITE_URL/app/game/${j.id}", L / 2, A - 18f, texto(7.5f, CINZA, alinhar = Paint.Align.CENTER))

    doc.finishPage(pagina)
    val pasta = File(ctx.cacheDir, "sumulas").apply { mkdirs() }
    val seguro = "${j.teamA.name}-x-${j.teamB.name}".replace(Regex("[^A-Za-z0-9-]+"), "_").take(60)
    val arq = File(pasta, "sumula-$seguro-${j.date.atZone(ZONA).toLocalDate()}.pdf")
    arq.outputStream().use { doc.writeTo(it) }
    doc.close()
    return arq
}

/** Abre o compartilhamento (WhatsApp, e-mail, salvar no Drive, imprimir...). */
fun compartilharSumula(ctx: Context, arq: File) {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.arquivos", arq)
    val i = Intent(Intent.ACTION_SEND).setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, "Súmula do jogo")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(i, "Súmula em PDF"))
}

/**
 * Cartão do resultado para o Instagram (PNG 1080×1350) gerado pelo site
 * (web/src/app/api/jogos/[id]/cartao). Do MVP só apelido e número; foto só com autorização de imagem.
 */
suspend fun baixarCartao(ctx: Context, gameId: String): File = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val con = java.net.URL("${com.basqueteac.app.ui.SITE_URL}/api/jogos/$gameId/cartao").openConnection() as java.net.HttpURLConnection
    try {
        con.connectTimeout = 10000
        con.readTimeout = 30000
        check(con.responseCode == 200) { "erro ${con.responseCode}" }
        val pasta = File(ctx.cacheDir, "sumulas").apply { mkdirs() }
        File(pasta, "cartao-$gameId.png").also { f -> con.inputStream.use { i -> f.outputStream().use { i.copyTo(it) } } }
    } finally {
        con.disconnect()
    }
}

fun compartilharCartao(ctx: Context, arq: File) {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.arquivos", arq)
    val i = Intent(Intent.ACTION_SEND).setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(i, "Cartão do resultado"))
}
