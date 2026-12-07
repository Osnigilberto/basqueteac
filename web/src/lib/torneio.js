// Torneios: organizations/{orgId}/tournaments/{id}. Espelho de
// android/.../data/Torneio.kt — a geração das partidas e o cálculo de
// classificação, chave e desempate precisam dar o mesmo resultado nos dois.
//
// Fonte de um lado da partida:
//   eq:{equipeId}   equipe fixa
//   pos:{G}{n}      n-º colocado do grupo G
//   melhor:{n}:{k}  k-º melhor entre os n-ºs colocados dos grupos
//   venc:{id} / perd:{id}  vencedor / perdedor da partida id
//   bye             folga

export const FORMATOS = [
  { id: 'grupos', titulo: 'Grupos + mata-mata', resumo: 'Fase de grupos e os melhores vão para a chave final' },
  { id: 'mata', titulo: 'Só mata-mata', resumo: 'Chave eliminatória direta; perdeu, está fora' },
  { id: 'pontos', titulo: 'Pontos corridos', resumo: 'Todos contra todos; campeão é quem somar mais vitórias' },
]

export const formato = (id) => FORMATOS.find((f) => f.id === id) || FORMATOS[0]

const letra = (i) => String.fromCharCode(65 + i)

// ------------------------------------------------------------ geração

export function rodadasTodosContraTodos(n, turnos = 1) {
  if (n < 2) return []
  const ids = Array.from({ length: n }, (_, i) => i)
  if (n % 2 === 1) ids.push(null)
  const m = ids.length
  const rodadas = []
  let giro = [...ids]
  for (let r = 0; r < m - 1; r++) {
    const pares = []
    for (let i = 0; i < m / 2; i++) {
      const a = giro[i]
      const b = giro[m - 1 - i]
      if (a !== null && b !== null) pares.push((r + i) % 2 === 0 ? [a, b] : [b, a])
    }
    rodadas.push(pares)
    giro = [giro[0], giro[m - 1], ...giro.slice(1, m - 1)]
  }
  return turnos >= 2 ? [...rodadas, ...rodadas.map((r) => r.map(([a, b]) => [b, a]))] : rodadas
}

export function ordemDeChave(tamanho) {
  let ordem = [1]
  while (ordem.length < tamanho) {
    const n = ordem.length * 2
    ordem = ordem.flatMap((s) => [s, n + 1 - s])
  }
  return ordem
}

export function proximaPotenciaDe2(n) {
  let p = 1
  while (p < n) p *= 2
  return p
}

export function nomeRodadaMata(jogos) {
  return { 1: 'Final', 2: 'Semifinal', 4: 'Quartas de final', 8: 'Oitavas de final', 16: '16 avos de final' }[jogos] || 'Rodada eliminatória'
}

export function cabecasDosGrupos(grupos, classificam, extras) {
  const l = []
  for (let pos = 1; pos <= classificam; pos++) for (let g = 0; g < grupos; g++) l.push(`pos:${letra(g)}${pos}`)
  for (let k = 1; k <= extras; k++) l.push(`melhor:${classificam + 1}:${k}`)
  return l
}

const partida = (p) => ({ grupo: null, ordem: 0, gameId: null, placarA: null, placarB: null, ...p })

export function gerarChave(cabecas, terceiro) {
  if (cabecas.length < 2) return []
  const ordem = ordemDeChave(proximaPotenciaDe2(cabecas.length))
  const partidas = []
  let anterior = []
  for (let i = 0; i < ordem.length / 2; i++) {
    const [s1, s2] = [ordem[2 * i], ordem[2 * i + 1]]
    const id = `m1-${i + 1}`
    partidas.push(partida({ id, fase: 'mata', rodada: 1, ordem: i, fonteA: cabecas[s1 - 1], fonteB: cabecas[s2 - 1] ?? 'bye' }))
    anterior.push(id)
  }
  let rodada = 2
  let semis = []
  while (anterior.length > 1) {
    if (anterior.length === 2) semis = [...anterior]
    const atual = []
    for (let i = 0; i < anterior.length / 2; i++) {
      const id = `m${rodada}-${i + 1}`
      partidas.push(partida({ id, fase: 'mata', rodada, ordem: i, fonteA: `venc:${anterior[2 * i]}`, fonteB: `venc:${anterior[2 * i + 1]}` }))
      atual.push(id)
    }
    anterior = atual
    rodada++
  }
  if (terceiro && semis.length === 2) {
    partidas.push(partida({ id: 'terceiro', fase: 'terceiro', rodada: rodada - 1, ordem: 1, fonteA: `perd:${semis[0]}`, fonteB: `perd:${semis[1]}` }))
  }
  return partidas
}

export function gerarPartidas(fmt, equipes, classificam, extras, turnos, terceiro) {
  if (fmt === 'mata') return gerarChave(equipes.map((e) => `eq:${e.id}`), terceiro)
  if (fmt === 'pontos') {
    return rodadasTodosContraTodos(equipes.length, turnos).flatMap((pares, r) =>
      pares.map(([a, b], i) => partida({ id: `p${r + 1}-${i + 1}`, fase: 'grupos', grupo: 'A', rodada: r + 1, ordem: i, fonteA: `eq:${equipes[a].id}`, fonteB: `eq:${equipes[b].id}` }))
    )
  }
  const porGrupo = {}
  equipes.forEach((e) => (porGrupo[e.grupo || 'A'] ||= []).push(e))
  const nomes = Object.keys(porGrupo).sort()
  const fase = nomes.flatMap((g) =>
    rodadasTodosContraTodos(porGrupo[g].length, turnos).flatMap((pares, r) =>
      pares.map(([a, b], i) => partida({ id: `g${g}-${r + 1}-${i + 1}`, fase: 'grupos', grupo: g, rodada: r + 1, ordem: i, fonteA: `eq:${porGrupo[g][a].id}`, fonteB: `eq:${porGrupo[g][b].id}` }))
    )
  )
  return [...fase, ...gerarChave(cabecasDosGrupos(nomes.length, classificam, extras), terceiro)]
}

/** Serpentina A B C D D C B A... (equipes em ordem de força). */
export function distribuirEmGrupos(equipes, grupos) {
  if (grupos <= 1) return equipes.map((e) => ({ ...e, grupo: 'A' }))
  return equipes.map((e, i) => {
    const volta = Math.floor(i / grupos)
    const pos = i % grupos
    return { ...e, grupo: letra(volta % 2 === 0 ? pos : grupos - 1 - pos) }
  })
}

/** N equipes equilibradas pela média de pontos (serpentina). */
export function sortearEquipes(uids, quantidade, notas) {
  const pool = [...uids].sort(() => Math.random() - 0.5).sort((a, b) => (notas[b] || 0) - (notas[a] || 0))
  const times = Array.from({ length: quantidade }, () => [])
  pool.forEach((uid, i) => {
    const volta = Math.floor(i / quantidade)
    const pos = i % quantidade
    times[volta % 2 === 0 ? pos : quantidade - 1 - pos].push(uid)
  })
  return times
}

// ------------------------------------------------------------ cálculo

const ordinal = (n) => `${n}º`

/**
 * Classificação, chave e pódio a partir dos resultados.
 * placares: { [gameId]: { status, a, b } }
 */
export function calcularTorneio(t, placares = {}) {
  const fiba3 = t.modalidade === '3x3' || t.modalidade === '3x3-sub12'
  const equipe = (id) => t.equipes.find((e) => e.id === id)
  const nomesGrupos = [...new Set(t.equipes.map((e) => e.grupo).filter(Boolean))].sort()
  const sit = {}

  function situar(p, a, b, ra, rb) {
    const nomeA = equipe(a)?.nome ?? ra
    const nomeB = equipe(b)?.nome ?? rb
    if (p.fonteA === 'bye' || p.fonteB === 'bye') {
      const quem = p.fonteA === 'bye' ? b : a
      return { partida: p, equipeA: a, equipeB: b, rotuloA: nomeA, rotuloB: nomeB, placarA: null, placarB: null, aoVivo: false, encerrada: quem != null, vencedor: quem, perdedor: null, folga: true }
    }
    const jogo = p.gameId ? placares[p.gameId] : null
    let pa = null, pb = null, vivo = false, fim = false
    if (jogo?.status === 'finished') { pa = jogo.a; pb = jogo.b; fim = true }
    else if (jogo?.status === 'live') { pa = jogo.a; pb = jogo.b; vivo = true }
    else if (p.placarA != null && p.placarB != null) { pa = p.placarA; pb = p.placarB; fim = true }
    const valido = fim && a != null && b != null
    const venc = valido && pa !== pb ? (pa > pb ? a : b) : null
    const perd = venc ? (venc === a ? b : a) : null
    return { partida: p, equipeA: a, equipeB: b, rotuloA: nomeA, rotuloB: nomeB, placarA: pa, placarB: pb, aoVivo: vivo, encerrada: valido, vencedor: venc, perdedor: perd, folga: false }
  }

  const eq = (f) => (f.startsWith('eq:') ? f.slice(3) : null)
  const deGrupo = t.partidas.filter((p) => p.fase === 'grupos')
  deGrupo.forEach((p) => (sit[p.id] = situar(p, eq(p.fonteA), eq(p.fonteB), '', '')))

  function linhas(ids, jogos) {
    const res = {}
    ids.forEach((id) => {
      const meus = jogos.filter((s) => s.encerrada && (s.equipeA === id || s.equipeB === id))
      let pro = 0, contra = 0, v = 0, d = 0, fiba = 0
      meus.forEach((s) => {
        const [meu, dele] = s.equipeA === id ? [s.placarA, s.placarB] : [s.placarB, s.placarA]
        pro += meu; contra += dele; fiba += Math.min(meu, 21)
        if (meu > dele) v++
        else if (meu < dele) d++
      })
      res[id] = { equipe: id, jogos: meus.length, vitorias: v, derrotas: d, pontosPro: pro, pontosContra: contra, saldo: pro - contra, pontos: v * 2 + d, mediaFiba: meus.length ? fiba / meus.length : 0 }
    })
    return res
  }

  function ordenar(ids, jogos) {
    const l = linhas(ids, jogos)
    const chave = (x) => (fiba3 ? x.vitorias : x.pontos)
    const grupos = {}
    Object.values(l).forEach((x) => (grupos[chave(x)] ||= []).push(x))
    return Object.keys(grupos).map(Number).sort((a, b) => b - a).flatMap((k) => {
      const empatados = grupos[k]
      if (empatados.length === 1) return empatados
      const ids2 = new Set(empatados.map((x) => x.equipe))
      const entre = jogos.filter((s) => ids2.has(s.equipeA) && ids2.has(s.equipeB))
      const h2h = linhas([...ids2], entre)
      return [...empatados].sort((x, y) =>
        (h2h[y.equipe].vitorias - h2h[x.equipe].vitorias) ||
        (fiba3 ? 0 : h2h[y.equipe].saldo - h2h[x.equipe].saldo) ||
        (fiba3 ? y.mediaFiba - x.mediaFiba : y.saldo - x.saldo) ||
        (y.pontosPro - x.pontosPro) ||
        (equipe(x.equipe)?.nome || '').localeCompare(equipe(y.equipe)?.nome || '')
      )
    })
  }

  const porGrupo = {}
  deGrupo.forEach((p) => (porGrupo[p.grupo || 'A'] ||= []).push(p))
  const gruposCompletos = new Set(Object.entries(porGrupo).filter(([, ps]) => ps.every((p) => sit[p.id].encerrada)).map(([g]) => g))
  const classificacao = {}
  ;(nomesGrupos.length ? nomesGrupos : ['A']).forEach((g) => {
    const ids = t.equipes.filter((e) => (e.grupo || 'A') === g).map((e) => e.id)
    classificacao[g] = ordenar(ids, (porGrupo[g] || []).map((p) => sit[p.id]))
  })

  function melhoresDaPosicao(n) {
    return Object.values(classificacao).map((l) => l[n - 1]).filter(Boolean).sort((x, y) =>
      ((y.jogos ? y.vitorias / y.jogos : 0) - (x.jogos ? x.vitorias / x.jogos : 0)) ||
      (fiba3 ? y.mediaFiba - x.mediaFiba : y.saldo / Math.max(y.jogos, 1) - x.saldo / Math.max(x.jogos, 1)) ||
      (y.pontosPro / Math.max(y.jogos, 1) - x.pontosPro / Math.max(x.jogos, 1))
    ).map((x) => x.equipe)
  }

  function rotuloPartida(id) {
    const p = t.partidas.find((x) => x.id === id)
    if (!p) return id
    const n = t.partidas.filter((x) => x.fase === 'mata' && x.rodada === p.rodada).length
    if (n === 1) return 'da final'
    const sigla = { 2: 'SF', 4: 'QF', 8: 'OF' }[n] || `R${p.rodada}-`
    return `${sigla}${p.ordem + 1}`
  }

  function resolver(f) {
    if (f.startsWith('eq:')) return [f.slice(3), '']
    if (f === 'bye') return [null, 'Folga']
    if (f.startsWith('pos:')) {
      const g = f.slice(4, 5)
      const n = parseInt(f.slice(5), 10) || 1
      const r = `${ordinal(n)} do Grupo ${g}`
      return [gruposCompletos.has(g) ? classificacao[g]?.[n - 1]?.equipe ?? null : null, r]
    }
    if (f.startsWith('melhor:')) {
      const [n, k] = f.slice(7).split(':').map((x) => parseInt(x, 10) || 1)
      const r = `${k}º melhor ${ordinal(n)} colocado`
      const todos = nomesGrupos.every((g) => gruposCompletos.has(g))
      return [todos ? melhoresDaPosicao(n)[k - 1] ?? null : null, r]
    }
    if (f.startsWith('venc:')) return [sit[f.slice(5)]?.vencedor ?? null, `Vencedor ${rotuloPartida(f.slice(5))}`]
    if (f.startsWith('perd:')) return [sit[f.slice(5)]?.perdedor ?? null, `Perdedor ${rotuloPartida(f.slice(5))}`]
    return [null, 'A definir']
  }

  t.partidas
    .filter((p) => p.fase !== 'grupos')
    .sort((x, y) => x.rodada - y.rodada || (x.fase === 'terceiro') - (y.fase === 'terceiro') || x.ordem - y.ordem)
    .forEach((p) => {
      const [a, ra] = resolver(p.fonteA)
      const [b, rb] = resolver(p.fonteB)
      sit[p.id] = situar(p, a, b, ra, rb)
    })

  let podio = []
  if (t.formato === 'pontos') {
    if (gruposCompletos.has('A')) podio = (classificacao.A || []).slice(0, 3).map((x) => x.equipe)
  } else {
    const mata = t.partidas.filter((p) => p.fase === 'mata')
    const ultima = mata.reduce((a, p) => (!a || p.rodada > a.rodada ? p : a), null)
    const f = ultima && sit[ultima.id]
    if (f?.vencedor) podio = [f.vencedor, f.perdedor, sit.terceiro?.vencedor ?? null]
  }

  const reais = Object.values(sit).filter((s) => !s.folga)
  return {
    situacoes: sit,
    classificacao,
    gruposCompletos,
    nomesGrupos,
    podio,
    equipe,
    total: reais.length,
    encerradas: reais.filter((s) => s.encerrada).length,
  }
}

/** Blocos de jogos para listar (rodadas dos grupos e fases do mata-mata). */
export function blocosDeJogos(t) {
  const blocos = []
  const por = {}
  t.partidas.forEach((p) => {
    let titulo
    if (p.fase === 'terceiro') titulo = 'Disputa de 3º lugar'
    else if (p.fase === 'mata') titulo = nomeRodadaMata(t.partidas.filter((x) => x.fase === 'mata' && x.rodada === p.rodada).length)
    else if (t.formato === 'pontos') titulo = `${p.rodada}ª rodada`
    else titulo = `Grupo ${p.grupo} · ${p.rodada}ª rodada`
    if (!por[titulo]) { por[titulo] = []; blocos.push({ titulo, partidas: por[titulo] }) }
    por[titulo].push(p)
  })
  return blocos
}
