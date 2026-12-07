// Modalidades de jogo e as regras que o placar aplica em cada uma.
// Espelho de android/.../data/Modalidade.kt — mantenha os dois iguais.
// Base: Regras Oficiais FIBA 2026 (5x5), Regras Oficiais de 3x3 FIBA
// (incl. adaptações sub-12) e o Manual de Minibasquete FIBA.
// Ficam salvas no jogo (campos "modalidade" e "regras"); jogos antigos não têm.

const BASE = {
  pontosVitoria: null,
  minutos: null,
  periodos: 1,
  posse: null,
  posseCurta: null,
  faltaBonus: null,
  faltasPorPeriodo: false,
  limiteFaltas: null,
  pedidosTempo: null,
  duracaoTempo: 60,
  minutosProrrogacao: null,
  pontosProrrogacao: null,
  valores: [1, 2, 3],
}

export const MODALIDADES = [
  {
    id: '3x3',
    titulo: '3x3 FIBA',
    resumo: 'Meia quadra · 21 pontos ou 10 min · posse de 12s',
    emQuadra: 3,
    regras: { ...BASE, pontosVitoria: 21, minutos: 10, posse: 12, faltaBonus: 7, pedidosTempo: 1, duracaoTempo: 30, pontosProrrogacao: 2, valores: [1, 2] },
  },
  {
    id: '3x3-sub12',
    titulo: '3x3 sub-12',
    resumo: 'Adaptação FIBA: sem relógio de posse, sem bônus de faltas',
    emQuadra: 3,
    regras: { ...BASE, pontosVitoria: 21, minutos: 10, pedidosTempo: 0, pontosProrrogacao: 1, valores: [1, 2] },
  },
  {
    id: '5x5',
    titulo: '5x5 FIBA',
    resumo: '4 quartos de 10 min · posse de 24s · 5 faltas exclui',
    emQuadra: 5,
    regras: { ...BASE, minutos: 10, periodos: 4, posse: 24, posseCurta: 14, faltaBonus: 5, faltasPorPeriodo: true, limiteFaltas: 5, pedidosTempo: 2, minutosProrrogacao: 5 },
  },
  {
    id: 'mini',
    titulo: 'Minibasquete',
    resumo: 'Sub-12 · 4 quartos · bola de fora vale 2 · ninguém é excluído',
    emQuadra: 5,
    regras: { ...BASE, minutos: 8, periodos: 4, faltaBonus: 5, faltasPorPeriodo: true, minutosProrrogacao: 3, valores: [1, 2] },
  },
  {
    id: '1x1',
    titulo: '1x1',
    resumo: 'Duelo informal · posse de 14s · pontos 1, 2 e 3',
    umContraUm: true,
    emQuadra: 1,
    regras: { ...BASE, pontosVitoria: 11, posse: 14 },
  },
  {
    id: 'racha',
    titulo: 'Racha livre',
    resumo: 'Do jeito do grupo · pontos 1, 2 e 3 · sem relógio',
    regras: { ...BASE, posse: 24 },
  },
]

export function modalidade(id) {
  return MODALIDADES.find((m) => m.id === id) || null
}

/** Regras do jogo (jogos antigos: só o alvo de pontos). */
export function regrasDoJogo(game) {
  if (!game) return { ...BASE }
  if (game.regras) return { ...BASE, ...game.regras, valores: game.regras.valores?.length ? game.regras.valores : [1, 2, 3] }
  const m = modalidade(game.modalidade)
  if (m) return { ...m.regras }
  return { ...BASE, pontosVitoria: game.targetScore ?? null, posse: 24 }
}

export const temRelogio = (r) => r.minutos != null
export const controlaFaltas = (r) => r.faltaBonus != null || r.limiteFaltas != null

/** Nome do período: "1º quarto", "Tempo único", "Prorrogação". */
export function nomePeriodo(periodo, r) {
  if (periodo > r.periodos) {
    const n = periodo - r.periodos
    return n === 1 ? 'Prorrogação' : `${n}ª prorrogação`
  }
  if (r.periodos === 1) return 'Tempo único'
  if (r.periodos === 4) return `${periodo}º quarto`
  if (r.periodos === 2) return `${periodo}º tempo`
  return `${periodo}º período`
}

/** O que acontece depois da n-ª falta coletiva (texto curto para o placar). */
export function consequenciaFalta(n, modId, r) {
  const bonus = r.faltaBonus
  if (bonus == null) return null
  if (modId === '3x3' && n >= 10) return '2 lances livres + posse de bola'
  if (n >= bonus) return '2 lances livres (bônus)'
  if (n === bonus - 1) return 'Próxima falta já dá lances livres'
  return null
}

/** Fase de pedidos de tempo (5x5: 1º tempo, 2º tempo, cada prorrogação). */
export function fasePedidos(periodo, r) {
  if (r.periodos === 4 && periodo <= 2) return 1
  if (r.periodos === 4 && periodo <= 4) return 2
  return periodo
}

/** Pedidos de tempo da fase (5x5: 2 no 1º tempo, 3 no 2º, 1 por prorrogação). */
export function pedidosNaFase(periodo, r, modId) {
  if (r.pedidosTempo == null) return null
  if (modId !== '5x5') return r.pedidosTempo
  if (periodo <= 2) return 2
  if (periodo <= 4) return 3
  return 1
}

/** Frases curtas que descrevem as regras. */
export function resumoRegras(modId, r) {
  const l = []
  if (r.minutos != null && r.pontosVitoria != null) l.push(`Vence quem fizer ${r.pontosVitoria} primeiro ou estiver na frente após ${r.minutos} min`)
  else if (r.minutos != null && r.periodos > 1) l.push(`${r.periodos} quartos de ${r.minutos} min · vence quem tiver mais pontos`)
  else if (r.minutos != null) l.push(`Jogo de ${r.minutos} min · vence quem tiver mais pontos`)
  else if (r.pontosVitoria != null) l.push(`Vence quem fizer ${r.pontosVitoria} pontos primeiro`)
  else l.push('Sem limite: você encerra o jogo quando quiser')

  l.push(r.posse != null ? `Posse de ${r.posse}s${r.posseCurta ? ` (${r.posseCurta}s após rebote de ataque)` : ''}` : 'Sem relógio de posse')

  if (r.faltaBonus != null) {
    l.push(
      (modId === '3x3'
        ? 'A partir da 7ª falta do time: 2 lances livres; da 10ª: 2 lances + posse'
        : `A partir da ${r.faltaBonus}ª falta do time no quarto: 2 lances livres`) +
        (r.limiteFaltas ? ` · ${r.limiteFaltas} faltas exclui o jogador` : '')
    )
  } else if (modId === '3x3-sub12') {
    l.push('Sem bônus de faltas: falta fora do arremesso volta com bola no topo')
  }

  if (r.pedidosTempo === 0) l.push('Sem pedidos de tempo')
  else if (modId === '5x5') l.push('Pedidos de tempo: 2 no 1º tempo, 3 no 2º, 1 por prorrogação')
  else if (r.pedidosTempo != null) l.push(`${r.pedidosTempo} pedido de tempo de ${r.duracaoTempo}s por time`)

  if (r.pontosProrrogacao != null && r.minutos != null)
    l.push(`Empate no fim: prorrogação, vence quem fizer ${r.pontosProrrogacao} ponto${r.pontosProrrogacao > 1 ? 's' : ''} primeiro`)
  else if (r.minutosProrrogacao != null && r.minutos != null)
    l.push(`Empate no fim: prorrogação de ${r.minutosProrrogacao} min (quantas forem precisas)`)
  return l
}

/** Opções de ajuste por modalidade (null = "sem"). */
export const OPCOES_PONTOS = {
  '3x3': [21, 15, 10], '3x3-sub12': [21, 15, 10], '5x5': [null], mini: [null], '1x1': [11, 15, 21, null], racha: [null, 11, 15, 21, 30],
}
export const OPCOES_MINUTOS = {
  '3x3': [10, 15, 21], '3x3-sub12': [10, 15, 21], '5x5': [10, 8, 6, 5], mini: [8, 6, 10], '1x1': [null, 10, 15, 20], racha: [null, 10, 15, 20],
}
export const OPCOES_POSSE = {
  '3x3': [12, null], '3x3-sub12': [null, 24], mini: [null, 24], '5x5': [24, null], '1x1': [14, 12, 24, null], racha: [24, 14, 12, null],
}
