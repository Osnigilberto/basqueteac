'use client'

// Evolução mês a mês de um atleta: presença nos treinos do time (%), pontos em jogos
// e desafios feitos. Usada pelo responsável (filho) e pela comissão (Minha turma).
// Espelho de android/.../data/Evolucao.kt.

import { collection, getDocs, query, where } from 'firebase/firestore'
import { db } from './firebase'
import { ORG_ID } from './categories'
import { fetchGroupData, playerGameLog } from './gameStats'

const NOMES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez']
const pedacos = (l, n) => Array.from({ length: Math.ceil(l.length / n) }, (_, i) => l.slice(i * n, i * n + n))
const mesDe = (d) => d.toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' }).slice(0, 7)

/** Os últimos `n` meses ('AAAA-MM'), do mais antigo ao atual. */
export function ultimosMeses(n = 6, agora = new Date()) {
  const r = []
  for (let i = n - 1; i >= 0; i--) {
    const d = new Date(agora.getFullYear(), agora.getMonth() - i, 15)
    r.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
  }
  return r
}

export const rotuloMes = (m) => NOMES[Number(m.slice(5, 7)) - 1]

/**
 * Junta tudo por mês. `chamadas`: [{ data, presentes }], `jogos`: [{ date: Date, points }],
 * `desafios`: [Date]. `chave` é como o atleta aparece na chamada (uid ou "a:{id}").
 */
export function agruparPorMes(meses, { chave, chamadas = [], jogos = [], desafios = [] }) {
  return meses.map((m) => {
    const ch = chamadas.filter((c) => c.data.startsWith(m))
    const pres = ch.filter((c) => c.presentes.includes(chave)).length
    const js = jogos.filter((j) => mesDe(j.date) === m)
    return {
      mes: m,
      rotulo: rotuloMes(m),
      chamadas: ch.length,
      presenca: ch.length ? Math.round((pres * 100) / ch.length) : null,
      jogos: js.length,
      pontos: js.reduce((s, j) => s + (j.points || 0), 0),
      desafios: desafios.filter((d) => mesDe(d) === m).length,
    }
  })
}

/** Busca e agrupa os últimos `n` meses. `uid` só para quem tem conta (jogos e desafios). */
export async function evolucaoMensal({ chave, uid, cats = [], n = 6 }) {
  const meses = ultimosMeses(n)
  const desde = `${meses[0]}-01`
  const [chamadas, jogos, desafios] = await Promise.all([
    cats.length
      ? Promise.all(pedacos(cats, 10).map((p) => getDocs(query(collection(db, 'organizations', ORG_ID, 'attendance'), where('categoryId', 'in', p)))))
          .then((s) => s.flatMap((x) => x.docs.map((d) => d.data())).filter((a) => a.date >= desde).map((a) => ({ data: a.date, presentes: a.presentes || [] })))
          .catch(() => [])
      : [],
    uid
      ? fetchGroupData().then(({ games }) => playerGameLog(games, uid).map((g) => ({ date: g.date.toDate(), points: g.points }))).catch(() => [])
      : [],
    uid
      ? getDocs(query(collection(db, 'challenge_results'), where('uid', '==', uid)))
          .then((s) => s.docs.map((d) => d.data().createdAt).filter((t) => t?.toDate).map((t) => t.toDate()))
          .catch(() => [])
      : [],
  ])
  return agruparPorMes(meses, { chave, chamadas, jogos, desafios })
}
