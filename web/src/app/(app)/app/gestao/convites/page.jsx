'use client'

import { useEffect, useState } from 'react'
import { Share2, Trash2 } from 'lucide-react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela from '@/components/Gestao/GestaoTela'
import { listarConvites, criarConvite, desativarConvite } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'

const dataBR = (ms) => (ms ? new Date(ms).toLocaleDateString('pt-BR') : '--')

export default function ConvitesPage() {
  const g = useGestao('admin')
  const [lista, setLista] = useState(null)
  const [cat, setCat] = useState(null)
  const [rotulo, setRotulo] = useState('')
  const [dias, setDias] = useState(30)
  const [criando, setCriando] = useState(false)

  useEffect(() => { if (g.permitido) listarConvites().then(setLista).catch(() => setLista([])) }, [g.permitido])
  useEffect(() => { if (!cat && g.minhas.length) setCat(g.minhas[0].id) }, [cat, g.minhas])

  const texto = (c) =>
    `Convite da Antônio Carlos Farmers (${g.nomeCat(c.categoryId)}).\n\n` +
    '1. Instale o app Farmers (ou abra basqueteac.vercel.app/app) e entre com sua conta Google.\n' +
    `2. Toque em "Tenho um convite" e digite o código: ${c.codigo}\n\n` +
    `O código vale até ${dataBR(c.expira)}.`

  async function compartilhar(c) {
    try {
      if (navigator.share) await navigator.share({ text: texto(c) })
      else { await navigator.clipboard.writeText(texto(c)); alert('Convite copiado.') }
    } catch {}
  }

  async function criar() {
    if (!cat) return
    setCriando(true)
    try {
      const codigo = await criarConvite(cat, rotulo, dias, g.user.uid)
      const novo = { codigo, categoryId: cat, label: rotulo.trim(), ativo: true, valido: true, usos: 0, expira: Date.now() + dias * 86400000 }
      setLista((l) => [novo, ...(l || [])])
      setRotulo('')
      compartilhar(novo)
    } catch {
      alert('Não foi possível criar o convite.')
    } finally {
      setCriando(false)
    }
  }

  return (
    <GestaoTela titulo="Convites" g={g}>
      <section className={styles.section}>
        <span className={styles.label}>Novo convite</span>
        <p className={styles.dica}>Quem usar o código entra como atleta pendente, com a categoria sugerida. Você aprova em Membros.</p>
        <div className={styles.chips}>
          {g.minhas.map((c) => <button key={c.id} type="button" className={cat === c.id ? styles.chipOn : styles.chip} onClick={() => setCat(c.id)}>{c.name}</button>)}
        </div>
        <input className={styles.input} placeholder="Para quem (opcional, ex.: Turma de terça)" value={rotulo} onChange={(e) => setRotulo(e.target.value)} />
        <span className={styles.label}>Validade</span>
        <div className={styles.chips}>
          {[7, 30, 90].map((d) => <button key={d} type="button" className={dias === d ? styles.chipOn : styles.chip} onClick={() => setDias(d)}>{d} dias</button>)}
        </div>
        <button type="button" className={styles.primary} disabled={!cat || criando} onClick={criar}><Share2 size={16} /> Criar convite</button>
      </section>

      <span className={styles.label}>Convites</span>
      {lista === null && <p className={styles.empty}>Carregando...</p>}
      {lista?.length === 0 && <p className={styles.empty}>Nenhum convite criado ainda.</p>}
      {lista?.map((c) => (
        <div key={c.codigo} className={styles.card}>
          <span className={styles.cardTop}>
            <span style={{ fontFamily: 'monospace', fontSize: 22, letterSpacing: 2, opacity: c.valido ? 1 : 0.5 }}>{c.codigo}</span>
            {c.valido && (
              <span style={{ marginLeft: 'auto', display: 'flex', gap: 4 }}>
                <button type="button" className={styles.back} aria-label="Compartilhar" onClick={() => compartilhar(c)}><Share2 size={16} /></button>
                <button type="button" className={styles.back} aria-label="Desativar" onClick={async () => {
                  if (!confirm(`Desativar o convite ${c.codigo}? O código deixa de funcionar. Quem já entrou continua no cadastro.`)) return
                  try { await desativarConvite(c.codigo); setLista((l) => l.map((x) => (x.codigo === c.codigo ? { ...x, ativo: false, valido: false } : x))) } catch { alert('Não foi possível desativar.') }
                }}><Trash2 size={16} color="var(--color-accent)" /></button>
              </span>
            )}
          </span>
          <span>{[g.nomeCat(c.categoryId), c.label || null].filter(Boolean).join(' · ')}</span>
          <span className={styles.cardMeta}>
            {c.valido ? `Vale até ${dataBR(c.expira)}` : !c.ativo ? 'Desativado' : 'Expirou'} · {c.usos} {c.usos === 1 ? 'uso' : 'usos'}
          </span>
        </div>
      ))}
    </GestaoTela>
  )
}
