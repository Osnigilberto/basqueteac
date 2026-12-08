# Plano: migrar as coleções antigas para `organizations/farmers`

Sem pressa. O app funciona como está; isto prepara a associação para ter mais de um clube
(multi-associação) e para regras mais fechadas. Nada aqui foi executado ainda.

## O que existe hoje (dez/2026)

| Coleção antiga | Quem usa | Leitura | Problema |
|---|---|---|---|
| `users/{uid}` | perfil (apelido, foto, número, posição) | pública | perfil de menor visível sem login |
| `games/{id}` + `games/{id}/stats/{uid}` | jogos, súmula, rankings, cartão | pública | qualquer logado edita qualquer jogo |
| `training_sessions/{id}` | treinos com IA e treino guiado | pública | sem vínculo com a associação |
| `challenge_results/{id}` | recordes dos desafios | pública | idem |
| `stats` (collection group) | Estatísticas e Confronto direto | pública | lê todos os jogos de todo mundo |

Uso no código: ~25 pontos no site (`web/src`) e ~24 no app (`android/.../data`), concentrados em
`gameStats.js`/`GroupRepository.kt`, `trainingStore.js`/`Treino.kt`, `GameRepository.kt` e na página do jogo.

## Para onde vai

```
organizations/farmers/
  perfis/{uid}                 ← users/{uid} (só membros; leitura para membros, pública só com autorização)
  jogos/{id}                   ← games/{id}   (escrita: quem criou + comissão)
  jogos/{id}/stats/{uid}       ← games/{id}/stats/{uid}
  treinos/{id}                 ← training_sessions/{id}
  desafios/{id}                ← challenge_results/{id}
```

Página pública do jogo (link no WhatsApp) e cartão do Instagram passam a ler pelo servidor
(rota com Admin SDK), mostrando só apelido e número — sem depender de leitura pública.

## Fases

1. **Gravar nos dois lugares** (1 versão do app). Toda gravação nova vai para a coleção antiga e
   para a nova. Leituras continuam nas antigas. Publicar as regras novas antes.
2. **Copiar o histórico**. Script `web/scripts/migrar-colecoes.mjs` (Admin SDK, idempotente:
   pula o que já existe, grava `migradoEm`). Rodar primeiro com `--simular` e conferir as contagens.
3. **Trocar as leituras** para as coleções novas (site e app juntos). Manter a versão anterior
   funcionando: o app antigo ainda grava nas duas por causa da fase 1.
4. **Fechar as antigas**: quando o aviso de atualização mostrar que quase ninguém usa versão < da fase 3,
   regras das antigas viram só leitura; depois de 2 meses, exportar backup e apagar.

## Cuidados

- Fazer backup (`gcloud firestore export`) antes das fases 2 e 4.
- Rodar `testes/regras` a cada mudança de regra.
- Jogos de quem não é membro (amigos no racha) continuam valendo: o jogo guarda o nome/apelido
  no próprio documento para não depender do perfil.
- Índices novos: `jogos` por `status`+`date`; `treinos` e `desafios` por `uid`+`createdAt`.
