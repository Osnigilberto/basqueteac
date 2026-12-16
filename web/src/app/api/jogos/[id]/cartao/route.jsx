/* eslint-disable @next/next/no-img-element -- o next/og (Satori) só aceita <img> */
// Cartão do resultado para o Instagram (1080×1350, PNG): placar, data e o MVP.
// Privacidade (menores): do MVP só o apelido e o número da camisa; a foto só aparece
// com autorização de imagem: menor → o responsável (members/{uid}.consent.usoDeImagem);
// adulto → ele mesmo em Editar perfil (users/{uid}.usoDeImagem). Sem data de nascimento, sem foto.
import { ImageResponse } from 'next/og'
import { adminDb } from '@/lib/firebaseAdmin'
import { ORG_ID } from '@/lib/categories'

const STATS = ['points', 'rebounds', 'assists', 'blocks', 'steals']
const total = (s) => STATS.reduce((a, k) => a + (s[k] || 0), 0)
const VERDE = '#0F3D23'
const VERDE_CLARO = '#1F6B3A'
// Identidade FARMERS: vermelho nos selos, creme nos destaques de texto
// (vermelho como texto some no verde escuro).
const VERMELHO = '#C8102E'
const CREME = '#F4EAD2'

function idade(nasc) {
  const d = /^\d{4}-\d{2}-\d{2}/.test(nasc || '') ? new Date(`${nasc.slice(0, 10)}T12:00:00Z`) : null
  if (!d) return null
  const h = new Date()
  let i = h.getUTCFullYear() - d.getUTCFullYear()
  if (h.getUTCMonth() < d.getUTCMonth() || (h.getUTCMonth() === d.getUTCMonth() && h.getUTCDate() < d.getUTCDate())) i--
  return i
}

/** Foto só com autorização de imagem (menor: só o responsável decide; adulto: Editar perfil). */
function podeMostrarFoto(perfil, membro) {
  if (membro?.consent) return membro.consent.usoDeImagem === true
  if (membro?.menor === true) return false
  const i = idade(perfil.birthDate)
  return i != null && i >= 18 && perfil.usoDeImagem === true
}

async function dadosDoCartao(id) {
  const db = adminDb()
  const s = await db.collection('games').doc(id).get()
  if (!s.exists || s.data().status !== 'finished') return null
  const g = s.data()
  const stats = (await db.collection('games').doc(id).collection('stats').get()).docs.map((d) => d.data()).filter((x) => x.uid)
  const melhor = stats.reduce((m, x) => (!m || total(x) > total(m) ? x : m), null)
  let mvp = null
  if (melhor && total(melhor) > 0) {
    const [u, m] = await Promise.all([
      db.collection('users').doc(melhor.uid).get(),
      db.collection('organizations').doc(ORG_ID).collection('members').doc(melhor.uid).get(),
    ])
    const p = u.exists ? u.data() : {}
    const apelido = (p.nickname || '').trim() || (p.name || 'Jogador').trim().split(/\s+/)[0]
    const autorizou = podeMostrarFoto(p, m.exists ? m.data() : null)
    mvp = {
      apelido,
      numero: Number.isInteger(p.numero) ? p.numero : null,
      foto: autorizou && p.photoURL ? p.photoURL : null,
      linha: [`${melhor.points || 0} PTS`, `${melhor.rebounds || 0} REB`, `${melhor.assists || 0} AST`].join(' · '),
    }
  }
  const data = g.date?.toDate ? g.date.toDate() : null
  return {
    a: { nome: g.teamA?.name || 'Time A', placar: g.teamA?.score ?? 0 },
    b: { nome: g.teamB?.name || 'Time B', placar: g.teamB?.score ?? 0 },
    data: data ? data.toLocaleDateString('pt-BR', { day: '2-digit', month: 'long', year: 'numeric', timeZone: 'America/Sao_Paulo' }) : '',
    local: g.location || g.local || '',
    mvp,
  }
}

export async function GET(request, { params }) {
  const { id } = await params
  const c = await dadosDoCartao(id).catch(() => null)
  if (!c) return new Response('Jogo não encontrado ou ainda não encerrado.', { status: 404 })
  const escudo = new URL('/img/circular.png', request.url).href
  const venceuA = c.a.placar > c.b.placar
  const venceuB = c.b.placar > c.a.placar
  const time = (t, venceu) => (
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', width: 400 }}>
      <div style={{ display: 'flex', fontSize: 200, fontWeight: 800, lineHeight: 1, color: venceu ? '#fff' : 'rgba(255,255,255,0.55)' }}>{t.placar}</div>
      <div style={{ display: 'flex', fontSize: 44, fontWeight: 700, marginTop: 16, textAlign: 'center', color: venceu ? CREME : 'rgba(255,255,255,0.75)' }}>{t.nome}</div>
    </div>
  )
  return new ImageResponse(
    (
      <div style={{ width: '100%', height: '100%', display: 'flex', flexDirection: 'column', alignItems: 'center', padding: 72, color: '#fff', background: `linear-gradient(180deg, ${VERDE_CLARO} 0%, ${VERDE} 60%, #071F10 100%)` }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 24 }}>
          <img src={escudo} width={120} height={120} alt="" />
          <div style={{ display: 'flex', flexDirection: 'column' }}>
            <div style={{ display: 'flex', fontSize: 40, fontWeight: 800, letterSpacing: 2 }}>FARMERS</div>
            <div style={{ display: 'flex', fontSize: 28, opacity: 0.8 }}>Antônio Carlos · Basquete</div>
          </div>
        </div>
        <div style={{ display: 'flex', marginTop: 64, fontSize: 36, fontWeight: 700, letterSpacing: 8, color: CREME, opacity: 0.85 }}>RESULTADO</div>
        <div style={{ display: 'flex', alignItems: 'center', marginTop: 40 }}>
          {time(c.a, venceuA)}
          <div style={{ display: 'flex', fontSize: 80, opacity: 0.5, margin: '0 24px' }}>×</div>
          {time(c.b, venceuB)}
        </div>
        <div style={{ display: 'flex', marginTop: 32, fontSize: 30, opacity: 0.8 }}>{[c.data, c.local].filter(Boolean).join(' · ')}</div>
        {c.mvp && (
          <div style={{ marginTop: 'auto', width: '100%', display: 'flex', alignItems: 'center', gap: 36, padding: 40, borderRadius: 36, background: 'rgba(255,255,255,0.08)', border: '2px solid rgba(255,255,255,0.15)' }}>
            {c.mvp.foto ? (
              <img src={c.mvp.foto} width={190} height={190} alt="" style={{ borderRadius: 95, objectFit: 'cover', border: `6px solid ${VERMELHO}` }} />
            ) : (
              <div style={{ width: 190, height: 190, borderRadius: 95, display: 'flex', alignItems: 'center', justifyContent: 'center', background: VERMELHO, border: `4px solid ${CREME}`, fontSize: c.mvp.numero != null ? 110 : 64, fontWeight: 800 }}>
                {c.mvp.numero != null ? c.mvp.numero : 'MVP'}
              </div>
            )}
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', fontSize: 32, fontWeight: 700, letterSpacing: 6, color: CREME, opacity: 0.85 }}>MVP DO JOGO</div>
              <div style={{ display: 'flex', fontSize: 72, fontWeight: 800, lineHeight: 1.1 }}>
                {c.mvp.numero != null ? `${c.mvp.apelido} #${c.mvp.numero}` : c.mvp.apelido}
              </div>
              <div style={{ display: 'flex', fontSize: 36, opacity: 0.85, marginTop: 8 }}>{c.mvp.linha}</div>
            </div>
          </div>
        )}
      </div>
    ),
    { width: 1080, height: 1350, headers: { 'cache-control': 'public, max-age=300' } },
  )
}
