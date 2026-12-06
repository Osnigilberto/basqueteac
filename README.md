# BasqueteAC — App da Associação Antônio Carlos Farmers

Monorepo com o site, o app web e (em breve) o app Android, todos no projeto Firebase `basqueteac`.

| Pasta | O que é |
|---|---|
| `web/` | Next.js 16: site público (`/`, `/sobre`, `/turmas`, `/apoie`, `/inscricao`) e o app logado em `/app/...` |
| `android/` | App Android (Kotlin + Compose) — Fase 3 |
| `shared/catalog/` | Catálogos em JSON usados pelo web e pelo Android (categorias, drills, desafios) |
| `brand/` | Logos, uniforme, impressos e artes originais da Farmers |
| `firestore.rules`, `firebase.json` | Regras de segurança e emuladores do Firebase |

## Rodar o web

```powershell
cd web
npm.cmd install
npm.cmd run dev
```

Abra http://localhost:3000. O app logado fica em http://localhost:3000/app.

## Vercel

O projeto da Vercel deve usar **Root Directory = `web`**, com a opção
"Include files outside the root directory" ligada (o web lê `shared/`).

## Seed da associação

Cria a org `farmers`, todas as categorias (Sub-22 e Adulto ligadas) e o primeiro admin:

```powershell
cd web
$env:GOOGLE_APPLICATION_CREDENTIALS = "C:\caminho\fora\do\repo\chave.json"
npm.cmd run seed -- --admin-email voce@exemplo.com
```

O admin precisa ter entrado no app com Google pelo menos uma vez antes.
