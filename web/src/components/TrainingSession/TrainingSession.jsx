'use client'

import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { X, Check, Timer } from 'lucide-react'
import {
  LANDMARK_INDEXES,
  offHand,
  handlesMode as findHandlesMode,
  isCleanShot,
  summarizeSession,
  createShotTracker,
  createTargetGame,
  evaluateElbowAngle,
  evaluateKneeAngle,
  SHOT_MEASURES,
  drillFocus,
  formatMeasure,
  shotCue,
  playSuccessBeep,
  playWarningBeep,
  playCountdownBeep,
  formatShotLine,
  shotPct,
} from '@/lib/biomechanics'
import { drawSkeleton, drawAngle, drawTarget, drawBurst, drawWarning } from '@/lib/poseOverlay'
import { metricOf, starsFor, formatTier, formatValue, TIER_NAMES, TIER_COLORS } from '@/lib/challenges'
import { iniciarGravacao } from '@/lib/videosTreino'
import styles from './TrainingSession.module.css'

const READY_HOLD_MS = 800
const SKIP_AFTER_MS = 5000

function formatClock(ms) {
  const s = Math.floor(ms / 1000)
  return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`
}

function requiredLandmarks(drill, hand) {
  if (drill.mode === 'targets') return [11, 12, 23, 24]
  // (no Base baixa os joelhos ajudam, mas não são obrigatórios: sem eles o alvo usa a altura do quadril)
  const i = LANDMARK_INDEXES[hand]
  return [i.shoulder, i.elbow, i.wrist, i.hip, i.knee, i.ankle]
}

/**
 * Sessão de treino ao vivo em tela cheia: câmera + MediaPipe Pose + HUD.
 * Etapas: loading -> positioning (enquadrar o corpo) -> countdown -> active
 *
 * `challenge` (opcional) aplica as regras de um desafio: tempo limite,
 * encerrar ao errar, mão fraca etc. — ver src/lib/challenges.js
 */
export default function TrainingSession({
  drill,
  dominantHand,
  targetReps,
  cameraFacing,
  challenge = null,
  zone = null,
  gravar = false,
  handlesMode = 'livre',
  onFinish,
  onCancel,
}) {
  const mirrored = cameraFacing === 'user'
  const isTargets = drill.mode === 'targets'
  const rules = challenge?.rules || {}
  // Modo do Handles: o desafio manda; no treino livre, o escolhido na configuração
  const mode = findHandlesMode(rules.handlesMode || handlesMode)
  const onlyHand = rules.hand === 'off' ? offHand(dominantHand) : null

  const [stage, setStage] = useState('loading')
  const [error, setError] = useState(null)
  const [bodyOk, setBodyOk] = useState(false)
  const [canSkip, setCanSkip] = useState(false)
  const [count, setCount] = useState(3)
  const [elapsed, setElapsed] = useState(0)
  const [live, setLive] = useState({ elbow: null, knee: null, phase: 'IDLE' })
  const [shots, setShots] = useState([])
  const [hits, setHits] = useState([])
  const [misses, setMisses] = useState(0)
  const [streak, setStreak] = useState(0)
  const [wrongHand, setWrongHand] = useState(0)

  const videoRef = useRef(null)
  const canvasRef = useRef(null)
  const stageRef = useRef('loading')
  const shotsRef = useRef([])
  // Dica do último arremesso (aparece quando o follow-through e o salto terminam)
  const [cue, setCue] = useState(null)
  const hitsRef = useRef([])
  const missesRef = useRef(0)
  const wrongRef = useRef(0)
  const streakRef = useRef(0)
  const warningsRef = useRef([])
  const burstsRef = useRef([])
  const startAtRef = useRef(0)
  const readySinceRef = useRef(null)
  const bodyOkRef = useRef(false)
  const lastLiveRef = useRef(0)
  const finishedRef = useRef(false)
  const timeoutsRef = useRef([])
  const trackerRef = useRef(null)
  const gameRef = useRef(null)
  const onFinishRef = useRef(onFinish)
  const lastBeepSecRef = useRef(null)
  const streamRef = useRef(null)
  const gravacaoRef = useRef(null)
  const [gravando, setGravando] = useState(false)

  function goTo(next) {
    stageRef.current = next
    setStage(next)
  }

  function later(fn, ms) {
    timeoutsRef.current.push(setTimeout(fn, ms))
  }

  function startCountdown() {
    if (stageRef.current !== 'positioning') return
    goTo('countdown')
    ;[3, 2, 1, 0].forEach((n, i) => {
      later(() => {
        setCount(n)
        playCountdownBeep(n === 0)
      }, i * 800)
    })
    later(() => {
      trackerRef.current = createShotTracker({ hand: dominantHand })
      gameRef.current = createTargetGame({ mode: mode.id, onlyHand })
      startAtRef.current = performance.now()
      if (gravar) {
        gravacaoRef.current = iniciarGravacao(streamRef.current)
        setGravando(!!gravacaoRef.current)
      }
      goTo('active')
    }, 3 * 800 + 500)
  }

  function finish() {
    if (finishedRef.current) return
    finishedRef.current = true
    const durationMs = startAtRef.current ? Math.round(performance.now() - startAtRef.current) : 0
    // O vídeo termina de ser montado depois (o resumo mostra quando ficar pronto)
    const video = gravacaoRef.current ? gravacaoRef.current.parar() : null
    gravacaoRef.current = null
    onFinishRef.current({
      shots: shotsRef.current,
      hits: hitsRef.current,
      misses: missesRef.current,
      wrongHand: wrongRef.current,
      handlesMode: mode.id,
      durationMs,
      video,
    })
  }

  function reachedReps(n) {
    return targetReps !== 'free' && n >= targetReps
  }

  function tagLastShot(made) {
    const list = shotsRef.current
    for (let i = list.length - 1; i >= 0; i--) {
      if (list[i].made == null) {
        const next = [...list]
        next[i] = { ...list[i], made }
        shotsRef.current = next
        setShots(next)
        if (made) playSuccessBeep()
        return
      }
    }
  }

  // Processa cada quadro vindo do MediaPipe
  function handleResults(results) {
    const canvas = canvasRef.current
    const video = videoRef.current
    if (!canvas || !video || finishedRef.current) return

    const w = video.videoWidth || 640
    const h = video.videoHeight || 480
    if (canvas.width !== w || canvas.height !== h) {
      canvas.width = w
      canvas.height = h
    }
    const ctx = canvas.getContext('2d')
    ctx.clearRect(0, 0, w, h)

    const t = performance.now()
    const aspect = w / h
    const lm = results.poseLandmarks
    const stage = stageRef.current

    if (stage === 'positioning') {
      const ok = !!lm && requiredLandmarks(drill, dominantHand).every((i) => lm[i] && lm[i].visibility > 0.6)
      if (ok !== bodyOkRef.current) {
        bodyOkRef.current = ok
        setBodyOk(ok)
      }
      if (lm) drawSkeleton(ctx, lm, w, h, { color: ok ? '#34C759' : '#F4541B' })
      if (!ok) readySinceRef.current = null
      else if (readySinceRef.current == null) readySinceRef.current = t
      else if (t - readySinceRef.current > READY_HOLD_MS) startCountdown()
      return
    }

    if (!lm) return

    if (stage !== 'active') {
      drawSkeleton(ctx, lm, w, h)
      return
    }

    if (isTargets) {
      drawSkeleton(ctx, lm, w, h, { highlight: [[11, 13], [13, 15], [12, 14], [14, 16]], color: '#3B82F6' })
      const r = gameRef.current.update(lm, t, aspect)
      // Do último para o primeiro: o próximo a tocar fica por cima
      for (let k = r.targets.length - 1; k >= 0; k--) {
        drawTarget(ctx, r.targets[k], t, w, h, { mirrored, next: k === 0 })
      }
      if (r.hit) {
        hitsRef.current = [...hitsRef.current, r.hit]
        burstsRef.current.push(r.hit)
        setHits(hitsRef.current)
        playSuccessBeep()
        if (reachedReps(hitsRef.current.length)) later(finish, 500)
      }
      if (r.wrong) {
        wrongRef.current += 1
        setWrongHand(wrongRef.current)
        warningsRef.current.push({ ...r.wrong, text: 'Mão errada' })
      }
      if (r.miss) {
        missesRef.current += 1
        setMisses(missesRef.current)
        playWarningBeep()
        if (rules.endOnMiss) later(finish, 400)
      }
      if (r.streak !== streakRef.current) {
        streakRef.current = r.streak
        setStreak(r.streak)
      }
      burstsRef.current = burstsRef.current.filter((b) => drawBurst(ctx, b, t, w, h, mirrored))
      warningsRef.current = warningsRef.current.filter((x) => drawWarning(ctx, x, t, w, h, mirrored))
      return
    }

    // Arremesso
    const idx = LANDMARK_INDEXES[dominantHand]
    const r = trackerRef.current.update(lm, t, aspect)
    const armColor = r.elbow != null ? evaluateElbowAngle(r.elbow).color : '#F4541B'
    const legColor = r.knee != null ? evaluateKneeAngle(r.knee).color : '#F4541B'

    drawSkeleton(ctx, lm, w, h, {
      highlight: [[idx.shoulder, idx.elbow], [idx.elbow, idx.wrist]],
      color: armColor,
    })
    if (r.elbow != null) {
      drawAngle(ctx, lm[idx.shoulder], lm[idx.elbow], lm[idx.wrist], r.elbow, w, h, armColor, mirrored)
    }
    if (r.knee != null) {
      drawAngle(ctx, lm[idx.hip], lm[idx.knee], lm[idx.ankle], r.knee, w, h, legColor, mirrored)
    }

    if (r.released) {
      shotsRef.current = [...shotsRef.current, r.released]
      setShots(shotsRef.current)
      if (rules.endOnBadShot && !isCleanShot(r.released)) {
        playWarningBeep()
        later(finish, 700)
      } else {
        playSuccessBeep()
        if (reachedReps(shotsRef.current.length)) later(finish, 700)
      }
    }
    if (r.completed) {
      // Junta salto, follow-through, topo e joelho medidos depois da soltura (mantém a marcação de cesta)
      shotsRef.current = shotsRef.current.map((s) => (s.id === r.completed.id ? { ...r.completed, made: s.made } : s))
      setShots(shotsRef.current)
      const done = shotsRef.current.find((s) => s.id === r.completed.id)
      if (done) setCue({ id: done.id, ...shotCue(drill.id, done) })
    }

    if (t - lastLiveRef.current > 100 || r.phase !== live.phase) {
      lastLiveRef.current = t
      setLive({ elbow: r.elbow, knee: r.knee, phase: r.phase })
    }
  }

  // O MediaPipe guarda um único callback; ele sempre chama a versão mais recente
  const handleResultsRef = useRef(null)
  useLayoutEffect(() => {
    handleResultsRef.current = handleResults
    onFinishRef.current = onFinish
  })

  // Câmera + MediaPipe
  useEffect(() => {
    let cancelled = false
    let stream = null
    let pose = null
    let raf = 0

    async function start() {
      if (!navigator.mediaDevices?.getUserMedia) {
        setError('Este navegador não libera a câmera. Abra o site no Chrome (Android) ou no Safari (iPhone).')
        return
      }
      if (!window.Pose) {
        setError('O modelo de IA ainda está carregando. Tente novamente em instantes.')
        return
      }
      try {
        stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: cameraFacing, width: { ideal: 1280 }, height: { ideal: 720 } },
          audio: false,
        })
      } catch (err) {
        if (cancelled) return
        console.error('[TrainingSession] câmera', err)
        setError(mensagemDaCamera(err))
        return
      }
      if (cancelled) {
        stream.getTracks().forEach((t) => t.stop())
        return
      }

      streamRef.current = stream
      const video = videoRef.current
      video.srcObject = stream
      await video.play().catch(() => {})

      pose = new window.Pose({
        locateFile: (file) => `https://cdn.jsdelivr.net/npm/@mediapipe/pose/${file}`,
      })
      pose.setOptions({
        modelComplexity: 1,
        smoothLandmarks: true,
        minDetectionConfidence: 0.5,
        minTrackingConfidence: 0.5,
      })
      pose.onResults((res) => handleResultsRef.current(res))

      let first = true
      const tick = async () => {
        if (cancelled) return
        if (video.readyState >= 2) {
          try {
            await pose.send({ image: video })
            if (first && !cancelled) {
              first = false
              goTo('positioning')
              later(() => setCanSkip(true), SKIP_AFTER_MS)
            }
          } catch (err) {
            console.warn('[TrainingSession] pose.send', err)
          }
        }
        if (!cancelled) raf = requestAnimationFrame(tick)
      }
      raf = requestAnimationFrame(tick)
    }

    start()

    return () => {
      cancelled = true
      cancelAnimationFrame(raf)
      gravacaoRef.current?.parar()
      timeoutsRef.current.forEach(clearTimeout)
      timeoutsRef.current = []
      if (stream) stream.getTracks().forEach((t) => t.stop())
      if (pose) Promise.resolve(pose.close()).catch(() => {})
    }
    // A sessão é montada com configurações fixas; só roda uma vez.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Tela sempre acesa durante o treino (o celular fica apoiado, longe da mão)
  useEffect(() => {
    let lock = null
    let solto = false
    const pedir = async () => {
      try {
        if (!solto && document.visibilityState === 'visible' && navigator.wakeLock) lock = await navigator.wakeLock.request('screen')
      } catch {}
    }
    pedir()
    document.addEventListener('visibilitychange', pedir)
    return () => {
      solto = true
      document.removeEventListener('visibilitychange', pedir)
      lock?.release().catch(() => {})
    }
  }, [])

  // Cronômetro (regressivo quando o desafio tem tempo limite)
  useEffect(() => {
    if (stage !== 'active') return
    const id = setInterval(() => {
      const now = performance.now() - startAtRef.current
      setElapsed(now)
      if (!rules.timeLimitMs) return
      const left = Math.ceil((rules.timeLimitMs - now) / 1000)
      if (left <= 5 && left > 0 && lastBeepSecRef.current !== left) {
        lastBeepSecRef.current = left
        playCountdownBeep(false)
      }
      if (now >= rules.timeLimitMs) {
        playCountdownBeep(true)
        finish()
      }
    }, 100)
    return () => clearInterval(id)
    // finish/rules são estáveis durante a sessão
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [stage])

  const reps = isTargets ? hits.length : shots.length
  const lastShot = shots[shots.length - 1]
  const anyMarked = shots.some((s) => s.made != null)
  const makes = shots.filter((s) => s.made).length
  const lastHit = hits[hits.length - 1]
  const avgReaction = hits.length ? Math.round(hits.reduce((a, h) => a + h.reaction, 0) / hits.length) : null

  // Progresso ao vivo do desafio: estrelas já garantidas e próxima meta
  let goal = null
  if (challenge && stage === 'active') {
    const liveValue = metricOf(challenge).get(
      summarizeSession(drill, { shots, hits, misses, wrongHand, durationMs: elapsed, handlesMode: mode.id })
    )
    const hasValue = liveValue != null && (isTargets ? hits.length : shots.length) > 0
    const stars = hasValue ? starsFor(challenge, liveValue) : 0
    goal = {
      stars,
      value: hasValue ? formatValue(challenge, liveValue) : '--',
      next: stars < 3 ? `${TIER_NAMES[stars]} ${formatTier(challenge, challenge.tiers[stars])}` : 'Ouro garantido!',
      color: stars > 0 ? TIER_COLORS[stars - 1] : 'rgba(255,255,255,0.4)',
    }
  }

  const timeLeft = rules.timeLimitMs ? Math.max(0, rules.timeLimitMs - (stage === 'active' ? elapsed : 0)) : null

  const phaseLabel =
    live.phase === 'SET_POINT' ? 'SET POINT' : live.phase === 'RELEASE' ? 'SOLTURA!' : 'PRONTO'

  return (
    <div className={styles.wrapper}>
      <div className={styles.stage}>
        <video
          ref={videoRef}
          playsInline
          muted
          className={`${styles.media} ${mirrored ? styles.mirrored : ''}`}
        />
        <canvas ref={canvasRef} className={`${styles.media} ${mirrored ? styles.mirrored : ''}`} />
      </div>

      {/* Barra superior */}
      <header className={styles.topBar}>
        <button
          type="button"
          className={styles.iconBtn}
          aria-label="Sair do treino"
          onClick={() => (reps > 0 ? finish() : onCancel())}
        >
          <X size={20} />
        </button>
        <div className={styles.topTitle}>
          <span className={styles.liveDot} />
          {drill.shortTitle}
          {gravando && stage === 'active' && <span className={styles.recTag}>REC</span>}
        </div>
        <div className={`${styles.clock} ${timeLeft != null && timeLeft <= 5000 && stage === 'active' ? styles.clockUrgent : ''}`}>
          <Timer size={14} />
          {timeLeft != null ? formatClock(timeLeft + 999) : formatClock(stage === 'active' ? elapsed : 0)}
        </div>
      </header>

      {/* Placar */}
      {stage === 'active' && (
        <div className={styles.scoreboard}>
          <div className={styles.scoreLabel}>{isTargets ? 'Alvos' : 'Arremessos'}</div>
          <div className={styles.scoreValue}>
            {String(reps).padStart(2, '0')}
            {targetReps !== 'free' && <span className={styles.scoreTotal}>/{targetReps}</span>}
          </div>
          {!isTargets && anyMarked && (
            <div className={styles.scoreSub}>
              {zone ? `${zone} ` : ''}
              {formatShotLine(makes, shots.length)} · {shotPct(makes, shots.length)}%
            </div>
          )}
          {isTargets && misses > 0 && <div className={styles.scoreSub}>{misses} perdidos</div>}
          {isTargets && streak >= 3 && <div className={styles.streak}>🔥 {streak} seguidos</div>}
        </div>
      )}

      {stage === 'active' && isTargets && (
        <div className={styles.modePill}>
          {mode.icon} {mode.title}
          {onlyHand && <small>só a mão {onlyHand === 'left' ? 'esquerda (E)' : 'direita (D)'}</small>}
          {!onlyHand && mode.id === 'cruzado' && <small>E azul · D laranja</small>}
          {mode.id === 'combo' && <small>toque 1, 2, 3</small>}
        </div>
      )}

      {stage === 'active' && !isTargets && (
        <div
          className={styles.phasePill}
          data-phase={live.phase}
        >
          {phaseLabel}
        </div>
      )}

      {/* Flash a cada arremesso */}
      {lastShot && stage === 'active' && (
        <div
          key={lastShot.id}
          className={styles.shotFlash}
          style={{ '--flash-color': evaluateElbowAngle(lastShot.elbowAngle).color }}
        >
          <span>Arremesso</span>
          {lastShot.id}
        </div>
      )}

      {/* Enquadramento */}
      {(stage === 'loading' || stage === 'positioning') && !error && (
        <div className={styles.overlay}>
          <svg className={`${styles.silhouette} ${bodyOk ? styles.silhouetteOk : ''}`} viewBox="0 0 100 220" aria-hidden="true">
            <circle cx="50" cy="22" r="14" />
            <path d="M28 46 h44 l8 70 h-10 l-6-46 v140 h-12 l-2-80 l-2 80 h-12 v-140 l-6 46 h-10 z" />
          </svg>
          <div className={styles.overlayTitle}>
            {stage === 'loading' ? 'Ligando a IA…' : bodyOk ? 'Perfeito, segure!' : 'Entre no quadro'}
          </div>
          <p className={styles.overlayText}>
            {stage === 'loading'
              ? 'Carregando câmera e modelo de pose.'
              : isTargets
              ? mode.id === 'baixo'
                ? 'Fique de frente para a câmera, com o corpo aparecendo até os joelhos.'
                : 'Fique de frente para a câmera, com tronco e quadril visíveis.'
              : 'Afaste-se até o corpo inteiro aparecer, da cabeça aos pés.'}
          </p>
          {isTargets && stage === 'positioning' && (
            <div className={styles.howBox}>
              <strong>
                {mode.icon} {mode.title}
              </strong>
              {mode.how}
              {onlyHand && <em>Neste desafio só vale a mão {onlyHand === 'left' ? 'esquerda (E)' : 'direita (D)'}.</em>}
            </div>
          )}
          {stage === 'positioning' && canSkip && !bodyOk && (
            <button type="button" className={styles.ghostBtn} onClick={startCountdown}>
              Começar mesmo assim
            </button>
          )}
        </div>
      )}

      {stage === 'countdown' && (
        <div className={styles.overlay}>
          <div key={count} className={styles.countdown}>
            {count > 0 ? count : 'VAI!'}
          </div>
          {isTargets && <p className={styles.overlayText}>{mode.how}</p>}
        </div>
      )}

      {error && (
        <div className={styles.overlay}>
          <div className={styles.overlayTitle}>Ops!</div>
          <p className={styles.overlayText}>{error}</p>
          <button type="button" className={styles.ghostBtn} onClick={onCancel}>
            Voltar
          </button>
        </div>
      )}

      {/* HUD inferior */}
      {stage === 'active' && (
        <div className={styles.bottom}>
          {goal && (
            <div className={styles.goalChip} style={{ '--goal-color': goal.color }}>
              <span className={styles.goalStars}>
                {[0, 1, 2].map((i) => (
                  <span key={i} style={{ color: i < goal.stars ? TIER_COLORS[i] : undefined }}>
                    ★
                  </span>
                ))}
              </span>
              <span className={styles.goalText}>
                <strong>{goal.value}</strong> · {goal.next}
              </span>
            </div>
          )}
          {isTargets ? (
            <div className={styles.metrics}>
              <Metric label="Última" value={lastHit ? (lastHit.reaction / 1000).toFixed(2) : '--'} unit="s" color="#3B82F6" />
              <Metric label="Reação média" value={avgReaction ? (avgReaction / 1000).toFixed(2) : '--'} unit="s" color="#3B82F6" />
              <Metric label="Sequência" value={streak} unit="" color="#FFC53D" />
              <Metric
                label="Ritmo"
                value={elapsed > 1000 ? Math.round((hits.length / elapsed) * 60000) : '--'}
                unit="/min"
                color="#3B82F6"
              />
            </div>
          ) : (
            <>
              {cue && cue.id === lastShot?.id && (
                <div key={cue.id} className={styles.cue} style={{ '--cue-color': cue.color }}>
                  {cue.text}
                </div>
              )}
              <div className={styles.metrics}>
                {drillFocus(drill.id).slice(0, 4).map((key) => {
                  const m = SHOT_MEASURES[key]
                  const v = lastShot ? m.get(lastShot) : null
                  return (
                    <Metric
                      key={key}
                      label={m.label}
                      value={formatMeasure(key, lastShot)}
                      unit={key === 'peak' ? '' : m.unit}
                      color={m.evaluate(v).color}
                    />
                  )
                })}
              </div>
              <div className={styles.tagRow}>
                <button
                  type="button"
                  className={`${styles.tagBtn} ${styles.tagMiss}`}
                  onClick={() => tagLastShot(false)}
                  disabled={!shots.some((s) => s.made == null)}
                >
                  <X size={18} /> Errou
                </button>
                <button
                  type="button"
                  className={`${styles.tagBtn} ${styles.tagMake}`}
                  onClick={() => tagLastShot(true)}
                  disabled={!shots.some((s) => s.made == null)}
                >
                  <Check size={18} /> Cesta
                </button>
              </div>
            </>
          )}
          <button type="button" className={styles.finishBtn} onClick={finish}>
            Finalizar treino
          </button>
        </div>
      )}
    </div>
  )
}

function Metric({ label, value, unit, color }) {
  return (
    <div className={styles.metric} style={{ '--metric-color': color }}>
      <span className={styles.metricLabel}>{label}</span>
      <span className={styles.metricValue}>
        {value}
        {value !== '--' && <small>{unit}</small>}
      </span>
    </div>
  )
}

/** Mensagem clara para cada motivo de a câmera não abrir. */
function mensagemDaCamera(err) {
  switch (err?.name) {
    case 'NotAllowedError':
    case 'SecurityError':
      return 'A câmera foi bloqueada. Toque no cadeado ao lado do endereço do site, permita a câmera e tente de novo.'
    case 'NotFoundError':
    case 'OverconstrainedError':
      return 'Não encontramos uma câmera neste aparelho. Tente trocar entre câmera frontal e traseira.'
    case 'NotReadableError':
    case 'AbortError':
      return 'A câmera está sendo usada por outro app. Feche os outros apps (ou a outra aba) e tente de novo.'
    default:
      return 'Não foi possível abrir a câmera. Tente de novo ou use outro navegador.'
  }
}
