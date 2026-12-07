// Animações dos exercícios na quadra (shared/catalog/animacoes.json).
// Espelho de android/.../data/Animacoes.kt — mesma regra de movimento.

import dados from '../../../shared/catalog/animacoes.json'

export const ANIMACOES = dados.animacoes
export const animacaoDe = (id) => ANIMACOES[id] || null

/** Cestas em decímetros (x de 0 a 150; a quadra inteira vai até y = 280). */
export const CESTA = [75, 16]
export const CESTA2 = [75, 264]

const suave = (u) => u * u * (3 - 2 * u)

/** Linha do tempo pronta: posição de cada ator e da bola em qualquer instante. */
export function prepararAnimacao(a) {
  const quadros = a.quadros
  const fim = quadros[quadros.length - 1].t
  // Para cada ator, a lista de (t, posição) dos quadros em que ele aparece.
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
        return [p0[0] + (p1[0] - p0[0]) * u, p0[1] + (p1[1] - p0[1]) * u]
      }
    }
    return tr[tr.length - 1][1]
  }

  // Com um jogador, a bola fica na mão dele (ao lado), sem cobrir o número.
  const naMao = (p) => p && [p[0] + 4.6, p[1] + 1.5]
  const alvo = (b, t) => (b === 'cesta' ? CESTA : b === 'cesta2' ? CESTA2 : Array.isArray(b) ? b : naMao(posAtor(b, t)))

  /** Bola: segue quem está com ela; entre donos diferentes, voa em linha (passe, arremesso, rebote). */
  function bola(t) {
    let k = 0
    while (k < quadros.length - 1 && quadros[k + 1].t <= t) k++
    const q = quadros[k]
    const prox = quadros[k + 1]
    if (!prox || prox.bola === q.bola) {
      const p = alvo(q.bola, t)
      return p && { p, drible: !!q.drible && typeof q.bola === 'string' && !q.bola.startsWith('cesta'), voo: 0 }
    }
    const u = (t - q.t) / (prox.t - q.t)
    const a0 = alvo(q.bola, q.t)
    const a1 = alvo(prox.bola, prox.t)
    if (!a0 || !a1) return null
    const arco = prox.bola === 'cesta' || prox.bola === 'cesta2' || q.bola === 'cesta' || q.bola === 'cesta2'
    return { p: [a0[0] + (a1[0] - a0[0]) * u, a0[1] + (a1[1] - a0[1]) * u], drible: false, voo: arco ? Math.sin(Math.PI * u) : 0 }
  }

  function legenda(t) {
    let txt = ''
    for (const q of quadros) if (q.t <= t && q.txt) txt = q.txt
    return txt
  }

  /** Caminho de cada jogador no exercício (para desenhar as setas). */
  const caminhos = a.atores
    .filter((x) => x.tipo !== 'cone' && (trilhas[x.id]?.length || 0) > 1)
    .map((x) => ({ id: x.id, tipo: x.tipo, pontos: trilhas[x.id].map(([, p]) => p) }))

  return { fim, posAtor, bola, legenda, caminhos }
}
