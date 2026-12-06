Monorepo: `web/` (Next.js — leia `web/AGENTS.md` antes de mexer), `android/`, `shared/catalog/` (JSON lido pelos dois apps), `firestore.rules`.

- Windows/PowerShell: use `npm.cmd` (a política de execução bloqueia `npm.ps1`).
- Dados da associação ficam em `organizations/{orgId}/...` (org atual: `farmers`). Coleções antigas (`users`, `games`, ...) continuam em uso pelo app em `/app`.
- `firestore.rules` inclui as regras legadas do Console (bloco LEGADO). Ao mexer nelas no Console, copie para cá antes de publicar o arquivo.
- Membros: `roles` é uma lista (admin, tecnico, responsavel, atleta) e `status` é ativo/pendente.
