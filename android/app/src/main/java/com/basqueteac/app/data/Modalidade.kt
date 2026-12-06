package com.basqueteac.app.data

// Modalidades de jogo e as regras que o placar aplica em cada uma.
// Base: Regras Oficiais FIBA 2026 (5x5), Regras Oficiais de 3x3 FIBA
// (incl. adaptações sub-12, art. 17) e o Manual de Minibasquete FIBA.
// Ficam salvas no jogo (campos "modalidade" e "regras"); jogos antigos não têm.

/** Regras de um jogo. null = não se aplica / sem controle. */
data class RegrasJogo(
    /** Morte súbita: quem chegar primeiro vence (3x3: 21). */
    val pontosVitoria: Int? = null,
    /** Minutos de cada período; null = sem relógio de jogo. */
    val minutos: Int? = null,
    /** Quantidade de períodos (3x3: 1; 5x5: 4 quartos). */
    val periodos: Int = 1,
    /** Relógio de posse em segundos; null = sem relógio de posse. */
    val posse: Int? = null,
    /** Posse reiniciada após rebote ofensivo / falta no ataque (5x5: 14s). */
    val posseCurta: Int? = null,
    /** Falta coletiva a partir da qual há lances livres (3x3: 7ª; 5x5: 5ª no quarto). */
    val faltaBonus: Int? = null,
    /** Faltas coletivas zeram a cada período (5x5). */
    val faltasPorPeriodo: Boolean = false,
    /** Faltas pessoais que excluem o jogador (5x5: 5). */
    val limiteFaltas: Int? = null,
    /** Pedidos de tempo por fase; null = sem controle. */
    val pedidosTempo: Int? = null,
    /** Duração do pedido de tempo em segundos. */
    val duracaoTempo: Int = 60,
    /** Minutos da prorrogação; null = prorrogação sem relógio (por pontos). */
    val minutosProrrogacao: Int? = null,
    /** Pontos para vencer a prorrogação (3x3: 2; sub-12: 1). */
    val pontosProrrogacao: Int? = null,
    /** Valores dos botões de cesta (3x3 e mini: 1 e 2; demais: 1, 2 e 3). */
    val valores: List<Int> = listOf(1, 2, 3),
) {
    val temRelogio get() = minutos != null
    val controlaFaltas get() = faltaBonus != null || limiteFaltas != null

    fun paraMapa(): Map<String, Any?> = mapOf(
        "pontosVitoria" to pontosVitoria, "minutos" to minutos, "periodos" to periodos,
        "posse" to posse, "posseCurta" to posseCurta, "faltaBonus" to faltaBonus,
        "faltasPorPeriodo" to faltasPorPeriodo, "limiteFaltas" to limiteFaltas,
        "pedidosTempo" to pedidosTempo, "duracaoTempo" to duracaoTempo,
        "minutosProrrogacao" to minutosProrrogacao, "pontosProrrogacao" to pontosProrrogacao,
        "valores" to valores,
    )

    companion object {
        fun deMapa(m: Map<*, *>?): RegrasJogo? {
            if (m == null) return null
            fun i(k: String) = (m[k] as? Number)?.toInt()
            return RegrasJogo(
                pontosVitoria = i("pontosVitoria"), minutos = i("minutos"), periodos = i("periodos") ?: 1,
                posse = i("posse"), posseCurta = i("posseCurta"), faltaBonus = i("faltaBonus"),
                faltasPorPeriodo = m["faltasPorPeriodo"] == true, limiteFaltas = i("limiteFaltas"),
                pedidosTempo = i("pedidosTempo"), duracaoTempo = i("duracaoTempo") ?: 60,
                minutosProrrogacao = i("minutosProrrogacao"), pontosProrrogacao = i("pontosProrrogacao"),
                valores = (m["valores"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }?.takeIf { it.isNotEmpty() } ?: listOf(1, 2, 3),
            )
        }
    }
}

enum class Modalidade(
    val id: String,
    val titulo: String,
    val resumo: String,
    val regras: RegrasJogo,
    /** 1×1 é jogo de dois jogadores; o resto é time contra time. */
    val umContraUm: Boolean = false,
    /** Jogadores por time em quadra (sugestão na montagem). */
    val emQuadra: Int? = null,
) {
    TRES(
        "3x3", "3x3 FIBA", "Meia quadra · 21 pontos ou 10 min · posse de 12s",
        RegrasJogo(
            pontosVitoria = 21, minutos = 10, periodos = 1, posse = 12,
            faltaBonus = 7, pedidosTempo = 1, duracaoTempo = 30, pontosProrrogacao = 2, valores = listOf(1, 2),
        ),
        emQuadra = 3,
    ),
    TRES_SUB12(
        "3x3-sub12", "3x3 sub-12", "Adaptação FIBA: sem relógio de posse, sem bônus de faltas",
        RegrasJogo(pontosVitoria = 21, minutos = 10, periodos = 1, pedidosTempo = 0, pontosProrrogacao = 1, valores = listOf(1, 2)),
        emQuadra = 3,
    ),
    CINCO(
        "5x5", "5x5 FIBA", "4 quartos de 10 min · posse de 24s · 5 faltas exclui",
        RegrasJogo(
            minutos = 10, periodos = 4, posse = 24, posseCurta = 14, faltaBonus = 5, faltasPorPeriodo = true,
            limiteFaltas = 5, pedidosTempo = 2, duracaoTempo = 60, minutosProrrogacao = 5,
        ),
        emQuadra = 5,
    ),
    MINI(
        "mini", "Minibasquete", "Sub-12 · 4 quartos · bola de fora vale 2 · ninguém é excluído",
        RegrasJogo(minutos = 8, periodos = 4, faltaBonus = 5, faltasPorPeriodo = true, minutosProrrogacao = 3, valores = listOf(1, 2)),
        emQuadra = 5,
    ),
    UM(
        "1x1", "1x1", "Duelo informal · posse de 14s · pontos 1, 2 e 3",
        RegrasJogo(pontosVitoria = 11, posse = 14), umContraUm = true, emQuadra = 1,
    ),
    RACHA(
        "racha", "Racha livre", "Do jeito do grupo · pontos 1, 2 e 3 · sem relógio",
        RegrasJogo(posse = 24),
    );

    companion object {
        fun de(id: String?): Modalidade? = entries.firstOrNull { it.id == id }
    }
}

/** Nome do período: "1º quarto", "Tempo único", "Prorrogação". */
fun nomePeriodo(periodo: Int, regras: RegrasJogo): String = when {
    periodo > regras.periodos -> if (periodo - regras.periodos == 1) "Prorrogação" else "${periodo - regras.periodos}ª prorrogação"
    regras.periodos == 1 -> "Tempo único"
    regras.periodos == 4 -> "${periodo}º quarto"
    regras.periodos == 2 -> "${periodo}º tempo"
    else -> "${periodo}º período"
}

/** O que acontece depois da n-ª falta coletiva (texto curto para o placar). */
fun consequenciaFalta(n: Int, modalidade: Modalidade?, regras: RegrasJogo): String? {
    val bonus = regras.faltaBonus ?: return null
    return when {
        modalidade == Modalidade.TRES && n >= 10 -> "2 lances livres + posse de bola"
        n >= bonus -> "2 lances livres (bônus)"
        n == bonus - 1 -> "Próxima falta já dá lances livres"
        else -> null
    }
}

/** Fase de pedidos de tempo (5x5: 1º tempo, 2º tempo, cada prorrogação). */
fun fasePedidos(periodo: Int, regras: RegrasJogo): Int = when {
    regras.periodos == 4 && periodo <= 2 -> 1
    regras.periodos == 4 && periodo <= 4 -> 2
    else -> periodo
}

/** Pedidos de tempo da fase (5x5: 2 no 1º tempo, 3 no 2º, 1 por prorrogação). */
fun pedidosNaFase(periodo: Int, regras: RegrasJogo, modalidade: Modalidade?): Int? {
    val base = regras.pedidosTempo ?: return null
    if (modalidade != Modalidade.CINCO) return base
    return when {
        periodo <= 2 -> 2
        periodo <= 4 -> 3
        else -> 1
    }
}
