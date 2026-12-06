# App Android — BasqueteAC

Kotlin + Jetpack Compose, mesmo projeto Firebase (`basqueteac`) e mesmas coleções do web.

## Abrir

No Android Studio: **File → Open** → `my-app/android`. O Gradle (9.8), o AGP (9.5.3) e
o Kotlin (2.4.20) são os mesmos do projeto turbo-express, então a sincronização usa o cache.

## Ligar ao Firebase (uma vez)

1. Console do Firebase → projeto **basqueteac** → Adicionar app → Android.
2. Pacote: `com.basqueteac.app`.
3. Impressão digital SHA-1 da chave de debug (necessária para o login com Google):
   no Android Studio, aba **Gradle** → `app` → `Tasks/android/signingReport`
   (ou `.\gradlew.bat signingReport`).
4. Baixe o `google-services.json` e coloque em `android/app/` (ele fica fora do git).

Sem o arquivo o app compila e abre com o aviso "Firebase ainda não configurado".

## O que já tem

- Tema igual ao web: claro com as cores da Farmers, escuro com o grafite/laranja do BasqueteAC (segue o sistema).
- Login com Google (Credential Manager) → Firebase Auth.
- Lê o papel do usuário em `organizations/farmers/members/{uid}` e as categorias ativas.
- Catálogo `shared/catalog` entra nos assets (`assets/catalog/categories.json`).

## Próximos passos (Fase 3)

Chamada, treinos, desafios e atletas por papel; câmera com CameraX + MediaPipe Tasks Vision.

## Conferir telas no emulador (só build de debug)

Sem conta Google no emulador, dá para abrir o app como um usuário, só com leitura dos dados públicos (jogos, stats, perfis, treinos):

```
adb shell am start -S -n com.basqueteac.app/.MainActivity --es demo_uid <uid> --es demo_roles admin,atleta
```

O build de release ignora esses parâmetros.
