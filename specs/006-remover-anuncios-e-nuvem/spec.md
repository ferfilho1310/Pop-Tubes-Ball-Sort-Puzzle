# 006 · Remover anúncios (compra única) e salvamento no Play Games

## Histórias
- **US1** Como jogador, quero pagar uma vez para não ver anúncios entre fases. Os premiados continuam (são opcionais).
- **US2** Como jogador, quero que meu progresso volte ao trocar de celular ou reinstalar.

## Decisões
- Produto **`remove_ads`**, tipo produto no app (não consumível), Google Play Billing 9.2.1.
  - Conexão com reconexão automática; compras pendentes habilitadas; `acknowledge` obrigatório (sem ele a Play
    reembolsa em 3 dias).
  - Entitlement copiado em `ProgressStore.adsRemoved` (offline), mas a verdade é a Play: `queryPurchasesAsync`
    ao abrir e em `onResume`; se a compra sumir (reembolso), os anúncios voltam.
  - `GameController.shouldShowInterstitial()` devolve false com `adsRemoved`; o intersticial nem é pré-carregado.
  - Eventos: `remove_ads_click`, `remove_ads_purchased`, `remove_ads_cancel` (o Firebase também registra
    `in_app_purchase` sozinho).
- Play Games Services v2 22.1.0, **Jogos salvos** (Snapshots) com um arquivo `progress`.
  - Login automático ao abrir (v2); botão "Entrar no Play Games" se o jogador não estiver logado.
  - `SaveData` (Kotlin puro, testado): `v=1;level=…;colorBlind=…;haptics=…;music=…`.
  - Mesclagem: vence a maior fase (o progresso nunca volta); empate = aparelho.
  - Conflitos entre aparelhos: `RESOLUTION_POLICY_HIGHEST_PROGRESS` com `progressValue = fase`.
  - Grava ao vencer cada fase. Desligado enquanto `playGamesProjectId` estiver vazio em `app/build.gradle.kts`.

## Configuração na Play Console (usuário)
1. **Perfil de pagamentos** ativo (Configurações → Perfil de pagamentos).
2. **Monetizar → Produtos → Produtos no app → Criar**: ID `remove_ads`, nome "Remover anúncios", preço
   (sugestão R$ 9,90 / US$ 2,99), **Ativar**. Só funciona em versão instalada pela Play (teste interno serve).
3. **Testadores de licença** (Configurações → Teste de licença): adicionar o seu e-mail para comprar sem cobrança.
4. **Play Games Services → Configuração**: criar o projeto do jogo, credencial Android com o pacote e o SHA-1 da
   **chave de assinatura do app** (Integridade do app) e da chave de upload/debug, ativar **Jogos salvos**,
   publicar a configuração e copiar o **ID do projeto** para `playGamesProjectId`.
5. **Classificação de conteúdo**: refazer o questionário respondendo **Sim** em compras digitais.
6. **Segurança dos dados**: acrescentar "Compras no app → Histórico de compras" (coletado para análise), por causa
   do evento automático do Firebase.

## Critérios de aceite
- [x] `SaveDataTest` e testes do controlador (sem intersticial com compra; restauração da nuvem) passam.
- [ ] Compra de teste com testador de licença libera "Sem anúncios" e sobrevive a reinstalar.
- [ ] Reinstalar com login no Play Games volta para a fase salva.
