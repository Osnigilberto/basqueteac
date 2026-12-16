'use client'

// Cartão "Meus filhos" no Perfil (só aparece para quem é responsável).

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { Users, ChevronRight } from 'lucide-react'
import { idsDosFilhos, filhosResumo, idade } from '@/lib/responsavel'
import styles from './MeusFilhos.module.css'

export default function MeusFilhos({ uid }) {
  const [filhos, setFilhos] = useState(null)

  useEffect(() => {
    if (!uid) return
    idsDosFilhos(uid).then((ids) => (ids.length ? filhosResumo(ids) : [])).then(setFilhos).catch(() => setFilhos([]))
  }, [uid])

  if (!filhos?.length) return null

  return (
    <section className={styles.card}>
      <div className={styles.header}>
        <Users size={14} /> MEUS FILHOS
      </div>
      {filhos.map((f) => {
        const i = idade(f.birthDate)
        return (
          <Link key={f.id} href={`/app/filhos/${f.id}`} className={styles.linha}>
            <span className={`${styles.avatar} avatar-farmers`}>{f.nome.charAt(0)}</span>
            <span className={styles.info}>
              <strong>{f.nome}</strong>
              <small>
                {[i != null ? `${i} anos` : null, f.aguardando ? 'Aguardando sua autorização' : f.autorizadoEm ? 'Autorizado' : null]
                  .filter(Boolean)
                  .join(' · ')}
              </small>
            </span>
            {f.aguardando && <span className={styles.alerta}>!</span>}
            <ChevronRight size={16} />
          </Link>
        )
      })}
    </section>
  )
}
