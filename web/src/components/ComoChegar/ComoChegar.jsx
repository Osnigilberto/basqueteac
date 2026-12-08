'use client'

// Mapa pequeno do local de um jogo ou torneio, com botões que abrem a rota
// no Google Maps ou no Waze. Sem chave de API: usa os links públicos.

import { MapPin, Navigation } from 'lucide-react'
import { enderecoCompleto } from '@/lib/local'
import styles from './ComoChegar.module.css'

// `endereco` (rua, número) é opcional; sem ele o mapa procura pelo nome do local.
// `ponto` ({ lat, lng }, marcado no mapa) é o mais exato e vale antes de tudo.
export default function ComoChegar({ local, endereco: rua, ponto, titulo = 'Como chegar' }) {
  const geo = ponto?.lat ? `${ponto.lat},${ponto.lng}` : ''
  const endereco = geo || enderecoCompleto(rua || local)
  if (!endereco) return null
  const q = encodeURIComponent(endereco)
  return (
    <section className={styles.card}>
      <div className={styles.topo}>
        <MapPin size={18} />
        <div>
          <strong>{titulo}</strong>
          <small>{[local, rua].filter(Boolean).join(' · ')}</small>
        </div>
      </div>
      <iframe
        className={styles.mapa}
        title={`Mapa: ${local}`}
        src={`https://maps.google.com/maps?q=${q}&z=15&hl=pt-BR&output=embed`}
        loading="lazy"
        referrerPolicy="no-referrer-when-downgrade"
      />
      <div className={styles.botoes}>
        <a className={styles.principal} href={`https://www.google.com/maps/dir/?api=1&destination=${q}`} target="_blank" rel="noopener noreferrer">
          <Navigation size={16} /> Abrir rota no Google Maps
        </a>
        <a className={styles.secundario} href={geo ? `https://waze.com/ul?ll=${q}&navigate=yes` : `https://waze.com/ul?q=${q}&navigate=yes`} target="_blank" rel="noopener noreferrer">
          Waze
        </a>
      </div>
    </section>
  )
}
