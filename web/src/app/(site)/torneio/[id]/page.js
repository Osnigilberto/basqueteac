import { notFound } from 'next/navigation'
import PageHeader from '@/components/site/PageHeader'
import TorneioView from '@/components/Torneio/TorneioView'
import { adminDb } from '@/lib/firebaseAdmin'
import { ORG_ID } from '@/lib/categories'
import { modalidade } from '@/lib/modalidade'
import { formato } from '@/lib/torneio'
import AtualizarSozinho from './AtualizarSozinho'
import styles from './torneio.module.css'

// Página pública do torneio: classificação, jogos e chave, sempre com os
// placares mais recentes (a página se atualiza sozinha a cada 30 segundos).

const ms = (v) => (v?.toMillis ? v.toMillis() : null)

async function carregar(id) {
  if (!/^[A-Za-z0-9_-]{1,64}$/.test(id)) return null
  const db = adminDb()
  const snap = await db.doc(`organizations/${ORG_ID}/tournaments/${id}`).get()
  if (!snap.exists) return null
  const d = snap.data()
  const t = {
    id,
    nome: d.nome || 'Torneio',
    modalidade: d.modalidade || '3x3',
    regras: d.regras || null,
    formato: d.formato || 'grupos',
    grupos: d.grupos ?? 1,
    classificam: d.classificam ?? 2,
    extras: d.extras ?? 0,
    turnos: d.turnos ?? 1,
    terceiro: !!d.terceiro,
    local: d.local || '',
    data: ms(d.data),
    encerrado: !!d.encerrado,
    equipes: (d.equipes || []).map((e) => ({ id: e.id, nome: e.nome, jogadores: e.jogadores || [], grupo: e.grupo ?? null })),
    partidas: (d.partidas || []).map((p) => ({ grupo: null, ordem: 0, gameId: null, placarA: null, placarB: null, ...p })),
  }

  const gids = [...new Set(t.partidas.map((p) => p.gameId).filter(Boolean))]
  const uids = [...new Set(t.equipes.flatMap((e) => e.jogadores))]
  const [jogos, perfis] = await Promise.all([
    gids.length ? db.getAll(...gids.map((g) => db.doc(`games/${g}`))) : [],
    uids.length ? db.getAll(...uids.map((u) => db.doc(`users/${u}`))) : [],
  ])
  const placares = {}
  jogos.forEach((g) => {
    if (!g.exists) return
    const x = g.data()
    placares[g.id] = { status: x.status || 'scheduled', a: x.teamA?.score ?? 0, b: x.teamB?.score ?? 0 }
  })
  // Na página pública só o apelido ou o primeiro nome do jogador
  const nomes = {}
  perfis.forEach((p) => {
    if (!p.exists) return
    const x = p.data()
    nomes[p.id] = x.nickname || (x.name || '').split(' ')[0] || 'Jogador'
  })
  return { t, placares, nomes }
}

export async function generateMetadata({ params }) {
  const { id } = await params
  try {
    const r = await carregar(id)
    if (!r) return { title: 'Torneio' }
    const desc = `${modalidade(r.t.modalidade)?.titulo || ''} · ${formato(r.t.formato).titulo} · ${r.t.equipes.length} equipes. Classificação, jogos e chave ao vivo.`
    return { title: r.t.nome, description: desc, openGraph: { title: r.t.nome, description: desc } }
  } catch {
    return { title: 'Torneio' }
  }
}

export default async function TorneioPublico({ params }) {
  const { id } = await params
  let r
  try {
    r = await carregar(id)
  } catch (error) {
    console.error('[torneio público]', error)
    return (
      <PageHeader rotulo="Torneio" titulo="Torneio">
        Não foi possível abrir o torneio agora. Tente de novo em instantes.
      </PageHeader>
    )
  }
  if (!r) notFound()
  const { t, placares, nomes } = r
  const quando = t.data ? new Date(t.data).toLocaleDateString('pt-BR', { timeZone: 'America/Sao_Paulo' }) : null

  return (
    <>
      <PageHeader rotulo="Torneio" titulo={t.nome}>
        {[quando, t.local].filter(Boolean).join(' · ') || 'Acompanhe a classificação, os jogos e a chave.'}
      </PageHeader>
      <section className="secao">
        <div className={`container ${styles.tema}`}>
          <TorneioView t={t} placares={placares} nomes={nomes} linkJogo="/app/game/" />
          {!t.encerrado && <AtualizarSozinho />}
        </div>
      </section>
    </>
  )
}
