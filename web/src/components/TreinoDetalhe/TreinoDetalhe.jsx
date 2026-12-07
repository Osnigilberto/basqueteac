'use client'

// Detalhe de um treino do histórico: todos os números da sessão, avaliados por
// cor, e o vídeo dela se foi gravado neste aparelho.

import { useEffect, useState } from 'react'
import { X } from 'lucide-react'
import {
  DRILL_TYPES,
  drillFocus,
  summaryTile,
  evaluateRepeat,
  formatShotLine,
  shotPct,
  handlesMode as findHandlesMode,
  HAND_STYLE,
} from '@/lib/biomechanics'
import { TIER_COLORS } from '@/lib/challenges'
import { sessionZone } from '@/lib/trainingStore'
import { listarVideos, abrirVideo, apagarVideo } from '@/lib/videosTreino'
import VideoTreino from '@/components/VideoTreino/VideoTreino'
import styles from './TreinoDetalhe.module.css'

/** O vídeo é guardado logo depois do treino: o mais próximo em até 3 minutos é o dele */
const JANELA_VIDEO_MS = 3 * 60 * 1000

const seg = (ms) => (ms != null ? `${(ms / 1000).toFixed(2)}s` : '--')

function quando(seconds) {
  if (!seconds) return ''
  return new Date(seconds * 1000).toLocaleString('pt-BR', {
    weekday: 'short',
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function duracao(ms) {
  if (!ms) return null
  const s = Math.round(ms / 1000)
  return `${Math.floor(s / 60)}min ${String(s % 60).padStart(2, '0')}s`
}

export default function TreinoDetalhe({ sessao: s, uid, onClose }) {
  const drill = DRILL_TYPES[s.drillId]
  const isTargets = s.mode === 'targets'
  const score = s.consistencyScore ?? 0
  const cor = drill?.color || '#F4541B'
  // undefined = procurando; null = sem vídeo
  const [video, setVideo] = useState(undefined)
  const [aberto, setAberto] = useState(null)

  useEffect(() => {
    function tecla(e) {
      if (e.key === 'Escape') onClose()
    }
    document.addEventListener('keydown', tecla)
    return () => document.removeEventListener('keydown', tecla)
  }, [onClose])

  useEffect(() => {
    let vivo = true
    const em = (s.createdAt?.seconds || 0) * 1000
    listarVideos(uid).then((lista) => {
      if (!vivo) return
      const perto = lista
        .map((v) => ({ v, d: v.criadoEm - em }))
        .filter(({ d }) => em && d >= -30000 && d <= JANELA_VIDEO_MS)
        .sort((a, b) => Math.abs(a.d) - Math.abs(b.d))[0]
      setVideo(perto ? perto.v : null)
    })
    return () => {
      vivo = false
    }
  }, [uid, s.createdAt?.seconds])

  async function assistir() {
    setAberto('carregando')
    const completo = await abrirVideo(video).catch(() => null)
    setAberto(completo)
    if (!completo) alert('Não foi possível abrir este vídeo.')
  }

  async function apagar() {
    if (!confirm('Apagar este vídeo do aparelho? Não dá para desfazer (o treino continua no histórico).')) return
    await apagarVideo(video.id)
    setVideo(null)
    setAberto(null)
  }

  const zone = sessionZone(s)
  const modo = isTargets ? findHandlesMode(s.handlesMode) : null
  const quote = drill ? (score >= 80 ? drill.quotes.high : score >= 55 ? drill.quotes.mid : drill.quotes.low) : null

  const tiles = isTargets
    ? [
        { label: 'Reação média', value: seg(s.avgReaction) },
        { label: 'Melhor reação', value: seg(s.bestReaction) },
        { label: 'Maior sequência', value: s.bestStreak ?? '--' },
        { label: 'Perdidos', value: s.misses ?? 0 },
        s.leftHits != null && {
          label: 'Mão esquerda',
          value: seg(s.leftAvgReaction),
          note: `${s.leftHits} alvos`,
          color: HAND_STYLE.left.color,
        },
        s.rightHits != null && {
          label: 'Mão direita',
          value: seg(s.rightAvgReaction),
          note: `${s.rightHits} alvos`,
          color: HAND_STYLE.right.color,
        },
        s.durationMs > 1000 && { label: 'Ritmo', value: `${Math.round((s.totalReps / s.durationMs) * 60000)}/min` },
        s.wrongHand > 0 && { label: 'Mão errada', value: s.wrongHand },
      ]
    : [
        // Treinos antigos não têm as medidas novas: só mostra as que existem
        ...drillFocus(s.drillId)
          .map((k) => summaryTile(k, s))
          .filter((t) => t.value !== '--')
          .map((t) => ({ label: t.label, value: `${t.value}${t.unit}`, ev: t.ev })),
        s.repeatScore != null && { label: 'Repetição', value: s.repeatScore, ev: evaluateRepeat(s.repeatScore) },
        s.perfectShots != null && { label: 'Arremessos perfeitos', value: `${s.perfectShots} de ${s.totalReps}` },
        { label: 'Cotovelo ideal', value: `${s.idealReps ?? 0} de ${s.totalReps}` },
        s.releaseIdealPct != null && { label: 'Arco ideal', value: `${s.releaseIdealPct}%` },
        s.legIdealPct != null && { label: 'Pernas ideais', value: `${s.legIdealPct}%` },
        s.cleanStreak != null && { label: 'Mecânica limpa seguida', value: s.cleanStreak },
        s.maxJump != null && { label: 'Maior salto', value: `${s.maxJump}cm`, note: 'estimado' },
      ]

  return (
    <div className={styles.overlay} onClick={onClose}>
      <div
        className={styles.sheet}
        style={{ '--drill-color': cor }}
        onClick={(e) => e.stopPropagation()}
        role="dialog"
        aria-modal="true"
        aria-label="Detalhe do treino"
      >
        <button type="button" className={styles.close} onClick={onClose} aria-label="Fechar">
          <X size={18} />
        </button>

        <div className={styles.eyebrow}>{quando(s.createdAt?.seconds)}</div>
        <h2 className={styles.title}>{s.challengeTitle || drill?.title || s.drillTitle || 'Treino'}</h2>
        <div className={styles.meta}>
          {[
            s.challengeTitle && (drill?.shortTitle || s.drillTitle),
            modo && `${modo.icon} ${modo.title}`,
            duracao(s.durationMs),
            !isTargets && s.dominantHand && `mão ${s.dominantHand === 'left' ? 'esquerda' : 'direita'}`,
          ]
            .filter(Boolean)
            .join(' · ')}
        </div>

        {s.challengeStars != null && (
          <div className={styles.stars}>
            {[0, 1, 2].map((i) => (
              <span key={i} style={{ color: i < s.challengeStars ? TIER_COLORS[i] : undefined }}>
                ★
              </span>
            ))}
          </div>
        )}

        <div className={styles.hero}>
          <div>
            <strong>{s.totalReps}</strong>
            <span>{isTargets ? 'Alvos' : 'Arremessos'}</span>
          </div>
          <div>
            <strong style={{ color: score >= 80 ? '#34C759' : score >= 55 ? '#F59E0B' : '#FF3B30' }}>{score}%</strong>
            <span>{isTargets ? 'Precisão' : 'Técnica'}</span>
          </div>
          {!isTargets && s.attempts > 0 && (
            <div>
              <strong>{formatShotLine(s.makes, s.attempts)}</strong>
              <span>
                {zone || 'Cestas'} · {shotPct(s.makes, s.attempts)}%
              </span>
            </div>
          )}
        </div>

        {!isTargets && s.mainCorrection?.text && (
          <div className={styles.correction}>
            <span>Principal correção</span>
            <strong>{s.mainCorrection.text}</strong>
            <small>
              em {s.mainCorrection.count} de {s.totalReps} arremessos
            </small>
          </div>
        )}

        <div className={styles.tiles}>
          {tiles.filter(Boolean).map((t) => (
            <div key={t.label} className={styles.tile} style={{ '--tile-color': t.ev?.color || t.color || 'transparent' }}>
              <span className={styles.tileLabel}>{t.label}</span>
              <span className={styles.tileValue}>{t.value}</span>
              {t.ev && t.value !== '--' ? (
                <span className={styles.tileNote} style={{ color: t.ev.color }}>
                  {t.ev.label}
                </span>
              ) : (
                t.note && <span className={styles.tileNote}>{t.note}</span>
              )}
            </div>
          ))}
        </div>

        <h3 className={styles.section}>Vídeo do treino</h3>
        {video === undefined ? (
          <p className={styles.muted}>Procurando o vídeo…</p>
        ) : video === null ? (
          <p className={styles.muted}>
            Sem vídeo neste aparelho. Os vídeos ficam só no celular em que o treino foi gravado.
          </p>
        ) : aberto ? (
          <VideoTreino
            video={aberto === 'carregando' ? null : aberto}
            gerando={aberto === 'carregando'}
            textoGerando="Abrindo o vídeo…"
            legenda={video.titulo}
            onApagar={apagar}
          />
        ) : (
          <button type="button" className={styles.videoBtn} onClick={assistir}>
            ▶ Assistir vídeo deste treino
          </button>
        )}

        {quote && (
          <blockquote className={styles.quote}>
            <strong>Coach Carter</strong>
            {quote}
          </blockquote>
        )}
      </div>
    </div>
  )
}
