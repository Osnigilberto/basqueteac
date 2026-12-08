'use client'

// Gravações que ainda não chegaram ao servidor (ginásio sem internet).
// O Firestore guarda no aparelho (cache persistente em lib/firebase.js) e envia quando a
// conexão volta, mas a Promise só resolve depois disso. `acompanhar` devolve na hora, conta a
// pendência para a faixa "Sincronizando" e avisa se o servidor recusar.
// Espelho de android/.../data/Sincronizacao.kt.

import { useSyncExternalStore } from 'react'

let pendentes = 0
const ouvintes = new Set()
const avisar = () => ouvintes.forEach((f) => f())

export function acompanhar(promessa) {
  pendentes++
  avisar()
  promessa
    .catch((e) => {
      console.error('[sincronizar]', e)
      if (typeof window !== 'undefined') alert('Uma alteração não foi salva. Confira se você tem permissão e tente de novo.')
    })
    .finally(() => {
      pendentes = Math.max(0, pendentes - 1)
      avisar()
    })
  return Promise.resolve()
}

const assinar = (f) => {
  ouvintes.add(f)
  return () => ouvintes.delete(f)
}

export const useSincronizando = () =>
  useSyncExternalStore(
    assinar,
    () => pendentes,
    () => 0,
  )
