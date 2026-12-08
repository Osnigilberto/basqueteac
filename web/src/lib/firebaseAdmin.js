// Firebase Admin SDK — SÓ no servidor (Server Components e Server Functions).
// Nunca importar em arquivo 'use client'.
//
// Credenciais:
//   - local: GOOGLE_APPLICATION_CREDENTIALS = caminho da chave (fora do repo)
//   - Vercel: FIREBASE_SERVICE_ACCOUNT = conteúdo JSON da chave
import { applicationDefault, cert, getApps, initializeApp } from 'firebase-admin/app'
import { getFirestore } from 'firebase-admin/firestore'
import { getAuth } from 'firebase-admin/auth'
import { getMessaging } from 'firebase-admin/messaging'

const APP_NAME = 'admin'

function adminApp() {
  const existente = getApps().find((a) => a.name === APP_NAME)
  if (existente) return existente
  const json = process.env.FIREBASE_SERVICE_ACCOUNT
  const credential = json ? cert(JSON.parse(json)) : applicationDefault()
  return initializeApp({ credential, projectId: 'basqueteac' }, APP_NAME)
}

export function adminDb() {
  return getFirestore(adminApp())
}

export const adminAuth = () => getAuth(adminApp())
export const adminMessaging = () => getMessaging(adminApp())
