// Banco de exercícios do Planejar treino (shared/catalog/exercicios.json).
// Espelho de android/.../data/Exercicios.kt — mesmas regras da grade e da sugestão.

import catalogo from '../../../shared/catalog/exercicios.json'

export const NIVEIS = catalogo.niveis
export const FUNDAMENTOS = catalogo.fundamentos
export const EXERCICIOS = catalogo.exercicios
const POR_ID = Object.fromEntries(EXERCICIOS.map((e) => [e.id, e]))
export const exercicio = (id) => POR_ID[id] || null

/** As 4 etapas do treino, na ordem. Cada uma vira um bloco do plano. */
export const ETAPAS = [
  { id: 'aquecimento', nome: 'Aquecimento' },
  { id: 'fundamentos', nome: 'Fundamentos' },
  { id: 'jogo', nome: 'Jogo coletivo' },
  { id: 'calma', nome: 'Volta à calma' },
]

/** Fundamentos que servem de foco do treino sugerido. */
export const FOCOS = FUNDAMENTOS.filter((f) => f.id !== 'fisico' && f.id !== 'coletivo')

export const nomeFundamento = (id) => FUNDAMENTOS.find((f) => f.id === id)?.nome || id

/** Nível da turma pelo id da categoria ("sub13-m" → iniciacao). */
export function nivelDaCategoria(categoryId) {
  const faixa = (categoryId || '').split('-')[0]
  return NIVEIS.find((n) => n.faixas.includes(faixa))?.id || 'adulto'
}

export function exerciciosPara(nivel, bloco, fundamento = null) {
  return EXERCICIOS.filter((e) => e.niveis.includes(nivel) && (!bloco || e.bloco === bloco) && (!fundamento || e.fundamento === fundamento))
}

/** Texto que entra na descrição do bloco. */
export const textoExercicio = (e) => `${e.nome} (${e.minutos} min): ${e.descricao}${e.dica ? ` Dica: ${e.dica}` : ''}`

/** Escolhas vazias: { aquecimento: [], fundamentos: [], jogo: [], calma: [] } (ids na ordem do treino). */
export const escolhasVazias = () => Object.fromEntries(ETAPAS.map((e) => [e.id, []]))

/**
 * Lê os blocos de um plano salvo e volta para a grade.
 * Bloco feito só de exercícios do banco vira escolhas; bloco com texto livre
 * (planos antigos) fica em `extras` e é salvo do jeito que estava.
 */
export function escolhasDe(blocos) {
  const escolhas = escolhasVazias()
  const extras = []
  for (const b of blocos || []) {
    const texto = (b.descricao || '').trim()
    const achados = EXERCICIOS.map((e) => [texto.indexOf(`${e.nome} (`), e])
      .filter(([i]) => i >= 0)
      .sort((x, y) => x[0] - y[0])
      .map(([, e]) => e)
    const soBanco = achados.length > 0 && achados.map(textoExercicio).join('\n\n') === texto
    if (!soBanco) {
      if (b.nome?.trim() || texto) extras.push(b)
      continue
    }
    for (const e of achados) if (!escolhas[e.bloco].includes(e.id)) escolhas[e.bloco].push(e.id)
  }
  return { escolhas, extras }
}

/** Marca ou desmarca um exercício (desmarcado sai da ordem). */
export function alternar(escolhas, e) {
  const l = escolhas[e.bloco] || []
  return { ...escolhas, [e.bloco]: l.includes(e.id) ? l.filter((x) => x !== e.id) : [...l, e.id] }
}

/** Minutos de uma etapa (ou do treino todo, sem etapa). */
export function minutosDe(escolhas, etapa = null) {
  const ids = etapa ? escolhas[etapa] || [] : ETAPAS.flatMap((x) => escolhas[x.id] || [])
  return ids.reduce((s, id) => s + (exercicio(id)?.minutos || 0), 0)
}

/** Grade → blocos do plano: um por etapa (formato antigo "Nome (8 min): descrição") + os extras. */
export function montar(escolhas, extras = []) {
  const blocos = ETAPAS.map((et) => {
    const l = (escolhas[et.id] || []).map(exercicio).filter(Boolean)
    return { nome: et.nome, minutos: l.reduce((s, e) => s + e.minutos, 0), descricao: l.map(textoExercicio).join('\n\n') }
  }).filter((b) => b.descricao)
  return [...blocos, ...extras]
}

const embaralhar = (l) => [...l].map((x) => [Math.random(), x]).sort((a, b) => a[0] - b[0]).map(([, x]) => x)

/** Treino sugerido para a turma, com foco no fundamento do dia: já marca a grade. */
export function treinoSugerido(nivel, foco) {
  const pega = (bloco, n, preferir) => {
    const todos = embaralhar(exerciciosPara(nivel, bloco))
    const primeiro = preferir ? todos.filter((e) => e.fundamento === preferir) : []
    return [...primeiro, ...todos.filter((e) => !primeiro.includes(e))].slice(0, n).map((e) => e.id)
  }
  const nome = nomeFundamento(foco)
  return {
    titulo: nome,
    objetivo: `Melhorar ${nome.toLowerCase()} com exercícios e levar para o jogo.`,
    escolhas: {
      aquecimento: pega('aquecimento', 1, foco),
      fundamentos: pega('fundamentos', 3, foco),
      jogo: pega('jogo', 1, foco),
      calma: pega('calma', 1, null),
    },
  }
}
