'use client'

// Escolher o local no mapa: busca com sugestões (enquanto digita) e um pin que dá para arrastar.
// Mapa aberto (OpenStreetMap + Leaflet) e busca do Photon (komoot): grátis, sem chave.
// Usado no site (Criar jogo / Novo torneio) e no app Android pela página /mapa/escolher.
// Devolve { lat, lng, endereco } em onEscolher.

import { useEffect, useRef, useState } from 'react'
import { Crosshair, Loader2, MapPin, Search, X } from 'lucide-react'
import 'leaflet/dist/leaflet.css'
import styles from './MapaPin.module.css'

const CENTRO = { lat: -27.5185, lng: -48.7660 } // Antônio Carlos - SC
const PHOTON = 'https://photon.komoot.io'

/** "Rua X, 100 · Bairro · Cidade - SC" a partir de um resultado do Photon. */
function rotulo(p) {
  const rua = [p.street, p.housenumber].filter(Boolean).join(', ')
  const nome = p.name && p.name !== p.street ? p.name : ''
  const uf = p.state === 'Santa Catarina' ? 'SC' : p.state
  const cidade = [p.city || p.town || p.village, uf].filter(Boolean).join(' - ')
  return [nome, rua || (nome ? '' : p.name), p.district, cidade].filter(Boolean).join(' · ')
}

export default function MapaPin({ inicial, onEscolher, onFechar, titulo = 'Marcar o local no mapa' }) {
  const caixa = useRef(null)
  const mapa = useRef(null)
  const pino = useRef(null)
  const [ponto, setPonto] = useState(inicial?.lat ? { lat: inicial.lat, lng: inicial.lng } : null)
  const [endereco, setEndereco] = useState(inicial?.endereco || '')
  const [busca, setBusca] = useState('')
  const [sugestoes, setSugestoes] = useState([])
  const [buscando, setBuscando] = useState(false)
  const [aviso, setAviso] = useState('')

  // Endereço do ponto (quando o pin é arrastado ou o mapa é tocado).
  const pedido = useRef(0)
  async function enderecoDe(lat, lng) {
    const n = ++pedido.current
    try {
      const r = await fetch(`${PHOTON}/reverse?lat=${lat}&lon=${lng}`)
      const f = (await r.json()).features?.[0]
      if (n === pedido.current && f) setEndereco(rotulo(f.properties))
    } catch { /* sem internet: fica só o ponto */ }
  }

  function moverPara(lat, lng, zoom) {
    setPonto({ lat, lng })
    const L = mapa.current?._L
    if (!L) return
    if (pino.current) pino.current.setLatLng([lat, lng])
    else pino.current = criarPino(L, lat, lng)
    mapa.current.setView([lat, lng], zoom ?? Math.max(mapa.current.getZoom(), 16))
  }

  function criarPino(L, lat, lng) {
    const icone = L.divIcon({ className: styles.pinoIcone, html: '<span></span>', iconSize: [30, 42], iconAnchor: [15, 42] })
    const m = L.marker([lat, lng], { draggable: true, icon: icone, autoPan: true }).addTo(mapa.current)
    m.on('dragend', () => {
      const { lat: a, lng: b } = m.getLatLng()
      setPonto({ lat: a, lng: b })
      enderecoDe(a, b)
    })
    return m
  }

  useEffect(() => {
    let vivo = true
    let observador = null
    import('leaflet').then((mod) => {
      const L = mod.default || mod
      if (!vivo || !caixa.current || mapa.current) return
      const c = inicial?.lat ? [inicial.lat, inicial.lng] : [CENTRO.lat, CENTRO.lng]
      const m = L.map(caixa.current, { zoomControl: true, attributionControl: true }).setView(c, inicial?.lat ? 17 : 14)
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap',
      }).addTo(m)
      m._L = L
      mapa.current = m
      if (inicial?.lat) pino.current = criarPino(L, inicial.lat, inicial.lng)
      m.on('click', (e) => {
        moverPara(e.latlng.lat, e.latlng.lng, m.getZoom())
        enderecoDe(e.latlng.lat, e.latlng.lng)
      })
      // a caixa muda de tamanho (lista de sugestões, teclado, janela): o mapa redesenha
      observador = new ResizeObserver(() => m.invalidateSize())
      observador.observe(caixa.current)
    })
    return () => {
      vivo = false
      observador?.disconnect()
      mapa.current?.remove()
      mapa.current = null
      pino.current = null
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Sugestões enquanto digita (perto de Antônio Carlos primeiro).
  useEffect(() => {
    const q = busca.trim()
    if (q.length < 3) return
    const t = setTimeout(async () => {
      setBuscando(true)
      try {
        const r = await fetch(`${PHOTON}/api/?q=${encodeURIComponent(q)}&limit=6&lat=${CENTRO.lat}&lon=${CENTRO.lng}&location_bias_scale=0.5`)
        const fs = (await r.json()).features || []
        setSugestoes(fs.filter((f) => f.properties.countrycode === 'BR' || !f.properties.countrycode).map((f) => ({
          id: `${f.properties.osm_type}${f.properties.osm_id}`,
          texto: rotulo(f.properties),
          lat: f.geometry.coordinates[1],
          lng: f.geometry.coordinates[0],
        })))
      } catch {
        setSugestoes([])
      } finally {
        setBuscando(false)
      }
    }, 350)
    return () => clearTimeout(t)
  }, [busca])

  function aqui() {
    if (!navigator.geolocation) return setAviso('Este aparelho não informa a localização.')
    setAviso('Procurando você…')
    navigator.geolocation.getCurrentPosition(
      (p) => { setAviso(''); moverPara(p.coords.latitude, p.coords.longitude, 18); enderecoDe(p.coords.latitude, p.coords.longitude) },
      () => setAviso('Não deu para pegar a localização. Permita o acesso ou marque no mapa.'),
      { enableHighAccuracy: true, timeout: 15000 },
    )
  }

  return (
    <div className={styles.tela}>
      <div className={styles.topo}>
        <strong>{titulo}</strong>
        {onFechar && <button type="button" className={styles.fechar} onClick={onFechar} aria-label="Fechar"><X size={20} /></button>}
      </div>
      <div className={styles.busca}>
        <Search size={16} />
        <input
          value={busca}
          onChange={(e) => { setBusca(e.target.value); if (e.target.value.trim().length < 3) setSugestoes([]) }}
          placeholder="Buscar endereço ou lugar"
          autoComplete="off"
          enterKeyHint="search"
        />
        {buscando && <Loader2 size={16} className={styles.girando} />}
      </div>
      {sugestoes.length > 0 && (
        <ul className={styles.sugestoes}>
          {sugestoes.map((s) => (
            <li key={s.id}>
              <button type="button" onClick={() => { moverPara(s.lat, s.lng, 17); setEndereco(s.texto); setSugestoes([]); setBusca('') }}>
                <MapPin size={14} /> {s.texto}
              </button>
            </li>
          ))}
        </ul>
      )}
      <div className={styles.mapaCaixa}>
        <div ref={caixa} className={styles.mapa} />
        <button type="button" className={styles.aqui} onClick={aqui}><Crosshair size={16} /> Estou aqui</button>
      </div>
      <div className={styles.rodape}>
        <small>{aviso || (ponto ? endereco || 'Ponto marcado' : 'Busque o endereço ou toque no mapa para pôr o pin. Arraste o pin para ajustar.')}</small>
        <button type="button" className={styles.usar} disabled={!ponto} onClick={() => onEscolher({ lat: ponto.lat, lng: ponto.lng, endereco })}>
          Usar este local
        </button>
      </div>
    </div>
  )
}
