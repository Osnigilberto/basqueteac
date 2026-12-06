'use client'

import Image from 'next/image'
import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { useState } from 'react'
import { nav, site } from '@/lib/site'
import ThemeToggle from '@/components/theme/ThemeToggle'
import styles from './Header.module.css'

export default function Header() {
  const pathname = usePathname()
  const [aberto, setAberto] = useState(false)

  return (
    <header className={styles.header}>
      <div className={`container ${styles.inner}`}>
        <Link href="/" className={styles.marca} onClick={() => setAberto(false)}>
          <Image src="/img/circular.png" alt="" width={44} height={44} />
          <span>
            <small>{site.cidade}</small>
            {site.nomeCurto}
          </span>
        </Link>

        <div className={styles.acoesTopo}>
          <ThemeToggle className={styles.tema} />
          <button
            className={styles.toggle}
            aria-expanded={aberto}
            aria-controls="menu-principal"
            aria-label={aberto ? 'Fechar menu' : 'Abrir menu'}
            onClick={() => setAberto((v) => !v)}
          >
            <span />
            <span />
            <span />
          </button>
        </div>

        <nav id="menu-principal" className={`${styles.nav} ${aberto ? styles.aberto : ''}`}>
          {nav.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              aria-current={pathname === item.href ? 'page' : undefined}
              onClick={() => setAberto(false)}
            >
              {item.label}
            </Link>
          ))}
          <Link href="/inscricao" className="btn btn-vermelho" onClick={() => setAberto(false)}>
            Inscreva-se
          </Link>
          {/* O app fica em outro layout raiz: <a> faz a troca de página inteira */}
          <a href="/app" className="btn btn-contorno">
            Entrar
          </a>
        </nav>
      </div>
    </header>
  )
}
