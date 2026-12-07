'use client'

import { useCallback, useEffect, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { ArrowLeft, Share2, Radio, Pencil, Trash2, Flag, X, Loader2 } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { displayName } from '@/lib/format'
import { fetchGroupData } from '@/lib/gameStats'
import { lerUm, placaresDe, ehGestor, atualizarPartida, encerrarTorneio, excluirTorneio, criarJogoDaPartida } from '@/lib/torneioRepo'
import TorneioView from '@/components/Torneio/TorneioView'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from '../torneios.module.css'

export default function TorneioPage() {
  const { id } = useParams()
  const router = useRouter()
  const { user, loading } = useAuth()
  const [t, setT] = useState(undefined)
  const [placares, setPlacares] = useState({})
  const [nomes, setNomes] = useState({})
  const [gestor, setGestor] = useState(false)
  const [sel, setSel] = useState(null)
  const [ocupado, setOcupado] = useState(false)

  useEffect(() => {
    if (!loading && !user) router.push('/app')
  }, [loading, user, router])

  const carregar = useCallback(async () => {
    try {
      const novo = await lerUm(id)
      setT(novo)
      if (novo) setPlacares(await placaresDe(novo))
    } catch (e) {
      console.error('[torneio]', e)
      setT(null)
    }
  }, [id])

  useEffect(() => {
    if (!user) return
    carregar()
    ehGestor(user.uid).then(setGestor)
    fetchGroupData()
      .then(({ profiles }) => setNomes(Object.fromEntries(Object.entries(profiles).map(([u, p]) => [u, displayName(p)]))))
      .catch(() => {})
    const iv = setInterval(carregar, 30000)
    return () => clearInterval(iv)
  }, [user, carregar])

  async function compartilhar() {
    const url = `${window.location.origin}/torneio/${id}`
    try {
      if (navigator.share) await navigator.share({ title: t.nome, url })
      else {
        await navigator.clipboard.writeText(url)
        alert('Link da página pública copiado.')
      }
    } catch {}
  }

  async function acao(fn) {
    setOcupado(true)
    try {
      await fn()
      await carregar()
      setSel(null)
    } catch (e) {
      console.error('[torneio ação]', e)
      alert('Não foi possível salvar. Tente de novo.')
    } finally {
      setOcupado(false)
    }
  }

  if (loading || !user) return null

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.push('/app/torneios')} aria-label="Voltar">
          <ArrowLeft size={20} />
        </button>
        <h1 className={styles.title}>{t?.nome || 'Torneio'}</h1>
        {t && (
          <button type="button" className={styles.back} onClick={compartilhar} aria-label="Compartilhar">
            <Share2 size={18} />
          </button>
        )}
      </header>

      <div className={styles.content}>
        {t === undefined && <p className={styles.empty}>Carregando...</p>}
        {t === null && <p className={styles.empty}>Torneio não encontrado.</p>}
        {t && (
          <>
            <TorneioView
              t={t}
              placares={placares}
              nomes={nomes}
              onPartida={gestor ? setSel : undefined}
              linkJogo="/app/game/"
            />
            {gestor && (
              <div className={styles.row}>
                <button type="button" className={styles.secondary} disabled={ocupado} onClick={() => acao(() => encerrarTorneio(t.id, !t.encerrado))}>
                  <Flag size={16} /> {t.encerrado ? 'Reabrir torneio' : 'Marcar como encerrado'}
                </button>
                <button
                  type="button"
                  className={styles.danger}
                  disabled={ocupado}
                  onClick={async () => {
                    if (!confirm(`Excluir o torneio "${t.nome}"? Os jogos já criados continuam no histórico. Não dá para desfazer.`)) return
                    setOcupado(true)
                    try {
                      await excluirTorneio(t.id)
                      router.replace('/app/torneios')
                    } catch {
                      alert('Não foi possível excluir.')
                      setOcupado(false)
                    }
                  }}
                >
                  <Trash2 size={16} /> Excluir
                </button>
              </div>
            )}
            {gestor && <p className={styles.dica}>Toque em uma partida para iniciar o jogo ao vivo ou lançar o placar.</p>}
          </>
        )}
      </div>

      {sel && (
        <PartidaDialog
          s={sel}
          ocupado={ocupado}
          onFechar={() => setSel(null)}
          onAbrirJogo={() => router.push(`/app/game/${sel.partida.gameId}`)}
          onCriarJogo={() =>
            acao(async () => {
              const gid = await criarJogoDaPartida(t, sel, user.uid)
              router.push(`/app/game/${gid}`)
            })
          }
          onLancar={(a, b) => acao(() => atualizarPartida(t.id, sel.partida.id, (p) => ({ ...p, placarA: a, placarB: b })))}
          onLimpar={() => acao(() => atualizarPartida(t.id, sel.partida.id, (p) => ({ ...p, placarA: null, placarB: null, gameId: null })))}
        />
      )}
      <BottomNav />
    </main>
  )
}

function PartidaDialog({ s, ocupado, onFechar, onAbrirJogo, onCriarJogo, onLancar, onLimpar }) {
  const [a, setA] = useState(s.partida.placarA ?? '')
  const [b, setB] = useState(s.partida.placarB ?? '')
  const definida = s.equipeA && s.equipeB
  const temJogo = !!s.partida.gameId
  const temAlgo = temJogo || s.partida.placarA != null
  const valido = a !== '' && b !== '' && Number(a) >= 0 && Number(b) >= 0 && Number(a) !== Number(b)

  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{s.rotuloA || 'A definir'} × {s.rotuloB || 'A definir'}</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        {!definida && <p className={styles.dica}>As equipes desta partida ainda dependem de resultados anteriores.</p>}
        {definida && (
          <>
            {temJogo ? (
              <button type="button" className={styles.primary} onClick={onAbrirJogo}>
                <Radio size={16} /> Abrir jogo ao vivo
              </button>
            ) : (
              <button type="button" className={styles.primary} disabled={ocupado} onClick={onCriarJogo}>
                {ocupado ? <Loader2 size={16} /> : <Radio size={16} />} Jogo ao vivo (placar e estatísticas)
              </button>
            )}
            {!temJogo && (
              <>
                <span className={styles.label}>Ou lançar o placar final</span>
                <div className={styles.placarForm}>
                  <span>{s.rotuloA}</span>
                  <input className={styles.input} type="number" min="0" inputMode="numeric" value={a} onChange={(e) => setA(e.target.value)} />
                  <span>{s.rotuloB}</span>
                  <input className={styles.input} type="number" min="0" inputMode="numeric" value={b} onChange={(e) => setB(e.target.value)} />
                </div>
                {a !== '' && b !== '' && Number(a) === Number(b) && <p className={`${styles.dica} ${styles.erro}`}>No basquete não há empate: lance o placar após a prorrogação.</p>}
                <button type="button" className={styles.secondary} disabled={!valido || ocupado} onClick={() => onLancar(Number(a), Number(b))}>
                  <Pencil size={16} /> Salvar placar
                </button>
              </>
            )}
            {temAlgo && (
              <button type="button" className={styles.danger} disabled={ocupado} onClick={onLimpar}>
                Desligar jogo / limpar placar
              </button>
            )}
          </>
        )}
      </div>
    </div>
  )
}
