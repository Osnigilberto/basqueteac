'use client'

import { useEffect, useState } from 'react'
import { Plus, X } from 'lucide-react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela from '@/components/Gestao/GestaoTela'
import { turma, atletasSemConta, salvarAtleta, excluirAtleta, idadeDe } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'

export default function AtletasPage() {
  const g = useGestao('admin')
  const [filtro, setFiltro] = useState(null)
  const [comConta, setComConta] = useState(null)
  const [semConta, setSemConta] = useState(null)
  const [editando, setEditando] = useState(null)
  const [versao, setVersao] = useState(0)
  const ids = g.minhas.map((c) => c.id).join(',')

  useEffect(() => {
    if (!g.permitido || g.todas === null) return
    const lista = ids ? ids.split(',') : []
    turma(lista).then((t) => setComConta(t.filter((a) => a.temConta))).catch(() => setComConta([]))
    atletasSemConta().then((l) => setSemConta(g.admin ? l : l.filter((a) => a.categoryIds.some((c) => lista.includes(c))))).catch(() => setSemConta([]))
  }, [g.permitido, g.todas, g.admin, ids, versao])

  const vConta = (comConta || []).filter((a) => !filtro || a.categoryIds.includes(filtro))
  const vSem = (semConta || []).filter((a) => !filtro || a.categoryIds.includes(filtro))

  return (
    <GestaoTela
      titulo="Atletas" g={g}
      rodape={<button type="button" className={styles.primary} style={{ flex: 1 }} onClick={() => setEditando({ id: '', name: '', birthDate: '', categoryIds: [filtro || g.minhas[0]?.id].filter(Boolean), responsavel: '', telefone: '' })}><Plus size={16} /> Cadastrar atleta sem conta</button>}
    >
      <div className={styles.chips}>
        <button type="button" className={!filtro ? styles.chipOn : styles.chip} onClick={() => setFiltro(null)}>Todas</button>
        {g.minhas.map((c) => <button key={c.id} type="button" className={filtro === c.id ? styles.chipOn : styles.chip} onClick={() => setFiltro(c.id)}>{c.name}</button>)}
      </div>
      {(comConta === null || semConta === null) ? <p className={styles.empty}>Carregando...</p> : (
        <>
          <span className={styles.label}>Com conta no app · {vConta.length}</span>
          {vConta.length === 0 && <p className={styles.empty}>Ninguém aprovado nesta categoria ainda.</p>}
          {vConta.map((a) => (
            <div key={a.id} className={styles.card}>
              <strong>{a.nome}</strong>
              <span className={styles.cardMeta}>{[idadeDe(a.birthDate) != null ? `${idadeDe(a.birthDate)} anos` : null, a.categoryIds.map(g.nomeCat).join(', ')].filter(Boolean).join(' · ')}</span>
            </div>
          ))}
          <span className={styles.label}>Sem conta (cadastrados pela comissão) · {vSem.length}</span>
          {vSem.length === 0 && <p className={styles.empty}>Use o botão abaixo para cadastrar crianças e atletas que não usam o app.</p>}
          {vSem.map((a) => (
            <button key={a.id} type="button" className={styles.card} style={{ textAlign: 'left', cursor: 'pointer' }} onClick={() => setEditando(a)}>
              <strong>{a.name}</strong>
              <span className={styles.cardMeta}>
                {[idadeDe(a.birthDate) != null ? `${idadeDe(a.birthDate)} anos` : null, a.categoryIds.map(g.nomeCat).join(', '), a.responsavel ? `Resp.: ${a.responsavel}` : null].filter(Boolean).join(' · ')}
              </span>
            </button>
          ))}
        </>
      )}
      {editando && (
        <Editor a={editando} categorias={g.admin ? (g.todas || []).filter((c) => c.active) : g.minhas} podeExcluir={g.admin && !!editando.id}
          onFechar={() => setEditando(null)}
          onSalvar={async (n) => { try { await salvarAtleta(n, g.user.uid); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível salvar.') } }}
          onExcluir={async () => {
            if (!confirm(`Excluir ${editando.name}? O cadastro e o contato do responsável são apagados de vez. As chamadas antigas continuam, mas sem o nome.`)) return
            try { await excluirAtleta(editando.id); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível excluir.') }
          }} />
      )}
    </GestaoTela>
  )
}

function Editor({ a, categorias, podeExcluir, onFechar, onSalvar, onExcluir }) {
  const [nome, setNome] = useState(a.name)
  const [nasc, setNasc] = useState(a.birthDate)
  const [cats, setCats] = useState(a.categoryIds)
  const [resp, setResp] = useState(a.responsavel)
  const [tel, setTel] = useState(a.telefone)
  const idade = idadeDe(nasc)
  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{a.id ? 'Editar atleta' : 'Novo atleta'}</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <input className={styles.input} placeholder="Nome completo" value={nome} onChange={(e) => setNome(e.target.value)} />
        <span className={styles.label}>Nascimento{idade != null ? ` · ${idade} anos` : ''}</span>
        <input className={styles.input} type="date" value={nasc} onChange={(e) => setNasc(e.target.value)} />
        <span className={styles.label}>Categorias</span>
        <div className={styles.chips}>
          {categorias.map((c) => <button key={c.id} type="button" className={cats.includes(c.id) ? styles.chipOn : styles.chip} onClick={() => setCats(cats.includes(c.id) ? cats.filter((x) => x !== c.id) : [...cats, c.id])}>{c.name}</button>)}
        </div>
        <input className={styles.input} placeholder="Responsável (nome da mãe, pai ou responsável)" value={resp} onChange={(e) => setResp(e.target.value)} />
        <input className={styles.input} inputMode="tel" placeholder="Telefone do responsável" value={tel} onChange={(e) => setTel(e.target.value.replace(/[^\d()+\- ]/g, '').slice(0, 20))} />
        <p className={styles.dica}>Contato visível só para a administração, o técnico da categoria e o responsável.</p>
        <button type="button" className={styles.primary} disabled={nome.trim().length < 2 || cats.length === 0} onClick={() => onSalvar({ ...a, name: nome, birthDate: nasc, categoryIds: cats, responsavel: resp, telefone: tel })}>Salvar</button>
        {podeExcluir && <button type="button" className={styles.danger} onClick={onExcluir}>Excluir cadastro</button>}
      </div>
    </div>
  )
}
