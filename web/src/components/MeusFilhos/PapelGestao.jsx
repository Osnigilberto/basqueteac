'use client'

// Perfil: funções na associação e atalho para a Gestão (admin e técnico).
// Quem ainda não é membro vê como entrar com o código de convite.
import { useEffect, useState } from 'react'
import Link from 'next/link'
import { ShieldCheck, ChevronRight } from 'lucide-react'
import { meuCadastro, rotuloFuncoes, usarConvite } from '@/lib/gestao'
import styles from './MeusFilhos.module.css'

export default function PapelGestao({ user }) {
  const [m, setM] = useState(undefined)
  const [codigo, setCodigo] = useState('')
  const [erro, setErro] = useState('')
  const [ok, setOk] = useState('')
  const [enviando, setEnviando] = useState(false)
  const uid = user?.uid
  useEffect(() => { if (uid) meuCadastro(uid).then(setM) }, [uid])

  if (m === undefined) return null

  if (m === null) {
    return (
      <section className={styles.card}>
        <div className={styles.header}><ShieldCheck size={14} /> ASSOCIAÇÃO</div>
        {ok ? (
          <p>Seu cadastro em <strong>{ok}</strong> foi enviado. A comissão vai aprovar e você recebe acesso em seguida.</p>
        ) : (
          <>
            <strong>Ainda não está numa categoria</strong>
            <small className={styles.texto}>Se você já treina com a gente, digite o código de convite que o técnico mandou. Se quer começar, faça a pré-inscrição.</small>
            <input
              className={styles.codigo}
              placeholder="ABCD2345"
              value={codigo}
              onChange={(e) => { setCodigo(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8)); setErro('') }}
            />
            {erro && <small className={styles.erro}>{erro}</small>}
            <button
              type="button"
              className={styles.botao}
              disabled={codigo.length < 6 || enviando}
              onClick={async () => {
                setEnviando(true)
                const r = await usarConvite(codigo, user)
                if (r.erro) setErro(r.erro)
                else setOk(r.categoria)
                setEnviando(false)
              }}
            >
              {enviando ? 'Enviando…' : 'Entrar com o convite'}
            </button>
            <Link href="/inscricao" className={styles.link}>Fazer pré-inscrição</Link>
          </>
        )}
      </section>
    )
  }

  const gestor = m.roles.includes('admin') || m.roles.includes('tecnico')
  return (
    <section className={styles.card}>
      <div className={styles.header}><ShieldCheck size={14} /> FUNÇÕES NA ASSOCIAÇÃO</div>
      <span>{rotuloFuncoes(m.roles)}{m.status !== 'ativo' ? ' · aguardando aprovação' : ''}</span>
      {gestor && (
        <Link href="/app/gestao" className={styles.linha}>
          <span className={styles.avatar}><ShieldCheck size={18} /></span>
          <span className={styles.info}><strong>Gestão</strong><small>Membros, categorias, convites e turma</small></span>
          <ChevronRight size={16} />
        </Link>
      )}
    </section>
  )
}
