# BraunCycle

Mod educativo de aventura ambiental para **Minecraft Java Edition 1.20.1** (Forge).
O jogador encontra zonas poluídas, recolhe o lixo, vê a natureza se recuperar e transforma os resíduos em materiais úteis na Estação de Reciclagem.

- **Download:** [GitHub Releases](https://github.com/CBGMDias/Brauncycle-1.20.X/releases)
- **Página do projeto:** [cbgmdias.github.io/Brauncycle-1.20.X](https://cbgmdias.github.io/Brauncycle-1.20.X/)
- **Resultados dos testes:** [docs/TESTES.md](docs/TESTES.md)

<p>
  <img src="docs/img/jogo/zona.webp" alt="Zona poluída com pilhas de lixo e cervo corrompido" width="49%">
  <img src="docs/img/jogo/limpa.webp" alt="Zona limpa com partículas e conquista" width="49%">
</p>
<p>
  <img src="docs/img/jogo/estacao_depois.png" alt="Interface da Estação de Reciclagem" width="32%">
  <img src="docs/img/jogo/brilho.webp" alt="Últimas pilhas brilhando" width="66%">
</p>

## O ciclo do jogo

```
Zona poluída ──► quebrar pilhas de lixo ──► resíduos no inventário ──► Estação de Reciclagem ──► materiais
      │                    │
      │                    └─► a barra de poluição cai a cada pilha removida
      └─► última pilha removida: grama restaurada e cervos corrompidos viram cervos purificados
```

| Elemento | O que faz |
|---|---|
| **Zona poluída** | Área circular de 40 blocos de raio gerada em florestas e taigas. Tem grama escurecida, até 30 pilhas de lixo e cervos corrompidos (hostis). Ao entrar, aparecem o título **Zona poluída** e a barra **Poluição: X% · Pilhas de lixo restantes: N**, vermelha acima de 50% e amarela abaixo. |
| **Pilha de lixo** | Ao ser quebrada, solta de 3 a 5 resíduos da tag `brauncycle:lixo`, reduz a poluição da zona e mostra **Pilha recolhida! Restam N**. Quando restam 3 pilhas, elas ganham um contorno verde brilhante visível através das paredes, como o efeito da flecha espectral. |
| **Resíduos** | Garrafa plástica, lata de metal, garrafa de vidro, jornal, sacola plástica, folha de papelão, papel-alumínio e bola de papel amassado. A dica de cada um mostra a cor da lixeira e o que ele vira na estação. Os papéis também servem de combustível. |
| **Estação de Reciclagem** | Converte um resíduo por vez em material (veja a tabela abaixo). A entrada só aceita resíduos e a saída é apenas para retirada. Enquanto trabalha, acende, solta partículas e faz som. |
| **Cervos** | O cervo corrompido ataca o jogador dentro da zona. Quando a zona é limpa, ele se transforma em cervo purificado (passivo). |
| **Armadura de papelão** | Quatro peças feitas com folhas de papelão. O conjunto completo dá Velocidade. |
| **Conquistas** | Aba **BraunCycle** com 6 conquistas, da primeira coleta (Mão na massa) até limpar uma zona inteira (A natureza agradece). |

### Reciclagem

| Resíduo | Material |
|---|---|
| Lata de metal, papel-alumínio | Pepita de ferro |
| Jornal, bola de papel amassado, folha de papelão | Papel |
| Garrafa de vidro | Frasco de vidro do Minecraft |
| Garrafa plástica, sacola plástica | Quartzo |

### Receitas

**Estação de Reciclagem** (desbloqueada no livro de receitas ao pegar o primeiro resíduo):

```
[Garrafa plástica] [Garrafa de vidro] [Garrafa plástica]
[Lata de metal]    [Bancada]          [Lata de metal]
[Pedregulho]       [Pedregulho]       [Pedregulho]
```

Também existem receitas para o bloco de latas amassadas (9 latas), para desfazer o bloco, para fundir latas em pepitas de ferro e para as quatro peças de armadura de papelão.

## Progressão do Guardião Ambiental (v0.3)

Tudo o que você faz pelo meio ambiente dá **Eco‑XP**. O nível vai de 1 a 30 e aparece no canto superior esquerdo da tela, com a barra de Eco‑XP.

| Ação | Eco‑XP |
|---|---|
| Quebrar uma pilha de lixo de uma zona | 5 |
| Retirar um material reciclado da estação | 2 por item |
| Derrotar um cervo corrompido | 15 |
| Purificar uma zona | 100 |

A cada nível você ganha **1 ponto de talento**. Aperte **K** para abrir a árvore de talentos, que tem três ramos:

| Ramo | Talentos disponíveis (os outros aparecem como "Em breve") |
|---|---|
| Coletor | **Mãos rápidas** (nível 2): quebra pilhas 30% mais rápido · **Bolso fundo** (nível 4): +1 resíduo por pilha |
| Reciclador | **Engrenagem fina** (nível 2): suas estações trabalham 25% mais rápido · **Sobra útil** (nível 4): 15% de chance de material em dobro |
| Guardião | **Pele grossa** (nível 2): −15% de dano dentro de zonas · **Pancada limpa** (nível 4): +20% de dano em mobs poluídos |

O plano completo das próximas versões está em [ROADMAP.md](ROADMAP.md).

## Instalação (jogador)

Requisitos: Minecraft Java 1.20.1, **Forge 47.4.20** (ou outro 47.x) e **GeckoLib 4.8.4** para Forge 1.20.1.

1. Instale o Forge 1.20.1 pelo [instalador oficial](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html) (opção *Install client*).
2. Baixe o [GeckoLib para Forge 1.20.1](https://www.curseforge.com/minecraft/mc-mods/geckolib/files?version=1.20.1) (versão 4.8.4 ou mais recente na série 4.x).
3. Baixe `brauncycle-<versão>.jar` na [página de Releases](https://github.com/CBGMDias/Brauncycle-1.20.X/releases).
4. Coloque os dois `.jar` na pasta `mods` (`%appdata%\.minecraft\mods` no Windows).
5. Abra o launcher, escolha o perfil **forge 1.20.1** e jogue.

### Como jogar

1. Crie um mundo e explore florestas ou taigas. A primeira zona poluída aparece na primeira área elegível carregada.
   Na primeira entrada no mundo, o chat dá boas-vindas e oferece o comando `/brauncycle pollution locate` (é só clicar). Ele funciona mesmo sem cheats.
2. Ao entrar na zona, aparecem o título **Zona poluída** e a barra de poluição. Quebre as pilhas de lixo. A porcentagem e o número de pilhas restantes caem, e a barra passa de vermelha para amarela.
3. Quando a última pilha da zona é removida, aparece o título **Zona limpa!** com som e partículas, a barra fica verde, a grama volta ao normal, os cervos são purificados e você ganha a conquista **A natureza agradece**.
4. Fabrique a Estação de Reciclagem, coloque-a no chão e clique com o botão direito. Coloque resíduos em **Entrada** e retire os materiais em **Saída**.

### Comandos

| Comando | Descrição |
|---|---|
| `/brauncycle pollution locate` | Mostra as coordenadas da zona poluída mais próxima. Se não existir uma, reserva uma zona futura. |
| `/brauncycle eco` | Mostra seu nível, Eco‑XP, pontos e talentos. |
| `/brauncycle eco give <quantidade>` / `reset` | Dá Eco‑XP ou zera a progressão (só com cheats ou operador; para testes). |
| `/brauncycle pollution locate trash` | Mostra a pilha de lixo restante mais próxima. Só com cheats ou para operadores (nível 2), para testes: no sobrevivência, as 3 últimas pilhas da zona brilham. |

## Servidor (hospedagem)

O mod é necessário **no servidor e em todos os clientes**, junto com o GeckoLib.

1. Em uma pasta vazia, rode o instalador do Forge no modo servidor:
   ```powershell
   java -jar forge-1.20.1-47.4.20-installer.jar --installServer
   ```
2. Rode `run.bat` uma vez, aceite o EULA mudando `eula=false` para `eula=true` em `eula.txt`.
3. Copie `brauncycle-<versão>.jar` e o GeckoLib para a pasta `mods` do servidor.
4. Rode `run.bat` de novo. O servidor escuta na porta **25565**.
5. Os jogadores entram em *Multijogador → Adicionar servidor* com o IP da máquina (rede local) ou com o endereço de um túnel como o [playit.gg](https://playit.gg) para acesso pela internet.

Para teste local durante o desenvolvimento, `.\gradlew.bat runServer` sobe um servidor com o mod já carregado em `run/`.

## Desenvolvimento

Requisitos: **JDK 17** (o Gradle usa toolchain 17) e Git. Rode tudo a partir da raiz do repositório.

| Comando | Descrição |
|---|---|
| `.\gradlew.bat runClient` | Abre o cliente de desenvolvimento com o mod. |
| `.\gradlew.bat runServer` | Servidor de desenvolvimento (sem interface). |
| `.\gradlew.bat runGameTestServer` | Executa os testes automatizados e encerra. |
| `.\gradlew.bat build` | Gera o JAR em `build/libs/`. |

### Estrutura

```
src/main/java/br/com/cbgmdias/brauncycle/
├── BrauncycleMod.java          inicialização e registro
├── block/                      pilha de lixo, estação, bloco de latas, grama poluída
├── block/entity/               lógica da Estação de Reciclagem (inventário, progresso e estado aceso)
├── screen/                     menu e interface da estação
├── item/                       resíduos, cores da coleta seletiva, armadura de papelão, aba criativa
├── client/                     dicas dos resíduos, HUD de Eco‑XP, tela de talentos (K)
├── advancement/                concessão das conquistas da aba BraunCycle
├── event/                      mensagem de boas-vindas
├── entity/                     cervos corrompido e purificado (GeckoLib)
├── pollution/                  geração, limpeza e persistência das zonas
├── rpg/                        Eco‑XP, nível, talentos (capability do jogador) e recompensas
├── network/                    pacotes de sincronização cliente ↔ servidor
├── command/                    /brauncycle pollution ...
└── gametest/                   testes automatizados
src/main/resources/
├── assets/brauncycle/          modelos, texturas, sons, traduções PT-BR e EN-US
└── data/brauncycle/            receitas, conquistas, loot tables, tags, estrutura de teste
tools/
├── textures/                   gera as texturas da estação e da interface
└── render/                     gera as imagens isométricas e os ícones das receitas usados na página
```

As zonas são salvas nos dados do mundo (`data/brauncycle_pollution_zones.dat`), então o progresso de limpeza persiste ao sair e voltar.

### Testes automatizados

Os GameTests ficam em [`BrauncycleGameTests.java`](src/main/java/br/com/cbgmdias/brauncycle/gametest/BrauncycleGameTests.java) e cobrem:

- Estação converte lata em pepita de ferro e consome a entrada.
- Estação acende só enquanto recicla.
- Estação recusa e não consome item inválido.
- Saída da estação não aceita inserção.
- Tabela de reciclagem cobre os 8 resíduos.
- Receita da Estação de Reciclagem é válida.
- Pilha de lixo solta de 3 a 5 resíduos da tag `brauncycle:lixo`.
- Remover a última pilha purifica a zona e converte o cervo corrompido.
- As 3 últimas pilhas brilham e o brilho some quando cada uma é recolhida.
- Progresso da zona sobrevive a salvar e carregar.

Resultados e roteiro de teste de usabilidade: [docs/TESTES.md](docs/TESTES.md).

## Limitações desta versão

- Domesticação de cervos purificados, pontos ecológicos, nível de consciência ambiental e níveis da estação estão no modelo conceitual, mas ainda não foram implementados.
- Até 3 zonas ativas por dimensão; zonas só aparecem nos biomas da tag `brauncycle:has_polluted_zones` (florestas e taiga).
- A estação processa um item por vez, sem uso de energia ou combustível.

## Modelagem

Os diagramas da etapa anterior são **conceituais**: descrevem a ideia original (jogador, lixo, tipo de lixo, bioma poluído, criatura e estação) e não correspondem um a um às classes Java do mod. Estão em [`docs/`](docs/).

## Créditos

- Desenvolvimento: **CBGMDias**.
- Estrutura Forge baseada na série [Modding by Kaupenjoe](https://github.com/Tutorials-By-Kaupenjoe/Forge-Tutorial-1.20.X) (Forge 1.20.X).
- Animações e modelos de entidades com [GeckoLib](https://github.com/bernie-g/geckolib); modelos feitos no Blockbench.
- Os ícones de itens e blocos do Minecraft na página do projeto (`docs/img/receitas/`) são texturas originais do jogo, © Mojang Studios, extraídas por `tools/render/gerar_icones_receitas.py`.

Licença: MIT (código e assets próprios do mod). NÃO É UM PRODUTO OFICIAL DO MINECRAFT. NÃO É APROVADO OU ASSOCIADO À MOJANG OU À MICROSOFT.
