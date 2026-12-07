// Animações dos exercícios na quadra (shared/catalog/animacoes.json).
// Espelho de android/.../data/Animacoes.kt — mesma regra de movimento.

import dados from '../../../shared/catalog/animacoes.json'

export const ANIMACOES = dados.animacoes
export const animacaoDe = (id) => ANIMACOES[id] || null

/** Cestas em decímetros (x de 0 a 150; a quadra inteira vai até y = 280). */
export const CESTA = [75, 16]
export const CESTA2 = [75, 264]

const suave = (u) => u * u * (3 - 2 * u)
// arredonda para o desenho sair igual no servidor e no navegador
const arr = (n) => Math.round(n * 100) / 100

/**
 * Linha do tempo pronta: posição de cada ator e das bolas em qualquer instante.
 * Bola de um quadro: id do jogador (mão direita), "id<" (mão esquerda), "cesta", "cesta2", [x, y] ou null.
 * "bolas" (lista) vale para várias bolas; quadros sem bola/bolas/drible repetem o anterior.
 */
export function prepararAnimacao(a) {
  const quadros = []
  let bolas = []
  let drible = false
  for (const q of a.quadros) {
    if (q.bolas) bolas = q.bolas
    else if (q.bola !== undefined) bolas = q.bola === null ? [] : [q.bola]
    if (q.drible !== undefined) drible = q.drible
    quadros.push({ ...q, bolas, drible })
  }
  const fim = quadros[quadros.length - 1].t
  const trilhas = {}
  for (const q of quadros) for (const [id, p] of Object.entries(q.pos || {})) (trilhas[id] ||= []).push([q.t, p])

  function posAtor(id, t) {
    const tr = trilhas[id]
    if (!tr) return null
    if (t <= tr[0][0]) return tr[0][1]
    for (let i = 1; i < tr.length; i++) {
      const [t1, p1] = tr[i]
      if (t <= t1) {
        const [t0, p0] = tr[i - 1]
        const u = suave(t1 === t0 ? 1 : (t - t0) / (t1 - t0))
        return [arr(p0[0] + (p1[0] - p0[0]) * u), arr(p0[1] + (p1[1] - p0[1]) * u)]
      }
    }
    return tr[tr.length - 1][1]
  }

  const ehJogador = (b) => typeof b === 'string' && b !== 'cesta' && b !== 'cesta2'
  const ehCesta = (b) => b === 'cesta' || b === 'cesta2'
  // Com um jogador, a bola fica na mão dele (ao lado), sem cobrir o número.
  function alvo(b, t) {
    if (b == null) return null
    if (b === 'cesta') return CESTA
    if (b === 'cesta2') return CESTA2
    if (Array.isArray(b)) return b
    const esq = b.endsWith('<')
    const p = posAtor(esq ? b.slice(0, -1) : b, t)
    return p && [p[0] + (esq ? -4.6 : 4.6), p[1] + 1.5]
  }
  const igual = (x, y) => x === y || (Array.isArray(x) && Array.isArray(y) && x[0] === y[0] && x[1] === y[1])

  /** Bolas: seguem quem está com elas; entre donos diferentes, voam em linha (passe, arremesso, rebote). */
  function listaBolas(t) {
    let k = 0
    while (k < quadros.length - 1 && quadros[k + 1].t <= t) k++
    const q = quadros[k]
    const prox = quadros[k + 1]
    const saida = []
    q.bolas.forEach((b, i) => {
      const b2 = prox ? prox.bolas[i] : b
      if (!prox || igual(b, b2) || b2 === undefined) {
        const p = alvo(b, t)
        if (p) saida.push({ i, p, drible: q.drible && ehJogador(b), voo: 0 })
        return
      }
      const a0 = alvo(b, q.t)
      const a1 = alvo(b2, prox.t)
      if (!a0 || !a1) return
      const u = (t - q.t) / (prox.t - q.t)
      const arco = ehCesta(b) || ehCesta(b2)
      saida.push({ i, p: [arr(a0[0] + (a1[0] - a0[0]) * u), arr(a0[1] + (a1[1] - a0[1]) * u)], drible: false, voo: arco ? arr(Math.sin(Math.PI * u)) : 0 })
    })
    return saida
  }

  function legenda(t) {
    let txt = ''
    for (const q of quadros) if (q.t <= t && q.txt) txt = q.txt
    return txt
  }

  /** Caminho de cada jogador no exercício (para desenhar o tracejado). */
  const caminhos = a.atores
    .filter((x) => x.tipo !== 'cone' && (trilhas[x.id]?.length || 0) > 1)
    .map((x) => ({ id: x.id, tipo: x.tipo, pontos: trilhas[x.id].map(([, p]) => p) }))

  return { fim, posAtor, bolas: listaBolas, legenda, caminhos }
}
