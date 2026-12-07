'use client'

import { useCallback, useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import { ArrowLeft, X } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import {
  meuCadastro, listarMembros, todasCategorias, candidatosFilhos, salvarMembro, descartarMembro,
  criarLinkAutorizacao, FUNCOES, nomeFuncao, STATUS_AGUARDANDO,
} from '@/lib/gestao'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from '../../torneios/torneios.module.css'

export default function MembrosPage() {
  const router = useRouter()
  const { user, loading } = useAuth()
  const [admin, setAdmin] = useState(null)
  const [membros, setMembros] = useState(null)
  const [cats, setCats] = useState([])
  const [cand, setCand] = useState([])
  const [aba, setAba] = useState('pendentes')
  const [sel, setSel] = useState(null)
  const [erro, setErro] = useState(null)

  useEffect(() => { if (!loading && !user) router.push('/app') }, [loading, user, router])
  const carregar = useCallback(async () => {
    try {
      const [m, c] = await Promise.all([listarMembros(), todasCategorias()])
      setMembros(m); setCats(c); setErro(null)
    } catch { setErro('Não foi possível carregar os membros.') }
  }, [])
  useEffect(() => {
    if (!user) return
    meuCadastro(user.uid).then((m) => {
      const ok = !!m?.roles.includes('admin')
      setAdmin(ok)
      if (ok) { carregar(); candidatosFilhos().then(setCand).catch(() => {}) }
    })
  }, [user, carregar])

  if (loading || !user) return null
  const nomeCat = (id) => cats.find((c) => c.id === id)?.name || id
  const pend = (membros || []).filter((m) => m.status === 'pendente')
  const outros = (membros || []).filter((m) => m.status !== 'pendente')
  const lista = aba === 'pendentes' ? pend : outros

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.push('/app/gestao')} aria-label="Voltar"><ArrowLeft size={20} /></button>
        <h1 className={styles.title}>Membros</h1>
      </header>
      <div className={styles.content}>
        {admin === false && <p className={styles.empty}>Só a administração gerencia membros.</p>}
        {admin && (
          <>
            <div className={styles.chips}>
              <button type="button" className={aba === 'pendentes' ? styles.chipOn : styles.chip} onClick={() => setAba('pendentes')}>Pendentes ({pend.length})</button>
              <button type="button" className={aba === 'membros' ? styles.chipOn : styles.chip} onClick={() => setAba('membros')}>Membros ({outros.length})</button>
            </div>
            {erro && <p className={styles.erro}>{erro}</p>}
            {!membros && !erro && <p className={styles.empty}>Carregando...</p>}
            {membros && lista.length === 0 && <p className={styles.empty}>{aba === 'pendentes' ? 'Nenhum cadastro esperando aprovação.' : 'Ninguém aprovado ainda.'}</p>}
            {lista.map((m) => {
              const id = m.idade != null ? `${m.idade} anos` : 'idade não informada'
              const det = m.status === 'pendente'
                ? (m.suggestedCategoryId ? `${id} · sugestão: ${nomeCat(m.suggestedCategoryId)}` : id)
                : [...m.categoryIds.map(nomeCat), ...m.roles.filter((r) => r !== 'atleta').map(nomeFuncao)].join(' · ') || id
              return (
                <button key={m.uid} type="button" className={styles.card} style={{ textAlign: 'left', cursor: 'pointer' }} onClick={() => setSel(m)}>
                  <span className={styles.cardTop}>
                    {m.nome}
                    {m.status === STATUS_AGUARDANDO ? <span className={styles.tag}>Aguarda responsável</span> : m.menor && !m.temConsentimento ? <span className={styles.tag}>Menor</span> : null}
                  </span>
                  <span className={styles.cardMeta}>{det}</span>
                </button>
              )
            })}
          </>
        )}
      </div>
      {sel && (
        <Editor
          m={sel} cats={cats} cand={cand.filter(([id]) => id !== sel.uid)}
          onFechar={() => setSel(null)}
          onSalvar={async (v) => {
            try { await salvarMembro(sel, v, user.uid); setSel(null); carregar() } catch { alert('Não foi possível salvar.') }
          }}
          onDescartar={async () => {
            if (!confirm(`Descartar ${sel.nome}? Sai da lista de membros da Farmers. O perfil antigo, jogos e treinos continuam como estão.`)) return
            try { await descartarMembro(sel.uid); setSel(null); carregar() } catch { alert('Não foi possível descartar.') }
          }}
          onAutorizacao={async () => {
            try {
              const token = await criarLinkAutorizacao(sel.uid, sel.nome, user.uid)
              const texto = `Olá! ${sel.nome.split(' ')[0]} foi cadastrado na Associação Antônio Carlos Farmers. Por ser menor de idade, precisamos da autorização do responsável para liberar o app: ${window.location.origin}/consentimento/${token}`
              if (navigator.share) await navigator.share({ text: texto }).catch(() => {})
              else { await navigator.clipboard.writeText(texto); alert('Mensagem com o link copiada.') }
            } catch { alert('Não foi possível criar o link.') }
          }}
        />
      )}
      <BottomNav />
    </main>
  )
}

function Editor({ m, cats, cand, onFechar, onSalvar, onDescartar, onAutorizacao }) {
  const [roles, setRoles] = useState(m.roles)
  const [cs, setCs] = useState(m.categoryIds.length ? m.categoryIds : [m.suggestedCategoryId].filter(Boolean))
  const [menor, setMenor] = useState(m.menor ?? (m.idade != null ? m.idade < 18 : null))
  const [filhos, setFilhos] = useState(m.athleteIds)
  const [busca, setBusca] = useState('')
  const tog = (l, set, v) => set(l.includes(v) ? l.filter((x) => x !== v) : [...l, v])
  const pode = roles.length > 0 && menor != null && (!roles.includes('atleta') || cs.length > 0)
  const termo = busca.trim().toLowerCase()
  const visiveis = cand.filter(([id, n]) => filhos.includes(id) || (termo && n.toLowerCase().includes(termo))).slice(0, 20)

  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{m.nome}</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <span className={styles.cardMeta}>{[m.idade != null ? `${m.idade} anos` : 'Idade não informada', m.email].filter(Boolean).join(' · ')}</span>
        {m.idade == null && (
          <>
            <span className={styles.label}>É menor de idade?</span>
            <div className={styles.chips}>
              <button type="button" className={menor === false ? styles.chipOn : styles.chip} onClick={() => setMenor(false)}>Não, 18 ou mais</button>
              <button type="button" className={menor === true ? styles.chipOn : styles.chip} onClick={() => setMenor(true)}>Sim</button>
            </div>
          </>
        )}
        <span className={styles.label}>Funções</span>
        <div className={styles.chips}>
          {FUNCOES.map((r) => <button key={r} type="button" className={roles.includes(r) ? styles.chipOn : styles.chip} onClick={() => tog(roles, setRoles, r)}>{r === 'admin' ? 'Administração' : r === 'tecnico' ? 'Técnico' : nomeFuncao(r)}</button>)}
        </div>
        <span className={styles.label}>{roles.includes('tecnico') && !roles.includes('atleta') ? 'Categorias que treina' : 'Categoria'}</span>
        <div className={styles.chips}>
          {cats.map((c) => <button key={c.id} type="button" className={cs.includes(c.id) ? styles.chipOn : styles.chip} onClick={() => tog(cs, setCs, c.id)}>{c.active ? c.name : `${c.name} (desligada)`}</button>)}
        </div>
        {roles.includes('responsavel') && (
          <>
            <span className={styles.label}>Filhos ({filhos.length})</span>
            <input className={styles.input} placeholder="Buscar atleta" value={busca} onChange={(e) => setBusca(e.target.value)} />
            {visiveis.length === 0 && <p className={styles.dica}>{termo ? 'Nenhum atleta com esse nome.' : 'Digite o nome do filho para vincular.'}</p>}
            <div className={styles.chips}>
              {visiveis.map(([id, n]) => <button key={id} type="button" className={filhos.includes(id) ? styles.chipOn : styles.chip} onClick={() => tog(filhos, setFilhos, id)}>{n}</button>)}
            </div>
          </>
        )}
        {menor === true && <p className={styles.dica}>Menor de idade: ao aprovar, o acesso só libera depois da autorização do responsável.</p>}
        <button type="button" className={styles.primary} disabled={!pode} onClick={() => onSalvar({ roles, categoryIds: cs, menor: menor === true, athleteIds: filhos })}>
          {m.status === 'pendente' ? 'Aprovar' : 'Salvar'}
        </button>
        {m.status === STATUS_AGUARDANDO && <button type="button" className={styles.secondary} onClick={onAutorizacao}>Enviar autorização ao responsável</button>}
        {m.status === 'pendente' && <button type="button" className={styles.danger} onClick={onDescartar}>Descartar cadastro</button>}
      </div>
    </div>
  )
}
