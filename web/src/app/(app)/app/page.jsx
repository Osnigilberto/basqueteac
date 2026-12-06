'use client'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import { signInWithPopup } from 'firebase/auth'
import { collection, getDocs, limit, orderBy, query, Timestamp, where } from 'firebase/firestore'
import Image from 'next/image'
import Link from 'next/link'
import { ArrowLeft, BarChart3, CalendarDays, ClipboardCheck, Download, MapPin, Target, Trophy } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { auth, googleProvider, db } from '@/lib/firebase'
import { useInstallPrompt } from '@/hooks/useInstallPrompt'
import ThemeToggle from '@/components/theme/ThemeToggle'
import styles from './page.module.css'

function formatGameDate(timestamp) {
  const date = timestamp.toDate()
  const dateStr = date.toLocaleDateString('pt-BR', { weekday: 'long', day: '2-digit', month: 'long' })
  const timeStr = date.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })
  return { dateStr, timeStr }
}

const recursos = [
  {
    icon: Target,
    titulo: 'Treinos com a câmera',
    texto: 'Arremesso, drible e desafios com análise do movimento direto no celular.',
  },
  {
    icon: Trophy,
    titulo: 'Desafios e ranking',
    texto: 'Metas da sua categoria e o ranking da turma, atualizados a cada sessão.',
  },
  {
    icon: BarChart3,
    titulo: 'Jogos e estatísticas',
    texto: 'Pontos, rebotes, assistências, tocos e roubos de cada jogo, em tempo real.',
  },
  {
    icon: ClipboardCheck,
    titulo: 'Para a comissão',
    texto: 'Chamada, montagem de treino e acompanhamento de cada atleta da categoria.',
  },
]

export default function AppEntrada() {
  const router = useRouter()
  const { user, loading: loadingAuth } = useAuth()
  const [highlightGame, setHighlightGame] = useState(null)
  const [loadingGame, setLoadingGame] = useState(true)
  const [erroLogin, setErroLogin] = useState(false)
  const { canInstall, promptInstall } = useInstallPrompt()

  // Quem já tem sessão salva vai direto para o painel
  useEffect(() => {
    if (!loadingAuth && user) router.push('/app/dashboard')
  }, [loadingAuth, user, router])

  async function handleGoogleLogin() {
    setErroLogin(false)
    try {
      await signInWithPopup(auth, googleProvider)
      router.push('/app/dashboard')
    } catch (error) {
      if (error?.code !== 'auth/popup-closed-by-user') setErroLogin(true)
      console.error('Erro no login:', error)
    }
  }

  // Jogo em destaque (sem login): um "live" agora ou o próximo agendado
  useEffect(() => {
    async function fetchHighlightGame() {
      try {
        const liveSnap = await getDocs(query(collection(db, 'games'), where('status', '==', 'live'), limit(1)))
        if (!liveSnap.empty) {
          const gameDoc = liveSnap.docs[0]
          setHighlightGame({ id: gameDoc.id, ...gameDoc.data() })
          return
        }
        const scheduledSnap = await getDocs(
          query(
            collection(db, 'games'),
            where('status', '==', 'scheduled'),
            where('date', '>=', Timestamp.now()),
            orderBy('date', 'asc'),
            limit(1)
          )
        )
        if (!scheduledSnap.empty) {
          const gameDoc = scheduledSnap.docs[0]
          setHighlightGame({ id: gameDoc.id, ...gameDoc.data() })
        }
      } catch (error) {
        console.error('Erro ao buscar próximo jogo:', error)
      } finally {
        setLoadingGame(false)
      }
    }
    fetchHighlightGame()
  }, [])

  const isLive = highlightGame?.status === 'live'
  const { dateStr, timeStr } = highlightGame ? formatGameDate(highlightGame.date) : {}

  // Não mostra a entrada por um instante para quem já está logado
  if (loadingAuth || user) return null

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <Link href="/" className={styles.marca}>
          <Image src="/img/circular.png" alt="" width={40} height={40} />
          <span>
            <small>Antônio Carlos</small>
            Farmers
          </span>
        </Link>
        <div className={styles.headerAcoes}>
          <Link href="/" className={styles.voltarSite}>
            <ArrowLeft size={16} aria-hidden="true" />
            Site
          </Link>
          <ThemeToggle />
        </div>
      </header>

      <section className={styles.hero}>
        <div className={styles.heroInner}>
          <div className={styles.heroText}>
            <span className={styles.eyebrow}>BasqueteAC · app da associação</span>
            <h1 className={styles.title}>
              Entre na <em>quadra</em>
            </h1>
            <p className={styles.subtitle}>
              Atletas, famílias, comissão técnica e diretoria da Antônio Carlos Farmers. Cada um vê o que é
              seu: treinos, presença, desafios e jogos.
            </p>

            <button className={styles.loginButton} onClick={handleGoogleLogin}>
              <GoogleIcon />
              Entrar com Google
            </button>
            {erroLogin && (
              <p className={styles.erro} role="alert">
                Não foi possível entrar. Tente de novo.
              </p>
            )}

            {canInstall && (
              <button className={styles.installButton} onClick={promptInstall}>
                <Download size={16} />
                Instalar o app neste dispositivo
              </button>
            )}
          </div>

          <div className={styles.heroLado}>
            <Image
              src="/img/escudo.png"
              alt="Escudo do Antônio Carlos Farmers"
              width={900}
              height={760}
              className={styles.escudo}
              sizes="(max-width: 768px) 60vw, 340px"
              preload
            />

            <div className={styles.statCard}>
              <div className={styles.statCardHeader}>
                {isLive ? (
                  <>
                    <span className={styles.liveDot} />
                    EM ANDAMENTO
                  </>
                ) : (
                  <>
                    <CalendarDays size={14} />
                    PRÓXIMO JOGO
                  </>
                )}
              </div>

              {loadingGame ? (
                <div className={styles.statCardDay}>Carregando…</div>
              ) : highlightGame ? (
                <>
                  {isLive ? (
                    <div className={styles.statCardScore}>
                      {highlightGame.teamA.score} - {highlightGame.teamB.score}
                    </div>
                  ) : (
                    <>
                      <div className={styles.statCardDay}>{dateStr}</div>
                      <div className={styles.statCardDate}>{timeStr}</div>
                    </>
                  )}
                  <div className={styles.statCardLocation}>
                    <MapPin size={15} />
                    {highlightGame.location}
                  </div>
                </>
              ) : (
                <>
                  <div className={styles.statCardDay}>Nenhum jogo agendado</div>
                  <div className={styles.statCardDate}>Os próximos jogos aparecem aqui.</div>
                </>
              )}
            </div>
          </div>
        </div>
        <div className={styles.faixa} />
      </section>

      <section className={styles.features}>
        {recursos.map(({ icon: Icon, titulo, texto }) => (
          <div key={titulo} className={styles.feature}>
            <Icon className={styles.featureIcon} size={22} aria-hidden="true" />
            <div>
              <h3>{titulo}</h3>
              <p>{texto}</p>
            </div>
          </div>
        ))}
      </section>

      <footer className={styles.footer}>
        BasqueteAC — app da Associação Antônio Carlos Farmers · <Link href="/">antonio-carlos-farmers</Link>
      </footer>
    </main>
  )
}

function GoogleIcon() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
      <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
      <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
      <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" />
      <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
    </svg>
  )
}
