'use client'

// Configurações → "Avisos": ativa o push deste navegador (treino amanhã, resultado do jogo,
// novo desafio da turma). Some quando o navegador não suporta ou falta a chave VAPID.

import { useState, useSyncExternalStore } from 'react'
import { Bell, BellRing } from 'lucide-react'
import { ativarAvisos, avisosAtivos, pushNoNavegador } from '@/lib/notificacoes'

const nada = () => () => {}

export default function AvisosNavegador({ className, labelClassName }) {
  const suporta = useSyncExternalStore(nada, pushNoNavegador, () => false)
  const ativoInicial = useSyncExternalStore(nada, avisosAtivos, () => false)
  const [ativo, setAtivo] = useState(false)
  const [msg, setMsg] = useState('')
  const [ocupado, setOcupado] = useState(false)
  if (!suporta) return null
  const ligado = ativo || ativoInicial
  return (
    <>
      <span className={labelClassName}>Avisos</span>
      <button
        type="button"
        className={className}
        disabled={ligado || ocupado}
        onClick={async () => {
          setOcupado(true)
          const erro = await ativarAvisos()
          setOcupado(false)
          setMsg(erro || '')
          setAtivo(!erro)
        }}
      >
        {ligado ? <BellRing size={16} /> : <Bell size={16} />}
        {ligado ? 'Avisos ativos neste navegador' : ocupado ? 'Ativando…' : 'Receber avisos neste navegador'}
      </button>
      <span style={{ fontSize: 12, opacity: 0.7 }}>{msg || 'Treino de amanhã, resultado do jogo e novo desafio da turma.'}</span>
    </>
  )
}
