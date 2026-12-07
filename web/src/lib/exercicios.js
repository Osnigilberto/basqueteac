// Banco de exercícios do Planejar treino (shared/catalog/exercicios.json).
// Espelho de android/.../data/Exercicios.kt — mesma regra de sugestão.

import catalogo from '../../../shared/catalog/exercicios.json'

export const NIVEIS = catalogo.niveis
export const FUNDAMENTOS = catalogo.fundamentos
export const EXERCICIOS = catalogo.exercicios

export const nomeFundamento = (id) => FUNDAMENTOS.find((f) => f.id === id)?.nome || id

/** Nível da turma pelo id da categoria ("sub13-m" → iniciacao). */
export function nivelDaCategoria(categoryId) {
  const faixa = (categoryId || '').split('-')[0]
  return NIVEIS.find((n) => n.faixas.includes(faixa))?.id || 'adulto'
}

/** Tipo do bloco pelo nome que o técnico deu. */
export function tipoDoBloco(nome) {
  const n = (nome || '').toLowerCase()
  if (n.includes('aquec')) return 'aquecimento'
  if (n.includes('calma') || n.includes('along')) return 'calma'
  if (n.includes('jogo') || n.includes('coletivo')) return 'jogo'
  return 'fundamentos'
}

export function exerciciosPara(nivel, bloco, fundamento = null) {
  return EXERCICIOS.filter((e) => e.niveis.includes(nivel) && (!bloco || e.bloco === bloco) && (!fundamento || e.fundamento === fundamento))
}

/** Texto que entra na descrição do bloco. */
export const textoExercicio = (e) => `${e.nome} (${e.minutos} min): ${e.descricao}${e.dica ? ` Dica: ${e.dica}` : ''}`

/** Acrescenta o exercício ao bloco (o tempo do bloco passa a somar os exercícios). */
export function adicionarAoBloco(bloco, e) {
  const vazio = !bloco.descricao?.trim() || !bloco._comExercicio
  return {
    ...bloco,
    descricao: vazio ? textoExercicio(e) : `${bloco.descricao}\n\n${textoExercicio(e)}`,
    minutos: vazio ? e.minutos : (Number(bloco.minutos) || 0) + e.minutos,
    _comExercicio: true,
  }
}

const embaralhar = (l) => [...l].map((x) => [Math.random(), x]).sort((a, b) => a[0] - b[0]).map(([, x]) => x)

/** Treino completo para a turma, com foco no fundamento do dia. */
export function treinoSugerido(nivel, fundamento) {
  const pega = (bloco, n, preferir) => {
    const todos = embaralhar(exerciciosPara(nivel, bloco))
    const primeiro = preferir ? todos.filter((e) => e.fundamento === preferir) : []
    return [...primeiro, ...todos.filter((e) => !primeiro.includes(e))].slice(0, n)
  }
  const bloco = (nome, lista) => ({
    nome,
    minutos: lista.reduce((s, e) => s + e.minutos, 0),
    descricao: lista.map(textoExercicio).join('\n\n'),
  })
  return {
    titulo: `${nomeFundamento(fundamento)}`,
    objetivo: `Melhorar ${nomeFundamento(fundamento).toLowerCase()} com exercícios e levar para o jogo.`,
    blocos: [
      bloco('Aquecimento', pega('aquecimento', 1, fundamento)),
      bloco('Fundamentos', pega('fundamentos', 2, fundamento)),
      bloco('Jogo coletivo', pega('jogo', 1, null)),
      bloco('Volta à calma', pega('calma', 1, null)),
    ].filter((b) => b.descricao),
  }
}
