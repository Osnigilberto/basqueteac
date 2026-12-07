// src/lib/biomechanics.js

/**
 * Catálogo das 5 Modalidades Especializadas de Treino do Coach Carter
 *
 * mode:   'shooting' usa o rastreador de arremesso (Shot Science)
 *         'targets'  usa o jogo de alvos em realidade aumentada (drible)
 * zone:   zona da linha de arremessos (3PT, 2PT ou LL); sem zona, o atleta escolhe
 * camera: câmera sugerida para o drill (o usuário pode trocar)
 */
export const DRILL_TYPES = {
  free_shooting: {
    id: 'free_shooting',
    mode: 'shooting',
    camera: 'environment',
    title: 'Arremesso Livre',
    shortTitle: 'Livre',
    badge: 'Any Spot',
    color: '#14B8A6',
    description: 'Arremesse de onde quiser, no seu ritmo. A IA mede cada bola, não importa a distância.',
    targetTip: 'Varie as posições à vontade, mas repita sempre a mesma mecânica: dip, set point e extensão completa.',
    measures: ['Cotovelo', 'Arco', 'Follow-through'],
    defaultReps: 20,
    presetReps: [10, 20, 30],
    quotes: {
      high: '“Não importa de onde, a mecânica foi a mesma em cada bola. É isso que transforma treino em cesta no jogo!”',
      mid: '“Boa sessão! Agora busque repetir o mesmo movimento em todas as posições, a consistência vem daí.”',
      low: '“Cada posição pedia um arremesso diferente e você mudou a mecânica. Volte ao básico: pernas, set point e extensão!”',
    },
  },
  three_pointer: {
    id: 'three_pointer',
    mode: 'shooting',
    zone: '3PT',
    camera: 'environment',
    title: 'Arremesso de 3 Pontos',
    shortTitle: '3 Pontos',
    badge: 'Long Range',
    color: '#D94315',
    description: 'Foco na transferência de energia das pernas (The Dip) e arco alto de parábola.',
    targetTip: 'Flexione os joelhos (~100°) e empurre a bola para cima criando uma parábola alta.',
    measures: ['Pernas', 'Arco', 'Soltura'],
    defaultReps: 15,
    presetReps: [10, 15, 25],
    quotes: {
      high: '“A bola de 3 pontos não se arremessa apenas com os braços, se arremessa com a força que sobe do chão. Esse arco alto foi cirúrgico!”',
      mid: '“Bom esforço! Mas preste atenção: flexione um pouco mais os joelhos antes de subir para a bola não perder força no final.”',
      low: '“Sem pernas, o arremesso de 3 é só um tiro no escuro. Agache, concentre o impulso e suba em um só movimento!”',
    },
  },
  mid_range: {
    id: 'mid_range',
    mode: 'shooting',
    zone: '2PT',
    camera: 'environment',
    title: 'Mid-Range (Meia Distância)',
    shortTitle: 'Mid-Range',
    badge: 'Quick Release',
    color: '#F59E0B',
    description: 'Subida rápida e soltura no ponto mais alto para fugir de tocos na zona pintada.',
    targetTip: 'Mantenha o cotovelo apontado para o aro e solte a bola no ápice do salto com agilidade.',
    measures: ['Soltura', 'Topo do salto', 'Cotovelo'],
    defaultReps: 15,
    presetReps: [10, 15, 20],
    quotes: {
      high: '“A meia distância é a marca dos mestres da quadra. Subida rápida, ponto alto de soltura e zero chances para o toco!”',
      mid: '“Mantenha a compostura na parada. Não apresse a soltura antes de atingir o topo do salto.”',
      low: '“Equilíbrio é tudo na meia distância. Plante os pés, suba vertical e estenda o braço com firmeza!”',
    },
  },
  layup: {
    id: 'layup',
    mode: 'shooting',
    zone: '2PT',
    camera: 'environment',
    title: 'Bandeja & Passada',
    shortTitle: 'Bandeja',
    badge: 'Passada 1-2',
    color: '#34C759',
    description: 'Sincronia de passadas, elevação do joelho guia e mão suave no aro.',
    targetTip: 'Dê as duas passadas e eleve bem o joelho correspondente ao braço da bandeja.',
    measures: ['Joelho', 'Salto', 'Topo do salto'],
    defaultReps: 10,
    presetReps: [10, 16, 20],
    quotes: {
      high: '“Bandeja impecável! Joelho alto para proteger a bola da marcação e toque suave de vidro. Dois pontos fáceis!”',
      mid: '“Atenção ao joelho guia: eleve mais a perna no segundo tempo para ganhar impulsão vertical!”',
      low: '“Uma bandeja perdida pode custar um campeonato. Concentre-se nas duas passadas e coloque a bola suave na tabela!”',
    },
  },
  handles: {
    id: 'handles',
    mode: 'targets',
    camera: 'user',
    title: 'Handles & Drible',
    shortTitle: 'Handles',
    badge: 'Alvos AR',
    color: '#3B82F6',
    description: 'Drible sem parar e toque os alvos que aparecem na tela com a mão livre. Escolha um modo: cada um treina uma coisa.',
    targetTip: 'Base baixa, cabeça erguida e olhos na tela, não na bola. Quem olha para a bola não vê a quadra.',
    measures: ['Alvos', 'Tempo de reação', 'Ritmo'],
    defaultReps: 30,
    presetReps: [20, 30, 50],
    quotes: {
      high: '“Controle de bola de elite! Postura baixa, cabeça erguida e visão periférica total da quadra. Você manda no jogo!”',
      mid: '“Bom ritmo de drible! Mas cuidado: não deixe seu olhar cair para o chão. Olhos na quadra!”',
      low: '“Quem olha para a bola não vê o companheiro livre. Abaixe a base, flexione os joelhos e sinta a bola na ponta dos dedos!”',
    },
  },
  free_throw: {
    id: 'free_throw',
    mode: 'shooting',
    zone: 'LL',
    camera: 'environment',
    title: 'Lance Livre',
    shortTitle: 'Lance Livre',
    badge: 'Mecânica Pura',
    color: '#8B5CF6',
    description: 'Rotina idêntica, equilíbrio estático e consistência milimétrica do cotovelo.',
    targetTip: 'Pés plantados na linha, respiração profunda e a mesma mecânica exata a cada arremesso.',
    measures: ['Cotovelo', 'Equilíbrio', 'Follow-through'],
    defaultReps: 10,
    presetReps: [10, 20, 30],
    quotes: {
      high: '“O lance livre é foco mental e disciplina pura. Silêncio na mente e repetição no corpo. Nota 10!”',
      mid: '“Mantenha a rotina idêntica a cada bola. Respire antes de soltar e mantenha a mão na cesta.”',
      low: '“Sem desculpas na linha do lance livre: ninguém está te marcando. Volte à base e confie na sua repetição!”',
    },
  },
}

/**
 * Calcula o ângulo em graus formado por três pontos 2D (A -> B -> C),
 * tendo B como o vértice.
 * Ex: A (Ombro), B (Cotovelo), C (Pulso).
 */
export function calculateAngle(a, b, c) {
  if (!a || !b || !c) return 0
  const radians = Math.atan2(c.y - b.y, c.x - b.x) - Math.atan2(a.y - b.y, a.x - b.x)
  let angle = Math.abs((radians * 180.0) / Math.PI)
  if (angle > 180.0) {
    angle = 360.0 - angle
  }
  return Math.round(angle)
}

/**
 * Índices anatômicos do modelo Google MediaPipe Pose (BlazePose):
 */
export const LANDMARK_INDEXES = {
  right: {
    nose: 0,
    shoulder: 12,
    elbow: 14,
    wrist: 16,
    hip: 24,
    knee: 26,
    ankle: 28,
  },
  left: {
    nose: 0,
    shoulder: 11,
    elbow: 13,
    wrist: 15,
    hip: 23,
    knee: 25,
    ankle: 27,
  },
}

const GREEN = '#34C759'
const AMBER = '#F59E0B'
const RED = '#FF3B30'

/**
 * Avalia a qualidade do ângulo do cotovelo no ponto de preparação (Set Point).
 */
export function evaluateElbowAngle(angle) {
  if (angle == null) return { status: 'unknown', label: '--', color: '#8E8E93' }
  if (angle >= 80 && angle <= 105) {
    return { status: 'ideal', label: 'Excelente (~90°)', color: GREEN }
  }
  if (angle < 80) {
    return { status: 'closed', label: 'Muito fechado', color: AMBER }
  }
  return { status: 'open', label: 'Muito aberto', color: RED }
}

/**
 * Avalia a postura dos joelhos / agachamento para treinos de impulsão e drible.
 */
export function evaluateKneeAngle(angle) {
  if (angle >= 90 && angle <= 130) {
    return { status: 'ideal', label: 'Boa base atlética', color: GREEN }
  }
  if (angle > 150) {
    return { status: 'standing', label: 'Muito em pé', color: RED }
  }
  return { status: 'deep', label: 'Muito agachado', color: AMBER }
}

/**
 * Tempo de soltura: do ponto mais baixo da bola (dip) até a soltura.
 * Referência de elite fica em torno de 0,5 s.
 */
export function evaluateReleaseTime(ms) {
  if (ms == null) return { status: 'unknown', label: '--', color: '#8E8E93' }
  if (ms <= 550) return { status: 'ideal', label: 'Rápida', color: GREEN }
  if (ms <= 800) return { status: 'ok', label: 'Média', color: AMBER }
  return { status: 'slow', label: 'Lenta', color: RED }
}

/**
 * Ângulo das pernas: flexão máxima dos joelhos durante o dip.
 */
export function evaluateLegAngle(angle) {
  if (angle == null) return { status: 'unknown', label: '--', color: '#8E8E93' }
  if (angle >= 95 && angle <= 135) return { status: 'ideal', label: 'Boa flexão', color: GREEN }
  if (angle < 95) return { status: 'deep', label: 'Muito agachado', color: AMBER }
  return { status: 'shallow', label: 'Pouca flexão', color: RED }
}

/**
 * Ângulo de soltura: inclinação do braço (ombro -> pulso) acima da horizontal.
 */
export function evaluateReleaseAngle(angle) {
  if (angle == null) return { status: 'unknown', label: '--', color: '#8E8E93' }
  if (angle >= 55 && angle <= 80) return { status: 'ideal', label: 'Arco alto', color: GREEN }
  if (angle < 55) return { status: 'flat', label: 'Arco baixo', color: RED }
  return { status: 'vertical', label: 'Muito vertical', color: AMBER }
}

/* ==========================================================
   SHOT SCIENCE — rastreador de arremesso quadro a quadro
   ========================================================== */

const VISIBLE = 0.5
// Comprimento médio do tronco (ombro -> quadril) de um adulto, usado como
// régua para converter o deslocamento do quadril em centímetros de salto.
const TORSO_CM = 50
// Set point: cotovelo dobrado com a bola perto da cabeça. A faixa é larga de
// propósito: cotovelo aberto ou fechado também conta (e a dica corrige).
const SET_MIN = 50
const SET_MAX = 130
const RELEASE_ELBOW = 140
// Depois da soltura, observa o corpo por mais este tempo (salto, topo, follow-through)
const AFTER_MS = 600

function isVisible(p, min = VISIBLE) {
  return p && (p.visibility == null || p.visibility > min)
}

/**
 * Cria um rastreador de arremessos. A cada quadro, chame
 * `update(landmarks, timestampMs, aspect)` onde aspect = largura / altura do vídeo.
 *
 * Retorna { phase, elbow, knee, released, completed }:
 *  - released:  arremesso detectado neste quadro (conta imediatamente)
 *  - completed: mesmo arremesso, ~600 ms depois, com salto, topo do salto,
 *               follow-through e joelho da bandeja já calculados
 */
export function createShotTracker({ hand = 'right' } = {}) {
  const idx = LANDMARK_INDEXES[hand] || LANDMARK_INDEXES.right
  // Perna de impulsão da bandeja: o joelho que sobe é o do lado oposto à mão
  const opp = LANDMARK_INDEXES[hand === 'left' ? 'right' : 'left']
  let phase = 'IDLE' // IDLE | SET_POINT | RELEASE
  let buffer = []
  let setPointElbow = null
  let setPointAt = 0
  let cooldownUntil = 0
  let pending = null
  let baselineHipY = null
  let shotCounter = 0

  function update(lm, t, aspect = 4 / 3) {
    const result = { phase, elbow: null, knee: null, released: null, completed: null }
    if (!lm) return result

    // Corrige a proporção: x e y normalizados têm escalas diferentes
    const P = (i) => (lm[i] ? { x: lm[i].x * aspect, y: lm[i].y, visibility: lm[i].visibility } : null)
    const shoulder = P(idx.shoulder)
    const elbow = P(idx.elbow)
    const wrist = P(idx.wrist)
    const hip = P(idx.hip)
    const knee = P(idx.knee)
    const ankle = P(idx.ankle)
    const oShoulder = P(opp.shoulder)
    const oHip = P(opp.hip)
    const oKnee = P(opp.knee)

    if (!isVisible(shoulder) || !isVisible(elbow) || !isVisible(wrist)) return result

    const elbowAngle = calculateAngle(shoulder, elbow, wrist)
    const hasLeg = isVisible(hip) && isVisible(knee) && isVisible(ankle)
    const kneeAngle = hasLeg ? calculateAngle(hip, knee, ankle) : null
    const hipY = isVisible(hip) ? hip.y : null
    const torso = isVisible(hip) ? Math.hypot(shoulder.x - hip.x, shoulder.y - hip.y) : null
    // Joelho da frente na bandeja: ângulo ombro-quadril-joelho (menor = coxa mais alta)
    const thigh =
      isVisible(oShoulder, 0.3) && isVisible(oHip, 0.3) && isVisible(oKnee, 0.3)
        ? calculateAngle(oShoulder, oHip, oKnee)
        : null
    const extended = elbowAngle >= RELEASE_ELBOW && wrist.y < shoulder.y

    result.elbow = elbowAngle
    result.knee = kneeAngle

    buffer.push({ t, wristY: wrist.y, knee: kneeAngle, hipY, thigh })
    while (buffer.length && t - buffer[0].t > 2000) buffer.shift()

    // Linha de base do quadril: só atualiza parado e em pé
    if (phase === 'IDLE' && !pending && hipY != null && (kneeAngle == null || kneeAngle >= 160)) {
      baselineHipY = baselineHipY == null ? hipY : baselineHipY * 0.9 + hipY * 0.1
    }

    // Depois da soltura: topo do salto, joelho da bandeja e quanto tempo o braço ficou estendido
    if (pending) {
      if (hipY != null && (pending.minHipY == null || hipY < pending.minHipY)) {
        pending.minHipY = hipY
        pending.minHipAt = t
      }
      if (torso && !pending.torso) pending.torso = torso
      if (thigh != null) pending.minThigh = pending.minThigh == null ? thigh : Math.min(pending.minThigh, thigh)
      if (pending.holding) {
        if (extended) pending.hold = t - pending.t
        else pending.holding = false
      }
      if (t >= pending.finalizeAt) {
        const { minHipY, minHipAt, torso: tl, finalizeAt, minThigh, hold, holding, ...shot } = pending
        let jump = null
        if (baselineHipY != null && minHipY != null && tl) {
          const cm = ((baselineHipY - minHipY) / tl) * TORSO_CM
          jump = cm < 3 ? 0 : Math.min(120, Math.round(cm))
        }
        result.completed = {
          ...shot,
          jump,
          // + = soltou depois do topo (caindo), - = antes (subindo). Só com salto de verdade.
          peakTiming: jump != null && jump >= 5 && minHipAt != null ? Math.round(shot.t - minHipAt) : null,
          followThrough: Math.round(hold),
          kneeDrive: minThigh ?? null,
        }
        pending = null
      }
    }

    if (phase === 'RELEASE') {
      if (t >= cooldownUntil) phase = 'IDLE'
      result.phase = phase
      return result
    }

    const armUp = wrist.y < shoulder.y + 0.1

    // 1. Set point: cotovelo flexionado com a bola perto/acima da cabeça.
    // O ângulo vale só com o pulso acima do ombro (no dip, com a bola no peito,
    // o cotovelo fica bem mais fechado e não é o set point).
    const aboveShoulder = wrist.y < shoulder.y
    if (elbowAngle >= SET_MIN && elbowAngle <= SET_MAX && armUp) {
      if (phase === 'IDLE') {
        phase = 'SET_POINT'
        setPointAt = t
        setPointElbow = aboveShoulder ? elbowAngle : null
      } else if (phase === 'SET_POINT' && aboveShoulder) {
        setPointElbow = setPointElbow == null ? elbowAngle : Math.min(setPointElbow, elbowAngle)
      }
    }

    // Segurou a bola parado demais: volta ao início
    if (phase === 'SET_POINT' && t - setPointAt > 2500) {
      phase = 'IDLE'
      setPointElbow = null
    }

    // 2. Soltura: braço estendido acima do ombro depois do set point
    if (phase === 'SET_POINT' && extended) {
      const windowFrames = buffer.filter((f) => t - f.t <= 1500)

      // Dip = quadro em que o pulso esteve mais baixo (maior y) antes da soltura
      let dip = windowFrames[0]
      for (const f of windowFrames) if (f.wristY > dip.wristY) dip = f
      const releaseTime = dip ? Math.max(150, Math.min(1500, Math.round(t - dip.t))) : null

      const knees = windowFrames.map((f) => f.knee).filter((k) => k != null)
      const legAngle = knees.length ? Math.min(...knees) : null
      // Joelho da bandeja: a coxa sobe pouco antes da soltura
      const thighs = buffer.filter((f) => t - f.t <= 800).map((f) => f.thigh).filter((k) => k != null)

      const dx = Math.abs(wrist.x - shoulder.x)
      const dy = shoulder.y - wrist.y
      const releaseAngle = Math.round((Math.atan2(dy, dx) * 180) / Math.PI)

      const shot = {
        id: ++shotCounter,
        t,
        elbowAngle: setPointElbow,
        releaseTime,
        legAngle,
        releaseAngle,
        quality: evaluateElbowAngle(setPointElbow).status,
        made: null,
        jump: null,
      }

      pending = {
        ...shot,
        minHipY: hipY,
        minHipAt: hipY != null ? t : null,
        torso,
        minThigh: thighs.length ? Math.min(...thighs) : null,
        hold: 0,
        holding: true,
        finalizeAt: t + AFTER_MS,
      }
      result.released = shot

      phase = 'RELEASE'
      cooldownUntil = t + 900
      setPointElbow = null
    }

    result.phase = phase
    return result
  }

  return { update }
}

/* ==========================================================
   AVALIAÇÕES EXTRAS E DICAS POR ARREMESSO
   ========================================================== */

const GRAY = '#8E8E93'

/** Follow-through: quanto tempo o braço ficou estendido depois da soltura ("mão na cesta"). */
export function evaluateFollowThrough(ms) {
  if (ms == null) return { status: 'unknown', label: '--', color: GRAY }
  if (ms >= 400) return { status: 'ideal', label: 'Mão na cesta', color: GREEN }
  if (ms >= 200) return { status: 'ok', label: 'Curto', color: AMBER }
  return { status: 'short', label: 'Sem follow-through', color: RED }
}

/** Soltura em relação ao topo do salto (ms): + depois do topo, - antes. */
export function evaluatePeakTiming(ms) {
  if (ms == null) return { status: 'unknown', label: '--', color: GRAY }
  if (Math.abs(ms) <= 120) return { status: 'ideal', label: 'No topo', color: GREEN }
  if (ms < 0) return { status: 'rising', label: 'Subindo', color: AMBER }
  return { status: 'falling', label: 'Caindo', color: RED }
}

/** Joelho da frente na bandeja: ângulo ombro-quadril-joelho (menor = coxa mais alta). */
export function evaluateKneeDrive(angle) {
  if (angle == null) return { status: 'unknown', label: '--', color: GRAY }
  if (angle <= 115) return { status: 'ideal', label: 'Joelho alto', color: GREEN }
  if (angle <= 145) return { status: 'ok', label: 'Suba mais', color: AMBER }
  return { status: 'low', label: 'Joelho baixo', color: RED }
}

/** Lance livre: pés no chão (salto até 5 cm). */
export function evaluateBalance(jump) {
  if (jump == null) return { status: 'unknown', label: '--', color: GRAY }
  if (jump <= 5) return { status: 'ideal', label: 'Pés no chão', color: GREEN }
  if (jump <= 12) return { status: 'ok', label: 'Pulou um pouco', color: AMBER }
  return { status: 'jumped', label: 'Pulou', color: RED }
}

/** Avaliação da bandeja pelo salto (cm estimados). */
export function evaluateJump(cm) {
  if (cm == null) return { status: 'unknown', label: '--', color: GRAY }
  if (cm >= 25) return { status: 'ideal', label: 'Subida forte', color: GREEN }
  if (cm >= 12) return { status: 'ok', label: 'Pode subir mais', color: AMBER }
  return { status: 'low', label: 'Subida baixa', color: RED }
}

/**
 * Cada medida que um arremesso pode ter: como ler, avaliar e mostrar, e a dica
 * quando não está ideal (por status). O app Android usa os mesmos textos.
 */
export const SHOT_MEASURES = {
  elbow: {
    label: 'Cotovelo',
    unit: '°',
    get: (s) => s.elbowAngle,
    evaluate: evaluateElbowAngle,
    cues: { open: 'Cotovelo aberto: aponte o cotovelo para o aro', closed: 'Cotovelo fechado: abra um pouco o braço' },
  },
  arc: {
    label: 'Arco',
    unit: '°',
    get: (s) => s.releaseAngle,
    evaluate: evaluateReleaseAngle,
    cues: { flat: 'Arco baixo: solte a bola mais para cima', vertical: 'Muito vertical: empurre a bola para a cesta' },
  },
  legs: {
    label: 'Pernas',
    unit: '°',
    get: (s) => s.legAngle,
    evaluate: evaluateLegAngle,
    cues: { shallow: 'Use as pernas: flexione mais os joelhos', deep: 'Agachou demais: dip mais curto' },
  },
  release: {
    label: 'Soltura',
    unit: 's',
    get: (s) => s.releaseTime,
    evaluate: evaluateReleaseTime,
    cues: { slow: 'Soltura lenta: do dip à soltura num movimento só', ok: 'Soltura média: solte mais rápido' },
  },
  follow: {
    label: 'Follow',
    unit: 's',
    get: (s) => s.followThrough,
    evaluate: evaluateFollowThrough,
    cues: { short: 'Segure o follow-through: mão na cesta', ok: 'Segure a mão lá em cima um pouco mais' },
  },
  peak: {
    label: 'Topo',
    unit: '',
    get: (s) => s.peakTiming,
    evaluate: evaluatePeakTiming,
    cues: { rising: 'Soltou subindo: espere o topo do salto', falling: 'Soltou caindo: solte no topo do salto' },
  },
  knee: {
    label: 'Joelho',
    unit: '°',
    get: (s) => s.kneeDrive,
    evaluate: evaluateKneeDrive,
    cues: { low: 'Suba o joelho da frente na bandeja', ok: 'Joelho da frente mais alto' },
  },
  jump: {
    label: 'Salto',
    unit: 'cm',
    get: (s) => s.jump,
    evaluate: evaluateJump,
    cues: { low: 'Suba mais forte na bandeja', ok: 'Dá para subir mais' },
  },
  balance: {
    label: 'Equilíbrio',
    unit: 'cm',
    get: (s) => s.jump,
    evaluate: evaluateBalance,
    cues: { jumped: 'No lance livre, pés no chão', ok: 'Fique firme: não pule no lance livre' },
  },
}

/** Valor da medida pronto para mostrar ("0.52", "92", "No topo") */
export function formatMeasure(key, shot) {
  const m = SHOT_MEASURES[key]
  const v = shot ? m.get(shot) : null
  if (v == null) return '--'
  if (key === 'peak') return m.evaluate(v).label
  if (m.unit === 's') return (v / 1000).toFixed(2)
  return String(v)
}

/**
 * Medidas de cada treino, na ordem de importância: as 4 primeiras aparecem
 * ao vivo e a dica de cada arremesso corrige a primeira que não estiver ideal.
 */
export const DRILL_FOCUS = {
  free_shooting: ['elbow', 'arc', 'follow', 'release', 'legs'],
  three_pointer: ['legs', 'arc', 'release', 'follow', 'elbow'],
  mid_range: ['release', 'peak', 'elbow', 'arc', 'follow'],
  layup: ['knee', 'jump', 'peak', 'arc'],
  free_throw: ['elbow', 'balance', 'arc', 'follow', 'legs'],
}

export function drillFocus(drillId) {
  return DRILL_FOCUS[drillId] || DRILL_FOCUS.free_shooting
}

/**
 * Dica de um arremesso: a correção mais importante para este treino.
 * Devolve { key, status, text, color } — key null = arremesso perfeito.
 */
export function shotCue(drillId, shot) {
  for (const key of drillFocus(drillId)) {
    const m = SHOT_MEASURES[key]
    const v = m.get(shot)
    if (v == null) continue
    const ev = m.evaluate(v)
    if (ev.status !== 'ideal' && m.cues[ev.status]) {
      return { key, status: ev.status, text: m.cues[ev.status], color: ev.color }
    }
  }
  return { key: null, status: 'ideal', text: 'Perfeito! Repita esse movimento', color: GREEN }
}

/** Desvio padrão arredondado (quanto o movimento muda de um arremesso para outro) */
function spread(values) {
  const v = values.filter((x) => x != null)
  if (v.length < 2) return null
  const m = v.reduce((a, b) => a + b, 0) / v.length
  return Math.round(Math.sqrt(v.reduce((a, b) => a + (b - m) ** 2, 0) / v.length))
}

/**
 * Repetição (0–100): quanto cotovelo e arco se repetem entre os arremessos.
 * Variação de até 3° vale 100; cada grau a mais tira 6 pontos.
 */
export function repeatScore(shots) {
  const e = spread(shots.map((s) => s.elbowAngle))
  const a = spread(shots.map((s) => s.releaseAngle))
  if (e == null && a == null) return null
  const d = ((e ?? a) + (a ?? e)) / 2
  return Math.max(0, Math.min(100, Math.round(100 - Math.max(0, d - 3) * 6)))
}

/** Correção que mais apareceu na sessão: { key, text, count } ou null */
export function mainCorrection(drillId, shots) {
  const count = {}
  for (const s of shots) {
    const c = shotCue(drillId, s)
    if (!c.key) continue
    const k = `${c.key}:${c.status}`
    count[k] = count[k] || { key: c.key, text: c.text, count: 0 }
    count[k].count += 1
  }
  return Object.values(count).sort((a, b) => b.count - a.count)[0] || null
}

/* ==========================================================
   ALVOS EM REALIDADE AUMENTADA (drible)
   ========================================================== */

const TARGET_RADIUS = 0.075 // em unidades de altura do vídeo
const TARGET_TIMEOUT = 4000
const RESPAWN_MS = 300
const COMBO_TIMEOUT = 6000 // tempo para fechar os 3 alvos do combo
const SPEED_START = 3000 // modo Acelera: tempo do primeiro alvo
const SPEED_STEP = 150 // ...cai a cada acerto seguido
const SPEED_MIN = 1200

/**
 * Pontos das mãos (pulso e indicador). `left`/`right` são as mãos do atleta,
 * não os lados da imagem.
 */
export const HAND_LANDMARKS = {
  left: [15, 19],
  right: [16, 20],
  both: [15, 16, 19, 20],
}

const HAND_OF_LANDMARK = { 15: 'left', 19: 'left', 16: 'right', 20: 'right' }

/** Mão oposta à dominante — usada nos desafios de mão fraca */
export function offHand(hand) {
  return hand === 'left' ? 'right' : 'left'
}

/** Cor e letra de cada mão nos alvos (iguais no app) */
export const HAND_STYLE = {
  left: { color: '#3B82F6', letter: 'E', name: 'esquerda' },
  right: { color: '#F4541B', letter: 'D', name: 'direita' },
  any: { color: '#FFC53D', letter: '', name: 'qualquer' },
}

/**
 * Modos do Handles. Cada um treina uma coisa diferente do drible.
 * `how` é a explicação mostrada antes de começar e no início da sessão.
 */
export const HANDLES_MODES = {
  livre: {
    id: 'livre',
    icon: '🎯',
    title: 'Livre',
    focus: 'Reação',
    how: 'Um alvo amarelo aparece de cada vez, ora de um lado, ora do outro. Continue driblando e toque nele com a mão livre o mais rápido que puder. O anel em volta mostra o tempo que falta.',
  },
  cruzado: {
    id: 'cruzado',
    icon: '🔀',
    title: 'Troca de mão',
    focus: 'Crossover',
    how: 'Cada alvo diz a mão: E azul é a esquerda, D laranja é a direita. Passe a bola para a outra mão (crossover) e toque com a mão pedida. Mão errada não conta.',
  },
  baixo: {
    id: 'baixo',
    icon: '⬇️',
    title: 'Base baixa',
    focus: 'Postura',
    how: 'Os alvos aparecem entre o quadril e os joelhos. Abaixe a base e mantenha o drible baixo para alcançar. Deixe o corpo aparecer até os joelhos.',
  },
  combo: {
    id: 'combo',
    icon: '🔢',
    title: 'Combo 1-2-3',
    focus: 'Coordenação',
    how: 'Três alvos numerados aparecem juntos. Toque na ordem 1, 2, 3 sem parar o drible. Você tem 6 segundos para fechar o combo.',
  },
  acelera: {
    id: 'acelera',
    icon: '⚡',
    title: 'Acelera',
    focus: 'Velocidade',
    how: 'Cada acerto seguido deixa o próximo alvo mais rápido: começa com 3 segundos e chega a 1,2. Se um alvo escapar, a velocidade volta ao começo.',
  },
}

export const HANDLES_MODE_LIST = Object.values(HANDLES_MODES)

export function handlesMode(id) {
  return HANDLES_MODES[id] || HANDLES_MODES.livre
}

/**
 * Jogo de alvos do Handles.
 *  mode:      'livre' | 'cruzado' | 'baixo' | 'combo' | 'acelera'
 *  onlyHand:  'left' | 'right' — todos os alvos pedem esta mão (desafio de mão fraca)
 *  random:    função 0..1 (os testes passam uma fixa)
 *
 * update() devolve { targets, hit, miss, wrong, streak }:
 *  targets  alvos na tela (o combo tem até 3, com `order`)
 *  hit      acerto deste quadro: { ...alvo, reaction, at, hand, streak }
 *  miss     alvo (ou combo) que expirou
 *  wrong    tocou com a mão errada (uma vez por alvo)
 */
export function createTargetGame({ mode = 'livre', onlyHand = null, random = Math.random } = {}) {
  let targets = []
  let lastEventAt = 0
  let lastHand = random() < 0.5 ? 'left' : 'right'
  let sameHandRun = 0
  let counter = 0
  let streak = 0
  let lastHitAt = 0

  /** Próxima mão: alterna, mas às vezes repete (no máximo 2 seguidas) para não ficar previsível */
  function nextHand() {
    if (onlyHand) return onlyHand
    const repeat = sameHandRun < 1 && random() < 0.3
    const hand = repeat ? lastHand : offHand(lastHand)
    sameHandRun = hand === lastHand ? sameHandRun + 1 : 0
    lastHand = hand
    return hand
  }

  function ttlNow() {
    if (mode === 'acelera') return Math.max(SPEED_MIN, SPEED_START - streak * SPEED_STEP)
    return TARGET_TIMEOUT
  }

  /** Posição de um alvo do lado da mão `hand`, na faixa de altura pedida */
  function place(lm, hand, band) {
    const ls = lm[11]
    const rs = lm[12]
    const shoulderW = Math.max(0.08, Math.abs(ls.x - rs.x))
    const own = hand === 'left' ? ls : rs
    const other = hand === 'left' ? rs : ls
    const out = Math.sign(own.x - other.x) || (hand === 'left' ? 1 : -1)
    const x = Math.min(0.92, Math.max(0.08, own.x + out * shoulderW * (0.35 + random() * 0.75)))
    const y = Math.min(0.92, Math.max(0.08, band.top + random() * (band.bottom - band.top)))
    return { x, y }
  }

  function bands(lm) {
    const ls = lm[11]
    const rs = lm[12]
    const lh = lm[23]
    const rh = lm[24]
    const top = Math.min(ls.y, rs.y) - 0.05
    const hipsOk = isVisible(lh, 0.3) && isVisible(rh, 0.3)
    const hip = hipsOk ? Math.max(lh.y, rh.y) : top + 0.3
    const lk = lm[25]
    const rk = lm[26]
    const knee = isVisible(lk, 0.3) && isVisible(rk, 0.3) ? Math.max(lk.y, rk.y) : hip + 0.22
    return {
      high: { top, bottom: hip + 0.05 },
      low: { top: hip, bottom: Math.max(hip + 0.08, knee) },
      upper: { top, bottom: (top + hip) / 2 },
    }
  }

  function spawn(lm, t, aspect) {
    if (!isVisible(lm[11]) || !isVisible(lm[12])) return []
    const b = bands(lm)
    const base = { r: TARGET_RADIUS, bornAt: t, aspect, ttl: ttlNow(), order: null }

    if (mode === 'combo') {
      // 3 de 4 posições (cada lado, alto e baixo), em ordem embaralhada
      const slots = [
        ['left', b.upper],
        ['left', b.low],
        ['right', b.upper],
        ['right', b.low],
      ]
      for (let i = slots.length - 1; i > 0; i--) {
        const j = Math.floor(random() * (i + 1))
        ;[slots[i], slots[j]] = [slots[j], slots[i]]
      }
      return slots.slice(0, 3).map(([side, band], i) => ({
        ...base,
        ...place(lm, onlyHand || side, band),
        id: ++counter,
        side,
        hand: onlyHand,
        order: i + 1,
        ttl: COMBO_TIMEOUT,
      }))
    }

    const side = nextHand()
    const band = mode === 'baixo' ? b.low : b.high
    const hand = mode === 'cruzado' || onlyHand ? side : null
    return [{ ...base, ...place(lm, side, band), id: ++counter, side, hand }]
  }

  function touching(lm, target, aspect, landmarks) {
    for (const i of landmarks) {
      const p = lm[i]
      if (!isVisible(p)) continue
      if (Math.hypot((p.x - target.x) * aspect, p.y - target.y) < target.r) return i
    }
    return null
  }

  function update(lm, t, aspect = 4 / 3) {
    const result = { targets, hit: null, miss: null, wrong: null, streak }
    if (!lm) return result

    if (!targets.length) {
      if (t - lastEventAt < RESPAWN_MS) return result
      targets = spawn(lm, t, aspect)
      lastHitAt = t
      result.targets = targets
      return result
    }

    // No combo só vale o próximo da ordem; nos outros, o único alvo da tela
    const target = targets[0]
    const allowed = target.hand ? HAND_LANDMARKS[target.hand] : HAND_LANDMARKS.both
    const i = touching(lm, target, aspect, allowed)
    if (i != null) {
      streak += 1
      result.hit = {
        ...target,
        reaction: Math.round(t - (target.order > 1 ? lastHitAt : target.bornAt)),
        at: t,
        hand: HAND_OF_LANDMARK[i],
        streak,
      }
      lastHitAt = t
      targets = targets.slice(1)
      if (!targets.length) lastEventAt = t
      result.targets = targets
      result.streak = streak
      return result
    }

    if (target.hand && !target.wrongAt && touching(lm, target, aspect, HAND_LANDMARKS[offHand(target.hand)]) != null) {
      target.wrongAt = t
      result.wrong = { ...target, at: t }
    }

    if (t - target.bornAt > target.ttl) {
      result.miss = { ...target, at: t, left: targets.length }
      targets = []
      streak = 0
      lastEventAt = t
    }

    result.targets = targets
    result.streak = streak
    return result
  }

  return { update }
}

/* ==========================================================
   RESUMO DA SESSÃO
   ========================================================== */

function avg(values) {
  const v = values.filter((x) => x != null)
  return v.length ? Math.round(v.reduce((a, b) => a + b, 0) / v.length) : null
}

function pctIdeal(shots, pick, evaluate) {
  if (!shots.length) return 0
  const ideal = shots.filter((s) => pick(s) != null && evaluate(pick(s)).status === 'ideal').length
  return Math.round((ideal / shots.length) * 100)
}

/** Arremesso com mecânica limpa: cotovelo no set point e arco de soltura ideais */
export function isCleanShot(shot) {
  return (
    shot.elbowAngle != null &&
    evaluateElbowAngle(shot.elbowAngle).status === 'ideal' &&
    shot.releaseAngle != null &&
    evaluateReleaseAngle(shot.releaseAngle).status === 'ideal'
  )
}

export function summarizeSession(
  drill,
  { shots = [], hits = [], misses = 0, wrongHand = 0, durationMs = 0, handlesMode = 'livre' }
) {
  if (drill.mode === 'targets') {
    const reactions = hits.map((h) => h.reaction)
    const total = hits.length + misses
    const ofHand = (hand) => hits.filter((h) => h.hand === hand)
    return {
      mode: 'targets',
      handlesMode,
      totalReps: hits.length,
      misses,
      wrongHand,
      avgReaction: avg(reactions),
      bestReaction: reactions.length ? Math.min(...reactions) : null,
      bestStreak: hits.reduce((m, h) => Math.max(m, h.streak || 0), 0),
      leftHits: ofHand('left').length,
      rightHits: ofHand('right').length,
      leftAvgReaction: avg(ofHand('left').map((h) => h.reaction)),
      rightAvgReaction: avg(ofHand('right').map((h) => h.reaction)),
      durationMs,
      consistencyScore: total ? Math.round((hits.length / total) * 100) : 0,
    }
  }

  const ideal = shots.filter((s) => s.elbowAngle != null && evaluateElbowAngle(s.elbowAngle).status === 'ideal').length
  // Basta marcar um arremesso para a série valer: os não marcados contam como erro
  const marked = shots.some((s) => s.made != null)
  const jumps = shots.map((s) => s.jump).filter((j) => j != null)
  // arremessos com mecânica limpa seguidos, a partir do primeiro
  const firstBad = shots.findIndex((s) => !isCleanShot(s))
  const perfect = shots.filter((s) => !shotCue(drill.id, s).key).length
  return {
    mode: 'shooting',
    totalReps: shots.length,
    idealReps: ideal,
    consistencyScore: shots.length ? Math.round((ideal / shots.length) * 100) : 0,
    makes: shots.filter((s) => s.made).length,
    attempts: marked ? shots.length : 0,
    avgReleaseTime: avg(shots.map((s) => s.releaseTime)),
    avgLegAngle: avg(shots.map((s) => s.legAngle)),
    avgReleaseAngle: avg(shots.map((s) => s.releaseAngle)),
    avgElbowAngle: avg(shots.map((s) => s.elbowAngle)),
    maxJump: jumps.length ? Math.max(...jumps) : null,
    avgJump: avg(jumps),
    releaseIdealPct: pctIdeal(shots, (s) => s.releaseAngle, evaluateReleaseAngle),
    legIdealPct: pctIdeal(shots, (s) => s.legAngle, evaluateLegAngle),
    cleanStreak: firstBad === -1 ? shots.length : firstBad,
    durationMs,
    // Análise por treino: arremessos sem nenhuma correção, repetição do movimento,
    // follow-through, topo do salto, joelho da bandeja e a correção mais frequente
    perfectShots: perfect,
    perfectPct: shots.length ? Math.round((perfect / shots.length) * 100) : 0,
    repeatScore: repeatScore(shots),
    avgFollowThrough: avg(shots.map((s) => s.followThrough)),
    followIdealPct: pctIdeal(shots, (s) => s.followThrough, evaluateFollowThrough),
    peakIdealPct: shots.some((s) => s.peakTiming != null)
      ? pctIdeal(shots.filter((s) => s.peakTiming != null), (s) => s.peakTiming, evaluatePeakTiming)
      : null,
    avgKneeDrive: avg(shots.map((s) => s.kneeDrive)),
    kneeIdealPct: shots.some((s) => s.kneeDrive != null)
      ? pctIdeal(shots.filter((s) => s.kneeDrive != null), (s) => s.kneeDrive, evaluateKneeDrive)
      : null,
    mainCorrection: mainCorrection(drill.id, shots),
  }
}

/**
 * Sintetizador simples de áudio via Web Audio API para feedback sonoro em quadra
 */
let audioCtx = null

function getAudioContext() {
  if (typeof window === 'undefined') return null
  if (!audioCtx) {
    const AudioContext = window.AudioContext || window.webkitAudioContext
    if (AudioContext) audioCtx = new AudioContext()
  }
  if (audioCtx && audioCtx.state === 'suspended') {
    audioCtx.resume()
  }
  return audioCtx
}

function playTone(type, steps, volume, duration) {
  try {
    const ctx = getAudioContext()
    if (!ctx) return
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()

    osc.type = type
    const now = ctx.currentTime
    steps.forEach(([freq, at]) => osc.frequency.setValueAtTime(freq, now + at))

    gain.gain.setValueAtTime(volume, now)
    gain.gain.exponentialRampToValueAtTime(0.001, now + duration)

    osc.connect(gain)
    gain.connect(ctx.destination)

    osc.start(now)
    osc.stop(now + duration)
  } catch (err) {
    console.warn('[playTone]', err)
  }
}

export function playSuccessBeep() {
  playTone('sine', [[587.33, 0], [880, 0.09]], 0.2, 0.3) // D5 -> A5
}

export function playWarningBeep() {
  playTone('triangle', [[329.63, 0], [261.63, 0.12]], 0.15, 0.25) // E4 -> C4
}

export function playCountdownBeep(final = false) {
  playTone('square', [[final ? 1046.5 : 523.25, 0]], 0.08, final ? 0.35 : 0.15) // C6 / C5
}

/** Destrava o áudio no gesto do usuário (iOS exige) */
export function unlockAudio() {
  getAudioContext()
}

/* ==========================================================
   ZONAS DE ARREMESSO (linha estilo box score: 3PT 7-10)
   ========================================================== */

export const SHOT_ZONES = [
  { id: '3PT', label: '3 pontos' },
  { id: '2PT', label: '2 pontos' },
  { id: 'LL', label: 'Lance livre' },
]

/** "7-10" */
export function formatShotLine(makes, attempts) {
  return `${makes}-${attempts}`
}

export function shotPct(makes, attempts) {
  return attempts ? Math.round((makes / attempts) * 100) : 0
}

/* ==========================================================
   RESUMO POR TREINO (cartões do resultado e do histórico)
   ========================================================== */

const TILE_LABEL = {
  elbow: 'Cotovelo (set point)',
  arc: 'Ângulo de soltura',
  legs: 'Ângulo das pernas',
  release: 'Tempo de soltura',
  follow: 'Follow-through',
  knee: 'Joelho da frente',
  jump: 'Salto médio',
  balance: 'Equilíbrio',
  peak: 'Soltura no topo',
}

/** Média de cada medida no resumo da sessão (mesmos nomes gravados no Firestore) */
const SUMMARY_AVG = {
  elbow: (s) => s.avgElbowAngle,
  arc: (s) => s.avgReleaseAngle,
  legs: (s) => s.avgLegAngle,
  release: (s) => s.avgReleaseTime,
  follow: (s) => s.avgFollowThrough,
  knee: (s) => s.avgKneeDrive,
  jump: (s) => s.avgJump,
  balance: (s) => s.avgJump,
}

/** Cartão de uma medida do treino: { label, value, unit, ev } */
export function summaryTile(key, s) {
  if (key === 'peak') {
    const pct = s.peakIdealPct
    return {
      label: TILE_LABEL.peak,
      value: pct ?? '--',
      unit: '%',
      ev: pct == null ? null : { label: 'dos arremessos', color: pct >= 60 ? GREEN : pct >= 30 ? AMBER : RED },
    }
  }
  const m = SHOT_MEASURES[key]
  const v = SUMMARY_AVG[key](s)
  return {
    label: TILE_LABEL[key],
    value: v == null ? '--' : m.unit === 's' ? (v / 1000).toFixed(2) : v,
    unit: m.unit,
    ev: v == null ? null : m.evaluate(v),
  }
}

/** Nota da repetição do movimento */
export function evaluateRepeat(score) {
  if (score == null) return { status: 'unknown', label: '--', color: GRAY }
  if (score >= 80) return { status: 'ideal', label: 'Movimento repetido', color: GREEN }
  if (score >= 55) return { status: 'ok', label: 'Varia um pouco', color: AMBER }
  return { status: 'varies', label: 'Cada bola de um jeito', color: RED }
}
