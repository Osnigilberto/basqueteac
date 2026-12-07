'use client'

import { useSyncExternalStore } from 'react'
import { lerPrefsTreino, salvarPrefsTreino } from '@/lib/videosTreino'

// Preferências do treino lembradas no aparelho: mão dominante, gravar vídeo e modo do Handles.
// No servidor vale o padrão; no navegador, o que estiver salvo (sem erro de hidratação).

const PADRAO = { hand: 'right', gravar: true, modoHandles: 'livre' }
const ouvintes = new Set()
let atual = null

function ler() {
  if (!atual) atual = { ...PADRAO, ...lerPrefsTreino() }
  return atual
}

function assinar(fn) {
  ouvintes.add(fn)
  return () => ouvintes.delete(fn)
}

export function usePrefsTreino() {
  const prefs = useSyncExternalStore(assinar, ler, () => PADRAO)
  function mudar(parcial) {
    salvarPrefsTreino(parcial)
    atual = { ...ler(), ...parcial }
    ouvintes.forEach((fn) => fn())
  }
  return [prefs, mudar]
}
