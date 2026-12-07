// App Android para baixar pelo site (/baixar-app). O APK fica no Firebase Storage
// (apps/Farmers.apk, leitura pública em storage.rules), não no site, para não pesar o projeto.
//
// Versão nova do app:
//  1. suba versionCode e versionName em android/app/build.gradle.kts;
//  2. gere o APK assinado (./gradlew assembleRelease) e envie para apps/Farmers.apk;
//  3. atualize os números em web/public/app-android.json (o app lê esse arquivo e
//     avisa quem está com a versão antiga). Esta página lê o mesmo arquivo.

import info from '../../public/app-android.json'

export const APP_ANDROID = info

const BUCKET = process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET || 'basqueteac.firebasestorage.app'

/** Link direto do arquivo (o "?v=" evita o celular baixar a versão antiga do cache). */
export const linkApk = () =>
  `https://firebasestorage.googleapis.com/v0/b/${BUCKET}/o/${encodeURIComponent('apps/Farmers.apk')}?alt=media&v=${info.versao}`
