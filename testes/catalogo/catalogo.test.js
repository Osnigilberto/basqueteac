// Teste automático do catálogo compartilhado (shared/catalog), lido pelo site e pelo app.
// Rodar: node --test testes/catalogo   (sem dependências)
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import assert from 'node:assert/strict'

const ler = (n) => JSON.parse(readFileSync(new URL(`../../shared/catalog/${n}`, import.meta.url), 'utf8'))
const cat = ler('exercicios.json')
const anims = ler('animacoes.json').animacoes
const categorias = ler('categories.json')
const ex = cat.exercicios
const BLOCOS = ['aquecimento', 'fundamentos', 'jogo', 'calma']

test('200 exercícios com ids e nomes únicos', () => {
  assert.equal(ex.length, 200)
  assert.equal(new Set(ex.map((e) => e.id)).size, ex.length, 'id repetido')
  assert.equal(new Set(ex.map((e) => e.nome.toLowerCase())).size, ex.length, 'nome repetido')
})

test('cada exercício tem os campos e valores válidos', () => {
  const niveis = new Set(cat.niveis.map((n) => n.id))
  const fundamentos = new Set(cat.fundamentos.map((f) => f.id))
  for (const e of ex) {
    const onde = `exercício ${e.id}`
    assert.match(e.id, /^[a-z]{2}-[a-z0-9-]+$/, onde)
    assert.ok(BLOCOS.includes(e.bloco), `${onde}: bloco ${e.bloco}`)
    assert.ok(fundamentos.has(e.fundamento), `${onde}: fundamento ${e.fundamento}`)
    assert.ok(e.niveis.length > 0 && e.niveis.every((n) => niveis.has(n)), `${onde}: níveis`)
    assert.ok(Number.isInteger(e.minutos) && e.minutos >= 2 && e.minutos <= 30, `${onde}: minutos ${e.minutos}`)
    for (const k of ['nome', 'descricao', 'dica']) assert.ok(typeof e[k] === 'string' && e[k].trim().length > 2, `${onde}: ${k}`)
    assert.ok(typeof e.material === 'string' && e.material.trim(), `${onde}: material (use — quando não precisa)`)
    if ('casa' in e) assert.equal(e.casa, true, `${onde}: casa só pode ser true`)
  }
})

test('todo nível tem exercícios em todas as etapas do treino', () => {
  for (const n of cat.niveis) for (const b of BLOCOS) {
    assert.ok(ex.some((e) => e.bloco === b && e.niveis.includes(n.id)), `nível ${n.id} sem ${b}`)
  }
})

test('"Treinar em casa": 20 exercícios, nenhum é jogo coletivo', () => {
  const casa = ex.filter((e) => e.casa)
  assert.equal(casa.length, 20)
  assert.ok(casa.every((e) => e.bloco !== 'jogo'))
})

test('toda animação é de um exercício que existe e tem quadros em ordem', () => {
  const ids = new Set(ex.map((e) => e.id))
  for (const [id, a] of Object.entries(anims)) {
    assert.ok(ids.has(id), `animação de exercício inexistente: ${id}`)
    assert.ok(['meia', 'inteira'].includes(a.quadra), `${id}: quadra`)
    const atores = new Set(a.atores.map((x) => x.id))
    assert.ok(a.quadros.length >= 2, `${id}: poucos quadros`)
    a.quadros.reduce((t, q) => {
      assert.ok(q.t >= t, `${id}: tempo fora de ordem`)
      for (const ator of Object.keys(q.pos || {})) assert.ok(atores.has(ator), `${id}: ator ${ator} sem cadastro`)
      return q.t
    }, 0)
  }
})

test('categorias: faixas usadas pelos níveis existem', () => {
  const faixas = new Set(categorias.ageGroups.map((g) => g.id))
  for (const n of cat.niveis) for (const f of n.faixas) assert.ok(faixas.has(f), `faixa ${f} do nível ${n.id}`)
  for (const id of categorias.initiallyActive) {
    const [g, s] = [id.slice(0, id.lastIndexOf('-')), id.slice(id.lastIndexOf('-') + 1)]
    assert.ok(faixas.has(g) && categorias.genders.some((x) => x.id === s), `categoria ativa ${id}`)
  }
})
