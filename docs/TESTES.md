# Testes do BraunCycle

Versão testada: `brauncycle-0.2-1.20.1` · Minecraft 1.20.1 · Forge 47.4.20 · GeckoLib 4.8.4

## 1. Testes automatizados (GameTests do Forge)

Execução:

```powershell
.\gradlew.bat runGameTestServer
```

O servidor de testes sobe um mundo plano, monta a plataforma `data/brauncycle/structures/test_platform.nbt` para cada teste, executa tudo e encerra. Código: [`BrauncycleGameTests.java`](../src/main/java/br/com/cbgmdias/brauncycle/gametest/BrauncycleGameTests.java).

| # | Teste | O que verifica | Resultado (27/11/2026) |
|---|---|---|---|
| 1 | `stationRecyclesMetalCanIntoIronNugget` | A estação aceita 1 lata, consome a lata e produz 1 pepita de ferro | ✅ Passou |
| 2 | `stationLightsUpOnlyWhileRecycling` | A estação acende (estado `lit`) durante a reciclagem e apaga quando a entrada esvazia | ✅ Passou |
| 3 | `stationKeepsInvalidItemUntouched` | Terra é recusada na entrada; mesmo forçada no slot, continua intacta após 120 ticks e nada é produzido | ✅ Passou |
| 4 | `stationOutputSlotIsTakeOnly` | Não é possível inserir itens na saída | ✅ Passou |
| 5 | `stationRecipeTableCoversAllWaste` | Os 8 resíduos produzem o material esperado | ✅ Passou |
| 6 | `stationIsCraftableFromWaste` | A grade garrafas + latas + bancada + pedregulho fabrica a Estação de Reciclagem | ✅ Passou |
| 7 | `trashPileDropsWaste` | Quebrar uma pilha solta de 3 a 5 itens, todos da tag `brauncycle:lixo` | ✅ Passou |
| 8 | `removingLastTrashPilePurifiesZone` | Com uma pilha restante a zona continua poluída; ao remover a última, a zona é purificada e o cervo corrompido vira purificado | ✅ Passou |
| 9 | `lastTrashPilesGlowUntilCollected` | Com até 3 pilhas restantes cada uma ganha um destaque brilhante (sem duplicar); ao recolher uma pilha, só o brilho dela some | ✅ Passou |
| 10 | `pollutionProgressSurvivesSaveAndLoad` | Centro, pilhas restantes, total gerado e estado purificado sobrevivem a salvar e carregar | ✅ Passou |

Saída do servidor: **`All 10 required tests passed :)`**. Log completo em [`evidencias/gametests_2026-11-27.log`](evidencias/gametests_2026-11-27.log).

### Testes adicionados na v0.3 (progressão RPG)

| # | Teste | O que verifica | Resultado (30/11/2026) |
|---|---|---|---|
| 11 | `ecoXpLevelsUpAndCapsAtMax` | Curva de Eco‑XP (50 × nível^1,5), 1 ponto de talento por nível e limite no nível 30 | ✅ Passou |
| 12 | `talentUnlockFollowsRules` | Nível mínimo, talento anterior obrigatório, custo de 1 ponto, "Em breve" bloqueado e salvar/carregar | ✅ Passou |
| 13 | `breakingZonePileGivesEcoXp` | Pilha de uma zona dá 5 Eco‑XP; pilha colocada à mão não dá | ✅ Passou |
| 15 | `takingRecycledOutputGivesEcoXp` | Retirar material da saída da estação dá 2 Eco‑XP por item, tanto no clique normal quanto no shift‑clique (bug encontrado no teste em jogo) | ✅ Passou |
| 14 | `talentEffectsHaveExpectedValues` | Engrenagem fina reduz o tempo da estação de 78 para 59 ticks; pilhas não podem ser empurradas por pistões | ✅ Passou |

Saída do servidor: **`All 15 required tests passed :)`**. Log em [`evidencias/gametests_v0.3_2026-11-30.log`](evidencias/gametests_v0.3_2026-11-30.log).

## 2. Teste de usabilidade

**Objetivo:** verificar se um jogador que não conhece o mod consegue completar o ciclo sem ajuda.

**Preparação:** mundo de sobrevivência sem cheats, mod da Release instalado. O avaliador só lê as tarefas; o aplicador observa sem dar dicas e anota tempo e dúvidas.

| Tarefa | Critério de sucesso |
|---|---|
| T1. Use `/brauncycle pollution locate` e chegue à zona poluída | Chegou à zona |
| T2. Explique o que a barra no topo da tela significa | Relaciona a porcentagem e as pilhas restantes à limpeza |
| T3. Recolha resíduos de pelo menos 5 pilhas | Tem resíduos no inventário |
| T4. Fabrique a Estação de Reciclagem | Achou a receita (livro de receitas ou README) e fabricou |
| T5. Recicle uma lata e retire o resultado | Pepita de ferro no inventário |
| T6. Limpe a zona inteira (as 3 últimas pilhas brilham através das paredes) | Mensagem "Zona limpa!" e cervos purificados |
| T7. Salve, saia e reabra o mundo no meio da limpeza | A porcentagem e as pilhas restantes continuam iguais |
| T8. Abra as conquistas (tecla L) e diga qual é o próximo objetivo | Encontra a aba BraunCycle e identifica a próxima conquista |

### Resultados

Avaliador: Felipe Gimenez · Data: 27/11/2026

O avaliador concluiu as **8 tarefas** sem ajuda. T1, T2, T3 e T6 foram feitas em sequência, da criação do mundo até a zona limpa, em **1 min 36 s**. Somando as demais, o roteiro completo levou cerca de **2 min 11 s**.

| Tarefa | Concluiu? | Tempo | Dúvidas e comentários |
|---|---|---|---|
| T1 | Sim | dentro de 1:36 | Achou a zona com o comando |
| T2 | Sim | dentro de 1:36 | Explicou a barra durante a limpeza |
| T3 | Sim | dentro de 1:36 | |
| T4 | Sim | +20 s | Fabricou a estação depois da limpeza |
| T5 | Sim | +5 s | 5 s para colocar o bloco e reciclar a lata |
| T6 | Sim | dentro de 1:36 | Zona limpa |
| T7 | Sim | +9 s | Progresso mantido após reabrir o mundo; também coberto pelo teste automatizado 10 |
| T8 | Sim | +1 s | A tela de conquistas já abre na aba BraunCycle |

Perguntas finais (nota de 1 a 5): não foram coletadas nesta sessão.

**Conclusão:** nenhuma tarefa travou o jogador e não houve pedido de ajuda. O fluxo comando → zona → coleta → estação foi entendido sem explicação, o que indica que os avisos na tela, a barra colorida e a receita no livro de receitas cumprem o papel.

## 3. Refinamentos de interface

Mudanças feitas nesta etapa a partir dos pontos de confusão levantados na revisão do fluxo:

| Antes | Depois |
|---|---|
| Bloco quase preto (brilho médio de 12%), difícil de reconhecer | Textura clara com faixa verde, ícone de ciclo e as 4 cores da coleta seletiva na frente (brilho médio de 58%), gerada por [script](../tools/textures/gerar_texturas_estacao.py) sobre o mesmo modelo do Blockbench |
| Layout vertical, texto de progresso cortado na borda | Layout horizontal como a fornalha: **Entrada → seta → Saída**, com título numa faixa verde e porcentagem embaixo da seta |
| Nenhuma relação com a coleta seletiva | Legenda com as cores azul (papel), vermelho (plástico), amarelo (metal) e verde (vidro); a cor do resíduo na entrada fica destacada e cada cor tem dica com o que vira |
| Slots da estação sem identificação | Rótulos **Entrada** e **Saída** sobre os slots; entrada com moldura verde e saída grande com moldura dourada |
| A saída aceitava qualquer item e a entrada aceitava itens que nunca seriam processados | A entrada só aceita resíduos e a saída é somente para retirada, inclusive para funis e shift-clique |
| Nenhuma dica sobre o que colocar | Dicas ao passar o mouse pelos slots vazios: "Coloque resíduos aqui" com a lista de resíduos aceitos, e "Retire aqui os materiais reciclados" |
| Barra mostrava apenas "Poluição: X%", sempre roxa | Barra mostra **Poluição: X% · Pilhas de lixo restantes: N** e muda de cor: vermelha acima de 50%, amarela abaixo e verde quando a zona fica limpa |
| Estação disponível só no modo criativo | Receita de sobrevivência feita com lixo, desbloqueada no livro de receitas ao pegar o primeiro resíduo |
| Nada indicava que a estação estava trabalhando fora da interface | O bloco acende (luz 7), solta partículas verdes e fumaça e faz som enquanto recicla; ao terminar cada item toca um som de confirmação |
| Resíduos sem nenhuma informação no inventário | Dica em todo resíduo com a cor da lixeira (ex.: "♻ Metal · lixeira amarela") e o que ele vira na estação |
| Entrar na zona poluída passava despercebido | Título **Zona poluída** com a instrução "Quebre as pilhas de lixo para limpar a área" (no máximo uma vez por minuto) |
| Quebrar uma pilha não dava retorno além dos itens | Mensagem **Pilha recolhida! Restam N** acima da barra de itens, com som curto |
| Limpar a zona tinha só um som | Título **Zona limpa!**, som de desafio concluído, partículas ao redor do jogador e conquista |
| As últimas pilhas eram difíceis de achar e o comando que as localiza funcionava para qualquer jogador | Com 3 pilhas restantes, elas ganham contorno verde brilhante visível através das paredes; `/brauncycle pollution locate trash` passou a exigir cheats |
| Ícone da pilha de lixo no inventário torto e escuro (visto de cima e fora do centro) | Ícone centralizado na mesma perspectiva dos outros blocos, maior e com iluminação normal |
| O jogador não sabia por onde começar | Mensagem de boas-vindas no primeiro login com o comando `/brauncycle pollution locate` clicável |
| Sem objetivos visíveis além da zona | Aba de conquistas **BraunCycle** com 6 etapas, da primeira coleta à zona limpa |

### Capturas

| Antes | Depois |
|---|---|
| ![Interface antiga da estação](img/jogo/estacao_antes.png) | ![Interface nova da estação](img/jogo/estacao_depois.png) |

| Título ao entrar na zona | Brilho nas últimas pilhas | Zona limpa |
|---|---|---|
| ![Título Zona poluída e barra vermelha](img/jogo/entrada.webp) | ![Últimas pilhas com contorno brilhante](img/jogo/brilho.webp) | ![Título Zona limpa e conquista](img/jogo/limpa.webp) |
