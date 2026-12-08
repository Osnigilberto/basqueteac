'use client'

// Cliente das rotas do servidor (app/api): avisos push e encerrar jogo.
// No navegador, os avisos usam Web Push do FCM e precisam da chave VAPID do Firebase
// (Console → Configurações do projeto → Cloud Messaging → Certificados push da Web)
// em NEXT_PUBLIC_FIREBASE_VAPID_KEY. Sem ela o botão some. No Android é automático.

import { getApp } from 'firebase/app'
import { auth } from './firebase'

const VAPID = process.env.NEXT_PUBLIC_FIREBASE_VAPID_KEY || ''
const CHAVE = 'farmers-push-token'

export async function chamarServidor(caminho, { method = 'POST', body } = {}) {
  const u = auth.currentUser
  if (!u) throw new Error('sem login')
  const r = await fetch(caminho, {
    method,
    headers: { 'content-type': 'application/json', authorization: `Bearer ${await u.getIdToken()}` },
    body: body ? JSON.stringify(body) : undefined,
  })
  const j = await r.json().catch(() => ({}))
  if (!r.ok) throw new Error(j.erro || `erro ${r.status}`)
  return j
}

/** Encerra pelo servidor (avisa os jogadores). Devolve false se não deu (ex.: sem internet). */
export const finalizarJogoNoServidor = (id) => chamarServidor(`/api/jogos/${id}/finalizar`).then(() => true, () => false)

/** "Novo desafio da turma" para a turma toda (e responsáveis). Devolve quantos aparelhos receberam. */
/** Depois de criar/editar treino, jogo ou torneio: o servidor avisa se for novo ou remarcado. Nunca trava a tela. */
export const avisarEvento = (tipo, id) => { if (id) chamarServidor('/api/notificacoes/evento', { body: { tipo, id } }).catch(() => {}) }

export const avisarDesafio = (categoryId, nome) => chamarServidor('/api/notificacoes/desafio', { body: { categoryId, nome } }).then((r) => r.enviados || 0)

export const pushNoNavegador = () =>
  Boolean(VAPID) && typeof window !== 'undefined' && 'Notification' in window && 'serviceWorker' in navigator && 'PushManager' in window

export const avisosAtivos = () => pushNoNavegador() && Notification.permission === 'granted' && Boolean(localStorage.getItem(CHAVE))

/** Pede permissão, registra o aparelho no servidor. Devolve uma mensagem de erro ou null. */
export async function ativarAvisos() {
  if (!pushNoNavegador()) return 'Este navegador não recebe avisos.'
  if ((await Notification.requestPermission()) !== 'granted') return 'Permissão negada. Libere as notificações do site nas configurações do navegador.'
  try {
    const { getMessaging, getToken } = await import('firebase/messaging')
    const reg = await navigator.serviceWorker.register('/sw.js')
    const token = await getToken(getMessaging(getApp()), { vapidKey: VAPID, serviceWorkerRegistration: reg })
    await chamarServidor('/api/notificacoes/dispositivo', { body: { token, plataforma: 'web' } })
    localStorage.setItem(CHAVE, token)
    return null
  } catch (e) {
    console.error('[avisos]', e)
    return 'Não foi possível ativar os avisos agora.'
  }
}

/** Ao sair da conta: este navegador deixa de receber os avisos da pessoa. */
export async function desativarAvisos() {
  const token = typeof window !== 'undefined' ? localStorage.getItem(CHAVE) : null
  if (!token) return
  localStorage.removeItem(CHAVE)
  await chamarServidor('/api/notificacoes/dispositivo', { method: 'DELETE', body: { token } }).catch(() => {})
}
