'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { Home, CalendarDays, Target, TrendingUp, UserRound } from 'lucide-react'
import styles from './BottomNav.module.css'

const TABS = [
  { href: '/app/dashboard', label: 'Início', icon: Home },
  { href: '/app/game', label: 'Jogos', icon: CalendarDays },
  { href: '/app/training', label: 'Treinos', icon: Target },
  { href: '/app/stats', label: 'Stats', icon: TrendingUp },
  { href: '/app/profile', label: 'Perfil', icon: UserRound },
]

export default function BottomNav() {
  const pathname = usePathname()

  return (
    <nav className={styles.nav}>
      {TABS.map(({ href, label, icon: Icon }) => {
        const active = pathname === href || (href !== '/app/dashboard' && pathname.startsWith(href))
        return (
          <Link key={href} href={href} className={`${styles.tab} ${active ? styles.tabActive : ''}`}>
            <Icon size={19} />
            <span>{label}</span>
          </Link>
        )
      })}
    </nav>
  )
}