'use client'

import { Suspense } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { ArrowLeft, Info } from 'lucide-react'
import { ABAS_REGRAS } from '@/lib/regrasFiba'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from './page.module.css'

// Modalidades do placar que não têm aba própria apontam para a mais próxima.
const APELIDOS = { '3x3-sub12': '3x3', '1x1': 'racha' }

function Regras() {
  const router = useRouter()
  const params = useSearchParams()
  const pedida = params.get('aba') || '3x3'
  const id = APELIDOS[pedida] || pedida
  const aba = ABAS_REGRAS.find((a) => a.id === id) || ABAS_REGRAS[0]

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.back()} aria-label="Voltar">
          <ArrowLeft size={20} />
        </button>
        <h1 className={styles.title}>Regras do jogo</h1>
      </header>

      <nav className={styles.tabs}>
        {ABAS_REGRAS.map((a) => (
          <button
            key={a.id}
            type="button"
            className={`${styles.tab} ${a.id === aba.id ? styles.tabActive : ''}`}
            onClick={() => router.replace(`/app/regras?aba=${a.id}`, { scroll: false })}
          >
            {a.titulo}
          </button>
        ))}
      </nav>

      <div className={styles.content}>
        <p className={styles.intro}>{aba.intro}</p>
        {aba.blocos.map((b) => (
          <section key={b.titulo} className={styles.bloco}>
            <h2 className={styles.blocoTitulo}>{b.titulo}</h2>
            <ul className={styles.itens}>
              {b.itens.map((t) => (
                <li key={t}>{t}</li>
              ))}
            </ul>
          </section>
        ))}
        <p className={styles.aviso}>
          <Info size={14} />
          <span>
            Resumo feito a partir das Regras Oficiais de Basquete FIBA 2026, das Regras Oficiais de 3x3 (vigentes desde
            1º/01/2026) e do Manual de Minibasquete da FIBA. Em caso de dúvida, vale o texto oficial.
          </span>
        </p>
      </div>
      <BottomNav />
    </main>
  )
}

export default function RegrasPage() {
  return (
    <Suspense fallback={null}>
      <Regras />
    </Suspense>
  )
}
