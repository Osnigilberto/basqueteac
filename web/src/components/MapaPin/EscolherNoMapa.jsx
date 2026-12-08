'use client'

// Botão "Marcar no mapa" + janela com o MapaPin. valor = { lat, lng, endereco } ou null.

import { useState } from 'react'
import { MapPin, X } from 'lucide-react'
import MapaPin from './MapaPin'
import styles from './MapaPin.module.css'

export default function EscolherNoMapa({ valor, onMudar, classeBotao }) {
  const [aberto, setAberto] = useState(false)
  return (
    <>
      {valor?.lat ? (
        <div className={styles.escolhido}>
          <MapPin size={16} />
          <span>{valor.endereco || 'Local marcado no mapa'}</span>
          <button type="button" onClick={() => setAberto(true)}>Mudar</button>
          <button type="button" onClick={() => onMudar(null)} aria-label="Tirar o local do mapa"><X size={16} /></button>
        </div>
      ) : (
        <button type="button" className={classeBotao || styles.marcar} onClick={() => setAberto(true)}>
          <MapPin size={16} /> Marcar no mapa
        </button>
      )}
      {aberto && (
        <div className={styles.fundo} onClick={() => setAberto(false)}>
          <div className={styles.janela} onClick={(e) => e.stopPropagation()}>
            <MapaPin inicial={valor} onFechar={() => setAberto(false)} onEscolher={(r) => { onMudar(r); setAberto(false) }} />
          </div>
        </div>
      )}
    </>
  )
}
