// Leituras públicas da associação feitas no servidor (páginas do site).
// Usa o Firestore "lite" (sem tempo real nem Auth), que é leve e roda no servidor.

import { initializeApp, getApps } from 'firebase/app'
import { getFirestore, collection, getDocs, query, where } from 'firebase/firestore/lite'
import { ORG_ID, defaultActiveCategories } from './categories'

const APP_NAME = 'server-lite'

function db() {
  const existing = getApps().find((a) => a.name === APP_NAME)
  const app =
    existing ||
    initializeApp(
      {
        apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY,
        authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN,
        projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID,
        appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID,
      },
      APP_NAME
    )
  return getFirestore(app)
}

// Categorias ativas da org. Enquanto a org não foi criada (seed) ou as regras
// novas não foram publicadas, cai no catálogo padrão (Sub-22 e Adulto).
export async function getActiveCategories(orgId = ORG_ID) {
  try {
    const snap = await getDocs(
      query(collection(db(), 'organizations', orgId, 'categories'), where('active', '==', true))
    )
    if (snap.empty) return defaultActiveCategories()
    return snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (a.order ?? 0) - (b.order ?? 0))
  } catch (error) {
    console.warn('[getActiveCategories] usando catálogo padrão:', error.code || error.message)
    return defaultActiveCategories()
  }
}
