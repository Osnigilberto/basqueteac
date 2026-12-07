'use client'

import { useSyncExternalStore } from 'react'
import { Play, Smartphone, Loader2 } from 'lucide-react'
import { SHOT_ZONES, HANDLES_MODE_LIST, handlesMode as findHandlesMode } from '@/lib/biomechanics'
import { podeGravar } from '@/lib/videosTreino'
import styles from './TrainingSetup.module.css'

const SETUP_TIPS = {
  user: 'Câmera frontal: apoie o celular de pé no chão ou numa garrafa, a uns 2 metros, virado para você.',
  environment: 'Câmera traseira: use um tripé ou apoio a 4–6 metros, de lado para o arremessador, com o corpo inteiro no quadro.',
}

function Segmented({ options, value, onChange }) {
  return (
    <div className={styles.segmented}>
      {options.map((o) => (
        <button
          key={String(o.value)}
          type="button"
          className={value === o.value ? styles.segActive : ''}
          onClick={() => onChange(o.value)}
        >
          {o.label}
        </button>
      ))}
    </div>
  )
}

/**
 * Configuração comum antes de começar: dica de posicionamento, mão, meta,
 * câmera, dica do Coach Carter e botão de início.
 * `showReps` e `showHand` controlam os seletores opcionais; o seletor de zona
 * aparece quando `onZoneChange` é passado (drill sem zona fixa).
 */
const semAssinatura = () => () => {}

export default function TrainingSetup({
  drill,
  cameraFacing,
  onCameraChange,
  dominantHand,
  onHandChange,
  handLabel = 'Mão de arremesso',
  showHand = true,
  targetReps,
  onRepsChange,
  showReps = true,
  zone,
  onZoneChange,
  aiReady,
  aiError = false,
  gravar,
  onGravarChange,
  handlesMode = null,
  onHandlesModeChange,
  onlyHandNote = null,
  startLabel = 'Começar',
  onStart,
}) {
  // No servidor não dá para saber se o navegador grava vídeo: decide só no aparelho
  const gravaVideo = useSyncExternalStore(semAssinatura, podeGravar, () => false)
  const modo = handlesMode ? findHandlesMode(handlesMode) : null
  return (
    <>
      {modo && onHandlesModeChange && (
        <div className={styles.field}>
          <span className={styles.fieldLabel}>Modo</span>
          <div className={styles.modeGrid}>
            {HANDLES_MODE_LIST.map((m) => (
              <button
                key={m.id}
                type="button"
                className={`${styles.modeCard} ${m.id === modo.id ? styles.modeCardActive : ''}`}
                onClick={() => onHandlesModeChange(m.id)}
                aria-pressed={m.id === modo.id}
              >
                <span className={styles.modeIcon}>{m.icon}</span>
                <strong>{m.title}</strong>
                <small>{m.focus}</small>
              </button>
            ))}
          </div>
        </div>
      )}

      {modo && (
        <div className={styles.howBox}>
          <strong>
            Como funciona · {modo.icon} {modo.title}
          </strong>
          <span>{modo.how}</span>
          {onlyHandNote && <em>{onlyHandNote}</em>}
          <span className={styles.howLegend}>
            <i style={{ background: '#FFC53D' }} /> qualquer mão
            <i style={{ background: '#3B82F6' }} /> E esquerda
            <i style={{ background: '#F4541B' }} /> D direita
          </span>
        </div>
      )}

      <div className={styles.setupTip}>
        <Smartphone size={18} />
        <span>{SETUP_TIPS[cameraFacing]}</span>
      </div>

      {showHand && (
        <div className={styles.field}>
          <span className={styles.fieldLabel}>{handLabel}</span>
          <Segmented
            value={dominantHand}
            onChange={onHandChange}
            options={[
              { value: 'right', label: 'Direita' },
              { value: 'left', label: 'Esquerda' },
            ]}
          />
        </div>
      )}

      {onZoneChange && (
        <div className={styles.field}>
          <span className={styles.fieldLabel}>De onde você vai arremessar?</span>
          <Segmented
            value={zone}
            onChange={onZoneChange}
            options={SHOT_ZONES.map((z) => ({ value: z.id, label: z.id === 'LL' ? 'Lance livre' : z.id }))}
          />
        </div>
      )}

      {showReps && (
        <div className={styles.field}>
          <span className={styles.fieldLabel}>{drill.mode === 'targets' ? 'Alvos' : 'Meta de arremessos'}</span>
          <Segmented
            value={targetReps}
            onChange={onRepsChange}
            options={[...drill.presetReps.map((r) => ({ value: r, label: r })), { value: 'free', label: 'Livre' }]}
          />
        </div>
      )}

      <div className={styles.field}>
        <span className={styles.fieldLabel}>Câmera</span>
        <Segmented
          value={cameraFacing}
          onChange={onCameraChange}
          options={[
            { value: 'user', label: 'Frontal' },
            { value: 'environment', label: 'Traseira' },
          ]}
        />
      </div>

      {onGravarChange && gravaVideo && (
        <div className={styles.field}>
          <span className={styles.fieldLabel}>Gravar vídeo do treino</span>
          <Segmented
            value={gravar}
            onChange={onGravarChange}
            options={[
              { value: true, label: 'Sim' },
              { value: false, label: 'Não' },
            ]}
          />
        </div>
      )}

      <div className={styles.coachTip}>
        <strong>Coach Carter</strong>
        {drill.targetTip}
      </div>

      {aiError && !aiReady && (
        <p className={styles.fieldLabel}>
          Não foi possível carregar a IA do treino. Confira a internet e recarregue a página.
        </p>
      )}
      <button type="button" className={styles.startBtn} onClick={onStart} disabled={!aiReady}>
        {aiReady ? (
          <>
            <Play size={20} fill="currentColor" /> {startLabel}
          </>
        ) : (
          <>
            {aiError ? 'IA indisponível' : <><Loader2 size={20} className={styles.spin} /> Carregando IA…</>}
          </>
        )}
      </button>
    </>
  )
}
