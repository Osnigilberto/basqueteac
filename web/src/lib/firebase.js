  // src/lib/firebase.js

  import { initializeApp, getApps, getApp } from 'firebase/app'
  import { getAuth, GoogleAuthProvider, setPersistence, browserLocalPersistence } from 'firebase/auth'
  import { getFirestore, initializeFirestore, persistentLocalCache, persistentMultipleTabManager } from 'firebase/firestore'
  import { getStorage } from 'firebase/storage'

  const firebaseConfig = {
    apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY,
    authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN,
    projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID,
    storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET,
    messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID,
    appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID,
  }

  const app = getApps().length ? getApp() : initializeApp(firebaseConfig)

  export const auth = getAuth(app)
  export const googleProvider = new GoogleAuthProvider()
  // Cache no aparelho (IndexedDB) para súmula/chamada funcionarem no ginásio sem sinal;
  // as gravações saem quando a conexão volta (ver lib/sincronizar.js). No servidor e no
  // recarregamento a quente (já inicializado) cai no getFirestore normal.
  function iniciarFirestore() {
    if (typeof window === 'undefined') return getFirestore(app)
    try {
      return initializeFirestore(app, { localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }) })
    } catch {
      return getFirestore(app)
    }
  }
  export const db = iniciarFirestore()
  export const storage = getStorage(app)

  // Mantém a sessão salva no dispositivo até a pessoa clicar em "Sair" —
  // sobrevive a fechar o navegador, reiniciar o celular, etc.
  setPersistence(auth, browserLocalPersistence).catch((error) => {
    console.error('[setPersistence]', error)
  })