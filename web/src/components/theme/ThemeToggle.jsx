'use client'

import { Moon, Sun } from 'lucide-react'
import { THEME_STORAGE_KEY } from './ThemeScript'
import styles from './ThemeToggle.module.css'

// Botão claro/escuro. Os dois ícones são renderizados e o CSS mostra o certo
// conforme o data-theme do <html>, então não há diferença entre servidor e cliente.
export default function ThemeToggle({ className = '' }) {
  function toggle() {
    const root = document.documentElement
    const next = root.getAttribute('data-theme') === 'dark' ? 'light' : 'dark'
    root.setAttribute('data-theme', next)
    try {
      localStorage.setItem(THEME_STORAGE_KEY, next)
    } catch (e) {}
  }

  return (
    <button type="button" className={`${styles.toggle} ${className}`} onClick={toggle} aria-label="Alternar tema claro/escuro" title="Tema claro/escuro">
      <Sun className={styles.sun} size={18} aria-hidden="true" />
      <Moon className={styles.moon} size={18} aria-hidden="true" />
    </button>
  )
}
