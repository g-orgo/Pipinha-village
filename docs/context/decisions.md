# Decisões

Um registro por decisão, em ordem cronológica. As regras em vigor estão em `conventions.md` (ou em `AGENTS.md` para as regras obrigatórias); aqui fica o porquê. As datas são as originais da 1.20.1, mantidas de propósito. Os registros de 2026-11-11 em diante são da migração 1.21.1.

## Herdadas da 1.20.1

#### 2026-10-02: arquivo de opções protegido
Uma alteração anterior removeu as configurações de resource packs e opções do usuário. O arquivo atual é o estado correto e deve ser preservado. Nenhum agente altera `options.txt` sem pedido do dono. Ver `AGENTS.md`.

#### 2026-10-03: saves ativos regenerados quando a geração muda
Quando a geração muda, os chunks antigos do save são regenerados, preservando claims, jogadores e chunks com armazenamento do jogador. Procedimento e critérios em `conventions.md`, seção Saves e regen.

#### 2026-10-06: Backup.zip substituído por Modpack.zip
O pacote de distribuição passou a ser `Modpack.zip` na raiz da instância. Não se recria mais o `Backup.zip`.

#### 2026-10-06: hortas só com plantas do ano todo
Culturas sazonais ficavam como "Cannot grow" fora de estação e deixavam vãos nas hortas. Só entram culturas que crescem em qualquer estação e nada bloqueado no pack. Detalhes em `conventions.md`, seção Cidades.

#### 2026-10-09: pouco loot por andar
Muitos baús em cada andar deixavam as cidades cheias de loot sem sentido. No máximo 2 containers com loot por andar (3 em andar grande), baú ou barril primeiro. **Substituída em 2026-12-22** (todo container gerado tem loot).

#### 2026-10-09: terracota e concreto em pó fora das cidades
Terracota criava um "mar de rosa" sem variação, e o concreto em pó faz a casa desmoronar ao gerar. Toda terracota vira concreto com cor sorteada, e o concreto em pó nunca entra nas cidades.

#### 2026-10-09: baú bônus com conteúdo fixo
O kit inicial precisa ser sempre o mesmo, e o cantil novo já nasce vazio.

#### 2026-10-10: mochilas fora dos baús das cidades
Mochila em baú de cidade distorcia o loot. Ela entra só no baú bônus.

#### 2026-10-10: fauna e moradores espaçados
Muitos animais e moradores juntos deixavam as cidades lotadas, e o coelho comia a plantação de cenoura. Um único ponto de spawn por cidade, com distância mínima entre grupos e quantidades reduzidas.

#### 2026-10-10: backups mantidos em uma cópia
Cópias acumuladas ocupavam espaço sem uso. Só o backup mais recente fica guardado.

#### 2026-10-14: coletor de lixo avançado removido
O coletor avançado exigia RAM demais, então voltou ao coletor padrão. Decisão do dono.

#### 2026-10-14: V-Minus desativado
O mod recarregava os recursos uma vez por dimensão ao entrar no mundo, deixando o carregamento em 0% por cerca de 5 minutos. O Botania também avisava que ele quebra receitas customizadas. Reativar exige nova decisão.

#### 2026-10-18: durabilidade infinita com perda na morte
Ferramentas e armaduras não gastam com o uso e perdem durabilidade só ao morrer, para o jogo ser menos punitivo no dia a dia.

#### 2026-10-18: velocidades de Puffish Skills reduzidas
Os bônus de velocidade de parkour, aventura e farming estavam altos demais. Os valores reduzidos não devem voltar a subir.

#### 2026-10-18: botões de baú do Quark com 9 slots e correção do sort
Os botões precisam funcionar nos armários do Refurbished, que têm 9 ou 18 slots, e o sort falhava em silêncio com eles. Decisão: slot target em 9 e um mini mod próprio (`sunlit_sortfix`) que corrige a aceitação de itens. **A portar.**

#### 2026-10-18: villagers com iron golem e chaminés maciças
Villagers só nascem em profissões que abrem loja do pack, sempre com um iron golem e com espaço livre de 3 blocos de altura. Lareiras viraram chaminés maciças de tijolo, sem duto aberto nos andares.

#### 2026-10-24: mapas e integrações desativados
Havia mais de um mapa ativo e integrações que dependiam deles. Decisão: manter só o mapa do FTB Chunks e desativar JourneyMap, JMI, Xaero's World Map, ConstructionSticks e animal_pen (este último pelo dono em 2026-10). Lista completa em `conventions.md`, seção Mods fora do pack.

#### 2026-10-24: conteúdo com cara de original
Conteúdo novo que destoava do resto do pack (textos, ícones, layout) confundia o jogador. Todo conteúdo novo copia o padrão de um item equivalente que já existe no pack. Regra vigente em `AGENTS.md`.

#### 2026-10-25: cada etapa de processamento soma valor
Processar um insumo precisa compensar o trabalho de cada etapa, e insumo sazonal é mais difícil de conseguir. Cada etapa adiciona um acréscimo sobre o custo dos ingredientes (referência x1,25, depois x1,35 desde 2026-10-29), maior quando o insumo é sazonal (+10% extra, depois +8% extra). O bônus sazonal da caixa de envio vale só para colheitas cruas. Produtos artesanais das máquinas da Society mantêm a fórmula original do pack.

Exemplo da época: ovo cru 4 para ovo frito 5; Bacon com Ovos 34 para 35 e Arroz Frito 84 para 85 em cascata.
**Ainda em aberto:** `farmersdelight:fried_egg` vende por 20 em `globalRegistryExtraPrices.js`, mas pela regra seria 5.

#### 2026-10-26: profissão única e Especialidades por profissão
- O jogador segue uma profissão só (limite padrão 1, em `global.professionLimit(player)`). Vagas extras são vendidas pela Guilda via `global.addProfessionSlots(player, n)`, guardadas em `persistentData.sunlitProfessionSlots`. Quem já tinha várias profissões antes do rework fica com elas; o cristal de reset é o caminho para escolher de novo.
- As 5 árvores de profissão (farming, husbandry, fishing, vinicultura, culinaria) ficam desbloqueadas para todos. O login desbloqueia de novo as que saves antigos tinham travado. A Maestria volta a exigir uma skill de maestria em cada árvore.
- A profissão continua dando +50% de XP na árvore dela. O que muda por profissão são dois nós por árvore, Especialidade I e II (stages `specialty_<árvore>_1/2`); a II substitui os valores da I. Com mais de uma profissão vale a maior chance entre elas.
- Tabela (chance I / II), fonte da verdade em `global.SPECIALTY_PERKS`:
  - Lavoura: Fazendeiro +1 colheita 20/35%, semente extra 10/15%, na II terra arada fica molhada +1 dia e replantio por clique com 25% de começar um estágio adiantado; Cozinheiro qualidade +1 15/30% (25/45% em plantas de ciclo longo); Dono de Vinícola +1 uva ao colher parreira 20/35%; Rancheiro ração 10/20%; Pescador minhoca 10/20% (2 na II).
  - Criação: Rancheiro +1 produto 20/30% e gêmeos 20% na II; Cozinheiro qualidade +1 20/35% e gêmeos 10% na II; Fazendeiro fertilizante 10/20%; Pescador e Dono de Vinícola +1 produto 5/10%.
  - Pesca: Pescador +1 peixe 20/35%; Cozinheiro qualidade +1 15/30%; Fazendeiro fertilizante 10/20%; Rancheiro e Dono de Vinícola +1 peixe 5/10%.
  - Vinicultura (barril, cuba e cuba antiga): Dono de Vinícola qualidade +1 20/35% e +1 garrafa 10/20%; Cozinheiro qualidade +1 10/20%; demais +1 garrafa 5/10%.
  - Culinária (panela): Cozinheiro +1 prato 15/25%; demais 5/10%.
- Motivo: árvores compartilhadas com benefícios de classe, sem nada quebrado. A especialidade da casa ganha os números maiores; combinações sem ligação natural ganham um bônus genérico pequeno. Mineração, aventura, parkour, maestria e livros não têm Especialidade.
**Ainda em aberto:** "colheitas que demorem mais para nascer" do Cozinheiro foi lido como bônus maior em plantas de ciclo longo, não como crescimento mais lento; confirmar com o dono.

#### 2026-10-26: Árvore Mercantil, comum a todas as profissões
- Nova categoria Puffish `society:mercantil` (Noções de Comércio, Pechincha I/II/III, Contratos Rentáveis I/II, antes Livro-Caixa em Dia e Balanço Fechado; 6 níveis, limite de 6 pontos). **A portar.**
- XP: vender na Caixa de Envio dá ao dono `round(2 * sqrt(valor))`, no máximo 1500 por venda. Não alimenta a Maestria e não recebe o bônus de profissão.
- Desconto: Pechincha I/II/III = 10/15/25% nas lojas, só nos itens do ofício (grupos em `global.MERCANTIL_GROUPS`, itens em `tools/mercantil_discounts.py`). Os grupos cobrem sementes caras, mudas, fertilizantes, ração, cocho, tesoura, varas, anzóis, minhoca, sementes de uva, sal, açúcar e garrafas, entre outros, de acordo com a profissão.
- Como: o society_trading não tem preço por jogador, então cada troca ganha 3 cópias com desconto logo depois dela, liberadas por stage (`mercantil_<grupo>_<n>`, mantidos por `global.syncMercantilStages` no login e a cada 100 ticks). A troca original fica intacta, porque o Auto Trader descarta trocas com stage. Quem tem desconto vê uma troca só, com o preço normal riscado (desde 2026-12-25).
- Fora do desconto: trocas com stage_required/stage_removed/limit, trocas abaixo de 10 spurs e tudo da Guilda.
**Ainda em aberto:** confirmar com o dono se 10/15/25% está no tom certo. Os dois preços lado a lado foram recusados (2026-12-25).

#### 2026-10-26: cristais de profissão na Guilda
- **Cristal do Arrependimento: Profissões** (`society:crystal_of_regret_professions`), vendido por 16000. Ao usar: tira todas as profissões, reabre as missões de contrato, ressincroniza o scoreboard do bônus de XP e os stages do desconto Mercantil. As vagas extras compradas ficam.
- **Cristal da Ambição: Profissões** (`society:crystal_of_ambition_professions`): +1 vaga de profissão. O preço sobe a cada compra: 8, 16, 32 e 64 sóis; depois da 4ª compra a troca some.
- O cristal conta como comprado na primeira vez que entra no inventário (NBT `sunlit_slot_bought`, soma em `persistentData.sunlitProfessionSlotsBought`). Código em `kubejs/server_scripts/itemEvents/professionCrystals.js`. **A portar.**
**Ainda em aberto:** confirmar com o dono os preços das vagas.

#### 2026-10-26: XP Mercantil por relação com os NPCs
- Presente entregue (shift + clique): amado 40 XP, gostou 25, neutro 10; não gostou e odiou não dão XP.
- Primeira interação do dia com cada NPC (conversa, presente, loja ou apresentação): 10 XP, controlado por `persistentData.npcData.<npc>.dayLastMercantil`.
- Sem bônus de profissão e sem Mastery. Valores em `global.MERCANTIL_GIFT_XP` e `global.MERCANTIL_GREETING_XP` (`mercantilGlobals.js`).
**Ainda em aberto:** confirmar se 10 XP por NPC/dia e 40/25/10 por presente estão no ritmo certo.

#### 2026-10-26: Kaleidoscope e Farmer's Delight como conteúdo central de comida
- Item duplicado entre mods vira um item canônico em todo lugar onde o jogador o obtém (inventário, saída de receita, loot). Prioridade: Kaleidoscope (Cookery, depois Tavern), Farmer's Delight, `society:` (item do próprio pack), addons do FD, resto.
- Item que o pack já remove (`global.removedItems`) nunca é canônico: o grupo cai para o próximo.
- Não convertidos, só unificados por tag: sementes de chá, sementes de uva, sucos do Legendary Survival Overhaul e grupos sem membro Kaleidoscope/FD. Nenhum mod foi removido.
- Mapa em `kubejs/startup_scripts/globalCanonicalItems.js`; grupos e receitas em `server_scripts/recipes/normalizeDuplicateItems.js`. **A portar.**
**Ainda em aberto:** esconder os duplicados no JEI (hoje aparecem e viram o canônico ao pegar).

#### 2026-10-29: botão do Replay Viewer no menu inicial
- **Problema**: o ReplayMod injeta um botão 20x20 na `TitleScreen` e calcula a posição dele antes de o FancyMenu reposicionar os botões vanilla. O botão ficava em cima do "Multiplayer".
- **Não resolve no FancyMenu nem no `config/replaymod.json`**: o botão do ReplayMod não tem identificador universal, e `mainMenuButton` também usa a posição do init.
- **Solução**: `kubejs/startup_scripts/replayViewerButton.js` registra `ForgeEvents` em `ScreenEvent$Render$Pre`. Antes de cada frame, cola o botão na coluna dos ícones, na linha do "Multiplayer". Só `ForgeEvents` roda na tela inicial; `ClientEvents.tick` não roda.
- **Armadilha do Rhino**: `const`/`let` dentro de bloco estoura `redeclaration of var`, então o script usa `var`.
- **Rótulo vazio**: o botão tem mensagem vazia, então a comparação é por conteúdo, nunca por `label.length`.
- **Conferência no jogo**: o script loga uma vez a posição antes e depois no `latest.log`.
**Ainda em aberto:** teste no jogo (o botão precisa aparecer à direita do "Multiplayer", sem sobrepor nada). Pelas regras, o teste é do dono.

#### 2026-10-30: cliques do inventário, do EMI e do Cinematic
- **JEI**: o clique esquerdo abria a receita e o direito abria os usos, porque os atalhos `jei.showRecipe2` e `jei.showUses2` estavam no mouse. Decisão: os dois atalhos de mouse ficam sem tecla; o lookup continua só em `R`/`U`. **A portar** o padrão em `options_canonical.txt`. Não mexido: `cheatOneItem2`/`cheatItemStack2`, que só valem no modo cheat.
- **EMI na cena do terminal**: o provider de `SceneScreen` devolvia interação clicável para o painel inteiro. Decisão: interação não clicável, e o roteamento de mouse para o EMI fica só nas colunas laterais (`SceneEmi.overSides`). **A portar** em `sunlit_cinematic_toms`.
- **Receita na sidebar cancelada**: o Cinematic cancelava a tela substituta do EMI, porque o `StorageTerminalMenu` era o menu do jogador. Decisão: mixin `CinematicEventsMixin` que cancela o handler só para `SceneLookupScreen`. **A portar.**
- **Shift+clique na cena**: o `quickMove` do Tom's mandava o item para a rede e o Cinematic desfazia a parte do jogador. Decisão: usar o clique vanilla `QUICK_MOVE` no slot do menu. **A portar.**
- **Slot de lixo na cena**: o TrashSlot só conhece `AbstractContainerScreen`. Decisão: o addon desenha o slot e reaproveita a tecla `key.trashslot.toggle`. TrashSlot é dependência opcional. **A portar.**
**Ainda em aberto:** testes no jogo destes cliques são do dono.

#### 2026-10-30: formato de distribuição em zip do CurseForge
A distribuição sai como zip de CurseForge (manifest e overrides), gerado por `tools/export_curseforge.py`. O `Modpack.zip` embarca os jars de terceiros e serve só para instalação manual. `local/`, mapas, caches e saves ficam fora. **A portar** o script para `tools/`.

#### 2026-11-03: XP Mercantil por contratos do Quadro de Recompensas
Entregar um contrato no quadro também sobe a árvore Mercantil. XP por raridade do papel: comum 40, incomum 60, raro 80, épico 100, lendário 150, em `global.MERCANTIL_BOUNTY_XP`. A entrega só acontece com clique direito no quadro segurando o papel completo e não vencido. O listener em `server_scripts/playerEvents/mercantil.js` dá a XP um tick depois, só se a mão estiver vazia. **A portar.**


#### 2026-12-06: Contratos Rentáveis I/II aumentam as recompensas do Quadro
Os nós `ledger_1`/`ledger_2` da Mercantil (antes Livro-Caixa em Dia e Balanço Fechado, +1 coração cada, termo que o dono não reconhecia) passam a dar o stage `mercantil_ledger_<n>`: +25% e +50% (o II substitui o I) nos itens de recompensa de cada contrato entregue. O bônus sai um tick depois da entrega, lido do componente `BOUNTY_REWS` do papel antes do consumo; fração vira chance de uma unidade a mais (`global.grantMercantilBountyBonus`, `mercantilGlobals.js`). Junto: a raridade do papel para a XP passou a vir do componente `BOUNTY_INFO` (o Bountiful 8 não usa `custom_data`, então a XP caía sempre em comum).
#### 2026-11-03: dia mais longo via KubeJS, não Better Days
O Better Days não estava instalado: `config/betterdays-*.toml` eram resíduos. `kubejs/server_scripts/sunlitLongerDay.js` segura o relógio entre os ticks 1300 e 12000. Não desacelerar antes do tick 1300, porque máquinas, caixa de envio e contador de dias usam janelas de `dayTime`. **A portar.**

#### 2026-11-03: dia mais longo lê o tempo pelo level data
`overworld.getGameTime()` não existe para o Rhino, e o script dava erro a cada 5 ticks. Decisão: usar `overworld.getLevelData().getGameTime()`, testado no jogo real.

#### 2026-11-03: replay de mundo solo carrega os IDs do save (`sunlit_replayfix`)
- **Sintoma**: replay gravado em singleplayer abria com blocos e entidades trocados e dezenas de erros no log.
- **Causa**: cada mundo guarda seus IDs numéricos no `level.dat`. O Forge só envia esse mapa a clientes remotos, então a gravação solo não o contém.
- **Decisão**: `ReplayHandlerMixin` chama `GameData.injectSnapshot(...)` com o mapa do `level.dat` no início de `ReplayHandler.setup()`, e `GameData.revertToFrozen()` ao fechar. **A portar.**
- **Limite**: o mundo gravado precisa existir em `saves/`. Replays de servidor não mudam.

#### 2026-11-03: herança de qualidade em panelas por automação e no keg (`sunlit_qualityfix`)
O Quality Food guarda a qualidade numa fila do bloco e só a lê no slot de resultado do jogador. O mini mod lê a fila também no funil, no braço do Central Kitchen e na tigela na mão. O keg recebe o nível do lote no bloco, não no `FluidStack`, para não impedir o empilhamento de fluido igual. Fluido em cano continua sem qualidade. **A portar.**

#### 2026-11-03: animações de comida em terceira pessoa (`sunlit_eating`)
- **Fresh Moves**: a pack reescreve posições, corpo e pernas, então as poses só giram braços e cabeça, sem `bend`.
- **NotEnoughAnimations**: nos eixos que a animação define, o PlayerAnimator vence. Config não alterado. Essa mod saiu depois (ver 2026-11-11).
- **Poses por dados**: `FoodPose` decide pelo item que sobra, pela classe e pelo nome. Item novo já entra sem tabela.
- **Mordidas só em comida**: bebida fica sem frames, como as poções.
- **Janela de 0,25 s** entre `finished;` e o fim da animação é obrigatória. Com 0,05 s a trava do addon fica presa.
- **`ModifierLayer`**: o construtor com modificadores não encadeia a lista. Usar `addModifierLast`.
- **Primeira pessoa**: lista curta de comidas com modelo próprio gerado em código, sem derivar dos assets do Immersive Eating (CC BY-NC-ND).

#### 2026-11-03: bônus sazonal das colheitas externas sem mudar o crescimento
- O crescimento lê só a tag de **bloco**. A tag de item do Serene Seasons só alimenta o tooltip e o bônus do pack (`global.getSeasonalMultiplier`).
- Planta já sazonal no próprio mod (Kaleidoscope, Tavern, Youkai): o fruto recebe `sereneseasons:<estação>_crops`.
- Planta do ano todo ou árvore: o fruto recebe `society:<estação>_bonus_crops`, lida só pelo bônus. Marcar o bloco quebraria as hortas.
- Duplicado conta as estações do item canônico, além das próprias.
- Tomate: `kaleidoscope_cookery:tomato_crop` ganhou primavera no bloco, porque a planta não crescia nela. É a única mudança de crescimento.
- Estações sem equivalente direto foram escolhidas pelo agente e podem ser editadas em `bonusSeasonCrops` (`handleSeasonTags.js`). **A portar.**
- Trigo (verão e outono) e castanha (outono) entraram em `bonusSeasonCrops`.
- Preço de processados não muda: a tag própria não conta como insumo sazonal para o fator de etapa.

#### 2026-11-03: registro de textura fora da thread de render (`sunlit_texturefix`)
O Puffish Skills registra texturas de fundo na thread de rede. O `TextureManager` não é thread safe, e isso gera `ConcurrentModificationException` cerca de 3 s depois de entrar no mundo. Decisão: mixin em `TextureManager.register` que agenda o registro com `Minecraft.execute` quando chamado fora da thread de render. Verificado sem janela: 2 crashes em 3 rodadas sem a correção, 0 em 3 com ela. **A portar.**

#### 2026-11-03: Seed Maker não dá lucro na venda
- **Causa**: a máquina consome 3 colheitas e devolve 6 sementes, e as sementes valiam 8 mesmo depois do corte nas colheitas. 26 de 46 receitas davam lucro.
- **Decisão**: manter a quantidade e baixar o preço da semente. O limite é calculado em `globalPriceBalance.js` e acompanha mudança de preço da colheita.
- **Arroz é a exceção**: manteve o preço e passou de 6 para 3 por operação.
- **Fator de etapas**: não se aplica à semente, que saiu do bônus de subprocesso do tooltip.
- **Sem mudança**: saídas sem preço continuam sem preço, e as sparkstones continuam abaixo das sparkpods.
**Ainda em aberto:** com a perk de mineração de x1,5 e sem perk de fazendeiro, as sparkstones valem mais que as sparkpods.

#### 2026-11-03: qualidade de comida e bônus sazonal na caixa
Comida ganhou qualidade, e a caixa ganhou bônus sazonal de 20%, reduzido para 8% em 2026-10-29. Vale só para colheita crua.

#### 2026-11-03: `farmersdelight:rice_panicle` com o preço da canônica
Passou de 20 para 5, igual a `kaleidoscope_cookery:rice_panicle`, para a qual ela é convertida.

#### 2026-11-04: animação completa em todas as comidas e nas duas câmeras
- O pedido do dono já era a mesma animação nas duas câmeras e em todas as comidas. A entrega de 2026-11-03 ficou aquém e foi corrigida.
- Modelo por item: o Immersive Eating escolhe o modelo pelo path, então 8 itens com nome repetido mostravam o modelo de outro item. Em terceira pessoa cada um usa o próprio modelo (`<path>__<namespace>`).
- Estado preso do addon: uma animação `switchin` iniciada fora da primeira pessoa nunca termina. É preciso limpar `triggeredAnimation`.

#### 2026-11-06: pose das comidas de mão e troca de item durante a animação
- **Cabo**: espetinho segura pela ponta de baixo do palito. Osso só em itens com nome de carne com osso (`BONE_WORDS`, por termo inteiro).
- **Rotação**: no jogo, rotação z positiva leva +y para +x; a fórmula é `phi - 90 + inclinação`.
- **Braço esquerdo**: o osso nasce abaixado no modelo, porque o addon mostra a pose parada antes da transição.
- **Troca de item**: teclas 1-9 e a roda chamam `AnimationUtils.stopAnimationControl()`, o mesmo cancelamento do clique esquerdo.

#### 2026-11-07: potes, tigelas com ingredientes e colher visível
- **Potes**: maionese, conserva, geleia e similares viraram o tipo `jar`: a tampa sobe e sai antes do primeiro gole, depois quatro goles em 6 s.
- **Tigela e prato**: o conteúdo vem dos ingredientes da receita (cache `tools/eating/dish_ingredients.json`) e do nome, por palavra inteira. Sem ingrediente conhecido, usa as cores da comida no ícone.
- **Colher**: fica inclinada 30° na mão, aparece no repouso e na boca, e no mergulho gira para baixo com a cabeça no meio do caldo.
- **Colher na pose parada**: o addon esconde os ossos de `utensil` antes da animação. Uma cópia da colher fica apoiada no prato com `utensil_rest`.
- **Escopo do gerador**: `--sample` reescreve o mapa só com a amostra. Para testar um item, usar a geração completa.

#### 2026-11-08: dia claro de 15 minutos
O dono pediu dia claro de 15 min. `sunlitLongerDay.js` segura o relógio em 9 de cada 25 ticks (0,64x), espalhados para nunca cair em dois ticks seguidos. A janela continua de 1300 a 12000. A noite segue com 10 min. **A portar** junto com o script de 2026-11-03.

#### 2026-11-09: slot de lixo invisível por causa do Replay Mod
A jGui do Replay Mod dispara um `ScreenEvent.Init.Post` logo depois de cada tela, e o TrashSlot tratava isso como tela sem contêiner. Decisão: mixin em `TrashSlotGuiHandler.onScreenInit` no `sunlit_replayfix`, cancelando para classes `de.johni0702.minecraft.gui`. Config de mixin opcional. **A portar.**

#### 2026-11-09: limite de pontos acompanha os nós de Especialidade
Cada árvore com Especialidade ganhou um ponto (limite e nível) por nó novo. Farming, husbandry e fishing: 14 pontos. Culinaria: limite 15, 14 níveis mais 1 ponto da missão do Welcome. Vinicultura: limite 15 e 15 níveis. Mining, adventuring, parkour, mastery, mercantil e books não mudaram.
**Ainda em aberto:** confirmar com o dono se o ritmo de XP dos níveis novos (+4000 por nível) está bom.

#### 2026-11-09: colher e tigela cheia
- **Colher**: a colher nunca gira na pegada, só o braço tem keyframes. Num passo de arrasto a mão puxa a colher pelo caldo e só então o pedaço aparece na colher.
- **Ordem de desenho**: a mão fica fora da borda e acima dela, e a cabeça da colher fica à esquerda do punho, para nada esconder o outro sem querer.
- **Tigela cheia**: caldo mais alto, 16 pedaços espalhados até a parede, com gola de molho em carne, cubo e cogumelo.

#### 2026-11-09: carvão, carvão vegetal e gelo intercambiáveis nas receitas
Carvão e carvão vegetal servem um no lugar do outro em toda receita que pede um deles, e o mesmo vale para os blocos. Gelo e cubo de gelo valem um pelo outro só em comidas e bebidas. Construção, congeladores e compactação continuam como estavam. Saídas não mudam. Carvão vegetal continua sem preço de venda, para não dar lucro fácil com tronco.

Grupos e tags em `kubejs/server_scripts/recipes/normalizeEquivalentItems.js`. Receitas sem schema no KubeJS 6 têm o JSON reescrito, porque `replaceInput` não age nelas. **A portar.**
Desde 2026-12-22 `normalizeDuplicateItems.js` também reescreve o JSON das receitas sem schema (ver o registro de 2026-12-22 sobre comida e bebida duplicada).

#### 2026-11-10: só inglês (EUA) e português (Brasil) na lista de idiomas (`sunlit_langfilter`)
A tela de idiomas mostra só `en_us` e `pt_br`. O mixin `LanguageManagerMixin` filtra o retorno de `LanguageManager.extractLanguages`. Os arquivos de tradução dos mods ficam nos jars. Mixin só no cliente. **A portar.**

#### 2026-11-10: dificuldade sempre Difícil e botão de mobs hostis (pedido do dono)
- Ninguém troca a dificuldade. Mundo novo nasce Difícil e travado; todo mundo volta para Difícil se algo mudar (`server_scripts/worldCreationLock.js`). Saves antigos só ficam com o botão cinza.
- No lugar da escolha de dificuldade, um botão 20x20 liga ou desliga o nascimento de mobs hostis, nas Opções dentro do mundo e na aba Jogo de Criar Mundo.
- A escolha fica em `server.persistentData.sunlitHostileSpawnsOff`. Desligado, mobs da categoria MONSTER são cancelados no `MobSpawnEvent$FinalizeSpawn` para spawns naturais. Ovo, comando e raid continuam. Mobs que já existem não somem. **A portar.**

#### 2026-11-10: EMI sumia depois do Hands-On Delight (`sunlit_handsonfix`)
- **Causa**: o plugin EMI do Hands-On Delight usa um `Set` imutável com `contains(null)`, que lança NPE e derruba a recarga do EMI, então a sidebar não aparece.
- **Decisão**: mixin `@Redirect` null-safe no plugin. `@Pseudo` e `"required": false`: sem o Hands-On Delight o mod não faz nada. **A portar.**
- **Junto**: um `const` em bloco em `addPriceTooltips.js` dava `redeclaration of var`, virou `let`.
- **Log escondido**: `config/logbegone.toml` filtra toda linha com "EMI". Para diagnosticar, tirar o filtro só na cópia de teste.

#### 2026-11-11: portar o próprio pack para 1.21.1 por causa do Create Aeronautics
O pack passa a existir em 1.21.1 porque queremos o **Create Aeronautics**, que não existe para 1.20.1. A migração é um porte do próprio pack, não um pack novo: conteúdo da 1.20.1 é copiado e convertido, e a instância de origem fica só para leitura. Itens marcados **a portar** ainda não têm código na 1.21.1.

#### 2026-11-11: Artesã vende as máquinas do Create (pedido do dono)
- A Bibliotecária passou a se chamar Artesã. Os ids internos não mudaram, para não quebrar saves, quests e diálogos.
- Preço de cada máquina = custo dos ingredientes pela receita ativa, x1,35 por etapa em cascata, arredondado para uma moeda. Script: `tools/artisan_shop/create_prices.py`, portado em 2026-11-26 com a base nova (ver 2026-11-26).
- Itens com Kinetic Blueprint só liberam com `boiler_room_complete`. Broca, serra e colheitadeira mecânicas custam 2 moedas ancestrais.
- Ficam de fora: variantes de cor, blocos decorativos, itens criativos e ferramentas que outras lojas já vendem.

#### 2026-11-22: Artesã vende componentes dos addons de Create
O pedido de expansão da loja inclui os Portable Engines do Simulated em todas as 16 cores e componentes funcionais do Simulated, Create Aeronautics e Offroad. Esses motores são vendidos a 4 sóis cada; os demais componentes seguem os preços por categoria já usados na loja. Não incluir blocos decorativos nem itens criativos. Conferir o registro de item no jogo: uma chave de tradução do addon não garante que exista um Item com aquele id.

#### 2026-11-26: preços do Create na Artesã pela venda (pedido do dono)
- **Problema**: os preços vinham da cascata antiga, com insumo pelo preço de compra do Ferreiro (ferro 64, zinco 128), e das travas de netherite do pack. O deployer custava 11 sóis (45056) e o latão 3072, enquanto o zinco vende por 11.
- **Decisão**: insumo bruto custa 2 vezes o valor de venda, x1,35 por etapa de receita em cascata, com piso de 2 vezes a venda para o item que tem valor de venda. A loja ignora a trava de netherite (latão no misturador com sucata, mão de latão com lingote): precifica pela receita original do Create, e no jogo as receitas continuam com a trava. Comprar na Artesã vira o atalho para quem não quer passar pelo Nether.
- **Mantido**: broca, serra e colheitadeira mecânicas em 2 moedas ancestrais; `stage_required` igual; motores portáteis com o mesmo preço em todas as cores. O mecanismo de precisão segue caro (cerca de 7 coroas) porque a sequência do pack gasta uma coroa por volta.
- **Resultado**: 167 trades recalculados (138 mais baratos, 5 mais caros por receita: respiro de vapor, conector de acoplamento, mesa de navegação, volante e esquema com pena). Deployer 1 coroa (512), latão 3 bevels (24), eixo 5 spurs.
- **Script**: `tools/artisan_shop/create_prices.py` (`--out` para conferir, `--write` grava só `request` e `numismatics_cost`). Itens do Create em outras lojas (Ferreiro, Pescador, Bruxa, Carpinteiro, catálogo) não mudaram.

#### 2026-11-11: regen só preserva claims; claim automático ao construir
- **Problema**: no modo antigo, todo baú de loot aberto contava como armazenamento do jogador e segurava o chunk para sempre.
- **Decisão**: `regen_chunks.py --so-claims-estrito` vira o padrão: só claim FTB (forceload incluso), animais do jogador e prédio que cruza a borda. Nada de jogador, cama, baú ou InhabitedTime.
- **Claim automático**: `kubejs/server_scripts/blockEvents/autoClaimChunk.js` faz o claim quando um jogador real coloca bloco com block entity ou cama. Placas, estandartes e abrir baú ficam de fora. **A portar.** Teste em `tools/js_harness/run_auto_claim.sh`.
- **Limites**: `max_claimed_chunks` e `max_force_loaded_chunks` = 1000000000, porque o FTB soma os extras do time.

#### 2026-11-11: contato de profissão no telefone
Quem segue uma profissão ganha uma loja a mais no telefone que facilita o ofício (cozinheiro: fornecedor de insumos que acompanha a estação). Lojas só de telefone, escondidas pelo `stage_required` `profession_<id>`. Insumo vendável custa `ceil(1,5 * valor de venda * quantidade)`. Itens não vendáveis usam o preço unitário das lojas que já os vendem, em lotes maiores. O Grocer segue o calendário das sementes do Market. **A portar.**

#### 2026-11-11: o que conta como prato no bônus de primeiro preparo
- Fazer um prato pela primeira vez dá XP ao Cozinheiro: `15 + valor/10`, teto 120, sem qualidade nem estação.
- Conta como prato: item de `global.cooking` com preço, fora caixas, insumos, fatias `*_slice` e bebidas alcoólicas. Chás, cafés, sucos e chocolate quente contam.
- Antiexploit: uma vez por prato por jogador; compra em loja não paga; prato posto numa estação e retirado não paga; pratos feitos antes da mudança não pagam retroativo.
- **A portar** em `global.cooking`.

#### 2026-11-11: carnes e peixes por espécie
- Pato não tinha receita (só caía em `forge:raw_meat`), e qualquer carne servia de recheio para rolinhos de repolho e de asa de morcego.
- Decisão: tag por espécie em vez de grupo genérico. Pato entra onde entra frango, bisão onde entra boi. Transformações de um insumo ficam por item, para o pato assado continuar sendo pato assado.
- `replaceInput` só é chamado quando a receita cita o item exato, porque ele também troca tags largas.
- Perna de caranguejo de mod e as do Quark valem nos pratos de caranguejo do Quark Delight. Perna de aranha continua nas receitas do Miner's Delight.
- **A portar** em `harmonizeMeatTags.js`.

#### 2026-11-11: Lithosphere, Punchy Moves e Spatial GUI; regen manda o jogador para a cama
- Lithosphere sobe a overworld para 576 blocos (`min_y` -64, altura lógica 512). Chunks já gerados mantêm o terreno antigo. O aviso "Ignoring heightmap data" é esperado.
- **Atualização 2026-12-14**: o Lithosphere foi desativado e trocado pelo Terralith; ver o registro de 2026-12-14 no fim do arquivo.
- O regen termina mandando cada jogador para a cama com `tools/send_to_bed.py`, para acordar dentro de chunks mantidos. O primeiro login depois de um regen pode demorar.
- Punchy Moves entra no lugar da Not Enough Animations, que foi desativada pelo dono (animação em terceira pessoa duplicada).
- Spatial GUI é só cliente.

#### 2026-11-11: testes no jogo são do dono
Os agentes não rodam o jogo nem cliente headless. Verificação fica restrita a checagens leves sem o jogo, e o teste no jogo é feito pelo dono. Regra em `AGENTS.md`.

#### 2026-11-11: seed nova no Solito solamente por causa do Lithosphere
- Depois do regen estrito, o entorno da base nasceu todo oceano profundo. O Lithosphere troca o mapa de continentes, e com a seed antiga a base caiu no meio de um oceano. Regenerar daria o mesmo oceano, porque a geração é determinística.
- Decisão do dono: manter o Lithosphere e trocar a seed. Seed antiga `-2365142878615750770`, nova `3306540390856787928` (`level.dat` e `level.dat_old`), escolhida pelo avaliador `tools/seed_finder/find_land_seed.py` sem rodar o jogo.

#### 2026-11-11: mod de diagnóstico `sunlit_hangdump`
Se o servidor ficar 90 s sem completar um tick, grava a pilha de todas as threads em `logs/`. Só diagnóstico. A causa achada: o ALI cria entidades no start, o nó de corda do Brewery lê o bloco de (0,0), e o chunk de origem, apagado pelo regen, é gerado de forma síncrona. A geração ficava presa em `hashCode` recursivo dos records de função de densidade do Lithosphere. Correções: `regen_chunks.py` sempre mantém o 5x5 em volta da origem (motivo `origem_ali`); `tools/restore_origin_chunk.py` devolve o 5x5 de um backup; mod `sunlit_dfhashfix` memoriza o hash desses records e reutiliza o resultado de `HolderMapAllMixin`. **A portar.**

#### 2026-11-14: câmera própria do Punchy Moves desligada e sem tecla
- A câmera de terceira pessoa do Punchy Moves vem ligada por padrão e assume a posição quando o Shoulder Surfing entra no modo ombro pelo botão 5 do mouse. Teclas e mouse continuam guiados pela câmera do Shoulder Surfing, que fica invisível.
- `config/punchy_moves/camera.json` grava `enabled: false`.
- O atalho "Toggle Custom Camera" (tecla V) ficou sem tecla em `options.txt` e em `tools/pack_tools/options_canonical.txt`, com autorização do dono. Apertar o atalho religa a câmera e grava `enabled: true`.
- A câmera em terceira pessoa do pack é só a do Shoulder Surfing.

#### 2026-11-14: estações das plantações iguais às da 1.20.1 depois da troca de jars
- **Causa**: o Hearth & Harvest 1.4 passou a trazer tags próprias do Serene Seasons (mirtilo e framboesa na primavera e verão, algodão e milho no verão e outono, amendoim e treliça). Na 1.20.1 o jar não tinha tags e essas plantas cresciam o ano todo; no inverno o Jade mostrava "Cannot grow". O Youkai's Homecoming 4.x só gera as tags no datagen e o jar veio sem elas, então chá, pepino, café, uva vermelha, soja e feijão vermelho cresciam o ano todo.
- **Decisão**: `jarSeasonStrip` e `jarSeasonRestore` em `handleSeasonTags.js` tiram as tags do Hearth & Harvest (bloco e item) e devolvem as do Youkai com os valores do jar 1.20.1. O milho e a treliça de uva e lúpulo são novos na 1.21.1 e seguem o resto do mod, o ano todo.
- **Verificação**: tag efetiva calculada fora do jogo (jars, `kubejs/data` e o script) nas duas instâncias; nenhum bloco ou item ficou com estação diferente da 1.20.1.

#### 2026-11-14: Modpack.zip da 1.21.1 com instaladores Windows e Linux
- **Decisão**: o jogador recebe um `Modpack.zip` e roda `install.bat` (Windows) ou `install.sh` (Linux) dentro da pasta do perfil. O instalador espelha o da 1.20.1 e aceita também o zip do GitHub e o clone do repositório.
- **Motivo**: instalar à mão (apagar pastas e descompactar) era fonte de erro. O instalador faz a troca e preserva o `options.txt` do jogador.
- **Perfil**: lê `minecraftinstance.json` (CurseForge) ou `mmc-pack.json` (Prism/MultiMC). Fora de 1.21.1 com NeoForge 21.1.265, pergunta antes de continuar.
- **Verificação**: build real gerou o zip sem saves, logs ou docs; `install.sh` testado em pastas de teste com perfil CurseForge (com `guiScale` preservado), perfil Prism e zip com pasta-wrapper do GitHub; versão errada aborta sem mudar nada.
- **Não verificado**: `install.bat` não foi executado (o agente não tem PowerShell). O dono deve testar no Windows.

#### 2026-11-18: lavoura do Sunrise Gardening igual à da 1.20.1 (solo, sol e enxada)
- **Causa**: na 1.20.1 o Dew Drop substituía a própria `minecraft:farmland`; na 1.21.1 o solo que cresce é o `sunrisegardening:tilled_soil` (e as farmlands do Sunrise), e só cresce com registro em `tilled_block_chunk_data` e tick agendado, criados no `onPlace`. A conversão do save escreveu os blocos sem isso: as plantas do Solito não cresciam e o Jade do Sunrise mostrava "Cannot grow" até na estação. O Sunrise também exige céu aberto (`needs_sun`), e planta sob copa parava; o Dew Drop só exigia isso da videira. E o Sunrise arava terra e grama antes do `hoeAoe.js` (prioridade HIGHEST, evento cancelado), com outra área por enxada.
- **Decisão**: `needs_sun = false` em `config/sunrisegardening-common.toml`. `turns_into_tilled_soil` fica só com `minecraft:farmland` (`kubejs/data/sunrisegardening/tags/block/`), então terra e grama voltam para o `hoeAoe.js` (área agachado, tamanhos da 1.20.1), que agora gera `tilled_soil`. `hoe_aoe_style` com netherite 3, para a colheita em área do Quark ficar 5x5 como na 1.20.1. Saves convertidos passam por `tools/saveport/sunrise_soil.py` (farmland comum vira `tilled_soil`, registro diário pela fórmula do `syncDayData` e tick agendado).
- **Verificação**: bytecode do Sunrise 1.2, Quark 4.0/4.1, Serene Seasons 9/10 e KubeJS 2101 lido fora do jogo; Solito: 2028 farmlands convertidas, 2089 registros e 2092 ticks em 44 chunks, segunda passada sem nada a fazer; scripts 9/9 no SyntaxCheck do Rhino 2101. Falta o dono ver no jogo.

#### 2026-11-18: estruturas de mods fora das cidades do Lost Cities
- **Causa**: estruturas jigsaw de outros mods (223 de superfície, a maioria do Moog's Voyager) pegam a altura do terreno natural e o Lost Cities rebaixa a cidade depois; dentro dela ficavam flutuando. O Lost Cities 8.4 não tira estrutura da cidade, só faz a cidade desviar das que estão em `avoidStructures`.
- **Decisão**: todas as estruturas de superfície dos mods entram em `avoidStructures` (as 6 padrão do Lost Cities continuam), com `avoidFlattening = true`: a cidade abre espaço para a estrutura no terreno natural em vez de deixá-la no ar. Vale para chunks novos. No `Solito solamente`, as 13 que já estavam no ar foram descidas ou apoiadas em terra por `fix_floating_structures.py` (backup `saves/Solito solamente backup-antes-estruturas-flutuantes-1.21.1-2026-11-18.zip`).
- **Verificação**: Lost Cities 8.4.6 descompilado (`StructureAvoidance`, `Config`): id exato ou tag `minecraft:village`. Save: scan depois do `fix` dá 0 flutuando, colunas do poço e da torre conferidas, 3757 chunks legíveis. Falta o dono olhar no jogo.

#### 2026-11-18: regen leva os animais do jogador para dentro dos claims
- **Causa**: o regen estrito deixava o animal do jogador no `entities/` do chunk apagado e o terreno novo nascia por cima; a égua Épona morreu sufocada.
- **Decisão**: antes de apagar, em qualquer modo, o `regen_chunks.py` chama `tools/pack_tools/move_pets.py`. Animal domado (vivo, com dono jogador) fora dos claims do dono vai para um claim do dono, perto dos animais dele que já estão lá (mesma espécie primeiro), num lugar seguro de `pet_spot.py` (3x3 de chão cheio no mesmo nível, céu aberto, 3 blocos livres, sem água nem lava). A âncora do Horseman vai junto, a guia presa a um nó que vai sumir é solta, e outras posições de casa perto do lugar antigo seguem o animal. Animal do jogador sem dono nenhum (carinho, name tag, guia) fora de todo claim vai para o claim mais próximo. Dono sem claim ou sem lugar seguro: fica e o relatório diz. O jogador continua indo para a cama; o animal não vai para a cama.
- **Verificação**: cópia do save no scratchpad com a Épona de volta ao lugar antigo, uma mula fora de claim e um lobo de um dono sem claim: regen estrito real na cópia moveu a égua para o lado da Samira com a âncora no ponto novo, a mula para o lado da outra mula, deixou o lobo e o relatou, sem UUID duplicado; também testados chunk e arquivo `.mca` de entidades novos e a segunda passada sem nada a fazer. No save atual: 0 domados para mover, 1 pato sem dono. Falta o dono olhar no jogo depois do próximo regen.

#### 2026-11-20: mods novos Let it Walk!, Create Waystones Integration e FTB Stuff & Things
- **Causa**: o dono adicionou quatro jars entre 2026-11-16 e 2026-11-20: Let it Walk! 0.1.5, Let it Walk: Remote Control 1.2.0, Create Waystones Integration 1.0.0 e FTB Stuff & Things 21.1.19.
- **Decisão**: entram como conteúdo novo da edição 1.21.1 e aparecem no changelog do menu (4 idiomas), no README e nos READ_FIRST. O Let it Walk! usa o Create 6.0.10 e o Sable 2.0.6 já instalados; o Create Waystones Integration usa o Create e o Waystones 21.1.46; o FTB Stuff & Things usa o FTB Library 2101.1.39.
- **Verificação**: dependências do `META-INF/neoforge.mods.toml` de cada jar conferidas contra a pasta `mods`; no `logs/latest.log` de 2026-11-20 14:10 os quatro carregam sem erro (só um WARN de refmap do FTB Stuff, sem erro depois dele). Receitas, tags e lojas do pack ainda não usam os itens do FTB Stuff & Things (ver `state.md`, Anotações).

#### 2026-11-20: preencher do EMI conta os itens do terminal na cena (`TomsEmiTransferHandlerMixin`)
- **Sintoma**: na cena do terminal de crafting (crafting station), o botão de preencher do EMI não usava os itens guardados no terminal, só os do inventário. Na 1.20.1 isso já funcionava.
- **Causa**: o Tom's 2.4.2 passou a exigir a tela dele com "smart features" ligado para contar o estoque no `getInventory` do handler EMI; a cena usa a `SceneLookupScreen` como janela por trás da página de receita.
- **Decisão**: mixin no `pipinha_cinematic_toms` (config `pipinha_cinematic_toms.emi.mixins.json`) que, só quando a janela é a `SceneLookupScreen` com `CraftingTerminalMenu`, monta o inventário com os slots do menu mais `getStoredItems()` e desenha as marcas de ingrediente faltando com o `handleRecipe` do próprio Tom's. A tela normal do Tom's segue respeitando o botão "smart features" dele (o aviso do mod é que pode pesar).
- **Verificação**: bytecode do `EmiTransferHandler` 2.4.2 e 1.7.1 comparado com `javap`; `getStoredItems()` lê o `itemList` que o `receiveClientNBTPacket` preenche, e o `NetworkHandlerMixin` do addon entrega esse pacote na cena. Build sem erro (`build.sh`), jar 73354 bytes em `mods/`. Pendente teste no jogo.

#### 2026-11-22: saída e clique duplo na crafting station
- **Sintomas**: receita completa podia ficar sem saída para recolher; clique duplo num item da grade não juntava os itens correspondentes até um stack.
- **Causa da saída**: Tom's Storage 2.4.2 passa `null` ao `ResultContainer.setItem` quando a matriz deixa de formar uma receita. Em Minecraft 1.21.1 a lista não aceita `null`; `latest.log` mostra NPE em `CraftingTerminalBlockEntity.onCraftingMatrixChanged`.
- **Decisão**: no addon, trocar esse `null` por `ItemStack.EMPTY`; na grade da cena, reconhecer clique duplo no mesmo slot em 250 ms e encaminhar `PICKUP_ALL` do menu vanilla, que respeita o limite do stack e percorre primeiro os slots da grade.
- **Verificação**: log da sessão confirmou o NPE e stack trace; build do addon e inspeção do jar ficam pendentes nesta entrega. Dono confirma saída e clique duplo no jogo.

#### 2026-11-22: XP por ações culinárias e nautilus recheado
- **Causa**: o XP culinário repetível só cobria a retirada de pratos da panela do Farmer's Delight e cortes confirmados na tábua dele; outras comidas, itens cozidos e o ato de pôr ingredientes em estações não davam XP. A receita do Crabber's Delight usava a tag genérica `c:foods/cooked_fish` para `stuffed_nautilus_shell`.
- **Decisão**: dar 4 XP por item com componente de comida/bebida produzido (inclui saída de forno), 3 por corte confirmado e 1 por ação de inserir item numa estação culinária; o bônus de primeiro prato e moedas fica separado e continua exclusivo do Cozinheiro. A receita do nautilus passa a exigir uma `minecraft:nautilus_shell` e três algas, sem peixe substituto.
- **Verificação**: IDs do prato, casca, tags e tipo de receita conferidos no jar `crabbersdelight-1.21.1-1.3.1.jar`; XP e receita aguardam teste do dono no jogo.

#### 2026-11-20: a pasta da instância é o repositório
- **Causa**: a branch `1.21.1` vivia numa worktree separada (`Pipinha-village-1.21.1`), alimentada por cópia pelo `sync_repo.py`; o que mudava na instância só chegava ao git no próximo sync, e editar a worktree direto deixava as duas fora de passo.
- **Decisão**: a pasta da instância virou a worktree da branch `1.21.1` (arquivo `.git` apontando para `Pipinha-village/.git/worktrees/Pipinha-village-1.21.1`, `git worktree repair`). O `.gitignore` da raiz ignora tudo e libera só o conjunto do `Modpack.zip` (`INCLUDE_DIRS`/`INCLUDE_FILES` do `build_modpack.py`, mesmas exclusões de artefato), `docs`, `tools`, `custom-mods` (fontes dos mods próprios, que não eram versionadas), `AGENTS.md`, `CLAUDE.md`, `HANDOFF.md`, `README.md` e `.gitattributes`. O `sync_repo.py` só faz commit e push, com as travas de tamanho e dado pessoal. A pasta antiga ficou com o `.git` renomeado para `.git.desativado`.
- **Verificação**: `git worktree list` mostra a instância na `1.21.1`; `sync_repo.py --dry-run` lista o que entra, sem arquivo acima de 95 MB nem dado pessoal.

#### 2026-11-20: todo animal do pack é domável (doma universal do Redomesticate)
- **Causa**: na 1.20.1 o Domestication Innovation tornava domáveis axolote, raposa, coelho e sapo (`config/domestication-innovation.toml`). O Redomesticate, que entrou no lugar dele, tem doma universal (todo `Mob` ganha dono, comando e IA de pet), mas só vem com quatro definições (axolote, sapo, coelho, jaguatirica). Lontra, cervo, girafa, gado e quase todo bicho de mod seguiam sem doma, e o guia dizia "não domáveis".
- **Decisão**: cada animal sem doma própria ganha uma definição `redomesticate:taming` em `kubejs/data/society/redomesticate/taming/<grupo>.json`, apontando para a tag `#society:tameable/<grupo>` (entradas com `"required": false`: um id que o mod deixe de registrar não derruba o registro de datapack nem o carregamento do mundo). O item de doma nunca é a comida de cruza do animal, item de uso do Society (ração, balde de leite, tesoura) nem a lista do `animalBreeding.js`, porque a doma gasta o item e cancela o clique. Chance padrão do mod (1 em 3). Entram animais selvagens e de criação; ficam fora peixes, monstros, NPCs (coalas músicos), golens, o allay (dar item é a mecânica dele) e os bichos desligados no pack (javali e peru do Wildernature, aranha saltadora e libélula). Tudo nasce do `content.json` do guia (`taming`), gerado pelo `build_pet_guide.py`, que também escreve as 57 caixas novas do capítulo "Companheiros".
- **Verificação**: bytecode do Redomesticate 2.0.2 lido fora do jogo (`MobMixin` implementa `ITameableEntity` em todo `Mob`; `InteractionHandler` lê o registro `redomesticate:taming`, gasta o item, doma, deixa persistente e aplica `UniversalAIManager`; o clique é cancelado em prioridade NORMAL). Itens e ovos conferidos nos jars, comida de cruza lida nas tags e classes de cada mod. O `petGuideQuests.js` passou a ler o dono pelo `TameableUtils` e a ouvir o clique num listener nativo LOWEST que recebe evento cancelado (`startup_scripts/forgeEvents/petGuideInteract.js`). O `regen_chunks.py` conta `RedomesticateTamed` como animal do jogador. Falta o dono testar no jogo.

#### 2026-11-21: mob hostil só nasce em caverna ou em outra dimensão (pedido do dono)
- **Causa**: o dono achou pillagers no overworld. O `config/incontrol/spawn.json` só barrava acima de y 50 uma lista de mobs vanilla, e só no spawn natural; patrulhas, phantoms, cerco de zumbis, estruturas (posto avançado, cabana de bruxa, mansão) e mobs hostis de mods passavam.
- **Decisão**: `kubejs/startup_scripts/forgeEvents/surfaceHostileSpawns.js` cancela no `FinalizeSpawnEvent` todo mob da categoria MONSTER no overworld a partir de y 50 (afogado a partir de y 30), nos spawns natural, de estrutura, patrulha, spawner, reforço, jóquei e evento. Raid (o jogador começa de propósito), ovo, comando, balde, dispenser, conversão, invocação de mob e trial spawner continuam, e os chefes também. "Caverna" é a mesma linha de y 50 do InControl herdada do pack base. Mobs que já existem não somem; patrulha e mob natural somem sozinhos ao se afastar.
- **Drops**: os itens que dependiam desses mobs já saem dos baús das cidades (membrana de phantom, fragmento de prismarinho, esmeralda, besta e machado no comum; totem, sela e esponja no rico). A membrana, que agora só vem de baú, passou de peso 1 para 3 no pool "mob" (`tools/pack_tools/towns/loot.py` e `sunlitTownsLoot.js`). Garrafa sinistra fica fora de propósito, para não virar gatilho de raid.
- **Verificação**: o coremod do NeoForge 21.1.265 (`finalize_spawn_targets.json`) manda para o evento os `finalizeSpawn` de `NaturalSpawner`, `PatrolSpawner`, `PhantomSpawner`, `VillageSiege`, `Raid` e das peças de estrutura; o cancelamento é respeitado pelo `NeoForgeEventHandler` e pelo `WorldGenRegion`. Mobs de mod com spawn em bioma (Weaver, Chilled, Manaseal Creeper) seguem nascendo nas cavernas do mesmo bioma. SyntaxCheck do Rhino 2101: ok. Chave `SURFACE_HOSTILE_DEBUG` liga uma linha `[surfacehostile]` por minuto no `logs/kubejs/startup.log`. Falta o dono ver no jogo.

#### 2026-11-21: ruas do Lost Cities no modo LEGACY (traçado da 1.20.1)
- **Causa**: o dono viu grama 1 bloco acima em boa parte das cidades, cercas e cercas-vivas desconectadas, móveis soltos em lotes, casas viradas para qualquer lado e quadras sem estrada. O Lost Cities 8.4.6 cria mundo novo com `streetGenerationMode = HIERARCHICAL_GRID_V1` (avenida a cada 8 a 32 chunks, 0 ou 1 rua interna por quadra, "lote aberto" no miolo). O `Solito solamente` gravou esse modo. O lote aberto não é parque (`streetType` não é `PARK`), então o `sunlitTownsLife.js` não rebaixa o gramado dele, e o `sunlitTownsLostCities.js` conta o lote como rua e vira a casa para ele.
- **Decisão**: `sunlit_cozy.json` volta ao `LEGACY` (mesmo `buildingChance` 0,16 da 1.20.1), para o qual os scripts das Sunlit Towns foram feitos. O save só muda com `tools/pack_tools/lc_street_mode.py` e regen das cidades, nunca sozinho (chunk velho e novo não casam na borda).
- **Junto**: consertos de API da 1.21.1 no `sunlitTownsLife.js` que falhavam em silêncio (`finalizeSpawn` de 4 argumentos, `saveWithoutMetadata`/`loadWithComponents` com `registryAccess`, `setLootTable(null)` no limite de loot, waystone sem `getValues().toString()`); flor e pedrinha embaixo de peça de parque saem antes de a coluna descer; gramado sem horta que nunca desceu volta para a fila.
- **Verificação**: strings das classes do LC 8.4.6 (`StreetGenerationMode`, `LostCityWorldGenData`, `BuildingInfo.hierarchicalOpen`), leitura do `.dat` do save e varredura dos `.mca` (lote de 2 chunks com grama em y72 e rua em y71 em -646,586, processado e fora da fila pendente). Falta o dono olhar no jogo depois do regen.

#### 2026-11-25: animal de fazenda, cão, gato e bicho pequeno são domados com carinho (pedido do dono)
- **Causa**: cada animal tinha um jeito próprio de domar (osso, peixe, sementes, petisco do Redomesticate), o que o dono achou divertido, mas tirava o dinamismo. Pedido: animais corriqueiros de fazenda, lobos, gatos e animais menores domados só com carinho; animais maiores, como cavalos, mantêm o jeito convencional. A 1.20.1 não tinha doma por carinho (o carinho do `animalPet.js`/`animalBase.js` de lá só dá afeição), então é funcionalidade nova, não port.
- **Decisão**: um clique com a mão vazia de um jogador real num animal sem dono da tag `#society:tame_by_petting` doma na hora (`kubejs/startup_scripts/petTaming.js`, chamado pelo `petFirstInteraction.js` antes do carinho diário, então o mesmo clique doma e faz o carinho do dia). `TamableAnimal` (lobo, gato, papagaio, shiba, foxhound, cão do Wildernature, pato, ganso, corvo, bichos do Critters) usa o `tame(player)` vanilla, com o avanço de doma; o resto recebe o dono universal do Redomesticate com os mesmos passos da doma por item dele (comando WANDER, persistente, `applyPetAI`). A doma convencional desses 65 animais sai: eles deixam os grupos `taming` do `content.json`, as 4 definições que vêm no jar do Redomesticate (axolote, sapo, jaguatirica, coelho) são sobrepostas por `kubejs/data/redomesticate/redomesticate/taming/` apontando para a tag vazia `#society:no_taming`, e item de doma em `TamableAnimal` selvagem (qualquer item fora guia, name tag, tesoura, escova, balde, laço, ovo de spawn e itens `society:`) ou peixe em jaguatirica selvagem é recusado com aviso na barra de ação. Ficam com a doma convencional as montarias (cavalo, burro, mula, lhamas, camelos, náutilos, happy ghast, strider, frostbiter, cochonilha do Atmospheric), os bichos grandes (ursos, panda, sniffer, golfinho, bisão, cervos, elefante, girafa, hipopótamo, leão, casuar, toretoise, javali do Youkai, escorpião) e os músicos do Fauna and Orchestra, cuja doma pelo instrumento é o conteúdo do mod. A lista mora em `content.json` (`tame_by_petting`) e o `build_pet_guide.py` gera a tag, as sobreposições e os textos do capítulo "Companheiros".
- **Verificação**: fora do jogo. Bytecode conferido: `TamableAnimal.tame(Player)`, `Fox.setSitting`, `Mob.setPersistenceRequired`, `EntityInteract.setCancellationResult` (NeoForge 21.1.265) e, no Redomesticate 2.0.2, os métodos públicos do `MobMixin` (`redomesticate$setTame`, `redomesticate$setTameOwnerUUID`, `redomesticate$setCommand`), `UniversalAIManager.applyPetAI` e a sequência do `InteractionHandler`; superclasse de cada bicho de mod lida nos jars. Sintaxe dos scripts conferida com esprima. Falta o dono testar no jogo.

#### 2026-11-26: todo animal domado alterna entre seguir, ficar e passear, e some na montaria (pedido do dono)
- **Causa**: só o cão tinha os dois sistemas. O ciclo seguir/ficar/passear do Redomesticate (comandos trinários) vale só para a tag `redomesticate:command_whitelist`, que no jar traz lobo, gato, papagaio, raposa, axolote, sapo, jaguatirica, coelho e bichos de mods ausentes; os outros só sentavam ou seguiam. O sumir na montaria e o voltar aos pés do dono (`zz_port_globals_misc.js`, `global.sunlitDogFollowTick`) olhava uma lista fixa de cinco cães. O guia ainda mandava agachar para trocar o comando, mas o mod exige o clique sem agachar.
- **Decisão**: o `build_pet_guide.py` gera `kubejs/data/redomesticate/tags/entity_type/command_whitelist.json` (`replace: false`, entradas opcionais) com todo animal domável do guia menos a lista `command_exclude` do `content.json`: montarias cujo clique de mão vazia é montar (porco, strider, elefante, girafa, frostbiter, cochonilha, náutilo, happy ghast; cavalos, burros, mulas, lhamas e camelos o mod já ignora), o allay e os músicos do Fauna and Orchestra (o clique de mão vazia devolve o instrumento). O sumir/voltar passa a valer para todo mob domado do dono (`TameableUtils.isTamed`/`getOwnerUUIDOf`): da lista de comandos só quem está em seguir (comando 2, quem passeia fica); fora dela, `TamableAnimal` que não está sentado. Nunca entra cavalo, mob com passageiro (a própria montaria), passageiro ou mob na guia. A chave de dados `sunlitHiddenDogs` foi mantida para não perder bichos guardados.
- **Verificação**: fora do jogo. Bytecode do Redomesticate 2.0.2 (`InteractionHandler`: dono, mão vazia, sem agachar, tipo na tag, não `AbstractHorse` -> `playerSetCommand`; `TamableAnimalMixin` prende o sentar ao comando; `PetCommand` WANDER 0, SIT 1, FOLLOW 2; `MobMixin.redomesticate$getCommand`) e do Fauna and Orchestra 3.1.1 (`MusicalEntity.mobInteract`, mão vazia com instrumento) lidos com `javap`. Sintaxe dos scripts conferida. O carinho do dia (`petFirstInteraction.js`, HIGHEST, cancela) continua sendo o primeiro clique. Falta o dono testar no jogo.

#### 2026-12-06: modo do pet passa do clique com a mão vazia para a roda do mouse (pedido do dono)
- **Causa**: o clique com a mão vazia num pet domado do dono trocava o modo (seguir, ficar, passear) e rolava a barra de itens quando o dono queria só trocar de modo, com o clique também usado para montar.
- **Decisão**: rolar a roda com a mira num pet do dono a até 4 blocos, sem tela aberta, troca o modo (cima avança, baixo volta) e não muda o slot da barra. O cliente manda o pedido pelo canal `society.pet_mode_wheel` e o servidor confere dono e distância. O clique com a mão vazia é cancelado só para pets do dono (`kubejs/startup_scripts/forgeEvents/petFirstInteraction.js`), mantendo carinho e corações. Montaria e cavalos não entram.
- **Verificação**: fora do jogo. Checagem de sintaxe com `node --check`, `find_dup_toplevel.js` sem duplicatas, `find_nested_const.js` sem hits nos arquivos alterados. Falta testar no jogo.

#### 2026-12-06: roda do mouse não troca mais o slot da barra no mundo; modo do pet a até 5 blocos (pedido do dono)
- **Causa**: a primeira versão nunca funcionou (`distanceTo` ambíguo no Rhino lançava antes do `setCanceled`, ver [[erros-comuns]]). Ao testar, o dono pediu que a roda não troque o slot nem sem pet na mira, e que o alcance seja 5 blocos.
- **Decisão**: sem tela aberta e fora do espectador, a roda sempre é cancelada; só troca o modo quando a mira está num pet do dono a até 5 blocos dos olhos. A mira do vanilla só pega entidade a até 3 blocos, então o cliente lança o próprio raio (`global.petModeTarget`), parado por blocos. O handler roda em prioridade `LOWEST`, para atalhos de outros mods com a roda (Create, mochilas) que cancelam o evento antes continuarem funcionando. O servidor aceita até 6 blocos entre as entidades, por causa da diferença entre olho e pé. A barra de itens fica nas teclas 1 a 9 (`atalhos.md`).
- **Verificação**: fora do jogo. Overloads de `AABB`, `Vec3` e `Entity` lidos no jar do cliente 1.21.1 (nenhuma chamada nova é ambígua), `node --check` e checadores de `const` aninhado e duplicatas. Falta o dono testar no jogo.

#### 2026-12-06: andar de cima em balanço ganha troncos de apoio, também nas casas já geradas (pedido do dono)
- **Causa**: casa de vila com andar de cima projetado sobre ar ficava sem apoio visível, e o dono achou feio.
- **Decisão**: em vez de fechar o térreo, o andar de cima ganha postes de madeira dos suportes nas pontas da borda externa e a cada 3 blocos. `overhang_posts.py` aplica no datapack e `retrofit_posts.py` aplica nos saves, só em célula que era ar ou `*_support`.
- **Verificação**: fora do jogo. Dry run e cópia do save `Solito solamente`: 60 chunks casados, 12 casas, 172 postes, 0 ambíguos. Segunda execução colocou 0 postes. Conferido que só mudaram células de ar ou `*_support`. Teste no jogo é do dono.

#### 2026-12-16: criativo libera as opções de geração de mapa em Criar Mundo (pedido do dono)
- **Pedido**: ao trocar para o modo criativo na tela de Criar Mundo, o jogador deve ver as opções de geração de mapa normalmente; antes todo mundo ficava preso no preset do pack.
- **Antes**: o layout do FancyMenu (`config/fancymenu/customization/create_world_screen_layout.txt`) escondia sempre os botões Tipo de Mundo e Personalizar, e `startup_scripts/forgeEvents/worldCreationLock.js` voltava o tipo para `minecraft:normal` a cada frame e desativava o botão Cities do Lost Cities (aba Mais).
- **Decisão**: o layout do FancyMenu não mexe mais nesses botões; o script decide pelo modo da tela. No criativo (e no tipo Depuração, que só se escolhe a partir do criativo) os botões aparecem, o tipo não é forçado e o botão Cities fica ativo. Em Sobrevivência e Hardcore continua o preset do pack. Ao sair do criativo na tela, o tipo volta para Padrão e o perfil do Lost Cities é resetado com o mesmo `LostCitySetup.CLIENT_SETUP.reset()` que o mod roda ao abrir a tela. A dificuldade continua travada em Difícil em todos os modos.
- **Reverter**: tirar `"CREATIVE", "DEBUG"` de `UNLOCKED_GAME_MODES` no script (o layout do FancyMenu não precisa voltar, o script esconde os botões sozinho).

#### 2026-12-16: cidades sem farmland (pedido do dono)
- **Pedido**: nenhuma construção do Lost Cities com farmland; as que são pequenas hortinhas deixam de existir e o resto vira caminho, o mesmo bloco que a pá faz na grama.
- **Antes**: 206 paletas do datapack `sunlit_towns` tinham farmland (hortas de parque, lotes da fazenda grande, quintal das casas `vila_*`, topo do `hotelc` e mais 4 prédios), com plantação em cima, e o `sunlitTownsLife.js` replantava a horta ao povoar o chunk.
- **Decisão**: os parques `horta`, `horta_graos`, `horta_mista`, `horta_sobrevivencia` e `vinhedo` (com as rotações) saíram dos sorteios de parque dos 7 citystyles. Toda outra farmland virou `minecraft:dirt_path`, e a plantação que só existe em farmland virou ar (a parreira do Vinery é `BushBlock` e não fica em caminho; a parreira do topo do hotel, em grass slab, ficou). O replantio de hortas saiu do `sunlitTownsLife.js`. Passo novo `tools/pack_tools/towns/no_farmland.py`, que roda depois do `complexes.py` e é conferido pelo `validate.py`. Para o vinhedo, valeu a opção recomendada (tratar igual às hortas), escolhida sem resposta do dono.
- **Reverter**: `git revert` do commit; o `no_farmland.py` sai da sequência do README e as duas checagens dele saem do `validate.py`.

#### 2026-12-16: cidades sem posto de gasolina (pedido do dono)
- **Pedido**: tirar o posto de gasolina das cidades do Lost Cities.
- **Antes**: os prédios `sunlit:gasstation/main`, `/90`, `/180`, `/270` e o multibuilding `sunlit:multi_gasstation` estavam nos sorteios de 4 citystyles (`vila`, `centro`, `industrial`, `hoteis`), herança do DeceasedCraft que não combina com o pack.
- **Decisão**: as 14 entradas saíram dos seletores `buildings` e `multibuildings` desses citystyles (os pesos são relativos, o sorteio se redistribui entre os outros prédios). O `convert.py` legado foi alinhado. Os arquivos de prédio, parte e paleta do posto ficaram no datapack sem uso, para a reversão ser só voltar as entradas.
- **Vale para**: chunks gerados depois disso; posto que já existe num save só sai com o regen das cidades.
- **Reverter**: `git revert` do commit, ou devolver as entradas aos 4 citystyles.

#### 2026-12-16: cidades raras e espaçadas em mundo novo (pedido do dono)
- **Pedido**: "Há muitas cidades... eu quero explorar mais é biomas, eu quero que um mapa gere raramente cidades, elas devem spawnar ao menos 2 mil blocos de distância uma da outra."
- **Antes**: o Lost Cities 8.4.6 sorteia centro de cidade em cada chunk (`cityChance` 0,004 no `sunlit_cozy`, sem a seed do mundo), o que dava um centro a cada ~250 blocos e cidades encostadas. Não existe opção de distância mínima, e o planejador de rodovias (`ApproximateCityPotential`) tem uma cópia própria desse sorteio.
- **Decisão**: mod próprio `pipinha_cityspacing` 1.0.0 (mod id `pipinha_cityspacing`, depende de `lostcities`), com mixin em `City.isCityCenter` e em `ApproximateCityPotential.isCityCenter(II)`. O mundo vira uma grade de células de 200 chunks (3200 blocos); cada célula tem no máximo um centro, sorteado pela seed numa janela de 50 chunks, com 75% de chance de ter cidade. Isso garante pelo menos 150 chunks (2400 blocos) entre centros, ou seja, pelo menos 2000 blocos entre as bordas de duas cidades (alcance máximo de uma cidade: 0,7 x 260 + 16 blocos). A célula do 0,0 sempre tem cidade, a até ~400 blocos da origem por eixo, para o jogador ter lojas perto do spawn (opção recomendada, escolhida sem resposta do dono). Vale só para perfil com `worldStyle` `sunlit:towns`, paisagem normal e `cityChance` > 0; o mundo de ilhas flutuantes e os perfis de outros estilos seguem o Lost Cities puro. Casas isoladas (scattered) ficaram como estão (opção recomendada).
- **Saves antigos**: o mod grava `data/pipinha_cityspacing.properties` no save ao abrir. Mundo criado com o mod recebe `enabled=true`; mundo que já existia recebe `enabled=false` e mantém o sorteio antigo, para chunk novo não cortar cidade na borda do que já foi gerado.
- **Ajuste**: `config/pipinha_cityspacing.properties` (`minGapBlocks`, `jitterBlocks`, `cellCityChance`), lido ao iniciar o jogo.
- **Menu inicial**: linha "Cidades raras" em Novidades nos 4 idiomas.
- **Verificação**: fora do jogo. `javap` das classes do LC 8.4.6 (assinaturas e chamadas de `isCityCenter`, `getCityFactor`, construtores de `ApproximateCityPotential`), build no container JDK 21, `unzip -t`, `ranges.py` e `mixscan.py` sem problema no jar novo, simulação da grade em 3 seeds (menor distância entre centros 2401 blocos, cidade da origem sempre presente). Falta o dono olhar no jogo.
- **Reverter**: tirar `mods/pipinha_cityspacing-1.0.0.jar` (mundos criados com ele passam a gerar chunks novos com o sorteio antigo), ou `enabled=false` no `data/pipinha_cityspacing.properties` do save.

#### 2026-12-16: leva de geração de mundo (BOP, Oh The Biomes We've Gone, Better Caves) e harmonização das madeiras e frutas
- **Pedido**: "Eu adicionei bastante mods que mexem na geração do mundo". O dono pôs em `mods/` em 2026-12-15 (01:11 a 01:55) seis jars, registrados pelo protocolo de mods.
- **Mods novos** (`novo_1.21.1` em `../migracao/mods_instalados.tsv`): Biomes O' Plenty 21.1.0.14 (`biomesoplenty`, exige GlitchCore e TerraBlender), Oh The Biomes We've Gone 2.6.4 (`biomeswevegone`, exige TerraBlender, CorgiLib, Oh The Trees You'll Grow e GeckoLib) e YUNG's Better Caves 3.1.7 (`bettercaves`, exige YUNG's API 5.1.9). Dependências novas (`dependencia_nova`): TerraBlender 4.1.0.8 (`terrablender`), CorgiLib 5.0.0.10 (`corgilib`) e Oh The Trees You'll Grow 5.3.6 (`ohthetreesyoullgrow`). GlitchCore, GeckoLib e YUNG's API já estavam no pack. Total: 427 jars.
- **Every Compat**: os módulos do Chipped e do Rechiseled seguem no blacklist de `config/everycomp-hazardous.toml` (registro acima, mundo novo não abria com as madeiras novas). Nada mudou ali.
- **Harmonização** (cada item novo segue a equivalente do pack):
  - Madeiras: os 39 tipos (13 do BOP, 26 do BWG) têm tronco e tronco descascado em `global.logs` (`globalRegistry.js`), 3 moedas como os troncos de mod, 6 nos mágicos (magic, umbran, empyreal, blue/green enchanted, spirit), 16 no hellbark (Nether, como crimson) e 2 no dead; os troncos crus entram em `society:raw_logs` (lenha do Meadow, tora tratada do Create, quadro de recompensas).
  - Extrator de seiva (`tapper.js`): pinheiro e abeto dos dois mods dão piche de pinho, bordo dá xarope de bordo e salgueiro dá xarope místico, com as folhas do próprio mod. Tronco de cogumelo (`mushroomLog.js`): pinheiro e bordo dão cogumelo marrom, abeto, palmeira, sakura e white mangrove dão cogumelo vermelho, aspen dá colônia marrom e holly dá toadstool, como as espécies equivalentes.
  - Comidas do BWG: mirtilo vale 24 como o `society:blueberry` (família `forge:fruits/blueberries`, grupo `blueberry` do `normalizeDuplicateItems.js` e `sunlit:compat/blueberry`), maçã verde 8 como a maçã, fruta de iúca 8 como a do Atmospheric, frutas de baobá e de alma 16, oddion 12 (preço da cebola, sem entrar na família da cebola), puffball 8 e abóbora pálida 80 (`globalRegistryAddonFoods.js`); tortas 87, assados 24, sopa de oddion 72, ensopado de puffball 16 e suco de babosa 60 (`globalRegistryFoodPrices.js`). Desidratador, conserva e barril de vinho tratam mirtilo, maçã verde e iúca como as equivalentes; a semeadora tira sementes da abóbora pálida.
  - Estações: mirtilo do BWG no bônus de verão e maçã verde no de outono (`handleSeasonTags.js`, como as equivalentes). As 59 mudas do BOP e do BWG crescem o ano todo, como toda muda de mod no pack (o jar delas traz tags de estação próprias). Os cultivos do BWG (oddion, mirtilo, abóbora pálida, glowcane) ficam com as estações que o próprio BWG define.
  - Estruturas: o Moog's Voyager da 1.21 escolhe bioma por tags comuns (`#c:is_overworld` e afins), que BOP e BWG já preenchem. As tags `mvs:has_structure/*` em `kubejs/data/mvs` são do port da 1.20.1, usam o namespace antigo `byg:` e o MVS 5.1.3 não lê mais; ficaram como estavam.
- **Menu inicial**: BOP + BWG numa linha e Better Caves em outra, em Novidades nos 4 idiomas; README e READ_FIRST (en e pt) citam os biomas e as cavernas junto do Terralith. Bibliotecas não entram no menu.
- **Verificação**: `unzip -t` dos 6 jars (íntegros), `neoforge.mods.toml` lido (mod id, versão, dependências atendidas), `ranges.py` só com os 3 avisos antigos, `mixscan.py` sem nenhum dos jars novos. O `latest.log` de 2026-12-15 01:42 já tinha BWG, Oh The Trees, CorgiLib e TerraBlender no Mod List (483 mods) sem erro de carregamento deles; BOP e Better Caves entraram depois dessa sessão e ainda não foram vistos rodando. Todo id usado na harmonização foi conferido nos jars (`check_ids.py` sem id do BOP/BWG faltando) e os scripts passam no `node --check`.
- **Reverter**: tirar os 6 jars de `mods/` (TerraBlender e CorgiLib só servem a eles) e as linhas marcadas "Biomes O' Plenty and Oh The Biomes We've Gone" / "Oh The Biomes We've Gone" nos scripts citados. Mundo já gerado com esses biomas perde os blocos deles.

#### 2026-12-16: tipo de mundo Ilhas Flutuantes (pedido do dono)
- **Pedido**: mundo só de ilhas flutuantes no vazio, com cidades do Lost Cities e estruturas, ilhas divididas por bioma (no máximo 2 por ilha), de arquipélagos e ilhotas a ilhas gigantes, com altura para cavernas; kit de 3 levitite e 1 "skybound anchor" no mundo novo; Artesã vendendo os dois.
- **Achado**: o Aeronautics 1.3.3 não tem tipo de ilhas (os presets do Simulated são `Airship Ready`, superplano, e `End Sea`, vazio) e nenhum jar instalado tem "skybound anchor". O perfil `floating` do Lost Cities só faz a cidade não descer até o bedrock: o terreno de ilhas precisa vir do gerador.
- **Decisão**: tipo de mundo próprio `pipinha:ilhas_flutuantes` (nome "Ilhas Flutuantes" nos 4 idiomas, `kubejs/assets/pipinha/lang`), num datapack global `moonlight-global-datapacks/pipinha_ilhas` (Moonlight registra a pasta como fonte `DEFAULT`, que entra sozinha já na tela Criar Mundo). Gerado por `tools/pack_tools/gen_ilhas_flutuantes.py`; `ilhas_preview.py` simula a máscara (Perlin com as oitavas do Minecraft) para calibrar.
  - Terreno: máscara em 3 escalas (gigantes até ~630 blocos, médias de 40 a 160, ilhotas em arquipélagos) e uma região lenta que alterna zonas de ilhas grandes e de arquipélago; superfície entre y 60 e 150 (pressão do ar normal para os dirigíveis), fundo em tigela de até ~110 blocos nas gigantes, nada abaixo de y -56. Cavernas pela fórmula do overworld (queijo, espaguete, noodle, entradas) só a mais de ~12 blocos do topo e do fundo; Better Caves soma os carvers dele. Sem mar (`sea_level` -64, aquíferos desligados): água vem das nascentes e do balde. Desde 2026-12-17 há lagos, poças de caverna e cachoeiras (registro desse dia).
  - Biomas: mesma fonte multi-noise do overworld (Terralith e as regiões do TerraBlender de BOP e BWG, com as regras de superfície deles). O clima é 3 a 8 vezes mais largo que o normal e cada fronteira da tabela do Terralith vira uma fenda de vazio de ~10 a 15 blocos, então a ilha se divide no limite do bioma. Simulação em 6 km: 22,7% de terra, 65 de 76 ilhas grandes com 1 clima, 8 com 2, 3 com 3 (onde uma borda de região do TerraBlender cruza, que a máscara não enxerga). `depth` do bioma é 0 na superfície da ilha e cresce para baixo (biomas de caverna dentro das ilhas).
  - Estruturas: um modificador do Lithostitched (`set_structure_spawn_condition`, `height_filter` em `WORLD_SURFACE_WG` >= -48) barra estrutura cuja coluna seja vazio, senão vila e afins nasceriam no fundo do mundo. Vale para todos os mundos (no mundo normal a superfície nunca fica abaixo de -48) e o Lithostitched embrulha cada estrutura num `DelegatingStructure`; ficam de fora stronghold (anéis fixos, acesso ao End: no mundo de ilhas ele fica flutuando entre y -63 e -10) e as do Nether e do End.
  - Cidades: perfil `pipinha_ilhas` do Lost Cities (cópia do `sunlit_cozy`, estilo `sunlit:towns`, `landscapeType` floating, `cityAvoidVoid`, raio 60 a 140, `cityChance` 0,0006, sem rodovias nem pilares). O `pipinha_cityspacing` não vale aqui (só age com paisagem normal) e ficou assim de propósito: na grade de 3,2 km quase todo centro cai no vazio e as cidades sumiriam. Com 0,0006 uma ilha grande de ~320 blocos tem cerca de metade de chance de ter cidade e a média fica em uma cidade a cada ~1,5 km.
  - Tela Criar Mundo (`worldCreationLock.js`): fora do criativo o botão Tipo de Mundo alterna Padrão e Ilhas Flutuantes; escolher Ilhas seleciona o perfil `pipinha_ilhas` (`GuiLCConfig.selectProfile`), sair dele limpa a escolha. O reset ao sair do criativo passou a limpar também `Config.profileFromClient` (só a tela era limpa e o perfil escolhido no criativo seguia para o mundo).
  - Kit e loja: no lugar do "skybound anchor" vai o Gyroscopic Propeller Bearing do Aeronautics, o bloco que nivela o barco (opção recomendada, escolhida sem resposta do dono). `islandStartKit.js` dá 3 levitite e 1 bearing no primeiro login em mundo de ilhas (stage `pipinha_ilhas_kit`, log `[islandkit]` com a altura do chão sob o jogador). A Artesã já vendia o bearing por 4 cogs (256) e passou a vender levitite por 1 coroa (512): pela cascata da loja (8 pós de end stone, 4 pepitas de zinco, 2 etapas de mistura aquecida e a cristalização) dá ~420, arredondado para cima pelo acesso ao End.
- **Reverter**: apagar `moonlight-global-datapacks/pipinha_ilhas` (mundo de ilhas já criado deixa de abrir), `config/lostcities/profiles/pipinha_ilhas.json`, `islandStartKit.js`, a troca de `librarian_aeronautics_levitite` e voltar o `worldCreationLock.js`.

#### 2026-12-22: campo sem vilinhas do Lost Cities, só casa solta rara (pedido do dono)
- **Pedido**: "Só quero que as cidades gigantes [...] sejam construções do lost cities, do contrário até pode haver uma casa ou outra perdida [...], mas não bairros, casinhas, vilinhas".
- **Achado**: o `scattered` do `sunlit:towns` tinha áreas de 7x7 chunks, chance 0.7 (x2.5 no `sunlit_cozy`) e `weightnone` 25: ~89% das áreas de 112 blocos ganhavam uma estrutura, quase metade delas grupos (multibuildings `multi_farmhouse1`, `multi_cabin1..3`, `multi_campsite1`, `multi_porto`, `fazenda_grande`). Regra conferida no `gen/Scattered.java` do LC 8.4.6 (CFR): uma estrutura no máximo por área, sorteio `nextFloat() < chance * scatteredChanceMultiplier`, depois peso contra `weightnone`.
- **Decisão**: a lista fica só com as 6 casas de 1 chunk (`scattered_cabin_1..3`, `scattered_treehouse_1`, `scattered_foodtruck_1`, `villager_1`), áreas de 24x24 chunks, chance 0.15 e `weightnone` 0. No Padrão dá 37,5% por área de 384 blocos (uma casa a cada ~630 blocos em média); nas Ilhas Flutuantes 15% por área, só quando o ponto cai em ilha. Os perfis não mudaram. Os grupos continuam dentro das cidades (citystyles). Substitui o "casas isoladas ficaram como estão" do registro de 2026-12-16 (cidades raras).
- **Ferramenta**: `tools/pack_tools/towns/countryside.py` (com `--check`), no pipeline depois do `complexes.py` e do `cozy_expansion.py`, que voltam a pôr grupos na lista.
- **Saves**: vale para chunks novos. O que já foi gerado fica; uma estrutura cortada na borda do território já explorado pode ficar pela metade, porque a grade de áreas mudou.
- **Reverter**: restaurar pelo git `moonlight-global-datapacks/sunlit_towns/data/sunlit/lostcities/worldstyles/towns.json` e tirar o `countryside.py` do pipeline.

## Anotações

> Registros de 2026-10-02 a 2026-11-03 foram resumidos. O texto completo continua na 1.20.1 de origem, somente para leitura.
**Dropadas por dependerem de mod que saiu do pack:**

- Decisão de mapa duplo (JourneyMap, JMI, Xaero's World Map): o FTB Chunks é o único mapa.
- ConstructionSticks e animal_pen.
- V-Minus e a recarga por dimensão.
- Botania, Splendid Slimes e Splendid Cogs (saíram em 2026-11-12, com registro próprio).
- Better Days, que nunca foi instalado.
- Not Enough Animations, trocada por Punchy Moves.
**Ainda em aberto:**

- Preços das vagas do Cristal da Ambição e o ritmo de XP da Mercantil e das Especialidades.
- Lista de mods "fora" da migração pode mudar conforme a checagem avança.
- Os registros com **a portar** precisam de porta na 1.21.1 antes de valer.

#### 2026-11-29: máquinas da Artesã sem a trava da Sala da Caldeira (pedido do dono)
- **Causa**: Roda d'água, Roda d'água grande, Rolamento de moinho, Motor a vapor, Rolamento mecânico, Rolamento de relógio e Montador de carrinho pediam `boiler_room_complete`. A Society Trading tira a troca travada da lista (`ShopData.getFilteredTrades` antes da busca), então a busca não achava nada.
- **Decisão**: as 7 trocas de `kubejs/data/society_trading/shops/librarian.json` ficam sem `stage_required`. Os preços não mudaram.

#### 2026-11-29: RAM do pack (pedido do dono)
- **Decisão**: ModernFix com `mixin.perf.dynamic_resources=true` (modelos sob demanda) e `mixin.perf.deduplicate_location=true` em `config/modernfix-mixins.properties`. Heap e flags da JVM ficam no perfil do CurseForge, que o dono ajusta (o launcher aberto sobrescreve `minecraftinstance.json`).
- **Como medir**: F3 (linha "Mem", pico depois de uns 10 min andando) e Monitor do Sistema; `/spark heapsummary` para ver o que ocupa o heap.
- **Reverter**: apagar as duas linhas do ModernFix se aparecer modelo ou textura errada.


#### 2026-12-05: resource packs pesados desligados por padrão (pedido do dono)
- **Por quê**: otimização. O dono desligou os packs no jogo e pediu que esse estado virasse o padrão distribuído.
- **Decisão**: ficam fora da lista do `options.txt` e renomeados para `.zip.disabled` em `resourcepacks/`: os 9 Excalibur (`Excalibur_V26.3_01`, Create-6 Addon, Lootr, Sophisticated, Supplementaries, Tom's Simple Storage, Twigs, Vinery, `excalibur_ftbsuite`), `FarnersDelightExcaliburSupport`, `FreshAnimations_v1.10.4`, `FA+Classic_Horses`, `Fresh Moves v3.1` e `Fancy Crops`. O shader `EclipseShaders.zip` também virou `.disabled` (o Iris já estava sem shader selecionado). O Jade passou do tema `jade_excalibur:excalibur` para `jade_stardew:stardew_valley`.
- **Padrão**: `options.txt`, `tools/pack_tools/options_canonical.txt`, `packs_canonical.txt` e `atalhos.md` saem do `options.txt` do dono de 2026-12-05 (30 packs ativos). Os `.disabled` seguem no repositório e no `Modpack.zip`; o jogo não lista esses arquivos, e o jogador que quiser um deles tira o `.disabled` e ativa no menu.
- **Reverter**: tirar o `.disabled` do arquivo, ativar no menu de resource packs com o jogo aberto, fechar e rodar `restore_options.py --save` e `--md`.
- **Atualização 2026-12-06**: o dono religou `FreshAnimations_v1.10.4`, `FA+Classic_Horses-v1.5`, `FA-Objects-v2.1.3` e `§l3D§f+Ladders+v1.2(mc-1.21)` e pediu que isso virasse o padrão. `options_canonical.txt`, `packs_canonical.txt` e `atalhos.md` regenerados do `options.txt` dele (34 packs ativos). Os demais da lista acima seguem `.disabled`.
- **Atualização 2026-12-13**: os packs pesados voltaram de `.zip.disabled` para `.zip` (ficam disponíveis no menu do jogo) mas continuam **fora** da seleção do `options.txt`; a seleção subiu de 34 para **38** com `Better+Lanterns`, `Drigo-3D-Lantern-s-x-Punchy`, `farmers-delight-x-punchy` e `scholar:chiseled_bookshelf_colored_books`. Padrão regenerado por `restore_options.py --save` e `--md` (ver `decisions.md`, 2026-12-14).

#### 2026-12-05: terminal de crafting do Tom's fica com o visual Excalibur sem o resource pack (pedido do dono)
- **Por quê**: a grade 3x3 da cena do `pipinha_cinematic_toms` (`TerminalGrid`: `CELL`, `GRID_X`, `GRID_Y`, `RESULT_X`) foi medida sobre a frente do terminal do `Excalibur Tom's Simple Storage 1.3`. A frente do jar 2.4.2 tem outro desenho (grade pequena embaixo), e com o Excalibur desligado por padrão a cena ficaria fora da textura.
- **Decisão**: o conjunto do terminal de crafting vai para `kubejs/assets/toms_storage/` (carregado sempre, acima dos jars): `models/block/crafting_terminal.json` (modelo do Excalibur) e `textures/block/crafting_terminal_front.png` (idêntica à do pack). A lateral (`terminal_side`) e o fundo (`inventory_block`) do Excalibur entram como `crafting_terminal_side.png` e `crafting_terminal_back.png`, só referenciados por esse modelo, para não mudar o terminal de armazenamento nem os cabos e conectores. O item usa o mesmo modelo (o modelo de item do jar herda o de bloco).
- **Fora**: a tela (`textures/gui/crafting_terminal.png`), o terminal de armazenamento e o resto do Excalibur do Tom's seguem só no `.disabled`.
- **Ao atualizar o Tom's ou o pack**: se o jar mudar a geometria do modelo ou o Excalibur mudar a frente, conferir as constantes do `TerminalGrid`.

#### 2026-12-05: Spatial GUI só nas telas sem cena do Cinematic (pedido do dono)
- **Como o Spatial GUI escolhe**: `shouldHookScreen` compara o nome completo da classe da tela (`getClass().getName()`, igual exato) com `disabledScreens` antes de tudo; depois vêm `inventory` (inventário), `containers` (qualquer `AbstractContainerScreen`), `pauseScreen`, `enabledScreens` e `allScreens`. Não há filtro por bloco nem por menu, e os perfis de `config/spatial-gui/profiles.json5` só mudam posição e escala.
- **Decisão**: `config/spatial-gui.json5` ganha em `disabledScreens` as telas das estações com cena: `CraftingScreen`, `FurnaceScreen`, `SmokerScreen`, `BlastFurnaceScreen`, `EnchantmentScreen`, `AnvilScreen`, `GrindstoneScreen`, `SmithingScreen`, `StonecutterScreen`, `LoomScreen`, `CartographyTableScreen`, `BrewingStandScreen`, `CrafterScreen`, `LecternScreen`, `BeaconScreen` (vanilla, `[vanilla]` de `cinematic_stations-client.toml`), `CookingPotScreen` (Farmer's Delight), `CopperPotScreen` (Miner's Delight), `OvenScreen` e `VatScreen` (Cultural Delights), e `StorageTerminalScreen`/`CraftingTerminalScreen` do Tom's (o `pipinha_cinematic_toms` registra cena para os dois terminais). Fogueira, jukebox e estante entalhada não abrem tela. As mesmas 15 vanilla saíram de `enabledScreens`, para a lista não se contradizer. Baús, funil, ejetor, shulker, mercador, inventário, livros e visualizadores de receita seguem com o Spatial GUI.
- **Por quê pela tela**: durante a cena o Cinematic cancela a abertura da tela vanilla e desenha a `SceneScreen` (um `Screen` simples, fora de `containers`); a tela vanilla só aparece quando a cena não roda, e aí o Spatial GUI ficaria por cima da câmera da cena.
- **Limite**: o filtro é por classe, então a mesma tela aberta sem bloco (terminal sem fio do Tom's) também fica plana.
- **Estação nova no Cinematic**: pôr o nome da classe da tela dela em `disabledScreens` (o nome aparece em `seenScreens` depois de abrir a tela uma vez).

#### 2026-12-06: menos RAM fora do heap (pedido do dono)
- **Sintoma**: o processo do jogo passava de 16 GB. O perfil estava em `-Xmx8064m` (o dono contava com 6 GB), com o G1 sem nenhum ajuste para devolver heap ocioso, e a memória nativa (glibc, mods com código nativo, driver) fica fora do `-Xmx`.
- **Decisão**: perfil do CurseForge (`minecraftinstance.json`, editado com o app fechado) com 6144 MB e `javaArgsOverride` = `-XX:+UseG1GC -XX:G1PeriodicGCInterval=30000 -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=30 -XX:+UseStringDeduplication`: o G1 continua sendo o coletor (o avançado saiu em 2026-10-14) e passa a devolver ao sistema o heap que não usa. Nesta máquina, `flatpak override --user --env=MALLOC_ARENA_MAX=2 com.overwolf.curseforge` limita as arenas do malloc da glibc (com 12 núcleos podem chegar a 96 arenas de 64 MB, memória nativa que o `-Xmx` não controla). Flags conferidas com `java -version` no Java 21.0.13 do CurseForge.
- **Fora do pack**: a variável do flatpak e o perfil valem só na máquina do dono; o `Modpack.zip` não leva flags de JVM.
- **Como medir**: memória do processo `java` no Monitor do Sistema e linha "Mem" do F3 depois de uns 10 min andando. Se o heap ficar acima de ~90% com travadas de GC, subir o perfil para 6880.
- **Reverter**: perfil de volta a 8064 MB sem argumentos de Java; `flatpak override --user --unset-env=MALLOC_ARENA_MAX com.overwolf.curseforge`.

#### 2026-12-06: contratos do Quadro de Recompensas pela profissão (pedido do dono)
- **Sintoma**: os contratos do quadro pediam matar mobs e itens de vila. O Bountiful 8 carregava os decrees próprios (armorer, butcher, cleric etc.) porque a exclusão `bounty_decrees/bountiful/*` da 1.20.1 não veio no config novo, e decree em branco (o da missão do quadro) era revelado por aldeão próximo como um desses.
- **Decisão**: `config/bountiful/bountiful.json` volta a excluir `bounty_decrees/bountiful/*`. Ao abrir o quadro, `updateBountyBoard.js` reescreve todos os decrees dele (inclusive os em branco) com os da profissão de quem abriu: agricultor `farming`, rancheiro `husbandry`, pescador `fishing`, vinicultor `vinicultura`, cozinheiro `cooking`. Sem profissão, vale o decree da estação atual (colheitas e peixes da estação, como na 1.20.1). Com vagas extras, entram os decrees de todas as profissões.
- **Pools por profissão** (`tools/dataport/bounty_profession_pools.py`, idempotente): `farming_objs_shipping` ficou só com colheitas e frutas; leite, lã fina e trufa foram para o novo `husbandry_objs`, junto com maioneses, queijos, lã merino e óleo de trufa do `artisan_objs`; as bebidas do `artisan_objs` formam o `vinicultura_objs`; crustáceos foram para `fishing_objs`; prato, chás e cafés para `cooking_objs`; "pescar qualquer coisa" saiu da agricultura e o pool `fishing_obj_catch` entrou no decree de pesca. `artisan` e `geologist` continuam carregados, sem profissão ligada.
- **Limite**: o quadro é compartilhado; em multiplayer ele segue o último jogador que abriu. Contratos já postados antes da troca de decree ficam até vencer ou rodar.

#### 2026-12-13: pack preso no Sodium 0.8.13 até sair o Veil 4.5.3 (erro do Veil 4.5.2 com Sodium novo)
- **Sintoma**: depois da leva de atualizações de 2026-12-13 (Sodium 0.8.15, Reese's 2.2.9, createbetterfps 1.1.6, aeronautics 1.3.3, Iceberg 1.3.3), o jogo não passava do pre-load: "Mod sodium is incompatible with veil below 4.5.3 / Currently, veil is 4.5.2". Nenhuma outra combinação acusou problema (`tools/modcheck/ranges.py` só apontava essa).
- **Por quê**: o Veil não é escolha do pack; ele entra pelo Sable (jarjar 4.3.2, que perde para o `veil-neoforge-1.21.1-4.5.2.jar` de `mods/`), e o Sable é dependência do Create Aeronautics. O Sodium 0.8.14 renomeou membros de mixin (CaffeineMC/sodium#3955) e o Veil 4.5.2 ainda injeta em `ModelQuadView` com os nomes antigos: o conserto está no master do Veil (PR #219) mas não há release 4.5.3 para a 1.21.1 (Modrinth e tags do GitHub param na 4.5.2). O Sodium 0.8.15 só corrigiu a faixa de dependência (`veil (,4.5.3)` incompatível), então não existe Veil que satisfaça 0.8.15 hoje.
- **Decisão**: ficam Sodium 0.8.13 (`sodium-neoforge-0.8.13+mc1.21.1.jar`), Reese's Sodium Options 2.2.6 (a 2.2.9 exige Sodium 0.8.15 exato) e createbetterfps 1.1.5 (a 1.1.6 exige Sodium 0.8.14-beta.1+), sem jar de Veil em `mods/`: o Veil que carrega é o 4.3.2 embutido no Sable 2.0.6 (jarjar), confirmado no `latest.log` da sessão de 2026-12-13. Aeronautics 1.3.3, Sable 2.0.6 e Iceberg 1.3.3 continuam. O Sodium 0.8.13 não declara nenhuma faixa de Veil, e o Veil 4.3.2 do Sable aceita Sodium `[0.8.12-alpha.2,)`: era a combinação do pack até esta data.
- **Atualização 2026-12-14**: o `veil-neoforge-1.21.1-4.5.2.jar` que estava avulso em `mods/` saiu (o jogo voltou a usar o 4.3.2 do Sable); a linha do Veil 4.5.2 saiu do `mods_instalados.tsv`. Se o dono quiser o 4.5.2 de volta, basta recolocar o jar em `mods/` (não é necessário para o pack atual).
- **Reverter** (quando o Veil 4.5.3 sair): copiar de `backups/mods-sodium-veil-2026-12-13/` o Sodium 0.8.15, Reese's 2.2.9 e createbetterfps 1.1.6 no lugar das versões atuais e instalar o Veil 4.5.3 avulso em `mods/` (hoje não há jar de Veil lá); rodar `python3 -I tools/modcheck/ranges.py mods 21.1.265` antes de abrir o jogo.
- **Verificação**: jars conferidos com `unzip -t` e pelo `neoforge.mods.toml` (mod id e versão); `ranges.py` passa sem INCOMPAT (só os 3 falsos positivos conhecidos: ConstructionWands x Sophisticated e labels x moonlight). Falta o dono abrir um mundo para confirmar que o render e o Aeronautics carregam.

#### 2026-12-13: Quadro de Recompensas vazio ("It's Empty! Check back soon!")
- **Sintoma**: o quadro nunca mostrava contratos; a cada 45 s o `latest.log` repetia `REWARDs are empty, can only generate an empty reward` (Bountiful 8.0.0-beta.2). O dia era renovado (log `[bountyboard] refill scheduled`), mas nada era gerado.
- **Causa**: o decreto do quadro continuava o nativo `armorer`. O `updateBountyBoard.js` comparava `String(stack.id)` de um CompoundTag de NBT (StringTag cru) com `"bountiful:decree"`; a comparação nunca casava porque o `String()` do tag mantém as aspas (`"bountiful:decree"`). O decreto ficava o nativo, o `config/bountiful/bountiful.json` exclui `bounty_decrees/bountiful/*`, então o Bountiful não achava decree nenhum e gerava papel vazio. O save `Solito solamente` confirmou: `decree_inv` com `ids: ['armorer']` e `bounty_inv` vazio.
- **Decisão**: `updateBountyBoard.js` lê a entrada como `ItemStack` (`parseOptional`, o mesmo caminho dos papéis) e grava o componente `BountifulContent.getDECREE_DATA()` (`DecreeData(ids, rank)`), preservando o `rank`. Troca de decreto (profissão ou estação) também vale como renovação do dia: expira todos os papéis e reagenda o `lastUpdated` 6 s depois, como o reset diário.
- **Verificação**: os ids de `coin_rews` (numismatics e os itens `society:` da loja) existem na 1.21.1; as pools do pack (farming, husbandry, fishing, cooking, vinicultura, estações) carregam sem aviso de pool vazio. Falta o dono abrir o quadro no jogo: devem aparecer contratos logo depois do primeiro clique, e o `latest.log` deve parar de repetir `REWARDs are empty`.
- **Reverter**: desfazer o commit de `kubejs/server_scripts/blockEvents/updateBountyBoard.js`; o quadro volta ao comportamento anterior (decreto nativo, sem contratos).

#### 2026-12-14: Quadro de Recompensas ainda vazio — decreto gravado direto no NBT
- **Sintoma**: depois do conserto de 2026-12-13 o quadro seguiu vazio; o `logs/kubejs/server.log` mostrou `[bountyboard] decree rewrite failed: ... Unsure how to convert 'DecreeData(ids=[cooking], rank=1)' to JSON!` e o `latest.log` continuou com `REWARDs are empty` a cada 45 s.
- **Causa**: a troca de id estava certa, mas `stack.set(componente, new DecreeData(...))` passa o valor pelo conversor JSON do KubeJS antes de gravar o componente, e ele não sabe converter uma instância Java de `DecreeData`. O `stack.save` nunca era alcançado e o decreto continuava `armorer`.
- **Decisão**: `updateBountyBoard.js` escreve o componente como o Bountiful grava no NBT: `components -> bountiful:decree_data -> { ids: [StringTag, ...] }`, preservando o resto do composto (rank). O id é lido com `tag.getString("id")` (sem aspas). Os papéis vencidos saem direto da lista do `bounty_inv` (sem `BountyInfo`/`stack.set`), e o recuo do `lastUpdated` continua igual.
- **Verificação**: o formato gravado foi conferido no NBT do save `Solito solamente` (ids = ListTag de StringTag dentro do composto); `acorn` e `find_nested_const` sem erro. Falta o dono clicar no quadro: `[bountyboard] decree set to cooking` (ou a profissão/estação dele) e papéis em ~6 s.
- **Reverter**: desfazer o commit; o quadro volta ao decreto nativo e sem contratos.

#### 2026-12-14: leva de mods de construção e decoração, shader ligado e options padrão do dono
- **Pedido**: o dono adicionou mods novos e mexeu nas configurações (sessão de 2026-12-13, mais o Terrain Slabs em 2026-12-14) e pediu que o estado novo virasse a documentação e o padrão do pack.
- **Mods novos** (todos `novo_1.21.1` em `../migracao/mods_instalados.tsv`): Chipped 4.0.2 (`chipped`, exige Resourceful Lib, Athena e JEI), Rechiseled 1.2.6 com `Rechiseled: Chipped` 1.3 e `Rechiseled: Create` 1.1.1, Create: Hydroponics 0.46.2 (`create_hydroponics`, exige Create 6.0.10), Create: Interiors 0.6.1 (`interiors`), Macaw's Furniture 3.4.1 (`mcwfurnitures`), Storage Delight (`storagedelight`), Kaleidoscopic 1.1.3 (`kaleidoscopic`, exige JinxedLib), Terrain Slabs 3.1.2 (`terrain_slabs`, exige Architectury), Rustling Leaves 2.9.2 (cliente), Seamless Sleep 2.5.3, Punchy! x Tiny Takeover 2.0.5 (`punchy_puppies`, cliente) e Sophisticated Backpacks Create Integration 0.2.3 (`sophisticatedbackpackscreateintegration`). Dependências novas: Athena 4.0.6 e JinxedLib 1.0.4. CreateBetterFps 1.1.5, Aeronautics 1.3.3 e Iceberg 1.3.3 já tinham entrado na leva de 2026-12-13 (o Sodium segue preso no 0.8.13, ver registro acima).
- **Configurações do dono**: Iris com o shader `ComplementaryReimagined_r5.6.1 + Clrwl_1.0.5` ligado (`config/iris.properties`, `shaderPack=`); Distant Horizons com `lodChunkRenderDistanceRadius = 100` (era 40); resource packs de 34 para **38** ativos, com `Better+Lanterns`, `Drigo-3D-Lantern-s-x-Punchy`, `farmers-delight-x-punchy` e `scholar:chiseled_bookshelf_colored_books` entrando. Os packs pesados (Excalibur, Fresh Moves, Fancy Crops, FarnersDelightExcaliburSupport) voltaram de `.zip.disabled` para `.zip`: ficam disponíveis no menu, mas **não** selecionados no `options.txt`; a decisão de 2026-12-05 (desligados por padrão) continua valendo para a seleção.
- **Padrão**: `options.txt`, `tools/pack_tools/options_canonical.txt`, `packs_canonical.txt` e `atalhos.md` regenerados do `options.txt` do dono por `restore_options.py --save` e `--md` (38 packs, 386 teclas). O `restore_options.py` agora carimba a data da última troca do dono (2026-12-13) no cabeçalho do `atalhos.md`, em vez de uma data fixa.
- **Harmonização**: o `config/everycomp-entries.toml` ganhou as entradas do Chipped (lanternas, folhas e madeiras), Macaw's Furniture, Rechiseled e Storage Delight; o `config/jei/client/recipe-category-sort-order.ini` ordena as categorias novas (`create_hydroponics:*`, `chipped:workbench`, `rechiseled:chiseling`); o `config/sophisticatedcore-common.toml` libera as melhorias de bancada do Chipped nas mochilas e nos baús; o `config/sound_physics_remastered/sound_rates.properties` segue o padrão dos móveis (gaveta/armário do Macaw's e música de vento do Aeronautics). Configs próprias dos mods novos (`create_hydroponics-*.toml`, `kaleidoscopic-common.toml`, `rustling_leaves-client.toml`, `seamless_sleep*.toml`, `aeronautics-client.toml`) entram como geradas pelo jogo, com os valores padrão; o Meadow regerou `meadow-common.toml` e `meadow-startup.toml` (a seção `[Food]` mudou de arquivo).
- **Menu inicial**: o changelog do FancyMenu (`config/fancymenu/assets/changelog_pt_br.markdown` e `changelog_en_us.markdown`, o texto que aparece na tela de título) ganhou os mods novos em "Novidades" e o shader/Distant Horizons em "Mudou". As traduções `ko_kr` e `zh_cn` seguem atrás dos textos pt/en.
- **Verificação**: jars novos com `unzip -t` (todos íntegros) e `neoforge.mods.toml` lido (mod id, versão e dependências); `ranges.py` passa com os 3 falsos positivos conhecidos (ConstructionWands x Sophisticated e labels x moonlight). O `latest.log` da sessão de 2026-12-13 mostra os mods novos no Mod List e sem erro de carregamento. Falta o dono conferir no jogo: receitas do Chipped/Rechiseled, bandejas do Hydroponics, móveis e o shader/DH.
- **Reverter**: tirar os jars novos de `mods/` (e Athena/JinxedLib se nenhum outro mod usar) e restaurar `options.txt` do commit anterior; `restore_options.py --apply` recoloca a seleção antiga de packs.

#### 2026-12-14: Lithosphere desativado e Terralith entra no lugar (worldgen)
- **Pedido/estado**: o dono renomeou `mods/lithosphere 1.6 17.06.2025 (1.20.5 - 1.21.5).jar` para `.jar.disabled` e colocou `mods/Terralith_1.21.x_v2.6.2.jar` (sessão de 2026-12-14). O Lithostitched 1.8.1, que o Terralith exige (`[1.7.7,)`), já estava instalado.
- **Efeito**: o overworld passa a ser gerado pelo Terralith (quase 100 biomas só com blocos vanilla, com estruturas próprias). O Lithosphere não carrega mais, e o `pipinha_dfhashfix` (hash dos records de densidade do Lithosphere) fica sem uso, mas pode continuar instalado.
- **Altura do mundo**: o Lithosphere também sobrescrevia o `minecraft:overworld` dimension type com `height = 576`, `min_y = -64` e `logical_height = 512` (o único jar do pack com `data/minecraft/dimension_type/overworld.json`). O Terralith não mexe no dimension type: o `noise_settings/overworld.json` dele é 384/-64, então com o Lithosphere fora o overworld volta a ter 384 blocos.
- **Regen do `Solito solamente`** (pedido do dono, 2026-12-14, jogo fechado): backup completo em `saves/Solito solamente backup-antes-regen-terralith-1.21.1-2026-12-14.zip` (61 MB, `unzip -t` ok); o LOD do Distant Horizons saiu para `saves/Solito solamente dh_backup 2026-12-14/`; `regen_chunks.py "saves/Solito solamente" --so-claims-estrito` preservou **47 chunks** (21 claims, 18 com forceload, o 5x5 da origem do ALI e o lote limpo de -642,522) e apagou **10.869**; 8 animais do jogador foram movidos para dentro dos claims (25 já estavam), `send_to_bed.py` mandou os dois jogadores para a cama -10227,78,8339. Nether, End e as dimensões de mod não foram tocados.
- **Altura dos chunks mantidos**: chunk gerado a 576 guarda 36 seções, heightmaps de 43 longs (10 bits por valor) e `PostProcessing` de 36 entradas; com 384 o jogo espera 24/37/24. Por isso os 47 chunks mantidos passaram por `tools/pack_tools/height_576_to_384.py` (novo): descarta as seções 20..31 (todas vazias, conferido paleta por paleta), repacota os heightmaps de 10 para 9 bits sem mudar valor nenhum e corta o `PostProcessing` em 24. Nenhum bloco acima de Y=319 existia no save, então não se perdeu nada; o chunk da base (-640,521) manteve as 117 block entities. O script confere o round-trip NBT antes de gravar e não grava chunk com bloco acima de 319.
- **Seed mantida**: `3306540390856787928` (a mesma escolhida para o Lithosphere em 2026-11-11). O spawn fica em chunks Terralith novos; os claims mantêm a base antiga, com costura na borda. Se o dono não gostar dos biomas em volta, é trocar a seed com `level.dat` e refazer o regen.
- **Reverter**: apagar o `saves/Solito solamente` atual e descompactar o zip do backup (ele é de antes do regen e da conversão, com a altura 576 e todos os chunks), renomear o jar do Lithosphere de volta para `.jar` e tirar o Terralith de `mods/` (não manter os dois ativos).
- **Verificação**: `unzip -t` e `neoforge.mods.toml` do Terralith (mod id `terralith`, versão 2.6.2, dependência `lithostitched [1.7.7,)` atendida pelo 1.8.1 instalado); `regen_chunks.py --dry` antes do regen real; depois do regen, os 47 chunks relidos um a um (seções -4..19, heightmaps de 37 longs com os mesmos valores, `PostProcessing` 24, block entities intactas) e round-trip NBT conferido. Nada disso abriu o jogo: o dono ainda precisa entrar no `Solito solamente` e conferir a borda dos claims, as cidades e se o log não reclama de seção/altura.

#### 2026-12-16: Every Compat sem os módulos do Chipped e do Rechiseled (mundo novo não abria)
- **Pedido/estado**: o dono tentou criar um mundo novo em 2026-12-15 e "não funcionou". Logs, `journalctl` e `coredumpctl`: na 1ª tentativa (01:17) o `kill-ram-98` matou o Java (11 GB, RAM do PC em 95%) durante o carregamento dos datapacks da criação; na 2ª (01:21) o `Mapa solo 2` foi criado sem erro de worldgen, mas o JEI travou a janela por mais de 1 min depois de entrar e ela foi encerrada pelo diálogo de "não está respondendo" do KWin (SIGABRT `SI_USER`); o mesmo aconteceu ao reabrir o mundo às 01:32 e às 01:42.
- **Causa**: BWG, BOP e OTTYG entraram em 2026-12-15 01:11 e o Every Compat foi de 20.448 para 34.758 blocos gerados. Chipped (Door 4.214, General 4.207, Glass 2.310, Log 2.179, Leaves 1.735) e Rechiseled (Block, Slab e Stairs, 3.626 cada) somavam 25.523 deles.
- **Decisão** (opção recomendada, aceita sem objeção do dono): `[module] blacklist = ["chipped", "rechiseled"]` em `config/everycomp-hazardous.toml`, o que deixa uns 9,2 mil blocos. Chipped e Rechiseled seguem com as variantes das madeiras vanilla; saem só as variantes geradas para madeiras de outros mods. O `everycomp-entries.toml` não serve para isso porque só esconde das abas e desliga receitas. O aviso do arquivo sobre servidor só vale se cliente e servidor tiverem configs diferentes, e o pack distribui a mesma.
- **Saves**: varredura dos chunks de `Mapa solo 2`, `Another world` e `Solito solamente` (com controle positivo `minecraft:oak_door`) não achou nenhum id `everycomp:`, então nenhum bloco colocado some. Nenhum script, quest, loja ou ferramenta do pack usa `everycomp:ch/` ou `everycomp:rcd/`.
- **Fora do pack**: o `~/scripts/kill-ram-98.sh` (timer de usuário) mata o maior processo com a RAM em 95%. Com 6,5 GB já em uso antes do jogo e Xmx de 7,9 GB no perfil do CurseForge, a folga é pequena (heap e flags continuam com o dono, ver 2026-11-29).
- **Reverter**: `blacklist = []` no `[module]` do `everycomp-hazardous.toml`.

#### 2026-12-16: regras de baú para todo baú de loot, moedas e bônus de profissão
- **Pedido**: o dono sentiu que os baús perderam as regras da 1.20.1 (fonte de drop de mob, de recurso de early game, de temperatura e de comida/bebida) e pediu moedas no loot, com mais moedas, cosméticos e drop de mob do que qualquer outra coisa para quem já está na metade da árvore de profissão.
- **Diagnóstico**: a regra dos baús das cidades continua ativa (`sunlitTownsLoot.js`; nos baús Lootr abertos do Solito aparecem drops de mob, linhas de calor/frio, lead, shears e comida). Ela só cobre `sunlit:chests/*`: no Solito, 114 dos 287 baús ainda fechados são de estruturas de mods e vanilla (MVS, Hearth & Harvest, HOPO, Terralith, dungeon, ancient city, Youkai), que saíam sem nada disso.
- **Decisão**: `kubejs/server_scripts/loot/chestRulesLoot.js` (prioridade -20, roda depois do script das cidades) em todo loot do tipo baú. Fora das cidades completa o básico que faltar com os pools das cidades. Moedas Numismatics em qualquer baú (60%, 6 a 32 spurs). "Metade da árvore" = nós liberados / nós da categoria Puffish da profissão do jogador (a melhor, se tiver mais de uma), medido no jogador que abre o baú (Lootr rola por jogador). Cosmético = retalho ou saco de chapéu do Simple Hats (Botania saiu do pack). Baú bônus e container com menos de 9 slots ficam de fora.
- **Reverter**: apagar `chestRulesLoot.js`. Valores em `CHEST_RULES` no topo do script.

#### 2026-12-16: base do Solito solamente sobe 18 blocos para o nível da cidade nova
- **Pedido/estado**: o dono viu que os chunks mantidos no último regen (2026-12-14, Terralith) ficaram muito baixos em relação ao resto do mundo.
- **Causa**: os chunks mantidos são do mundo antigo, com a cidade no nível 0 do Lost Cities (chão Y 71). O Terralith deixou o terreno mais alto e o Lost Cities gerou a cidade nova em volta nos níveis 3 (chão Y 89, lados norte e leste e o miolo) e 2 (chão Y 83, lados sul e oeste). A base ficou 12 a 18 blocos abaixo.
- **Decisão**: subir os 19 chunks mantidos da base (os dois grupos de claim, o lote limpo -642,522 e o lago com claim -647,521) em **18 blocos**, o que deixa o chão da base em Y 89, no nível da maioria das bordas. Lados sul e oeste ficam 6 blocos acima da rua vizinha (um nível do Lost Cities). O chunk -640,524, que já era nível 2 no mundo antigo, fica em Y 100, um platô de uns 17 blocos sobre a rua a oeste. Os claims distantes (-698,454, -697,454, -694,455) e o chunk (0,0) não mudaram: os vizinhos deles ainda não foram gerados.
- **Ferramenta**: `tools/pack_tools/shift_kept_chunks.py` (CLI, blocos, biomas, heightmaps, luz) e `tools/pack_tools/shift_positions.py` (toda posição absoluta guardada dentro dos chunks movidos, em chunks, entidades, POI, `level.dat(_old)`, `playerdata`, `data/*.dat`, `easy_npc`). Abaixo de Y -50 nada muda; entre -50 e -32 entra deepslate; o resto sobe. A luz dos 19 chunks e dos 39 vizinhos é recalculada pelo jogo (`isLightOn` 0).
- **Aplicado** (jogo fechado): backup `saves/Solito solamente backup-antes-subir-base-1.21.1-2026-12-16.zip` (`unzip -t` ok); LOD do Distant Horizons em `saves/Solito solamente dh_backup 2026-12-16/`; movidos 420 block entities, 77 ticks, 74 registros de solo do Sunrise, 130 entidades (3 âncoras do Horseman, 1 contraption do Create), 63 POI, 2 waystones, 26 lanternas de pets, 12 NPCs do Easy NPC, o jogador (posição e cama de Y 78 para 96). Os 23 `playerdata/<uuid>-<número>.dat` não são NBT válido (sem fim de compound) e ficaram como estavam.
- **Verificação**: tudo rodado antes em cópia do save e comparado com a original (cada coluna = original 18 abaixo, abaixo de -50 igual, chunks fora do conjunto e do anel idênticos, anel só com luz mudada, contagens de entidades e POI iguais, toda posição +18, segundo `apply` recusado pelo log); o save real terminou idêntico à cópia testada. Depois, 12 bordas ficaram com diferença de 0 a 1 bloco. Nada disso abriu o jogo.
- **Reverter**: apagar `saves/Solito solamente` e descompactar o zip do backup (ou `apply --dy -18 --force` com os mesmos argumentos).

#### 2026-12-16: luz de item do Curios pelo pipinha_curiosfix
- **Pedido**: a lanterna no slot charm do Curios deixou de iluminar (na 1.20.1 iluminava como na mão) e o dono vê uma partícula de fogo no personagem com a lanterna no inventário.
- **Causa**: o Radiant Gear fazia a luz de Curios na 1.20.1 e não tem port para 1.21.1 (`mods_1.21.1.tsv`: faltando); o Sodium Dynamic Lights só conta itens na mão e armadura.
- **Decisão**: handler de luz para jogadores dentro do `pipinha_curiosfix` (`client/CuriosDynamicLight.java`), dependência opcional e só no cliente; a luz é a maior entre os itens equipados no Curios, respeitando água como o SDL. Sem mod novo.
- **Partícula**: origem não encontrada por varredura estática; entra um rastreador temporário (`client/ParticleTrace.java` + `mixin/ParticleEngineMixin.java`, linhas `[CuriosFix/Particles]`, no máximo 40). Depois da sessão do dono, ler o log, desligar a fonte certa e remover o rastreador.
- **Reverter**: tirar `CuriosDynamicLight` do `CuriosFix.onClientSetup` e a dependência `sodiumdynamiclights` do `neoforge.mods.toml`, e rodar `custom-mods/pipinha_curiosfix/build.sh`.

#### 2026-12-17: água no mundo Ilhas Flutuantes (pedido do dono)
- **Pedido**: ter partes com água de verdade no mundo de ilhas (lagos, rios ou cachoeiras, água nas cavernas, biomas de água coerentes) sem inundar o vazio nem quebrar as cidades; se fosse inviável, dar 2 baldes de água no kit inicial.
- **Achado**: aquífero não serve. Ele enche todo bloco vazio abaixo do nível de cada célula (16x12x16), e o nível vale também para o vazio vizinho, então a água e as barreiras de pedra do aquífero apareceriam penduradas embaixo e ao lado das ilhas. Rio de verdade depende do nível do mar, que é um só por dimensão. O `LakeFeature` do 1.21.1 (conferido no bytecode, com o mapeamento da Mojang) desiste quando a borda abaixo da linha d'água não é sólida, então lago nunca abre para o vazio; com barreira `air` ele não troca bloco nenhum da borda, e não tem checagem de vila.
- **Decisão**: água por features, geradas pelo `gen_ilhas_flutuantes.py` (`water_features`, chances em `W`) no mesmo datapack `pipinha_ilhas`, com 4 biome modifiers do NeoForge. Toda colocação começa lendo o bloco em y -64: é bedrock em qualquer outro overworld e vazio nas ilhas, então os modificadores valem para todos os mundos mas só agem no mundo de ilhas. Os 2 baldes não entraram (a água é viável).
  - Lagos: `ilhas_lago` (1 em 16 chunks, 3 bolhas sobrepostas de até ~24 blocos) e `ilhas_lagoa` (1 em 10, uma bolha) em todo bioma do overworld menos `#c:is_dry/overworld` (deserto, savana, badlands ficam secos); `ilhas_lagoa_umida` soma 1 em 3 em `#c:is_swamp` e `#c:is_wet/overworld`. Biomas frios congelam a superfície sozinhos. Antes do lago, uma grade 4x4 da área do lago precisa ter chão natural (tag `pipinha:ilhas_chao`: terra, grama, areia, cascalho, argila, neve) no nível da origem ou até 1 abaixo, o que deixa de fora ruas, telhados e prédios do Lost Cities (as cidades nascem antes, no passo `raw_generation`) e as trilhas de vila.
  - Cavernas: `ilhas_lago_caverna` (1 em 4) desce de uma caverna até o chão, a pelo menos 6 blocos da superfície, com rocha natural nos cantos (`pipinha:ilhas_rocha`).
  - Cachoeiras: `ilhas_nascente_borda` (4 tentativas por chunk) põe uma nascente de 3 a 12 blocos abaixo de chão natural com um lado aberto: cai na rampa de baixo da borda da ilha e nas encostas de montanha (as cavernas só começam a 12 blocos do topo), e a água escorre e cai pela borda. `ilhas_cascata` (1 em 2) sobe do vazio até o fundo da ilha e abre uma nascente que cai do fundo quando há 20 blocos de vazio embaixo. As nascentes do overworld continuam.
  - Ruído, aquíferos e `sea_level` não mudaram: o terreno das ilhas é o mesmo, e as estatísticas de forma do registro de 2026-12-16 seguem valendo.
- **Calibração**: `ilhas_preview.py --agua` repete a regra do lago (grade em terra, chão não mais baixo que a origem, fundo da ilha abaixo do fundo do lago) sobre a máscara simulada. Em 6 km, biomas não secos: 1 lago a cada 15 chunks de terra, 100% das ilhas grandes com lago (média 21 bolhas), 33% das médias, nenhuma ilhota (o lago ocupa 16x16). Testado 1/10 e 1/6: quase dobra os lagos nas grandes e só leva as médias de 33% para 37%. Nascentes e cascatas não são simuladas (dependem da forma 3D da borda).
- **Limite**: chunks já gerados de um mundo de ilhas não ganham água; vila sobre lago é possível (as ruas da vila viram ponte de tábua sobre a água, regra das próprias vilas).
- **Reverter**: apagar `data/pipinha/neoforge`, `data/pipinha/tags/block/ilhas_*`, `worldgen/configured_feature` e `worldgen/placed_feature` do `pipinha_ilhas` e tirar `write_water()` do `main` do gerador.

#### 2026-12-17: regen do `Solito solamente` para as cidades sem horta e sem posto
- **Pedido**: o dono pediu "regenere o Solito solamente" (jogo fechado).
- **Motivo**: as regras de cidade de 2026-12-16 (sem farmland nem horta em `towns/no_farmland.py`, sem posto de gasolina nos citystyles) só valem para chunks gerados depois; o regen apaga os chunks em volta da base para nascerem com elas. A raridade das cidades não muda neste save (fica o sorteio antigo, `enabled=false` em `data/pipinha_cityspacing.properties`), e as features de água de 2026-12-17 são só do mundo de ilhas.
- **Aplicado**: backup `saves/Solito solamente backup-antes-regen-cidades-1.21.1-2026-12-17.zip` (15 MB, `unzip -t` ok); não havia LOD do Distant Horizons do overworld para tirar (saiu no regen de 2026-12-14 e o dono não abriu o jogo desde então; Nether, End e demais dimensões não foram tocados). `regen_chunks.py "saves/Solito solamente" --so-claims-estrito` preservou **47 chunks** (21 claims, 18 com forceload, o 5x5 da origem do ALI e o lote limpo de -642,522) e apagou **3.083**; 33 animais já estavam em claim, nenhum precisou ser movido, e 2 `irons_rpg_tweaks:xp_catalyst` seguem em `entities/` de chunks apagados. `send_to_bed.py` manteve os dois jogadores na cama -10227, 96, 8339.
- **Mantido**: a subida de 18 blocos de 2026-12-16 continua nos chunks mantidos (chão da base em Y 89 na coluna da cama) e os 47 chunks seguem com 24 seções (já 384, `height_576_to_384.py --dry`: convertidos=0, problemas=0); `lotes_limpos.tsv` e o `shift_kept_chunks.log` intactos.
- **Verificação**: `--dry` antes (47 preservados, 3.083 apagados, 33 pets em claim, 2 animais mantidos), regen real com os mesmos números, segundo `--dry` depois com 0 a apagar; `fix_floating_structures.py scan` achou 0 estruturas flutuantes. Nada abriu o jogo: falta o dono entrar e conferir as bordas dos claims, as cidades novas (sem horta/posto) e o log.
- **Reverter**: apagar `saves/Solito solamente` e descompactar o zip do backup.

#### 2026-12-18: gota do resource pack é a sede, coxinha é a fome (pedido do dono)
- **Pedido**: o `Overgrown Flowery Hotbar` desenha a fome como gota, mas o pack tem sede de verdade (LSO); a gota passa para a sede e a fome usa o ícone padrão do Minecraft nas cores do pack.
- **Aplicado**: `tools/pack_tools/gen_hud_bars.py` gera as texturas em `kubejs/assets` (fome vanilla, AppleSkin, `fd_icons` do Farmer's Delight e a folha `overlay.png` do LSO, só nas células de sede, fome por frio, contornos e exaustão). Recipientes vazios ficam invisíveis, como corações e armadura do pack.
- **Prioridade**: `kubejs/assets` fica abaixo dos resource packs, então `hudBarIcons.js` republica no estágio `last` as 8 texturas que o pack também traz; `options.txt` e o zip do pack não mudam.
- **Limite**: vale mesmo com o resource pack desligado. Ao atualizar o pack, o LSO, o AppleSkin ou o Farmer's Delight, rodar o gerador de novo.
- **Reverter**: apagar `hudBarIcons.js` e as 9 texturas listadas pelo gerador.

#### 2026-12-18: ilhas maiores, separadas e com bioma próprio (pedido do dono)
- **Pedido**: no mundo de teste 90% das ilhas eram pedacinhos, várias só de pedra, e as grandes repetiam bioma. Quer ilhas maiores, mais espaço entre elas, poucas pequenas e bioma diferente por ilha.
- **Achado**: com a seed do mundo de teste, 466 de 517 ilhas tinham menos de 100 blocos. As fendas de vazio nas fronteiras de bioma fatiavam as ilhas em lascas, o clima largo demais repetia o bioma nas vizinhas, e a pedra era defeito da superfície prévia (ver [[erros-comuns]]).
- **Decisão**: a máscara de ruído em 3 escalas e as fendas saíram. Agora há uma ilha por célula de uma grade de 900 blocos com centro sorteado, pela função `lithostitched:cellular` (mod já instalado, nenhum jar novo). Raio de 190 a 350 blocos em 88% das ilhas e de 60 a 190 no resto, contorno irregular e vão mínimo de ~130 blocos. Espessura, relevo, cavernas e água seguem a mesma ideia de antes.
- **Biomas**: um clima por ilha. Temperatura e umidade vêm de um padrão 5x5 deslocado pela seed, então vizinhas sempre diferem nas duas e o par só repete a 5 células. Erosão e estranheza são sorteadas numa lista sem os picos de rocha. Regiões do TerraBlender ainda podem dividir uma ilha em dois ou mais biomas.
- **Spawn**: `spawn_target` próprio, que procura terra firme pela continentalidade (maior na ilha, menor no vazio).
- **Verificação**: `ilhas_check` em 3 seeds (5,6 km): 24% a 25% de terra, 45 a 48 ilhas, no máximo 3 menores que 200 blocos, 91% a 96% da terra em ilhas acima de 350, vão mediano de 175 a 247, nenhum par de vizinhas com o mesmo bioma na tabela do Terralith. Biomas do BOP e do BWG não são simulados. Não testado no jogo.
- **Limite**: vale para mundo novo. Mundo de ilhas já criado muda de formato nos chunks novos, com corte na divisa.
- **Reverter**: voltar o gerador e a pasta `pipinha_ilhas` ao commit ac80258f8 (o perfil do Lost Cities não mudou aqui).

#### 2026-12-19: Âncora Celeste própria, e dois jars novos do dono
- **Pedido**: extrair o "skybound anchor" do FTB Skies 2 Aero para o pack. É o bloco que faltou no pedido das Ilhas Flutuantes (2026-12-16).
- **Achado**: o bloco vive no `ftb-skies-2-aero-companion` 21.1.64, com licença All Rights Reserved. O jar também exige mods que o pack não tem (FTB Essentials, Create Sifter, Create New Age, Sky Archipelago). Copiar classes ou texturas para a `main`, que é pública, seria redistribuir sem permissão.
- **Decisão**: mod próprio `pipinha_skybound` 1.0.0, com o mesmo comportamento e código, textura e receita nossos. O bloco segura arfagem e rolagem do dirigível pela API do Sable (`BlockEntitySubLevelActor`), sem rotação, estresse nem combustível, e não mexe na guinada. Só uma âncora trabalha por dirigível: várias somariam força e fariam o barco tremer.
  - Ajuste em `config/pipinha_skybound-common.toml` (`stiffness` 16, `damping` 8, `max_acceleration` 5).
  - Receita: 4 levitite (qualquer um da tag), 4 chapas de latão e 1 Gyroscopic Mechanism. A Artesã vende por 5 coroas (2560): 4 x 512 + 128 + latão dá cerca de 2,2 mil, arredondado para cima.
  - O kit das Ilhas Flutuantes passa a dar a âncora no lugar do Gyroscopic Propeller Bearing, como no pedido original. Quem já recebeu o kit não recebe de novo. O bearing continua à venda.
- **Jars do dono**: Create: Components and Additions 2.3 (`create_ca`) e Create Aeronautics: FTB Chunks 1.2.1 (`create_aeronautics_ftb_chunks`, exige FTB Chunks, FTB Teams e Sable 2.0.5+). Sem biblioteca nova.
- **Menu inicial**: uma linha para cada um dos três em Novidades, nos 4 idiomas; README e READ_FIRST citam a âncora.
- **Verificação**: jars íntegros, `ranges.py` só com os 3 avisos antigos, `mixscan.py` sem os jars novos. O controlador foi simulado fora do jogo: nivela em 1,4 a 2,4 s a partir de 25 a 180 graus, sem passar do ponto e sem alterar a guinada. Nada disso foi visto rodando no jogo.
- **Reverter**: tirar `pipinha_skybound-1.0.0.jar`, a oferta `librarian_pipinha_skybound_skybound_anchor` e voltar o bearing no `islandStartKit.js`.

#### 2026-12-19: Ilhas Flutuantes como padrão, barco inicial e capítulo do barco (pedido do dono)
- **Pedido**: Ilhas Flutuantes como padrão ao criar mundo; o jogador começa no barco do dono (`schematics/barco_inicial.nbt`), flutuando sobre o vazio e ainda não montado, sem o kit de levitite; capítulo novo de melhorias até o piloto automático, e aviso no Welcome para não alterar o barco inicial.
- **Tela Criar Mundo** (`worldCreationLock.js`): a tela nova abre em Ilhas Flutuantes e o botão ainda alterna com o Padrão. "Recriar" mantém o tipo do mundo copiado.
- **Barco** (`islandStartBoat.js`, no lugar do `islandStartKit.js`): 20 ticks depois do primeiro login (o Lost Cities repõe o spawn e teleporta o jogador nesse momento, ver [[erros-comuns]]) procura o vazio mais próximo do spawn pelo gerador (sem carregar chunk), com 12 blocos de folga, confere os blocos reais, coloca a estrutura com `place template`, refaz as 6 cordas pela API do Simulated e põe o jogador no convés. São blocos comuns: nada se move até alguém usar o Physics Assembler.
  - Um barco por mundo. Enquanto ele está parado no lugar, jogador novo e quem morre sem cama voltam para o convés, senão ficariam na ilha sem veículo. Depois que ele parte, vale o spawn da ilha.
  - Quem já recebeu o kit antigo (stage `pipinha_ilhas_kit`) não ganha barco.
- **Capítulo** `airship` ("Seu Barco Voador", 11 caixas, grupo Tutorial, depois de Companheiros), gerado por `tools/pack_tools/airship_guide`. A primeira decolagem dá 16 carvões vegetais, porque o motor vem vazio.
- **Verificação**: NBT convertido e relido, os dois scripts rodados no Rhino do pack com stubs (14 casos), assinaturas conferidas no bytecode (Minecraft, Create, Simulated), ids e chaves de tradução das quests conferidos. Nada foi visto no jogo.
- **Reverter**: apagar `islandStartBoat.js`, `kubejs/data/pipinha/structure`, `airship.snbt` e a caixa do Welcome; voltar `islandStartKit.js` e `worldCreationLock.js` pelo git.

#### 2026-12-19: EMI/JEI sem erro no carregamento, escadas do barco e o mod Sounds (pedido do dono)
- **Pedido**: no teste de 2026-12-19 a lista de itens (EMI com JEI) não carregava, e a escada de baixo do barco inicial sumia ao ser colocado. O dono também adicionou o mod Sounds.
- **Causa da lista**: (a) o Copycats+ 3.0.11 mexe na lista do EMI pelo thread do jogo quando a config do servidor chega, no meio do carregamento: `ConcurrentModificationException`, "Critical error occured during reload", e o EMI recomeça do zero (visto também nos logs de 14 e 18/12); (b) o EMI 1.1.24 não implementa `IRecipeSlotBuilder.setPosition` com área e alinhamento do JEI 19.64, e 278 receitas do Chipped falhavam a cada carregamento; (c) uma receita de construção do Golem Overhaul e uma de link de rede química do Create Factory Logistics (precisa de Mekanism, que o pack não tem) também lançavam erro.
- **Decisão na lista**: mod próprio `pipinha_emifix` (só cliente): o Copycats+ deixa de tocar na lista durante o carregamento e só pede reload se o conjunto de desabilitados mudou; o método faltante é adicionado ao EMI; a receita do golem de feno (override nosso em `kubejs/data/golemoverhaul`) pedia a cerca `diagonalfences:minecraft/oak_fence`, de um mod que não está no pack, e voltou para `#c:fences/wooden`, como no original. A receita química do Create Factory Logistics sai em `kubejs/server_scripts/recipes/removeBrokenViewerRecipes.js`.
- **Decisão no barco**: o Quark 4.1-488 lê a tag de bloco `quark:ladders` e o pack só tinha a de item, então a escada que fica presa só à escada de cima (sem bloco atrás) sumia. A tag entra em `kubejs/data/quark/tags/block/ladders.json`, o que também libera escadas penduradas para o jogador em qualquer lugar; `islandStartBoat.js` recoloca qualquer escada que faltar depois de colocar o barco.
- **Mods**: entram `sounds-2.4.22+lts+1.21.1-neoforge.jar` (Sounds, só cliente, efeitos novos e vanilla melhorado, configurável), a biblioteca `mru-1.0.41+1.21.1-neoforge.jar` e `pipinha_emifix-1.0.0.jar`. O Sounds exige `yet_another_config_lib_v3` (YACL 3.8.2, já em `mods/`) e mru. Jars: 430 para 433; mods do Mod List: 485 para 488.
- **Menu inicial**: changelog do FancyMenu nos 4 idiomas, em Novidades (Sounds e escadas penduradas) e em Mudou (lista de itens). mru e emifix não aparecem pelo nome.
- **Verificação**: presença do YACL em `mods/` e contagens conferidas; o TSV e as docs batem com a pasta; mixins do `pipinha_emifix` conferidos no bytecode; barco e escadas simulados no Rhino do pack sem falhas. Nada testado no jogo ainda. Para o dono olhar: a lista do EMI abre com as receitas do Chipped sem erro; a escada de baixo do barco fica no lugar ao ser colocado; o Sounds carrega com os sons novos.
- **Reverter**: tirar do `mods/` o Sounds, o mru e o `pipinha_emifix` (com o protocolo de mods); apagar `kubejs/data/quark/tags/block/ladders.json`; voltar `islandStartBoat.js` e `removeBrokenViewerRecipes.js` pelo git.

#### 2026-12-19: materiais novos da 1.21.1 entram na árvore de melhorias (pedido do dono)
- **Pedido**: aço, chumbo e afins aparecem em baús, mas não estavam na progressão da smithing table; nenhuma ferramenta ou material deve ficar de fora.
- **Causa**: o `addToolRecipes.js` veio da 1.20.1. Cobre e lanças (VanillaBackport, receitas geradas em código) e aço (Mapper Base) saíam prontos da bancada, e a prata (Oreganized) só existia em baú.
- **Decisão**: cobre entre pedra e ferro (opcional), prata par do ferro, aço par do ouro (a armadura de aço soma 17 pontos e a de ouro do pack 17,5). Sem template novo: os de ferro e ouro servem aos dois materiais e a dica do item diz isso em 6 idiomas. Prata passa a minerar como ferro (tag `oreganized:incorrect_for_silver_tool` e velocidade 6; de fábrica era nível de pedra). Martelos, lanças, facas de cozinha e tesouras da Botania sobem na smithing table; o martelo do Just Hammers pede 1 bloco do material em vez de 4.
- **Enxadas**: prata e electrum entram no `hoeAoe.js` (faziam farmland comum), e a de aço passa ao alcance da de ouro.
- **Curios**: armadura do Oreganized deixa de contar como roupa.
- **Fora**: facas de filé do Aquaculture (já removidas do pack em `globalRemovedItems.js`) e escudo de electrum (o Oreganized só o libera com o mod shieldexp).
- **Verificação**: scripts rodados no Node com evento simulado (203 melhorias, sem entrada repetida) e ids conferidos nos jars. Nada foi visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-19: Carpinteiro vende os blocos de construção dos mods (pedido do dono)
- **Pedido**: a loja do Carpinteiro existe para dar blocos de construção, e centenas de blocos dos mods não estavam nela.
- **Decisão**: dois grupos, em lotes de 8. Matéria-prima (pedras, areias, alvenaria, metal e toras, 159 ofertas) fica sempre à venda. Acabamento colorido (136 opções) entra em vitrine de 6 por dia, no mesmo mecanismo dos móveis.
- **Preço**: de 1 bevel (pedra comum) a 1 crown (chapas e vigas de metal). Bloco com valor de venda custa pelo menos 1,5 vez esse valor. Nether e End seguem as travas que a loja já usava.
- **Fora**: variantes cortadas do bloco base (Chipped, Rechiseled, Builder's Delight, Create), lajes, escadas e muros, blocos do Botania, concretos coloridos e envelopes do Aeronautics.
- **Script**: `tools/pack_tools/carpenter_catalog.py` (`--write` grava) só mexe nas ofertas `carpenter_catalog_*`.
- **Profissões**: hospital e herbanário geram `cleric` (bruxa) em vez de `weaponsmith` (bibliotecária). Villagers que já existem mantêm a profissão.
- **Verificação**: ids, preços e diálogos conferidos pelo `check_shops.py`. Nada foi visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-19: cair no vazio não mata, o jogador volta ao topo (pedido do dono)
- **Pedido**: o dono perdeu o barco inicial e morreu no vazio. O jogador não deve tomar dano nem morrer por isso, e sim ir para o ponto mais alto, como no FTB Skies 2 Aero.
- **O que se achou**: o vazio fere abaixo de `min_y - 64` (y -128 no overworld, y -64 no End e na Lost City), 4 de dano por golpe. O Sable não tem altura mínima: só apaga a contraption abaixo de y -10000 (`sub_level_remove_min`). Quem segura contraption no vazio é o "mar" do Simulated (`data/<ns>/end_sea`), que de fábrica só existe no End (perto de y -41) e no Aether. No overworld não há piso: no save `Floating Islands` o barco estava em y -2626, descendo 9,6 blocos por segundo, e a última morte do dono foi em y -271.
- **Referência**: o FTB Skies 2 Aero 1.19.0 usa o mod Forgiving Void 21.1.7 (volta em y 320 na mesma coluna, gatilho 40 blocos abaixo do mundo, 5 de dano na queda, 3 s de queda lenta) e um `end_sea` no overworld em y -50 para as contraptions.
- **Decisão**: script próprio em vez do mod, porque ele tira o jogador de cima de contraption parada e deixa o jogador imune a tudo, inclusive ao `/kill`, até pousar. O gatilho é `min_y - 56`, antes do dano. O destino é o teto de construção na mesma coluna, com 3 s de queda lenta e pouso sem dano.
  - Overworld: abaixo de y -120, volta em y 320. End: abaixo de y -56, volta em y 256. Lost City: abaixo de y -56, volta em y 256.
  - Nether e Skull Cavern têm teto: o jogador vai para o piso seguro mais alto embaixo do teto (nunca lava ou magma), procurando até 32 blocos em volta.
  - A bordo (em pé, sentado ou na escada) de contraption que mantém a altura: fica nela, sem dano, em qualquer altura. Se ela afunda a mais de 2 blocos por segundo durante 2 s abaixo do gatilho, só o jogador sai.
  - Montado em outra coisa (cavalo, barco, carrinho): a montaria volta junto, ver "montaria e animal domado voltam do vazio" abaixo.
  - Voando no criativo e espectador: não são movidos nem feridos. `/kill` continua funcionando.
  - Sobre vazio puro o jogador cai de novo e volta de novo, sem dano, até alcançar terra, igual à referência.
- **Barco**: resolvido no mesmo dia, ver "mar do vazio segura as contraptions" abaixo.
- **Verificação**: bytecode (Minecraft, NeoForge, Sable, Simulated), save e log do dono só lidos, e os dois scripts no Rhino do pack com stubs (32 casos). Nada foi visto no jogo.
- **Reverter**: apagar `voidFall.js` e `voidFallGuard.js`.

#### 2026-12-19: bilhete da cidade e ferramentas de pedra no começo (pedido do dono)
- **Pedido**: "quero que o usuário comece o jogo com um bilhete entre os itens iniciais (e comece com picareta/machado de pedra) que diz a coordenada para a cidade do lost cities mais próxima à ele". Depois o dono esclareceu: a picareta e o machado de ferro que já vinham passam a ser de pedra, sem somar.
- **Ferramentas**: pedra no lugar de ferro nos dois caminhos que davam ferramenta, o kit do inventário e o baú bônus. Os outros itens (mochila de cobre, 3 pães, cantil) continuam. O barco inicial e as profissões não dão picareta nem machado.
- **Entrega** (`startingKit.js`): o `addQuestbook.js` marca o jogador novo com o stage `pipinha_start_kit_pending`, e 60 ticks depois do login o kit e o bilhete são entregues e o stage sai. A espera existe porque o Lost Cities move o spawn no primeiro login e o barco embarca o jogador nos ticks 20 e 40. Quem sai antes recebe no login seguinte. Quem já tinha `starting_items_4_1` nunca ganha o stage, então não recebe nada de novo.
- **Baú bônus**: a checagem antiga olhava de 2 em 2 blocos, antes do teleporte, e deixava passar a maioria dos baús (kit em dobro) ou confundia baú de cidade com baú bônus. Agora procura a loot table `spawn_bonus_chest` nos chunks em volta da posição final. No mundo com barco o baú fica na ilha, fora de alcance, então o kit vai sempre para o inventário.
- **Coordenada** (`CityLocator.java`, no `pipinha_cityspacing`): percorre os centros de cidade do mais perto ao mais longe com o `City.isCityCenter` do Lost Cities, e só aceita o centro que virou cidade de verdade: pelo menos 6 chunks de cidade, um prédio e uma rua. O bilhete aponta para a rua mais perto do centro, com Y de quem está em pé nela (72 + 6 por nível). Não gera nem carrega chunk: a altura vem do gerador de ruído.
- **Tipos de mundo**: em Padrão vale a grade do `pipinha_cityspacing`. Nas Ilhas Flutuantes a grade não se aplica (paisagem `floating`) e vale o sorteio do Lost Cities. Muitos centros caem no vazio e são descartados.
- **Saves antigos**: a busca usa o sorteio que o save usa (`enabled=false` mantém o antigo), então um jogador novo num save antigo recebe a coordenada certa para ele. Chunk mantido de um layout anterior pode não bater.
- **Item**: `candlelight:note_paper_written`, o papel que o pack já usa em recibos e avisos. Tem cara de bilhete, abre numa tela própria e aceita texto traduzível, então cada jogador lê no idioma dele.
- **Verificação**: busca rodada fora do jogo com as classes reais (Minecraft, `pipinha_cityspacing`) e 8 seeds e mapas: de 5 a 390 ms, com JVM fria. Comparada com os saves do dono, só leitura: blocos de rua aparecem só em chunk previsto como cidade (0 de 226 fora no `Floating Islands`, 0 de 41 no `Solito solamente`), e as ruas ficam em y 71 + 6 por nível. Scripts rodados no Rhino do pack (8 casos) e o item lido pelo leitor real do KubeJS nos 4 idiomas. Nada foi visto no jogo.
- **Reverter**: apagar `startingKit.js` e `CityLocator.java` (recompilar com `build.sh`), e voltar `addQuestbook.js` e `spawn_bonus_chest.json` pelo git.

#### 2026-12-19: mar do vazio segura as contraptions (pedido do dono)
- **Pedido**: ter uma altura mínima em que o barco flutua sem se perder no vazio, como no FTB Skies 2 Aero.
- **O que se achou**: o dono estava certo, o mínimo não existia no overworld. A contraption só para de cair quando o Sable a apaga, abaixo de y -10000 (`ServerSubLevel.tick`, `sub_level_remove_min`). O Simulated já tem o recurso pronto por dado (`data/<ns>/end_sea/*.json`), mas de fábrica só cobre o End e o Aether.
- **Referência**: o FTB Skies 2 Aero resolve com um `end_sea` no overworld em y -50. O mecanismo é o mesmo aqui, com valores nossos.
- **Decisão**: dois arquivos em `kubejs/data/pipinha/end_sea/`, sem script e sem mod.
  - Overworld: `start_y` -66, para perto de y -70. Lost City (perfil `biosphere`, esferas no vazio): `start_y` -6, para perto de y -10. A altura é a do centro de massa.
  - O End continua no valor do mod (perto de y -41). Nether e Skull Cavern têm bedrock no fundo e ficam sem mar.
  - `start_y` fica abaixo do `min_y`, e não em -50: no mundo normal as cavernas vão até y -64, e um mar em -50 empurraria para cima contraption dentro delas.
  - `depth_gradient` 0,25 em vez de 1: com 1, uma contraption que já está muito fundo é arremessada (da y -2626 do barco do dono até cerca de y 18000). Com 0,25 ela sobe e para em y -70.
- **Com o resgate do jogador**: uma queda na velocidade máxima (122 blocos por segundo) desce até cerca de y -91 no overworld e y -31 na Lost City, acima do gatilho do `voidFall.js` (-120 e -56) e do dano (-128 e -64). Quem está a bordo fica a bordo.
- **Subir de novo**: o mar só empurra para cima e freia. Sustentação acima do peso tira o barco dele. A pressão do ar embaixo do mundo é a do fundo do mundo, então hélice e balão funcionam. Desmontar ali é recusado pelo Physics Assembler (fora do mundo), sem perder blocos.
- **Custo**: no servidor, só conta nas contraptions que estão dentro do mar. No cliente, o Simulated passa a desenhar a cada quadro a sombra do mar (1024 x 1024, 10 passadas de desfoque) em todo mundo overworld e na Lost City, como já faz no End.
- **Barco perdido do dono**: save não editado. Se ele ainda existir no save, sobe sozinho até y -70 quando a coluna dele for carregada.
- **Verificação**: bytecode (Simulated 1.3.3, Sable 2.0.6), os dois arquivos lidos pelo codec real do mod fora do jogo e a queda simulada com as fórmulas do bytecode. Nada foi visto no jogo.
- **Reverter**: apagar `kubejs/data/pipinha/end_sea/`.

#### 2026-12-19: papéis escritos no formato da 1.21.1 (pedido do dono)

- **Causa**: o papel não abria em branco, ele nem era criado. `Item.of(id, '{nbt}')` lança erro no KubeJS 2101 (`Cannot convert ... to int`, log de 2026-12-19 às 12:54) e a exceção parava o que vinha depois: lentidão da primeira morte, primeiro teleporte da Caverna da Caveira e pagamento da caixa de envio com dívida.
- **O que a tela lê** (bytecode do Candlelight 2.1.16, `SignedPaperGui`): só o primeiro item de `custom_data.text`, como componente em JSON, em 14 linhas de 114 px, sem botão de página. `custom_data.title` e `custom_data.author` são texto puro para o mod.
- **Formato**: `getNotePaperItem` recebe componentes. Texto em `custom_data.text`, título em `custom_name` e autor em `lore` (com a chave `book.byAuthor` do Minecraft), para os três saírem no idioma de quem lê.
- **Textos**: encurtados os que passavam de 14 linhas (em pt-BR a linha da dívida ficava cortada); `:coin:`, que dependia do Emojiful, virou `§f●§r`; o hospital e o aviso do servidor usam o nome Pipinha's Village também em chinês e coreano; em chinês o recibo de quitação trocava o valor pago pelo total.
- **Papéis antigos**: nenhum papel escrito nos saves atuais (varridos em leitura: jogadores, dados e regiões). Recibo perdido não é entregue de novo.
- **Em aberto**: `global.multiplayerSharestones` (desligado) entrega `waystones:white_sharestone`, que não existe no Waystones da 1.21.1. O aviso agora sai antes da pedra, mas ligar a opção exige escolher outra cor e ajustar o texto.
- **Reverter**: voltar pelo git `globalTextTranslationUtils.js` e os chamadores juntos (a função mudou de textos para componentes).

#### 2026-12-19: montaria e animal domado voltam do vazio (pedido do dono)
- **Pedido**: "Salvar também cavalos e outras montarias que caem no void?" Resposta do dono: "Sim!".
- **Montaria**: quem cai montado volta ao topo da mesma coluna ainda montado, com todos os passageiros (outro jogador, animal), sem dano no pouso. Vale para qualquer criatura montada, bote e carrinho de qualquer mod (inclusive os navios do Small Ships), automóvel, trenó e carroças do Farm & Charm. Carroça puxada pelo cavalo ou pelo jogador vem junto. Cadeira, assento do Create e contraption nunca são movidos.
- **Montaria largada no ar**: se o jogador desmonta na queda, a montaria segue acompanhada até pousar e também é salva.
- **Animal domado sozinho**: volta quando o vazio tenta feri-lo pela primeira vez (`min_y - 64`). O aviso vem do evento de dano, então não há busca de entidades por tick. Ele não sabe planar até uma ilha, por isso vai para o chão seguro mais próximo (32 blocos, só chunks carregados); sem chão, vai para o dono, se ele estiver em pé na mesma dimensão; senão, topo da coluna. Domado que cai perto do jogador volta junto com ele.
- **Continuam caindo**: itens, mobs selvagens e veículo vazio que ninguém montava na queda.
- **Como**: `Entity.teleportTo(x, y, z)` na mesma dimensão move a própria entidade com os passageiros sentados, então não há cópia nem duplicação. Cavalo e bote guiados são movidos pelo cliente, que precisa do `ClientboundMoveVehiclePacket` (ver [[erros-comuns]]). O bote quebra em queda de mais de 3 blocos e some em `min_y - 64`: a `fallDistance` fica bem negativa até pousar, a velocidade zera a cada volta e o gatilho antecipa quando ele vem rápido.
- **Teto**: no Nether e na Skull Cavern o piso precisa ter altura para a montaria e o cavaleiro, fora de parede.
- **Verificação**: bytecode, assinaturas conferidas nos jars reais e os dois scripts no Rhino do pack com stubs (82 casos, incluídos os 32 anteriores). Nada foi visto no jogo.
- **Reverter**: voltar pelo git `voidFall.js` e `voidFallGuard.js` juntos.

#### 2026-12-19: ofertas sem lucro na revenda e itens removidos nas lojas (pedido do dono)

- **Pedido**: tirar das lojas a estação do Fantasy's Furniture e a semente de morango, e corrigir as ofertas que dão lucro na revenda.
- **Estação do Fantasy's Furniture**: saiu do catálogo. As receitas dos móveis já ficam na workbench do Refurbished Furniture, vendida no Ferreiro.
- **Semente de morango**: ficou na loja. `farm_and_charm:strawberry_seeds` é a única semente de morango da 1.21.1 e estava em `globalRemovedItems.js` por herança da 1.20.1, onde o pack registrava a própria `strawberry_seed`. Saiu da lista de removidos, e o Seed Maker, as tags, a estação e o tooltip passaram a usar o id que existe. A receita de morango em semente na mão continua removida.
- **Critério de lucro**: menor preço entre moeda física e conta, contra a venda no melhor caso (valor final, x1,08 na estação, x1,15 colheita, x1,8 artesanal, x1,5 gema, x2 aventura, x1,25 metal do Create). Item de loja não tem qualidade. Escambo compara os valores sem bônus.
- **Corrigido**: 25 ofertas base. Farinha de osso x16 de 64 para 864, sela de 128 para 576, garrafa e tigela x8 de 4 para 60, sal alpino x8 de 128 para 180, 7 sementes do mercado (de 4 ou 6 para 6 a 12), 2 pad thai de 1 para 9 rubis no Trader. Cenoura, trigo, batata-doce e as 8 uvas só tiveram a moeda física acertada, porque a conta já seguia a regra. Catálogo moderno da Bruxa: conta de 262144 para 786432, igual às 3 moedas antigas pedidas em mão.
- **Pechincha**: o desconto para no valor da melhor revenda. Na Pechincha III o item vendável fica de 12% a 24% mais barato, não 25%. O texto da habilidade não mudou.
- **Sem mudança**: feno x1 e trigo x16 da loja de ração davam aviso falso; só a cópia da Pechincha III subiu.
- **Em aberto**: farinha de osso vende a 36 e osso a 5, então 1 osso vira 108. O valor de venda não foi mexido. Se ele cair, o preço da loja pode cair junto.
- **Verificação**: valores iguais aos do Rhino do pack nos 3798 itens, e os 206 reajustes batem com o log da última sessão. `check_shops.py` com 0 avisos e 0 erros. Nada foi visto no jogo.
- **Reverter**: voltar pelo git os JSON de `society_trading/shops/`.

#### 2026-12-19: cidades raras também nas Ilhas Flutuantes (pedido do dono)

- **Pedido**: "Deixar as cidades raras também nas Ilhas Flutuantes?" Resposta do dono: "Sim."
- **Regra**: a mesma do mundo padrão: no máximo uma cidade por célula de 3200 blocos, pelo menos 2000 entre bordas, uma sempre na célula do 0,0 e 75% de chance nas outras. A cidade das ilhas é menor que a do mundo padrão, então a célula daria 3040 blocos; a chave `islandCellBlocks=3200` do `config/pipinha_cityspacing.properties` mantém os 3200 e alarga a área onde o centro pode cair.
- **Só em ilha de verdade**: os pontos da célula são testados em ordem sorteada pela seed até achar um em que pelo menos 80% do círculo da cidade está em terra, com altura que o Lost Cities aceita. Se nenhum chegar a isso, fica o melhor, com no mínimo 12 chunks (`IslandCities.java`). O resultado fica guardado por célula enquanto o servidor roda.
- **Saves**: chave nova `islands` em `data/pipinha_cityspacing.properties`, gravada só na criação do mundo. O save de ilhas do dono tem `enabled=true` sem `islands`, então segue com o sorteio antigo. Não ligar a chave num save jogado: corta cidade na borda dos chunks gerados.
- **Rodovias**: o planejador não vê cidades nas ilhas, porque o perfil `pipinha_ilhas` não gera rodovia.
- **Bilhete inicial**: `CityLocator` e `startingKit.js` não mudaram; eles perguntam ao Lost Cities, que já responde pela regra do save.
- **Barco inicial**: a cidade só ocupa chunk com terra nos cantos e o barco só para onde há vazio; o `islandStartBoat.js` ainda confere os blocos reais antes de montar.
- **Verificação**: `ilhas_check/cities.sh` com o terreno real do datapack e o código do mod. 24 seeds, 216 células: 160 cidades, nenhuma célula sorteada ficou sem cidade, de 17 a 113 chunks (mediana 65), menor vão entre bordas de 2188 blocos, centro vizinho a 2985 na mediana. 200 seeds só no 0,0: cidade em todas, a 343 blocos do barco na mediana e 852 no máximo, nenhuma sobre o barco. Escolher um centro leva 0,25 s na mediana e até 2,1 s, uma vez por célula e fora do jogo. Nada foi visto no jogo.
- **Reverter**: em mundo novo, `islands=false` no arquivo do save antes de gerar chunks; no pack, voltar `custom-mods/pipinha_cityspacing` e o jar pelo git.

#### 2026-12-19: itens com dados no formato de componentes (continuação dos recibos)

- **Onde fica o dado**: em `minecraft:custom_data`, com os mesmos nomes de campo da 1.20.1. A qualidade fica no componente do Quality Food. O item já gravado continua sendo lido.
- **Lago de peixes**: o item guarda também `non_native_fish`, que a 1.20.1 perdia ao quebrar. Sem ele, peixe colocado à mão contaria como nascido no lago.
- **Pelúcias**: `#society:plushies` entrou em `quality_food:material_whitelist`; fora dela o mod recusa a qualidade. O sapo cantor solta a pelúcia com os dados, o animal e o nome.
- **Toque Suave**: a condição das categorias mining e mastery passou de `nbt` para `predicates`, e volta a barrar a experiência do minério.
- **Verificação**: `js_harness/run_item_data.sh` no Rhino do pack. Blocos, jogador e nível são simulados, e a regra de qualidade do Quality Food é imitada. `slime_heart` não foi executado, porque Splendid Slimes não está instalado. Nada foi visto no jogo.
- **Em aberto**: os 22 arquivos de `kubejs/data/trofers/trofers/` usam o formato de item da 1.20 (`item`/`nbt`), e o Trofers 8.0.1 pede `id`/`components`. Não foram alterados.

#### 2026-12-19: profissões que mudam o jogo (pedido do dono)

- **Pedido**: o dono quer que a profissão mude algo de verdade, sem virar barreira de conteúdo. Pediu sugestões de como o sistema pode influenciar o jogo e mandou implementar todas. O pack é pensado para jogar sozinho ou em dupla, e o talento cresce junto com a árvore.
- **Talentos por tier**: tier 1 vem do contrato, 2 e 3 vêm das Especialidades I e II da própria árvore. Fazendeiro: semeia 3x3, 3x3 molhado, 5x5 molhado com 25% de chance de nascer um estágio à frente. Rancheiro: o carinho do dia alcança 4, 8 ou 16 animais iguais e rende 10%, 20% ou 30% mais afeição. Pescador: barra maior, linha 5%, 10% ou 15% mais forte e até 3, 6 ou 10 peixes mordendo mostrados ao lançar a vara. Dono de Vinícola: 15%, 25% ou 35% de chance por dia de um estágio extra nas máquinas que ele abastece. Cozinheiro: efeitos bons dos pratos dele duram 25%, 50% ou 75% mais. Os números ficam nas tabelas `global.*_TALENT` em `kubejs/startup_scripts/professions/`.
- **Pares de profissão**: são 10 pares, um para cada dupla possível das 5 profissões. Cada par tem efeito próprio, lido com `global.hasProfessionCombo`.
- **Assinatura**: o produto leva "Feito por..." e vende 5%, 8% ou 12% melhor na caixa de envio. Os itens de `global.SIGNATURE_SKIP` não são assinados porque as lojas (society_trading) comparam os componentes e recusariam o item assinado como pagamento. A safra só é assinada quando já tem qualidade, para não dividir as pilhas comuns.
- **Demanda semanal**: cada profissão tem um produto em alta por semana, em rodízio de 8. Ele vende 15% melhor para todos e 25% para quem segue a profissão. O Quadro de Recompensas avisa uma vez por dia e recebe um contrato do produto, com peso em `DEMAND_WEIGHT`. A lista sai de `tools/pack_tools/gen_weekly_demand.py`, que regrava os JSON do Bountiful e o bloco `WEEKLY_DEMAND` em `demand.js`.
- **Pedidos da cidade**: o NPC ligado à profissão tem 30% de chance de encomendar algo na conversa do dia, com 3 dias de intervalo. Paga 1,5x o valor, sem prazo nem multa, e dá 25 de amizade.
- **Amizade**: conversa e presentes rendem 50% mais com os NPCs ligados à profissão, que também têm falas próprias.
- **Títulos e chapéus**: cada tier dá um título e um chapéu do Simple Hats, em `kubejs/startup_scripts/professions/titles.js`.
- **Colheita em área**: não virou talento do Fazendeiro porque já existe para todos (enxadas e FTB Ultimine). Por isso o talento é semear em área.
- **Como reverter**: para tirar um efeito, voltar a tabela correspondente ao neutro (multiplicador 1 ou chance 0). Nenhum conteúdo depende desses valores para abrir.
- **Ainda em aberto**: o dono precisa testar no jogo. Os valores vieram dos arquivos, não de sessão jogada.

#### 2026-12-19: barco inicial acima das ilhas e 20 oak wood no começo (pedido do dono)

- **Pedido**: começar com 20 oak wood nas Ilhas Flutuantes, regenerar o save `Floating Islands` e subir o jogador e o barco, que estavam muito baixos.
- **Altura** (`islandStartBoat.js`): a quilha fica 8 blocos acima do ponto mais alto amostrado em 240 blocos em volta (grade de 48), entre y 60 e 140. Antes seguia só a borda da ilha. No save do dono o convés vai de y 71 para y 131.
- **Madeira** (`startingKit.js`): `20x minecraft:oak_wood` só no tipo `pipinha:ilhas_flutuantes`, uma vez por jogador, junto do kit.
- **Save**: overworld apagado, seed e spawn mantidos, `islands=true` em `pipinha_cityspacing.properties` (cidades raras, sem corte porque nenhum chunk antigo ficou). O barco antigo tinha caído no vazio (y -2626) e era igual ao modelo; o script monta outro na próxima entrada.
- **Verificação**: os dois scripts no Rhino do pack com o relevo lido do save; NBT relido. Nada foi visto no jogo.
- **Reverter**: os dois scripts pelo git; o save pelo zip `Floating Islands backup-antes-regen-1.21.1-2026-12-19.zip`.

#### 2026-12-19: /home, Ultimine fora das plantas, árvore sem pedaço flutuante e queda no vazio sem XP (pedido do dono)

- **Pedido**: nenhum pedaço de árvore flutuando; Ultimine sem efeito em árvores e plantações, porque há vantagens que dependem disso; `/sethome` e `/home` num local ou estrutura Sable; instruções no Welcome sobre o `/home` e sobre o vazio não matar; queda no vazio sem pontos de parkour (uma queda dava 1000).
- **Árvore** (`treeLeftovers.js`): o TreeChop espalha os cortes pelos troncos vizinhos e o Falling Trees derruba só do primeiro tronco inteiro para cima. O script lê a árvore antes da queda e quebra, com drops, o que sobrar 1 tick depois. O toco abaixo do corte fica.
- **Ultimine** (`tags/ultimineNoPlants.js`): tag de exclusão montada por regra. Arar, aplainar terra e minerar em área continuam. Tronco usado em construção também fica fora do Ultimine, porque é o mesmo bloco.
- **Casa** (`homeCommand.js`): uma por jogador, sem custo nem espera, com os tracking points do próprio Sable.
- **XP** (`voidFall.js`): a estatística de distância é dada antes de qualquer evento cancelável, então a distância fica negativa até o pouso. A rolagem do ParCool não acontece nesse pouso.
- **Verificação**: `run_home.sh` (Rhino do pack com as classes reais do Minecraft e do Sable) e `run_void_fall.sh`, sem falhas. Nada foi visto no jogo.
- **Reverter**: apagar os três scripts novos e voltar `voidFall.js`, o Welcome e o changelog pelo git.

#### 2026-12-19: Spatial GUI quando a cena não roda, missões atualizadas, Faro de Tesouro no loot e claim fora das contraptions (pedido do dono)

- **Causa da falta de cena**: a bancada e o terminal estavam num barco do Aeronautics. O bloco de uma contraption do Sable vive num plot a 20 milhões de blocos, e o Cinematic mede a distância até lá (`no scene ... the work is out of reach: 28964433 away` no `latest.log`). Em terra a cena não muda.
- **Spatial GUI**: a regra de 2026-12-05 (telas das estações em `disabledScreens`) deixava a tela plana quando a cena não rodava. `disabledScreens` ficou vazio, e o `SpatialGuiMixin` do `pipinha_cinematic_toms` recusa essas telas só enquanto há cena (`Scene.phase`). **Estação nova no Cinematic** entra na lista do mixin, não mais no config.
- **Missões**: saíram "Prefer FTB Chunks?" (o mapa já é o único), Wood Tools, Auto-Petter (item removido) e três relíquias que o Relics 0.10.7.8 não registra (`horse_flute`, `arrow_quiver`, `spatial_sign`) e travavam o troféu. Gengibre e vaca lanosa deixaram de ser `ftbquests:missing_item`. O Chunky deu lugar ao `/neoforge generate`. A linha de equipamento começa na Pedra, ganha o Cobre (opcional) e aceita Prata e Aço. O texto das outras línguas que ficou velho foi apagado e cai no inglês.
- **Faro de Tesouro** (`catador.js`): a moeda por estrutura saiu. Agora, ao abrir um baú de loot pela primeira vez, 25% (50% no nível II) de chance de a pilha mais valiosa vir em dobro. Equipamento e relíquia não empilham e ficam fora.
- **Claim automático** (`autoClaimChunk.js`): nada de claim com o jogador a bordo de uma contraption do Sable, nem para bloco colocado nela.
- **Verificação**: `run_auto_claim.sh` e `run_catador_loot.sh` no Rhino do pack; `questport/integrity.py`; build do addon. Nada foi visto no jogo.
- **Resolvido depois**: a cena do Cinematic a bordo de contraption, no registro "cena do Cinematic a bordo e o texto do barco inicial".

#### 2026-12-19: cena do Cinematic a bordo e o texto do barco inicial (pedido do dono)
- **Pedido**: a cinematic da crafting table e do crafting terminal também em cima do barco; os textos não proíbem mais mexer no barco inicial, só desaconselham mudanças drásticas, e contam que ele não está completo.
- **Causa da cena não rodar**: o bloco de uma contraption do Sable fica a uns 20 milhões de blocos dali, e o Cinematic mede tudo entre o bloco e o jogador.
- **Cena a bordo** (`custom-mods/pipinha_cinematic_toms`, pacotes `ship` e `mixin.ship`): cada entrada do Cinematic (`Scene`, `CameraRig`, `Picking`, `SceneRenderer`) roda com o jogador e a câmera trazidos para o espaço da contraption, só nos campos e só durante a chamada; a pose final da câmera e o desenho voltam para o mundo com a inclinação do barco. No servidor, a distância do `Sessions` usa a posição visível do bloco. Vale para todas as estações do Cinematic. Fora de contraption o código original segue igual.
  - O Aeronautics Camera Sync inclina a câmera depois do Cinematic; durante a cena a bordo ele é suspenso pela API dele, para a inclinação não contar duas vezes.
  - O log `[CinematicShip]` mostra cada tentativa a bordo, com a fase ou o motivo da recusa.
- **Barco inicial**: a caixa do Welcome passa a apresentar o primeiro desafio, melhorar o movimento horizontal com os Redstone Links do casco, com as combinações (1 Tábua de Carvalho no vermelho ou no azul; 1 Lanterna no vermelho é da alavanca do motor). "Propulsores Laterais" virou a conclusão do desafio e aponta para lá.
- **Verificação**: addon compilado contra os jars do pack; ida e volta da câmera em 20 mil poses com as classes do jar e erro desprezível; alvos dos mixins conferidos no bytecode; combinações lidas em `barco_inicial.nbt`; ids e chaves das quests conferidos. Nada foi visto no jogo.
- **Reverter**: tirar `pipinha_cinematic_toms.ship.mixins.json` do `neoforge.mods.toml` do addon e rodar o `build.sh`; os textos voltam pelo git (`airship_guide/content.json`) com o gerador.

#### 2026-12-19: saída da cena do terminal e o preencher do EMI a bordo (relato do dono)
- **Relato**: ao sair do crafting terminal os braços ficavam altos, como se o jogador estivesse abaixo dele; e mandar os itens da receita para a grade fechava a cena.
- **Causa do fechar**: ao voltar da página de receita, `SceneScreen.init` chama `Scene.consulted`, que mede a distância do jogador ao bloco (`stillAt`) fora das entradas convertidas pelo `ShipScene`. No barco isso dava uns 20 milhões de blocos e a cena saía. Valia para todas as estações a bordo.
- **Causa dos braços**: no terminal a câmera da cena fica a 1,35 do centro do bloco e o jogador a 0,95. Na saída a câmera avança até os olhos e as mãos, paradas a 0,80, ficavam quase no rosto. Não depende do barco.
- **Decisão**: redirect em `Scene.stillAt` usa `ShipScene.distance`; `HandsMixin` faz as mãos descerem antes de a câmera andar, só quando elas estão a menos de 0,4 à frente e menos de 0,45 abaixo dos olhos. As mesas mantêm a saída original.
- **Diagnóstico**: o log `[CinematicExit]` mostra a posição das mãos em relação aos olhos e se a saída nova foi usada.
- **Verificação**: addon compilado e movimento simulado com as contas do Cinematic. Nada foi visto no jogo.
- **Reverter**: tirar `HandsMixin` de `pipinha_cinematic_toms.mixins.json` e o redirect de `SceneShipMixin`, e rodar o `build.sh`.

#### 2026-12-19: /home preso à contraption e folhas só com tesoura (relato do dono)
- **Relato**: o `/home` às vezes deixava o jogador embaixo da contraption, e quebrar folha sem tesoura soltava a folha.
- **Causa do /home**: o comando teleportava e falhava logo depois em `setDeltaMovement` (o KubeJS chama de `setMotion`), antes de prender o jogador à contraption enquanto ela carrega. A volta do vazio montado (`voidFall.js`) tinha a mesma chamada.
- **Causa das folhas**: as tabelas do pack vieram da 1.20.1 com o predicado antigo, que a 1.21 lê como "qualquer ferramenta". Atingia também os minérios de irídio, sparkstone e chumbo, blocos de folha de chá, sal e slush (caíam inteiros sem Toque Suave), flores vanilla (não caíam) e plantas selvagens.
- **Decisão**: 59 arquivos de `kubejs/data` convertidos por `tools/dataport/fix_loot_tool_predicates.py`. Onde a tabela pedia só a tesoura vanilla agora vale `#c:tools/shear`, que inclui a tesoura mágica e as da Botania.
- **Diagnóstico**: `[home] ... 10 s later` mostra a distância até a casa e se o jogador está a bordo.
- **Verificação**: predicados lidos pelo codec do Minecraft (mão vazia e picareta comum recusadas, Toque Suave aceito), `run_home.sh` e `run_void_fall.sh` sem falhas. Nada foi visto no jogo.
- **Ainda em aberto:** 67 tabelas dentro de jars de terceiros têm o mesmo predicado antigo (43 do Pam's HarvestCraft 2 Trees, vidros e minério alpino do Meadow, Etcetera, Beach Party e outros). Não foram alteradas.

#### 2026-12-19: claim automático só para o que é sensível (relato do dono)
- **Relato**: quase tudo que o dono colocava fazia claim do chunk; só cama, Create, baú e afins deveriam fazer.
- **Causa**: a regra era "tem block entity", e neste pack mobília, luminárias, relógios, estátuas e pratos de dezenas de mods têm um.
- **Decisão**: lista do que faz claim, em `global.autoClaimReason`: cama, Create e addons (menos copycats), inventário de 3 espaços ou mais, e mods de máquina ou armazenamento. Chunks já marcados continuam marcados.
- **Diagnóstico**: cada claim grava no log `[autoclaim] x, z claimed by <bloco> (<motivo>)`.
- **Verificação**: `run_auto_claim.sh` sem falhas, com 13 casos novos. Nada foi visto no jogo.

#### 2026-12-21: crash do Better Caves no Lost City e spawn em mundo Superflat (relato do dono)
- **Relato**: "Outro crash..." ao criar/abrir o mundo "Construção"; o mesmo crash tinha ocorrido em 2026-12-19 20:19 ao criar esse mundo (UUID `888fdee5-cb8c-47f9-99a8-80a7bd0404fc`), e em 2026-12-21 11:56:58 com o UUID `86d3ab3b-4d64-4ae6-88a8-779730f9db3a`.
- **Causa**: "Construção" é Superflat (`minecraft:flat`, bioma `minecraft:plains`). O Biome Spawn Point 4.1 sorteia um bioma de `config/serilum/biomespawnpoint.json` (`minecraft:cherry_grove` entre eles) e procura a primeira dimensão que o gere; sem `cherry_grove` no overworld flat, encontrou em `lostcities:lostcity` e foi gerar chunk lá no `findSpawnPos`. O `dimension_type` do Lost City tem `min_y: 0`, mas usa o `multi_noise` do overworld; o `add_carvers.json` do Better Caves adiciona `bettercaves:better_cave` (`bottom_y: -63`) em `#minecraft:is_overworld`, então o `CarvingMask.set` estourou `IndexOutOfBoundsException: bitIndex < 0: -1792` (y=-7). O Distant Horizons também enfileirava chunks do Lost City. O "crash" de 11:27 na tela de título foi outro caso (RAM em 95%, `kill-ram-98`, ver `erros-comuns.md`).
- **Decisão**: addon próprio `custom-mods/pipinha_lostcityfix`, jar `pipinha_lostcityfix-1.0.0.jar` (`modId=pipinha_lostcityfix`, 1.0.0, ambos os lados; depende de `neoforge` 21.1+, `minecraft` 1.21.1, e `ordering AFTER` de `bettercaves` e `biomespawnpoint`). Dois mixins: `BetterCavesWorldCarverMixin` cancela `BetterCavesWorldCarver.carve` com `false` quando `chunk.getMinBuildHeight() > -63` (dimensões mais rasas que o fundo configurado do Better Caves; o overworld tem `min_y=-64` e não muda); `BiomeSpawnPointMixin` remove `lostcities:lostcity` do retorno de `Util.getDimensionKeysOverworldFirst`, então num mundo flat o spawn fica no overworld com um bioma que exista lá (por exemplo `minecraft:plains`) em vez de ir para o Lost City. O Lost City continua no pack, sem mudar `dimension_type` nem save.
- **Menu inicial / textos**: sem linha no changelog, README ou READ_FIRST; é correção interna de compatibilidade, sem item ou efeito novo para o jogador. Nenhum outro jar saiu ou trocou de versão; 9 jars adicionados pelo dono no worktree em 2026-12-19 a 2026-12-21 e 6 desativados ainda estão fora deste registro (pendentes de protocolo do dono).
- **Verificação**: `unzip -t` ok; `META-INF/neoforge.mods.toml` conferido contra os ids e versões de Better Caves (`bettercaves`, `1.21.1-NeoForge-3.1.7`) e Biome Spawn Point (`biomespawnpoint`, `4.1`); `python3 -I tools/modcheck/ranges.py mods 21.1.265` só acusa 3 mods já existentes (`ConstructionWandsRevived`, `labels`, `sophisticatedbackpacks`); `python3 -I tools/modcheck/mixscan.py mods` não acusa o addon (os 12 jars com aviso são anteriores); bytecode dos alvos conferido por `javap` (`BetterCavesWorldCarver.carve` e `Util.getDimensionKeysOverworldFirst`, cujo retorno é `ArrayList` mutável, e `pickSpawnBiome` pula bioma sem dimensão válida). Nada foi visto no jogo.
- **Reverter**: apagar `mods/pipinha_lostcityfix-1.0.0.jar` e `custom-mods/pipinha_lostcityfix/`; tirar a linha do TSV e voltar as contagens e este registro pelo git. O crash volta ao gerar carver do Better Caves em Lost City ou ao abrir mundo Superflat sem o bioma escolhido no overworld.

#### 2026-12-22: moradores sem distância mínima entre si (pedido do dono)

- **Pedido**: "Eu não quero mínimo de distância entre os npcs da vila. Todos devem poder dividir o mesmo teto."
- **Antes**: a morada (`society:villager_home`) só era aceita sem nenhum NPC do Easy NPC num cubo de 4 blocos em volta ("Esta casa está muito próxima de outro aldeão!"), regra herdada da 1.20.1. Depois do spawn a casa se ligava ao primeiro NPC achado num raio de 2 blocos.
- **Decisão**: sem distância mínima. `villagerHomeMechanics.js` guarda os UUIDs dos moradores que já estavam em volta antes do spawn e liga a casa só ao NPC novo; se nenhum NPC novo aparecer, a colocação é cancelada com a mensagem de erro genérica (log `[villagerHome] ... placed <tipo> home, N villager(s) already nearby, M new`). A descrição da morada nos 6 idiomas troca "não pode ser colocada perto de outros aldeões" por "vários aldeões podem dividir a mesma casa". A chave `society.villager_home.too_close` fica nos langs, sem uso.
- **Verificação**: `tools/pack_tools/js_harness/run_villager_home.sh` com o caso novo (casa ao lado de outro morador), 14 casos ok no Rhino 2101.
- **Reverter**: voltar `villagerHomeMechanics.js`, os 6 langs e o teste pelo git.

#### 2026-12-22: todo container gerado tem loot
- **Pedido**: "Tem estruturas que eu entro que nem tem itens, são vários baús e cabinets com nada dentro... temos um script limitador de loot chests, mas vamos removê-lo. Todos os containers gerados devem ter coisas dentro, seguindo aquelas regrinhas que já temos de seguir o contexto."
- **Antes**: `townCapLoot` (`sunlitTownsLife.js`) tirava a tabela de loot dos containers além de 2 ou 3 por andar, na geração e no retrofit de cada chunk; o `polish.py` (`rule_loot_cap`) já gerava o datapack das cidades assim, e estruturas de outros mods traziam móveis sem tabela.
- **Decisão**: o limitador saiu (script, `polish.py` e a checagem do `validate.py`). `loot/emptyContainerLoot.js` dá tabela pelo contexto a todo container vazio e sem tabela (regras em `conventions.md`, seção Cidades), com marca persistente por container para não reencher baú saqueado. Chunk com claim, container colocado por jogador e plot do Sable ficam de fora.
- **Efeito em mundo existente**: o retrofit confere cada chunk do overworld carregado; um container que o jogador já tinha esvaziado fora de claim, antes desta mudança, reenche uma vez.
- **Reverter**: apagar `emptyContainerLoot.js` e voltar `sunlitTownsLife.js`, `polish.py` e `validate.py` pelo git (a marca nos containers fica inerte).

#### 2026-12-22: ícones das tooltips com fonte própria, sem depender de resource pack
- **Pedido**: a moeda da tooltip voltou a ser um ponto com uma textura nova, e "isso não deve acontecer de jeito algum".
- **Causa**: o `Extra Flowery GUI.zip` traz a própria `minecraft:font/nonlatin_european.png` e está acima do `SocietyCoins.zip`; a mescla de 2026-11-18 só valia enquanto a folha certa fosse a mais alta.
- **Decisão**: provider bitmap dos 29 ícones em `kubejs/assets/minecraft/font/default.json`, textura `kubejs/assets/society/textures/font/pipinha_icons.png`, gerados por `tools/pack_tools/build_font_icons.py`. O `merge_font_icons.py` e a folha mesclada do `SocietyCoins.zip` ficam como estavam (só mudam o estilo dos outros glifos).
- **Reverter**: apagar os dois arquivos gerados.

#### 2026-12-22: terminal de crafting do Tom's volta ao visual do mod (pedido do dono)
- **Pedido**: remover a textura padronizada do Excalibur no crafting terminal.
- **Decisão**: saem de `kubejs/assets/toms_storage/` o `models/block/crafting_terminal.json` e as texturas `crafting_terminal_front/side/back.png`; o bloco e o item usam o modelo e a frente do `toms_storage-1.21-2.4.2.jar`. Substitui a decisão de 2026-12-05.
- **Efeito**: as constantes do `TerminalGrid` do `pipinha_cinematic_toms` foram medidas sobre a frente do Excalibur; o mod está `.disabled` junto com o Cinematic Interaction. Se voltar, medir de novo sobre a frente do jar.
- **Reverter**: restaurar os 4 arquivos pelo git.

#### 2026-12-22: cosmético em qualquer baú de loot (pedido do dono)
- **Pedido**: "Quero que uma probabilidade bacana dos baús drope um cosmético." Em seguida: "Não apenas do simple hats, quero todos os tipos de roupas, cosméticos, acessórios, anéis... tudo, tudo que seja equipável no curio ou no cosmetics armors."
- **Antes**: o cosmético (retalho ou saco de chapéu do Simple Hats) só saía para quem tinha metade da árvore de profissão (decisão de 2026-12-16).
- **Decisão**: `CHEST_RULES.cosmeticChance = 0.3` em `loot/chestRulesLoot.js`: qualquer baú de loot com 9 slots ou mais tem 30% de chance de um cosmético; quem tem metade da árvore continua ganhando sempre. Cosmético = todo item que o `CuriosApi.getItemStackSlots(stack, level)` aceita em algum slot, ou que vai em slot de armadura (`getEquipmentSlot`/`Equipable`, o que o Cosmetic Armor aceita). A lista é montada do registro de itens na primeira abertura de baú e fica em cache (log `[chestRules] cosmetics: N wearable items from M mods`). Sorteio em dois passos: mod (peso = raiz da soma dos pesos dele, para o Simple Hats com centenas de chapéus não engolir o resto) e item (comum 10, incomum 5, raro 2, épico 1). Armadura de combate, a pedido do dono ("se forem aparecer apenas com encantamento e somente até ouro"): conjunto do material com defesa somada de 7 (couro) a 11 (ouro), sem resistência nem knockback, sai sempre encantado (`enchantItem` nível 5 a 20); acima disso (cota de malha, ferro, casco de tartaruga, diamante, netherite, aço) fica fora. Roupa de mod com defesa somada abaixo de 7 é roupa e sai sem encantamento. Limites em `combatSetDefense`, `maxCombatSetDefense` e `combatEnchantLevels`. Retalhos e sacos do Simple Hats seguem no grupo do Simple Hats.
- **Fora**: slots utilitários do Curios (`chat_color` com os corantes, `card`, `bank_meter`, `calendarslot`, `crafting_on_a_stick`, `hook`, `fish_radar`), lanternas do slot `charm`, mochilas (só no baú bônus, decisão de 2026-10-10), blocos de slot de cabeça (cabeças de mob, abóbora), élitro e itens criativos/debug. Listas `cosmeticDeny*` em `CHEST_RULES`.
- **Vale para** todo baú do tipo loot, inclusive os containers que o `emptyContainerLoot.js` enche.
- **Reverter**: `cosmeticChance: 0`, ou o arquivo pelo git.

#### 2026-12-22: tips revisadas para o estado da 1.21.1 (pedido do dono)
- **Pedido**: conferir as tips com os mods novos, corrigir os ícones de morador (duplicados ou como `:maria:`) e encaixar itens novos nos grupos que as tips citam.
- **Ícones**: as 9 tips de morador desenham o rosto pela fonte `society:npc_faces` (`kubejs/assets/society/font/npc_faces.json`, glifos `\uE000`..`\uE008`, texturas 27x27 recortadas dos retratos do `dialog`, altura 9). O texto de idioma não tem mais `:nome:`. Os emojis do Emojiful continuam para o chat, na categoria "Pipinha's Village".
- **Saíram** (mod sem port ou texto de outro pack): `mystical_ocean`, `suggestions`, `gold_slimes`, `boomcat_slimes` (Splendid Slimes), `hamsters` (Hamsters), `balloons`, `balloon_seeds_one/two` (Balloon Box) e `sunlit:hands_on_cooking` (Hands-On `.disabled`).
- **Corrigidas**: busca no EMI (`#farmer_product`, a tag real), "JEI" virou "EMI", a fala do Carlos ganhou o nome, e a tip do Comerciante (`exotic_trader`, chave sem arquivo desde a 1.20.1) voltou com o nome da loja.
- **Grupos**: `sereneseasons:tropical_biomes` (verão o ano todo) ganhou `#minecraft:is_jungle`, `#minecraft:is_savanna` e os desertos, mesas, mangue e oceano quente do BOP, BWG, Terralith e Atmospheric. Taboa do BOP e broto de taboa do BWG dão linha (`society:string_from_cattail`, a receita da Verdant Vibes da 1.20.1). Madeira de abeto (BOP e BWG) e as outras madeiras do BOP/BWG já estavam em preço, `society:raw_logs`, catálogo do Carpinteiro e Mushroom Log; nada mudou ali.
- **pt_br**: as tips da Society ganharam `kubejs/assets/society_tips/lang/pt_br.json` (antes caíam no inglês).
- **Reverter**: restaurar pelo git os arquivos de `kubejs/assets/society/tips`, `kubejs/assets/sunlit/tips`, as langs de `society_tips` e `sunlit`, o `tropical_biomes.json`, e apagar a fonte, as texturas `society:font/npc` e a receita.

#### 2026-12-22: cavaleiro se mexe com a montaria (pedido do dono)
- **Pedido**: "Quando montando qualquer animal eu quero que o usuário se movimente real [...] hoje, quando o cavalo galopa o personagem fica parado."
- **Causa**: o Punchy Moves só anima o jogador montado quando algum pack define uma regra `passenger_state` para a criatura. O único pack ativo com regra é o Fluid Foolish, e só para o náutilo; nas outras montarias o mod desliga a própria animação e fica a pose parada do vanilla.
- **Decisão**: sem mod novo. `kubejs/assets/punchy_moves/compat/pipinha_riding.json` (formato 2 do Punchy Moves) traz três regras com clipes próprios em `animations/pipinha_riding.animation.json`: galope de 0,48 s (cavalo, burro, mula, cavalos esqueleto e zumbi), balanço lateral de 0,9 s (camelo, lhama, lhama do comerciante, elefante e girafa do Wildernature) e trote de 0,36 s (porco, strider, frostbiter do Windswept, cochonilha do Atmospheric). O `dynamics` inclina o cavaleiro nas curvas (até 10 graus no cavalo) e nas subidas e descidas. Sem câmera própria, para não mexer na câmera em terceira pessoa. Vai pelo `kubejs/assets` porque esse pack do KubeJS já está sempre ligado, sem mexer na lista de resource packs.
- **Gerador**: `tools/pack_tools/riding_animations/make_riding.py kubejs/assets/punchy_moves` escreve os dois arquivos (curvas senoidais em passos de 0,04 s).
- **Verificação**: `CompatFormat.normalize`, `ItemAnimationBindings.add` e `AnimationLibrary.loadClips` do jar `punchy-moves-1.0.8` rodados fora do jogo sobre os dois arquivos: 3 regras e 4 clipes lidos sem erro. O log mostra o "KubeJS File Resource Pack [assets]" na pilha.
- **Ajuste de 2026-12-23** (dono: o cavaleiro ficava de pé e se mexia com a montaria parada): o Punchy Moves zera a pose vanilla antes de aplicar o clipe, então cada regra ganhou `pose` com o clipe fixo `pipinha_ride_seat` (ângulos de montaria do vanilla), e os clipes de movimento somam por cima. A respiração de parado saiu. O `speed_threshold` virou 0,122 em todas: o mod mede a velocidade em 3D e a montaria parada no chão marca 0,0784 de gravidade, acima do início da transição (65% do limite).
- **Reverter**: apagar `kubejs/assets/punchy_moves/`.

#### 2026-12-22: toda comida e bebida duplicada vira o item canônico (pedido do dono)
- **Pedido**: "queria que os alimentos, comidas e bebidas, fossem normalizados para o Kaleidoscope [...] peguei no chão uma blueberry, tem que ser convertida [...] uma missão ou bounty depende de um alimento? tem que ser do Kaleidoscope."
- **Causa**: o mapa da 1.20.1 (2026-10-26) só convertia grupos com membro Kaleidoscope ou Farmer's Delight, e os mods novos da 1.21.1 (BWG, Culinary Delights novo, Hearth & Harvest novo) trouxeram gêmeos que não estavam em grupo nenhum. O mirtilo do BWG e o do Hearth & Harvest ficavam como estavam.
- **Decisão**: a regra de prioridade continua (Kaleidoscope, Farmer's Delight, `society:`, addons, resto), mas agora todo grupo de comida ou bebida converte, mesmo sem Kaleidoscope. O Kaleidoscope não tem mirtilo, então o mirtilo vira `society:blueberry`, o que as missões e lojas já usavam. Entre dois mods "resto", fica o que já tem preço, missão ou bounty (cereja do Vinery, lúpulo do Brewery, sopa de cogumelo do Candlelight). Grupos que já tinham canônico não mudam (manteiga do Farm & Charm, gengibre do Snowy Spirit). Suco de cenoura passa a ser o do Veggie Delight (addon do FD antes do LSO).
- **Ficam só por tag**: sementes (chá, uva) e lavanda, que não são comida. Itens de decoração com nome de comida (Decocraft, Simple Hats, Fantasy Furniture, Cluttered) ficam fora.
- **Mudanças**: 60 pares novos em `globalCanonicalItems.js`; 38 grupos novos e 12 ampliados em `normalizeDuplicateItems.js`, com as tags `sunlit:compat/<grupo>`; 52 tags novas em `canonicalItemTags.js` para o canônico herdar as tags do gêmeo; sede do LSO copiada do gêmeo para 5 canônicos que não tinham (`society:blueberry`, `crabbersdelight:coconut`, `culturaldelights:lemon`, `vintagedelight:cucumber`, `kaleidoscope_cookery:oolong`).
- **Receitas sem schema**: `normalizeDuplicateItems.js` agora reescreve o JSON das receitas `UnknownKubeRecipe` (Let's Do, Refurbished Furniture, Youkai...): entrada com membro de grupo vira a tag do grupo e saída com duplicado vira o canônico. Fecha o "ainda em aberto" de 2026-11-09.
- **Missões e bounties**: `crops.snbt` pede gengibre do Snowy Spirit (era um `missing_item`), coco do Crabber's Delight, canela e limão do Culinary Delights; a missão do fruto antigo do Quark saiu, porque virou a mesma do `society:ancient_fruit` que já existia no capítulo (a dependência dela no "todas as colheitas" também saiu). O filtro de sucos de `iv__prismatic_farming.snbt` pede suco de uva tinta do Vinery (o do Kaleidoscope não existe como item) e suco de maçã do LSO. O bounty de inverno pede a canela do Culinary Delights.
- **Bônus de primeiro prato**: `cookFirstDish.js` passa cada prato da lista pelo canônico, porque o prato cozinhado como duplicado sai como canônico.
- **Cozy Café**: saíram os pratos `brewery:mashed_potatoes` e `refurbished_furniture:toast`, que já tinham o canônico no cardápio.
- **Verificação**: ids conferidos contra os modelos de item de todos os jars de `mods/` (o lang lista itens que não existem); nenhum canônico está em `global.removedItems`; `node --check` nos scripts mexidos. Não rodado no jogo.
- **Reverter**: restaurar pelo git `globalCanonicalItems.js`, `normalizeDuplicateItems.js`, `canonicalItemTags.js`, `cookFirstDish.js`, `generateBounties.js`, as tags de `kubejs/data/sunlit/tags/item/compat/`, os capítulos `crops` e `iv__prismatic_farming`, `winter_objs.json` e os dois pratos do Cozy Café, e apagar os 5 arquivos novos de sede em `kubejs/data/*/legendarysurvivaloverhaul/thirst/consumables/`.
**Ainda em aberto:** esconder os duplicados no EMI continua pendente (aparecem e viram o canônico ao pegar).

#### 2026-12-22: vilas de villagers com até 9 tentativas de lugar (pedido do dono)
- **Pedido**: "Parece que não há vilas de villagers pelo mapa, e deveria."
- **Achado**: nada desliga vila no pack (Structurify, Lithostitched, datapacks globais, mods próprios e Lost Cities conferidos). No save Floating Islands, 85 mil chunks lidos têm 8 vilas inteiras: `village_taiga` (2493, 174), `village_savanna` (1878, 1352), `village_desert` (941, -2396), `village_snowy` (1693, -2467) e (-1566, -717), hobbits (988, 181), ribbits (1272, 1236) e `biomeswevegone:village/red_rock` (1963, -541). A mais perto do spawn fica a ~850 blocos. A vila nasce em um chunk sorteado por célula de 34x34 chunks; dos 61 chunks sorteados na área gerada, uns 40 caíram no vazio entre ilhas e quase todo o resto em bioma sem vila (badlands, deep dark, `biomesoplenty:moor` etc.), então só ~13% das células viraram vila. No mundo Padrão a perda é só por bioma.
- **Decisão**: `config/structurify.json` ganha `placement_attempts: 9` nos structure sets `minecraft:villages`, `biomeswevegone:villages`, `windswept:frozen_villages` e `terralith:rare_village`. Quando o chunk sorteado não serve, o Structurify 2.0.43 tenta mais 8 chunks em volta (distância do tamanho da vila) antes de desistir (`StructurePlacementResolver`, descompilado). Spacing e separation continuam os do vanilla: no máximo uma vila por célula, só que muito menos células vazias. Vale para os dois tipos de mundo.
- **Limite**: chunks já gerados não mudam. Perto da borda do que já foi explorado pode nascer uma vila nova cortada pelos chunks antigos. Cada célula que falha gasta até 9 montagens de jigsaw na geração (custo só na geração de chunk novo).
- **Verificação**: formato e leitura conferidos no bytecode do Structurify (`StructurifyConfigSerializer`, `StructureSetDataSerializer`: chave `placement_attempts`, de 1 a 9; set desconhecido é só pulado); JSON válido. Ids dos sets lidos nos jars. Contagem das vilas pelos starts salvos nas regiões. Não rodado no jogo.
- **Reverter**: tirar as 4 entradas do topo de `structure_sets` em `config/structurify.json`.

#### 2026-12-22: missões dão lanche ou cosmético (pedido do dono)
- **Pedido**: "Missões deveriam dar um alimento e uma bebida que recuperem pouco de saciedade ou cosméticos, e também nem toda... mas, a maioria".
- **Decisão**: três tabelas de recompensa novas em `config/ftbquests/quests/reward_tables/`: `quest_snack_food` (12 comidas de 1 a 3 de fome: biscoitos, pipoca, bala de milho, algodão-doce, torrada, frutinhas, melancia), `quest_snack_drink` (10 bebidas sem álcool com hidratação 4 a 6 no LSO: chás do Farmer's Respite, chá de hibisco, sidra, chocolate quente, leite, coquetéis de coco e de frutas vermelhas) e `quest_cosmetic` (bolsa de chapéu comum 16, incomum 4). Das 1234 missões, 977 (79%) ganharam recompensa: 725 com comida e bebida (dois sorteios), 252 com bolsa de chapéu. Ficaram de fora 80 (só checkmark, invisível, ou que já sorteia/deixa escolher) e 177 por sorteio fixo pelo id (uma em seis). As recompensas antigas continuam.
- **Por quê**: lanche barato e variado não pesa na economia (o Spice of Life gosta de variedade) e a bolsa de chapéu é o cosmético que o pack já usa nos baús. Ids das comidas e bebidas são os canônicos.
- **Ferramenta**: `tools/pack_tools/quest_snacks.py` grava as tabelas, os títulos (`lang/en_us.snbt` e `ftbquestlocalizer` en_us/pt_br) e insere as recompensas no texto dos capítulos sem reescrever o resto; é idempotente e precisa rodar de novo depois dos geradores de capítulo.
- **Verificação**: ids conferidos nos modelos de item dos jars de `mods/`, nenhum em `global.removedItems`; capítulos relidos pelo parser e comparados com a cópia anterior (só as 1702 recompensas novas mudaram); nenhum id repetido; segunda execução não muda nada. Nada foi visto no jogo.
- **Reverter**: apagar as três tabelas e restaurar os capítulos, `lang/en_us.snbt` e os dois JSON do localizer pelo git.

#### 2026-12-22: contraption do Sable é chunk loader móvel (pedido do dono)

- **Pedido**: toda contraption Sable mantém rodando o chunk em que está, e o texto do barco no welcome avisa do peso.
- **Achado**: nem Sable, nem Create Aeronautics, nem o addon de FTB Chunks têm opção para isso; o Sable descarrega a contraption sem jogador perto.
- **Decisão**: `ContraptionChunkLoader` no `pipinha_skybound`. Um ticket do Sable mantém a contraption viva e um ticket vanilla (distância 3) mantém o chunk físico rodando, movido a cada 10 ticks, em todas as dimensões. O nível chama `resetEmptyTime()`, senão uma dimensão sem jogadores para de rodar entidades após 300 ticks. Aviso em `description8` da quest `120280F520EC62E2`, nos 4 idiomas, e em `tools/pack_tools/airship_guide/content.json`.
- **Verificação**: compilação, conteúdo do jar e parse dos JSON. Não testado no jogo.
- **Reverter**: `enabled = false` na seção `contraption_chunk_loader` de `config/pipinha_skybound-common.toml`.

#### 2026-12-22: guia do barco passa a ser sobre o primeiro barco (pedido do dono)

- **Pedido**: o guia trata de lidar com o primeiro barco, em ordem: espaço no topo da escada, movimento horizontal (texto que estava no welcome), Bonsai Trees, movimento vertical, jeito de subir no barco e, no fim, construir um novo. Os primeiros itens avisam que o último é importante.
- **Achado**: no `barco_inicial.nbt` há uma laje de carvalho na frente do último degrau da escada, um só Hot Air Burner e nenhuma escada até o chão. O balão fica preso ao casco por Rope Connectors.
- **Decisão**: o capítulo `airship` tem 15 caixas (eram 11). A trilha fica na linha do meio; pilotagem (decolagem, timão, óculos) vira ramo acima e as melhorias avançadas ficam depois do barco novo. O texto do ajuste horizontal saiu de "O Barco Inicial" do welcome e só existe em "Propulsores Laterais". O nome do capítulo não mudou.
- **Ferramenta**: `build_airship_guide.py` preserva as recompensas e o `order_index` já gravados no capítulo. As 4 caixas novas só ganham lanche quando `quest_snacks.py` rodar de novo.
- **Verificação**: capítulo relido pelo parser e comparado com a cópia anterior (tarefas e recompensas antigas iguais), ids únicos, textos nos dois idiomas, segunda execução sem mudança. Nada foi visto no jogo.
- **Reverter**: voltar `airship_guide/` pelo git e rodar o gerador.

#### 2026-12-22: waystone no centro de cada bioma (pedido do dono)
- **Pedido**: "Cada bioma deve ter no seu centro uma waystone, a menos que ele tenha uma estrutura gerada; neste caso a waystone deve aparecer na estrutura. E deve obviamente vir numa variação que combine com o bioma."
- **Decisão**: sem mod novo e sem ligar a geração "wild" do Waystones (ela segue uma grade, não o bioma). `startup_scripts/forgeEvents/biomeWaystonesChunks.js` enfileira cada chunk carregado (overworld, Nether, End); `server_scripts/biomeWaystones.js` mapeia a região do bioma pela fonte de biomas (1 célula por chunk, sem gerar chunk), acha o centro (célula mais longe da borda, sempre dentro do bioma) e procura estrutura de superfície da região (`isStructureChunk` + `checkStructurePresence`, sem portal em ruínas). Com estrutura, o waystone vai num chão aberto dentro de uma peça dela (caminho, grama, pedra; nunca telhado nem piso de casa); com cidade do Lost Cities, vai numa rua da cidade, ou nada se a cidade já tem waystone na região (entra na lista `sunlitWaystones` e na regra dos 5 chunks). Sem nada, vai no centro. `server_scripts/biomeWaystonesPlace.js` escolhe a variante e coloca como a feature do próprio mod (origem `wilderness`, nome gerado).
- **Variantes**: floresta do Nether = tijolo do Nether vermelho; Nether = blackstone; End = end stone; oceano = prismarine (no fundo do mar, alagado); badlands = tijolo de barro; deserto, areia e seco = arenito; assombrado e morto = deepslate; mágico = purpur; pântano, selva, exuberante, cogumelo, úmido e mata fechada = musgo; depois as tags `waystones:has_structure/*` do mod; o resto, o padrão. Usa as tags `c:` para cobrir os biomas de mods.
- **Limites**: rio, praia e costa de pedra ficam sem waystone (faixas sem centro); biomas de caverna também (a amostra é na superfície). Região com menos de 16 chunks não ganha. Região gigante (mais de 2048 chunks, oceano) é dividida em blocos de 40x40 chunks, um waystone por bloco com 100 chunks ou mais. Chunk com claim do FTB Chunks é pulado. Mundo já gerado também recebe, quando o chunk do alvo carrega.
- **Cuidado de implementação**: a semente do mundo (long de 64 bits) perde precisão como número JS, então o script nunca calcula posição de estrutura com ela; usa `isStructureChunk`, que lê a semente dentro do Java.
- **Reverter**: apagar os três scripts; os waystones já colocados ficam no mundo.

#### 2026-12-22: fonte padrão volta a ser branca

- **Pedido**: a fonte padrão deve ser branca; o resource pack atual muda isso.
- **Causa**: o `Extra Flowery GUI.zip` traz `ascii.png`, `accented.png` e `nonlatin_european.png` pintadas de rosa (205, 142, 184). O desenho das letras é idêntico ao do jogo, só a cor muda.
- **Decisão**: `kubejs/assets/minecraft/font/default.json` ganhou, depois dos 29 ícones, cópias brancas das três folhas do jogo com nome próprio (`society:font/pipinha_*.png`), que o resource pack não substitui. O zip, a lista de packs e o `options.txt` não mudaram. A fonte da mesa de encantamento e a dos illagers seguem com a cor do pack. Gerado por `tools/pack_tools/build_font_icons.py`.
- **Verificação**: os 2413 caracteres da fonte do jogo estão cobertos, as folhas só têm branco puro, o provider e a imagem dos ícones ficaram idênticos e uma amostra renderizada fora do jogo saiu branca. Falta ver no jogo.
- **Reverter**: tirar do `default.json` os providers `pipinha_nonlatin_european`, `pipinha_accented` e `pipinha_ascii` e a reference a `minecraft:include/space`.

#### 2026-12-23: conserto na bigorna com o material principal

- **Pedido**: toda ferramenta deve poder ser consertada só com o principal material usado para criá-la (tesoura com ferro, vara de pesca com galhos).
- **Decisão**: `startup_scripts/forgeEvents/toolRepairMaterial.js` no `AnvilUpdateEvent`, sem mod novo. O material sai da receita do pack: na smithing table é o material do upgrade; na bancada é o insumo mais usado (barra e gema ganham empate; graveto, linha, pena e sílex só contam quando não há nada melhor). Item que só se compra em loja (vara de pesca, isqueiro) usa a tabela `REPAIR_SHOP_ITEMS`. O material que o item já aceitava continua valendo.
- **Custo**: igual ao do Easy Anvils: 25% da durabilidade e 1 nível por unidade. Mudou lá, mudar `REPAIR_SHARE` e `REPAIR_LEVELS_PER_UNIT`.
- **Mod novo com ferramenta**: não precisa de nada se ela tiver receita. Se a receita sair do pack, pôr o item na tabela. O log `[toolRepair] ... without a rule` lista, a cada mundo aberto, o que ficou sem regra.
- **Reverter**: apagar o script.

#### 2026-12-23: Accessories desativado, chapéus de volta ao Curios

- **Pedido**: o slot do Simple Hats ia para um lugar inacessível e os itens equipados nos slots do Curios não apareciam no personagem.
- **Causa**: o Accessories 1.1.0-beta.54 (mod id `accessories`) entrou em 2026-12-20 como dependência que o CurseForge exige para o resource pack Immersive Interfaces - Accesories. Com ele presente, o Simple Hats troca o Curios pelo Accessories (ver `erros-comuns.md`).
- **Decisão**: jar renomeado para `.jar.disabled`. Nenhum mod de `mods/` exige o Accessories (só dependência opcional), e o resource pack tem texturas próprias para o Curios, então continua ativo. O jar nunca esteve no `mods_instalados.tsv` nem no menu inicial, então lista, contagens e changelog não mudam.
- **Verificação**: código do Simple Hats 0.4.1 e do SeasonHUD 2.0.11 lido no jar, dependências de todos os jars e slots gravados nos saves. Falta ver no jogo.
- **Reverter**: tirar o `.disabled` do nome do jar.

#### 2026-12-23: movimentos do ParCool valem em contraption do Sable

- **Pedido**: os movimentos do ParCool funcionarem na contraption.
- **Causa**: o ParCool procura parede, borda e barra com `noCollision`, `getBlockState` e `collideBoundingBox` nas coordenadas do mundo, e os blocos da contraption ficam no plot dela (a uns 20 milhões de blocos). O Sable só cobre a colisão do corpo e o `clip`.
- **Decisão**: no `pipinha_skybound` (pacote `parcool`, `pipinha_skybound.parcool.mixins.json`), sem jar novo. No cliente, enquanto a ação roda, o jogador é descrito nas coordenadas do plot (`ContraptionFrame`) e volta ao mundo no fim; `ContraptionParkour` escolhe a contraption. O alvo de movimento acompanha a contraption, e o jogador pendurado vira "tracked" no Sable, que o carrega junto.
- **Cobre**: agarrar borda, barra, subir, soltar para trás, vault (a regra de cerca, portão e muro continua), pulo na parede, corrida na parede (vertical e horizontal), deslizar na parede, poste, esconder em bloco, tirolesa com as duas pontas na mesma contraption, gancho e o espaço livre do mergulho. Rolagem, esquiva, corrida e pulo longo não olham bloco e ficaram como estavam.
- **Limites**: contraption inclinada mais de uns 37 graus fica de fora. Em multiplayer, a ponta da corda do gancho de outro jogador pode aparecer até 1 bloco fora do lugar (o ParCool sincroniza o ponto em `float`).
- **Verificação**: fora do jogo. Build, os 12 mixins aplicados às 17 classes alvo com o Mixin 0.8.7 e verificador de bytecode, e a conta de rotação e posição com a `Pose3d` do Sable. Falta ver no jogo; o log `[parcoolsable]` marca o início de cada ação numa contraption.
- **Reverter**: tirar o bloco `[[mixins]]` do `pipinha_skybound.parcool.mixins.json` no `neoforge.mods.toml` do mod e recompilar.

#### 2026-12-23: ParCool prioriza agarrar e subir em vez de deslizar na parede

- **Pedido**: no mundo e nas contraptions, o personagem deslizava na parede quando deveria ficar preso na borda ou subir.
- **Causa**: agarrar e deslizar usam a mesma tecla, e o `HangOn` do 4.x só olha uma faixa de 0,36 bloco na altura das mãos, uma vez por tick. O deslize chega a uns 0,6 bloco por tick, então a borda passava entre dois ticks. Em canto com parede mais alta ao lado, a borda era sempre recusada.
- **Decisão**: no `pipinha_skybound`, pacote `parcool` (`LedgeReach`, `HangOnMixin`, `SlideDownMixin`, `WallJumpMixin`, `ClimbUpMixin`, `HangOnServerMixin`). A borda cruzada na queda do último tick é agarrada (até 1 bloco), com 0,3 bloco de folga acima das mãos no ar. O deslize não começa se há borda logo abaixo das mãos nem quando a corrida vertical está para sair. Pendurado e de frente para a borda, o pulo sobe em vez de saltar da parede, e subir cabe em canto. Agarrar zera a distância de queda, como na 1.20.1 (o valor negativo do resgate do vazio fica).
- **Não muda**: parede lisa sem borda ao alcance continua deslizando; gelo não segura.
- **Verificação**: fora do jogo. Mixins aplicados às 19 classes alvo e simulação de queda com as classes reais, no mundo e em coordenada de plot: queda de 2 a 6 blocos agarrava em 69% e passou a 100%; de 6 a 20, de 32% para 97%; em canto, de 0% para 100%. O log `[parcoolledge]` marca cada borda que o ParCool teria perdido.
- **Reverter**: tirar esses mixins de `pipinha_skybound.parcool.mixins.json` e recompilar.

#### 2026-12-23: leva de decoração e visual, saída do Cinematic e dos Hands-On

- **Pedido**: troca de mods feita pelo dono em `mods/`, registrada quando ele avisou que tinha terminado.
- **Entram**: Decocraft 3.0.11 (`decocraft`), Decocraft Nature 1.0.7 (`decocraft_nature`), Unusual Furniture 2.0.7 (`unusual_furniture`), Too Many Paintings 26.08.16 (`toomanypaintings`), KJ Foliage 2.0.0 (`kjgrass`), Fancy World Animations 1.3.17 (`fwa`), Having a Blast 0.2.18 (`havingablast`), Freecam 1.3.0 (`freecam`), Minecraft Cursor 3.11.3 (`minecraft_cursor`) e Smooth Swapping 0.9.3.2 (`smoothswapping`). Nenhum trouxe biblioteca nova.
- **Saem (`.jar.disabled`)**: Cinematic Interactions 0.18.30, Modded Stations 0.4.0, Hands-On Delight, Furniture e Let's Do, e o `pipinha_cinematic_toms`, que só existe para o Cinematic. As configs deles ficam, para a volta não perder ajuste.
- **Fora do git**: `config/CSC/backup` e `config/CSC/report-queue` (construções do jogador, com o nick dele), o jar desativado do Accessories e o `config/accessories.json5`.
- **Menu inicial**: oito linhas em Novidades e uma em Saiu, nos 4 idiomas; Decocraft, Unusual Furniture e Too Many Paintings também no `README.md` e nos `READ_FIRST`.
- **Harmonização**: o Every Compat já cobre as madeiras do Unusual Furniture. Os móveis novos não entraram em loja nem na lista do Sound Physics.
- **Verificação**: `tools/modcheck` (faixas de versão e mixins) e `logs/latest.log` da sessão de 2026-12-23 01:23, com os dez carregados. Erros no log: a loot table `decocraft:blocks/picnic_basket` não é lida (a cesta quebrada não deve cair), e o Veil não recompila o shader `kjgrass:kj_grass`.
- **Reverter**: tirar o `.disabled` dos que saíram, desativar os que entraram e desfazer as linhas de lista, contagem e menu.

#### 2026-12-23: botões do Quark nos baús, crash do spawner e hostis criados por blocos

- **Pedido**: os botões de arrumar e puxar itens não aparecem nos baús com o resource pack ativo; o jogo crashou ao quebrar um spawner; com os hostis desligados, o ovo de aranha das cavernas ainda solta aranha (o ovo fica, a aranha não).
- **Botões**: o Immersive Interfaces desenha a arte do baú como uma letra gigante no título, e o título é pintado depois dos botões. O `pipinha_curiosfix` redesenha os ícones do Quark logo depois do título (`QuarkButtonsOnTop`, `QuarkInventoryButtonMixin`). Vale para todo recipiente com arte no título. Nenhum resource pack nem `options.txt` mudou.
- **Crash**: o spawner quebrado acionou uma armadilha de poção da mina, e o Sunrise Gardening 1.4 lia o mundo pelo dono da poção, que não existe quando ela sai de um ejetor. O `pipinha_lostcityfix` usa a própria poção no lugar (`SunriseSplashOwnerMixin`).
- **Hostis desligados** (`hostileSpawnToggle.js`): mob hostil que entra no mundo sem tipo de spawn (criado direto por bloco ou item: ovo de aranha, pedra infestada, vaso de saque, urna, endermite da pérola) é barrado; o bloco quebra normalmente. Também passam a ser barrados trial spawner, cerco e spawn por gatilho. Continuam chefes, raid, ovo de spawn, comando, conversão, mob nomeado ou persistente. `/summon` com NBT também não tem tipo de spawn e é barrado.
- **Verificação**: fora do jogo. Build, alvos dos mixins no bytecode, `tools/modcheck`, sintaxe no Rhino 2101 e a regra simulada com 19 casos falsos. Falta ver no jogo; os logs `[CuriosFix/Quark]` e `[hostileSpawnToggle] blocked` marcam a primeira ocorrência.
- **Reverter**: tirar os blocos `[[mixins]]` do `quark` e do `sunrise` nos dois mods (e o registro do `QuarkButtonsOnTop`) e recompilar; desfazer o commit no script.

#### 2026-12-24: hostis desligados passam a ser barrados em Java, com lista de exceções

- **Pedido**: o dono morreu duas vezes para um Vindicator com a opção de não ter hostis ligada, e é a terceira vez que o assunto volta.
- **Causa**: o Vindicator era de uma sala do Better Mineshaft. Mob de estrutura é persistente, e o script poupava todo mob persistente ("removed 0 hostile mobs" 3 s antes da morte). Além disso, ele entra no mundo como novo e com tipo `STRUCTURE`, e a correção de 2026-12-23 só olhava os novos sem tipo.
- **Decisão**: a regra saiu do `hostileSpawnToggle.js` (que fica só com os botões e a opção) e foi para o `pipinha_society` (`HostileSpawnGuard` e `HostileRule`). Antes havia uma lista do que barrar; agora todo hostil é barrado, menos as exceções. São quatro barreiras: evento de spawn, entrada no mundo (novo ou carregado do save), mirar num jogador e ferir um jogador. Nas duas últimas o mob some e o golpe não conta.
- **Exceções**: Wither, dragão e chefes da tag `c:bosses`, raid, ovo de spawn, comando, balde, ejetor, conversão, mob com etiqueta, na coleira, com dono, aldeão zumbi em cura e personagens persistentes do Youkai's Homecoming. Warden e Elder Guardian deixaram de ser exceção.
- **Durabilidade na morte**: o Iron's RPG Tweaks e o `infiniteDurability.js` cobravam os mesmos 15% + 15, então cada morte custava o dobro do que o chat dizia. Agora conta uma vez.
- **Save do dono**: `Floating Islands`, machado e picareta de ferro voltaram de 508 para 254 de dano (valor de antes das duas mortes). Cópia dos arquivos em `backups/durabilidade-2026-12-24/`.
- **Verificação**: fora do jogo. Build, `HostileRule` com 30 casos (o Vindicator do save incluso), sintaxe no Rhino 2101, `ranges.py`. Os eventos em si só rodam no jogo; o log `[HostileGuard]` marca cada barreira por mob, e `allowed attacker` mostra quem feriu o jogador por ser exceção.
- **Reverter**: desfazer o commit e recompilar o `pipinha_society`.

#### 2026-12-24: com hostis desligados, nenhum mob hostil existe (substitui a lista de exceções)

- **Pedido**: "não é para ter mob hostil algum", e os que nascerem ou já estavam lá devem sumir. Quarta vez; as exceções eram escolha do agente, não do dono.
- **Decisão**: `HostileSpawnGuard` sem exceção nenhuma e `HostileRule` removido. Hostil é todo mob da categoria MONSTER ou que implementa `Enemy`, vanilla ou de mod: some Wither, dragão, Warden, raid, ovo de spawn, comando, etiqueta, coleira, dono e personagens do Youkai's Homecoming. É barrado ao nascer e ao entrar no mundo, e uma varredura a cada 5 segundos remove o que ainda estiver carregado.
- **Animais**: bicho que não é hostil por tipo não consegue atacar quem não bateu nele antes (o ataque é cancelado, o bicho fica). Lobo, abelha e outros `NeutralMob` seguem reagindo a provocação.
- **Raio**: aldeão e porco atingidos não se convertem, senão sumiriam junto com o hostil barrado.
- **Consequências**: sem estrela do Nether, sem luta do dragão (o portal de saída do End não abre) e sem raid enquanto a opção estiver ligada.
- **Verificação**: fora do jogo. Build, eventos canceláveis conferidos no NeoForge 21.1.265, NPCs do Easy NPC usados no pack registrados como MISC. Falta ver no jogo; log `[HostileGuard]`.
- **Reverter**: desfazer o commit e recompilar o `pipinha_society`.

#### 2026-12-24: Maria avisa o que se perde com os hostis desligados

- **Pedido**: aviso no chat ao pôr cabeça de Wither na areia das almas e ao chegar a 10 blocos de um portal do End. Quem fala é a Maria, só com o rosto e o texto, sem precisar dela no mundo.
- **Decisão**: `HostileNotices` no `pipinha_society`, ativo só com a opção desligada. Rosto da fonte `society:npc_faces` (o mesmo das dicas) e textos `sunlit.hostile_notice.*` em `kubejs/assets/sunlit/lang/`. O aviso do Wither sai a cada cabeça encostada em areia ou solo das almas, por qualquer lado. O do portal conta também a moldura apagada, sai uma vez por aproximação e volta depois de o jogador se afastar 16 blocos.
- **Extra**: se o dragão nunca foi morto no mundo, uma segunda linha avisa que a saída do End não abre.
- **Verificação**: fora do jogo. Build, JSON dos textos e código do rosto conferidos. Falta ver no jogo.
- **Reverter**: tirar o registro do `HostileNotices` em `Society.java` e recompilar.

#### 2026-12-24: dicas de relacionamento verdadeiras e numa lista só

- **Pedido**: o que a dica diz do morador tem que valer no presente (Leon e o que ele não gosta, Veronica e as ovelhas), com mais dicas e todas agrupadas, para um pop-up do despertar ler depois.
- **Lista**: `global.relationshipTips` em `kubejs/startup_scripts/relationshipTips.js` (42 dicas; morador, presentes prometidos e chave do texto). `global.relationshipTipText(tip)` devolve o texto com o rosto. O pop-up lê daqui, sem copiar a lista.
- **Mod Tips**: as dicas de relacionamento não têm arquivo no mod Tips (ver "dicas de relacionamento só no amanhecer"). `node tools/pack_tools/check_relationship_tips.js` acusa texto faltando e dica de relacionamento nas pastas `tips/`.
- **Gostos novos**: Leon odeia peixe. Veronica gosta de `#society:sheep_products` (leite, queijo, lã e o que se faz com lã) e ama lã fina, merino e queijo de ovelha curado. Caroline gosta de `#society:goat_products` (o leite de cabra caía em "não gosta"). As duas tags entraram em `#society:villager_gift`, porque lã nem podia ser dada de presente.
- **Fora da tag de ovelha**: carne de carneiro (contradiz a dica) e linha, runas, Mana String e lente do Botania, que só passam pela lã. A lista de itens feitos de lã veio das receitas; mod novo com item de lã entra à mão.
- **Ordem dos gostos**: item citado pelo id vence tag, e entre tags o "odeia" vem antes do "neutro". Antes a Veronica gostava de Tubasmoke, a Evelyne era neutra a peixe e chá de trufas, e a Caroline a bala e energético, apesar de a tabela dizer o contrário.
- **Verificação**: fora do jogo, no Rhino do pack, com cada presente prometido nas dicas passando pela função real. Falta ver no jogo.

#### 2026-12-24: moradores conversam entre si e com o jogador

- **Pedido**: os moradores ativos do jogador conversam de tempos em tempos, entre si e com ele, com vínculos de verdade e falas conforme a afinidade. No commit, este patch é a "atualização do relacionamento".
- **Quem fala**: morador que o jogador já conhece e que tem casa posta por ele (`dayLastPlaced` maior que 0), ou que está a até 48 blocos (casa posta por outro jogador). Só o jogador dono da afinidade vê as mensagens, no chat, no formato dos avisos da Maria.
- **Quando**: 3 a 6 minutos depois de entrar, depois a cada 8 a 15 minutos. Dormindo ou morto, espera.
- **Vínculos**: os 36 pares têm um tipo (casal, paixão, amizade, chefia, rivalidade, atrito, vizinhança) e de 1 a 3 conversas em ordem. A 2ª pede 2 corações e a 3ª pede 4, com pelo menos um dos dois. Casal, paixão e amizade conversam o dobro. Os vínculos vieram dos diálogos que já existiam (Caroline e Veronica, Aiden e Leon, o segredo da Haruna) e das dicas de relacionamento.
- **Entre moradores** (revisto pelo dono em 2026-12-25): conversa entre dois moradores nunca fala com o jogador nem cita o nome dele. Saíram os comentários ao jogador no fim da conversa; o gerador recusa `%s` nos `pairs_*.txt`.
- **Com o jogador** (revisto pelo dono em 2026-12-24): nenhuma fala espera resposta. Saíram os botões e o `/npcreply`. A maioria é papo furado e saudação, em três níveis de afinidade (0 e 1, 2 e 3, 4 e 5 corações). Não muda a afinidade nem dá item.
- **Interações recentes**: o morador comenta a última compra na loja dele (troca do Carlos incluída, câmbio de moeda não), o último presente (gostou, indiferente, não gostou) ou a última conversa. Cada lembrança é dita uma vez, com 25% de chance por rodada, e some depois de 3 dias. Conversa só entra quando não há compra nem presente. Quem grava é `global.rememberVillager` (`globalNPCHandlers.js`); a loja é ligada ao morador pelo retrato (`texture`).
- **Fonte**: `tools/pack_tools/villager_talks/*.txt` (inglês e português na mesma linha), depois `node tools/pack_tools/gen_villager_talks.js`, que gera `startup_scripts/villagerTalks.js` e `assets/society_talk/lang/`. O motor é `server_scripts/npcs/villagerChat.js` (tempos e chances no topo; log `[villagerChat]`).
- **Verificação**: fora do jogo, `tools/pack_tools/js_harness/run_villager_chat.sh` (Rhino e NBT reais). Falta ver no jogo.

#### 2026-12-24: estações por semana, com duração e região à escolha

- **Pedido**: trocar "early, mid, late" por "Dia 1 da primeira semana de inverno", 4 semanas por estação como padrão, duração escolhida pelo jogador, regiões reais como a América Latina (calor contínuo, só chuva e seca, no máximo 2 semanas cada) e biomas de clima fixo como estão.
- **Texto da tela** (pedido do dono, 2026-12-24): HUD e minimapa mostram só "First week, Dry season" (`SeasonText.hud`), com quebra na vírgula quando não cabe sob o minimapa. O dia continua na dica do calendário e nos comandos (`SeasonText.date`).
- **Plano por mundo**: `com.pipinha.society.season` no `pipinha_society` guarda região e dias em `pipinha_season_plan` (dados do overworld) e manda no Serene Seasons por mixin em `SeasonTime`. O `sub_season_duration` do `seasons.toml` só serve para ler a data de mundos anteriores ao plano: não mudar esse valor.
- **Onde se escolhe**: botão do calendário na linha da Dificuldade, nas Opções do mundo e na criação de mundo (`SeasonButtons`, `SeasonScreen`). Servidor: `/pipinha_seasons`.
- **Regiões**: Quatro estações (3 a 84 dias, padrão 28); América Latina, Sul da Ásia e África tropical (3 a 14 dias por fase, padrão 14), que mudam só a força da chuva. As duas últimas foram escolha do agente ("regiões reais como...").
- **Quatro estações por baixo**: nas regiões tropicais elas continuam, porque lojas, peixes e bônus dependem delas. Chuva = primavera e verão, seca = outono e inverno. Planta cresce na fase inteira. Um ano tropical tem 2 fases.
- **Biomas tropicais em mundos de quatro estações**: seguem quentes o ano todo, mas a chuva e a seca deles, que duravam 60 dias, também respeitam o teto de 14.
- **Tag por região**: `Holder.Reference#is` responde que o bioma é `sereneseasons:tropical_biomes` nas regiões tropicais, então qualquer mod que consulte a tag acompanha. Fora: `blacklisted_biomes` e biomas com temperatura base abaixo de 0,15.
- **Clima e temperatura**: o Dew Drop recebe os dias prontos (`DewDropWeather`): seca sempre limpa. O LSO usa as temperaturas de chuva e seca dele, mesmo com `Tropical Seasons Enabled` desligado no config, menos nos biomas de clima fixo frio, que ficam como antes.
- **Mundos existentes**: a data é convertida para o novo tamanho na primeira carga, na mesma estação e hora do dia.
- **Verificação**: fora do jogo. Conta conferida em todas as durações e regiões; mixins aplicados pelo Sponge Mixin 0.8.7 com MixinExtras sobre os jars do pack, bytecode verificado. Falta ver no jogo.
- **Reverter**: desfazer a mudança e recompilar o `pipinha_society`; a data dos mundos convertidos fica até 2 dias por estação fora do lugar.

#### 2026-12-24: acordar às 6:00 e aviso da manhã com lucro, estação e dica

- **Pedido**: acordar às 6:00 a tempo de ouvir o sino, ver o pop-up do lucro da 1.20.1 com os dias até a próxima estação e, depois, uma piscada vertical que troca o conteúdo por uma dica de relacionamento.
- **Horário**: o Seamless Sleep deixava o jogador sair da cama às 5:27; ver `erros-comuns.md`.
- **Aviso**: `startup_scripts/morningReport.js` soma as vendas e o pacote `morning` do `pipinha_society` desenha, no canto, na caixa e com a digitação do aviso antigo. O Ember's Text API não escala só na vertical. Tempos em `MorningTimeline`: 8 s de lucro, piscada de 0,4 s, 10 s de dica.
- **Várias caixas**: um aviso só, com a soma. O nome da caixa aparece quando todas as que venderam têm o mesmo nome.
- **Quando aparece**: toda manhã, com o sino, mesmo sem venda (lucro 0), por pedido do dono em 2026-12-24. As caixas básicas vendem nos ticks 5 a 14 e `morningReportTick.js` chama `global.startMorning` no 15: se já houve venda, nada se repete. A caixa inteligente vende a cada 4000 ticks e também mostra o aviso na hora da venda.
- **Sino**: um por jogador, tocado só para ele, mesmo com várias caixas ou jogadores por perto. O sinal de redstone segue calando a caixa inteligente; na básica não cala mais, porque o aviso vem toda manhã e precisa somar a venda dela.
- **Caixa cheia**: sem nenhuma venda, o aviso espera a mensagem de caixa cheia sair do canto.
- **Dias**: `SeasonText.untilNext`, pelo plano de estações do mundo. Em região ou bioma tropical conta até a Chuva ou a Seca. As dicas vêm de `global.relationshipTips`.

#### 2026-12-24: capítulo do barco só com o barco inicial, piloto automático no II (pedido do dono)

- **Pedido**: tirar do capítulo do barco as missões de construir um barco do zero e levar o piloto automático, com o caminho até ele, para o mid game, no II.
- **Decisão**: "Seu Próprio Barco" saiu do pack, com os avisos que apontavam para ela. "Mais Empuxo", "Que Altura É Essa?", "Altitude Constante", "Apontando o Caminho" e "Piloto Automático" foram para o II - Farm Building, num grupo sem dependência, com os mesmos ids, tarefas e recompensas, então o progresso continua. Substitui a trilha de 2026-12-22.
- **Reverter**: voltar pelo git os dois capítulos e `airship_guide/`, e rodar o gerador.

#### 2026-12-24: missões contadas pelos moradores (pedido do dono)

- **Pedido**: as missões ligadas às obrigações de um morador são contadas por ele, com o rosto na missão e o texto como fala. O que não tem interlocutor continua com o narrador.
- **Decisão**: 513 missões ganharam retrato (o mesmo dos diálogos, `dialog:textures/portraits`, 64x64), nome e texto em primeira pessoa. Maria: cultivo, bichos e companheiros. Leon: vendas, cozinha e bebidas. Caroline: dinheiro. Aiden: ferramentas, armas e minérios. Ace: construção, madeira e estradas. Veronica: armazenamento e Create. Carlos: Caverna do Crânio e escambo. Evelyne: magia, Nether, golems e teletransporte. Haruna: pesca e barcos. Selene: perfeição e maestria. Carvalho Sábio: resina e tronco de cogumelo.
- **Narrador**: Welcome e "Seu Barco Voador" inteiros, as regras de bundle ("só N necessários") e as missões de interface ou configuração. As 5 missões do piloto automático só ganharam uma fala de abertura da Veronica: o texto delas não mudou.
- **Fonte**: `tools/pack_tools/quest_voices/*.txt` (inglês e português na mesma linha; vozes e formato no `README.md` da pasta), aplicada por `tools/pack_tools/gen_quest_voices.py`. Idempotente.
- **Junto**: essas missões não tinham descrição em `pt_br` (apareciam em inglês) e agora têm. Títulos e subtítulos não foram tocados. "Starting Farming" dizia 30 dias por estação e passou a dizer 4 semanas, à escolha de quem joga.
- **Verificação**: fora do jogo. Números e termos destacados comparados com o original, chaves e texturas conferidas, Welcome e barco idênticos. Falta ver no jogo.
- **Reverter**: voltar pelo git `lang/en_us.snbt` e as langs `en_us` e `pt_br` do `ftbquestlocalizer`.

#### 2026-12-24: missões dão roupa e acessório, e menos missões dão extra (pedido do dono)
- **Pedido**: "Todas as missões estão dando comida ou chapéus, mas primeiro que eu pedi cosméticos; ou seja, era para conter roupas também. E segundo que quando pedi isso mencionei que não deveriam ser todas..."
- **Achado**: `quest_cosmetic` só tinha duas bolsas de chapéu do Simple Hats, e 976 das 1237 missões (79%) tinham o extra, o que na prática parecia todas.
- **Decisão**: `quest_cosmetic` passa a 112 itens: 55% roupa (suéteres, camisas, vestidos, roupa de chef, de vinicultor, de festa e de praia), 25% chapéu (as bolsas continuam, com bonés e chapéus de outros mods) e 20% acessório (cachecol, gravata, óculos, colar, boias e enfeites do Botania). As cores da mesma peça dividem um peso só. Fora: armadura de combate e item com poder (Relics, anéis do Botania, conjuntos térmicos do LSO). O extra fica em 649 missões (52%), 478 com lanche e 171 com cosmético; 588 ficam sem. Quem continuou não mudou de tipo nem de id, então o que já foi resgatado segue resgatado; as recompensas antigas das missões não mudaram.
- **Ferramenta**: `quest_snacks.py` agora também retira o extra de missão que saiu do sorteio. Lista em `COSMETICS`, fração em `SKIP_SLOTS`.
- **Reverter**: `SKIP_SLOTS = {0, 6}` volta à fração antiga; rodar a ferramenta.

#### 2026-12-24: dicas de relacionamento só no amanhecer (pedido do dono)
- **Pedido**: dica de relacionamento só no amanhecer; nas telas de carregamento e pausa, só dicas sobre o modpack.
- **Decisão**: os 42 JSONs de `kubejs/assets/society/tips/relationship/` saíram, então o mod Tips só sorteia as dicas do pack. As de relacionamento ficam em `relationshipTips.js` e só saem no aviso da manhã.
- **Venda durante o dia**: a caixa inteligente continua mostrando lucro e estação na hora da venda, mas sem dica (`sale.morning` em `morningReport.js`, texto vazio no pacote). Sem dica, o aviso some depois do lucro, sem a piscada.
- **Reverter**: desfazer `morningReport.js` e o pacote `morning`, recompilar o `pipinha_society` e recriar os JSONs a partir da lista.

#### 2026-12-24: piloto automático em capítulo próprio (pedido do dono)
- **Pedido**: "A missão de auto piloto deve ser um capítulo por sí só".
- **Decisão**: as 5 caixas saíram do II - Farm Building para o capítulo "Piloto Automático" (`autopilot.snbt`), no mesmo grupo e logo depois do II, para continuar no mid game. Ids, tarefas, recompensas, textos e ligações são os mesmos, então o progresso continua. Substitui a parte do piloto automático na decisão "capítulo do barco só com o barco inicial", do mesmo dia.
- **Reverter**: devolver as 5 caixas ao II, apagar `autopilot.snbt`, voltar o `filename` em `airship_guide/content.json` e a lista `ORDER` de `build_pet_guide.py`, e rodar os geradores.

#### 2026-12-24: Ilhas Flutuantes é o único tipo de mundo (pedido do dono)
- **Pedido**: remover o modo de jogo que não é de ilhas flutuantes; o jogador é obrigado a jogar nas ilhas.
- **Antes**: Ilhas Flutuantes era o padrão, mas o botão Tipo de Mundo ainda alternava com o Padrão, o criativo liberava todos os tipos (2026-12-16) e "Recriar" mantinha o tipo do mundo copiado.
- **Decisão**: `startup_scripts/forgeEvents/worldCreationLock.js` força `pipinha:ilhas_flutuantes` e o perfil `pipinha_ilhas` em todos os modos, sem exceção, e em "Recriar". Tipo de Mundo e Personalizar ficam escondidos e o botão Cities desativado. Substitui a liberação do criativo de 2026-12-16.
- **Saves antigos**: mundo que já existe em outro tipo não muda e continua abrindo.
- **Limite**: a trava é da tela Criar Mundo; servidor dedicado escolhe o tipo pelo `level-type` do `server.properties`.
- **Reverter**: voltar o `worldCreationLock.js` pelo git.

#### 2026-12-24: bioma Vácuo, sem clima, no vazio entre as ilhas (pedido do dono)
- **Pedido**: longe das ilhas, flutuando sobre o vazio, não há clima e o bioma se chama Vácuo.
- **Decisão**: bioma `pipinha:vacuo` (sem precipitação, sem mobs), escrito pelo `gen_ilhas_flutuantes.py`. Quem aplica é o `pipinha_skybound` (pacote `vacuum`), ao carregar cada chunk do mundo de ilhas, a partir de uns 40 blocos da costa. Assim vale também para chunk já gerado. A fonte de biomas não muda, então `/locate biome` e a Nature's Compass não acham o Vácuo e as waystones de bioma não mudam.
- **Chuva é uma só por mundo**: no cliente, `Level.getRainLevel` cai a zero em 2 segundos quando a câmera entra no Vácuo (céu, nuvens, neblina, partículas e som). O servidor não muda. `SeasonRainMixin` impede a estação chuvosa tropical de fazer chover ali.
- **Estações**: o Vácuo não entra nas tags do Serene Seasons. O barco recebe do Sable o bioma de onde está: `infertile_biomes` pararia a plantação do barco, e `blacklisted_biomes` a deixaria crescer o ano todo.
- **Verificação**: codec real do Minecraft e gerador real em 2 seeds (nenhuma coluna de terra no Vácuo, 68% do mapa é Vácuo, cerca de 0,03 ms por chunk). Falta o dono ver no jogo.
- **Reverter**: tirar o bloco `pipinha_skybound.vacuum.mixins.json` do `neoforge.mods.toml` e o pacote `vacuum`, recompilar. Manter o JSON do bioma, que fica gravado nos chunks salvos.

#### 2026-12-24: C2ME fica no pack (pedido do dono)
- **Pedido**: "o c2me vai ficar no pack, atualiza a lista".
- **Entra**: Concurrent Chunk Management Engine 0.4.0-alpha.0.124 (`c2me`), que acelera a geração e o carregamento de chunks. É versão alpha. Só exige o Minecraft 1.21.1; as bibliotecas vêm dentro do próprio jar.
- **Convivência**: o C2ME desliga sozinho três opções do ModernFix que mexem na mesma parte (`release_protochunks`, `paper_chunk_patches` e `chunk_deadlock`). Os mods que ele desaconselha (`dynview` e `betterchunkloading`) não estão no pack.
- **Menu inicial**: sem linha, porque não traz conteúdo visível para o jogador. Pelo mesmo motivo, `README.md` e `READ_FIRST` não mudam.
- **Verificação**: `unzip -t`, `neoforge.mods.toml`, `tools/modcheck` (faixas de versão sem aviso dele; nos mixins, só um alvo opcional da tela de opções do Sodium) e `logs/latest.log` de 2026-12-24, com o mod no Mod List.
- **Reverter**: tirar o jar de `mods/` e desfazer a linha da lista e as contagens.

#### 2026-12-24: névoa sobre o vazio das Ilhas Flutuantes (pedido do dono)
- **Pedido**: o vazio parece esquisito com o Distant Horizons; estudar o FTB Skies II e, de sugestão, ter névoa abaixo do jogador, nas camadas perto do vazio.
- **Achado**: o FTB Skies II Aero instalado não tem Distant Horizons nem névoa própria. O FTB Team Bases só tira, nos mundos de vazio, o disco escuro abaixo do horizonte (`getHorizonHeight`) e o escurecimento do céu perto do fundo (`getClearColorScale`). Aqui o Iris desliga o `enableDhFog` sempre que há shader, então a névoa por altura do `DistantHorizons.toml` não aparece com o Bliss nem com o Complementary.
- **Decisão**: `pipinha_skybound`, pacote `voidfog`. Os dois ajustes do FTB (`VoidHorizonMixin`) e uma camada de névoa desenhada sobre a imagem pronta (`AFTER_LEVEL`, `shaders/core/void_fog.fsh`), que lê a profundidade do jogo e a dos LODs; vale com qualquer shader ou sem nenhum. Começa no Y 16, ou 12 blocos abaixo dos olhos se o jogador estiver mais baixo, e fecha em direção ao fundo. A cor é a da névoa do jogo (hora e clima). Some dentro de caverna, na água e com cegueira. Só em dimensão com o gerador `pipinha:ilhas_flutuantes`, que o servidor informa no login.
- **Ajuste**: altura em `VoidFog.java` (`TOP`, `BELOW_PLAYER`); densidade e força em `void_fog.fsh` (`DENSITY`, `RAMP`, `HORIZON`, `MAX_ALPHA`).
- **Verificação**: compilado; o GLSL real renderizado fora do jogo numa cena sintética (topo das ilhas e céu sem mudança). Nada foi visto no jogo.
- **Reverter**: apagar o pacote `voidfog`, os `void_fog.*`, o `pipinha_skybound.voidfog.mixins.json` e a entrada dele no `neoforge.mods.toml`, e recompilar.

#### 2026-12-24: moradores longe da borda e Haruna no timão, em contraption do Sable (pedido do dono)
- **Pedido**: NPC não fica parado na borda de contraption do Sable (passar por ela pode; com cerca ou parede, ficar também pode). A Haruna fica à frente do manche, como se dirigisse, e isso vira dica.
- **Achado**: o passeio e a volta para casa do EasyNPC miram uma posição do mundo. Com a contraption longe dali, o caminho termina no bloco mais próximo do alvo, que é a borda.
- **Decisão**: `pipinha_skybound`, pacote `npc`. A bordo, o `DeckStrollGoal` assume o passeio: só para onde os 4 lados têm chão (até 3 blocos abaixo), cerca ou parede. O `HelmGoal` leva a Haruna (nome `dialog.npc.fisher.name`) ao lado do piloto no `simulated:steering_wheel` ou no `let_it_walk:pilot_controls`. Timão com o lugar do piloto em borda aberta só vale se não houver lugar coberto em volta.
- **Verificação**: compilado e conferido contra os jars; `check_relationship_tips.js` sem falta. Nada foi visto no jogo.
- **Correção (2026-12-24, o dono viu a Haruna fora do leme)**: nada do pacote ligava no jogo. O EasyNPC 7.18 embrulha o passeio em `OutOfCombatGoal` e o `NpcsAboard` procurava a classe do passeio direto. Agora lê os objetivos do NPC (`getEasyNPCObjectiveData`). O leme também passou a vir antes da regra da borda, só para a Haruna: ela fica no lugar do piloto mesmo sem cerca. Jogador no lugar tem a vez: ela se afasta 2 blocos ou mais e volta quando ele sai. O log `[npcsAboard] Haruna: ...` diz cada mudança (indo, no leme, jogador no leme, sem caminho).
- **Conferido**: bytecode do EasyNPC e do Sable, e o barco do `Floating Islands` lido do save: leme virado para o sul, lugar do piloto com piso inteiro e corda dos dois lados. Falta ver no jogo.
- **Ajuste (2026-12-24, pedido do dono)**: a Haruna cede o leme quando o jogador chega a 2 blocos dele, não só quando pisa no lugar do piloto. Ela se afasta 2 blocos ou mais do leme e passeia como os outros moradores; volta em até 2 segundos depois que o jogador se afasta. A distância fica em `PLAYER_DISTANCE`, no `HelmGoal.java`. Compilado; falta ver no jogo.
- **Ajuste (2026-12-25, pedido do dono)**: o raio passou de 2 para 5 blocos (`PLAYER_DISTANCE`), e a Haruna só volta ao leme 30 segundos depois que o jogador sai do raio (`RETURN_DELAY_TICKS`); se ele voltar antes, a contagem recomeça. A contagem é por leme e não fica salva no mundo. Compilado; falta ver no jogo.
- **Reverter**: apagar o pacote `npc`, a chamada em `PipinhaSkybound.java` e a dica `villager_haruna_helm`, e recompilar.

#### 2026-12-24: Sound Physics Perfected no lugar do Sound Physics Remastered (troca do dono)
- **Pedido**: troca de mods feita pelo dono em `mods/`; aplicar o protocolo.
- **Entra**: Sound Physics Perfected 1.17.3 (`sound_physics_perfected`), só no cliente: eco e som abafado através dos blocos, com raios traçados. Exige NeoForge 21.1.141 ou mais novo e o YetAnotherConfigLib 3.7.1 ou mais novo (o pack tem o 3.8.2). MixinConstraints, MixinSquared e Sable Companion vêm dentro do jar.
- **Sai (`.jar.disabled`)**: Sound Physics Remastered 1.5.2 (`sound_physics_remastered`). Nenhum outro jar depende dele. A pasta `config/sound_physics_remastered/` fica, para a volta não perder ajuste.
- **Configs**: o mod novo lê só o `config/SoundPhysicsPerfected.json5`, que fica como está. Os ajustes do antigo não foram convertidos: lá, trovão, chuva e berrante estavam fora do efeito (taxa 0 no `sound_rates.properties`), e a `soundBlacklist` do novo está vazia.
- **Menu inicial**: uma linha em Novidades e uma em Saiu, nos 4 idiomas. `README.md` e `READ_FIRST` não citavam o antigo e não mudam.
- **Contagem**: continua em 439 jars.
- **Verificação**: `unzip -t`, `neoforge.mods.toml`, `tools/modcheck` (faixas de versão e mixins, sem aviso dele) e `logs/latest.log` de 2026-12-24 18:20, com o mod no Mod List, a config lida e o motor de som iniciado. O efeito no jogo não foi ouvido.
- **Reverter**: tirar o `.disabled` do Remastered, desativar o Perfected e desfazer as linhas de lista, status, docs e menu.

#### 2026-12-24: cosméticos dos loots variados por tipo (pedido do dono)
- **Pedido**: "Continuo vendo muitos chapéus entre os loots mas deveria ser cosméticos em geral, roupas também, e bem diversificado."
- **Achado**: dos 549 itens da lista dos baús, 298 eram do Simple Hats; as roupas do Sewing Kit e do Fauna & Orchestra não entravam nela; mais da metade do sorteio de roupa de clima quente era chapéu; e as escavações do Little Joys, as caixas da pesca do Aquaculture e três temas de baú das cidades só davam bolsa de chapéu como cosmético.
- **Decisão**: o tipo sai primeiro: 45% roupa, 35% acessório, 20% chapéu (`cosmeticTypes` em `loot/chestRulesLoot.js`), depois o mod e o item; as cores da mesma peça contam como uma. `cosmeticClothes` lista as roupas que o filtro de armadura barraria. Item removido do pack ou duplicado não sai. Bolsa de chapéu em qualquer baú vira cosmético sorteado. Em 25 escavações e 3 caixas a bolsa deu lugar à tabela `society:cosmetic/any` (126 itens, contando as bolsas, sem item com poder, mesmos 45/35/20), com o mesmo peso de antes.
- **Verificação**: simulação no Rhino do pack com registro de itens aproximado: chapéus nos baús de 39% para 22% dos cosméticos, e de 78% para 22% onde a tabela dava bolsa. Falta ver no jogo.
- **Fora**: máquina de prêmios, loja do andarilho e chapéus de mobs do Halloween e Natal seguem como estavam.
- **Reverter**: `cosmeticTypes`, ou os arquivos pelo git.

#### 2026-12-24: Distant Horizons desativado e argumentos de Java de volta (travadas por falta de memória)
- **Pedido**: "Algo está causando um lag constante". Baixar a RAM do perfil e o gráfico não resolveu; com 8 GB no perfil o PC de 16 GB chega a 15.
- **Achado**: com 6816 MB, o `logs/latest.log` das 19:29 tem 90% de memória ao entrar, "Insufficient memory detected" do Distant Horizons e atrasos de 13 a 27 s no servidor interno. Nas sessões mortas hoje pelo `kill-ram-98`, o Java estava com 11 a 12,4 GB. O `javaArgsOverride` de 2026-12-06 estava `null`, sem causa conhecida. Falta de heap é conclusão pelos sintomas; não havia log de GC.
- **Decisão** (autorizada pelo dono): `DistantHorizons-3.3.3` (`distanthorizons`) vira `.jar.disabled`; o perfil fica em 6816 MB com os argumentos de 2026-12-06, mais `-Xlog:gc,safepoint` em `/home/Orgo/Documentos/curseforge/minecraft/pipinha-gc.log` (fora da instância porque o caminho dela tem espaço e apóstrofo).
- **Dependências**: só o `pipinha_skybound` usa classes dele, como opcional (`ModList.isLoaded` na névoa e mixins `required: false`).
- **Menu inicial**: linha em Saiu em inglês e pt-BR e raio 100 tirado de Mudou. `README.md` e `READ_FIRST` não citavam o mod.
- **Contagem**: 439 para 438 jars.
- **Verificação**: argumentos aceitos por `java -version` no Java do CurseForge; não visto no jogo.
- **Reverter**: tirar o `.disabled` e desfazer lista, status, docs e menu; o cache `data/DistantHorizons.sqlite` dos saves não foi tocado. Perfil: `javaArgsOverride` = `null`.

#### 2026-12-24: arquivos de outros idiomas apagados, só `en_us` e `pt_br` (decisão do dono)
- **Pedido**: "você manteve coreano e chinês sendo que eu especifiquei que deveria ser apenas inglês e português brasileiro". A decisão é de 2026-11-10; a lista de idiomas já era filtrada pelo `pipinha_langfilter`, mas os arquivos e o checklist do menu continuavam com os outros.
- **Decisão**: saem 1.140 arquivos de tradução do pack em 10 idiomas (maioria coreano, chinês, francês e tailandês) de `kubejs/assets`, `patchouli_books`, `config/fancymenu` e das fontes do `pipinha_skybound`. `AGENTS.md`, `conventions.md` e as ferramentas de texto passam a tratar só dos dois. Registros antigos que citam 4 ou 6 idiomas são histórico.
- **Fora**: traduções dentro dos jars (o `pipinha_skybound` já compilado perde as dele na próxima compilação) e os arquivos do Konkrete (`config/konkrete/locals`), que são dos mods.
- **Reverter**: `Instances/pipinha-idiomas-removidos-2026-12-24.tar.gz`, com as edições que ainda não tinham commit.

#### 2026-12-24: tooltip de mira com o dono do animal e o morador da casa (pedido do dono)
- **Pedido**: ver de novo o dono do animal domado e, ao mirar numa casa de morador (`society:villager_home`), de quem ela é.
- **Causa**: o Jade (`animal_owner`, ligado) só lê o dono vanilla (`OwnableEntity`). Animal domado pela doma universal do Redomesticate (vaca, galinha, coelho...) guarda o dono no próprio mod.
- **Decisão**: `society:pet_owner_jade` mostra o dono do Redomesticate com o mesmo texto do Jade (`jade.owner`) e se cala quando o Jade já mostra. `society:villager_home_jade` mostra "Casa de <morador>" (`jade.society.villager_home`); "de quem" foi lido como o morador, não o jogador que convidou. Arquivos: `registration/registerJadeData.js` e `jadeClient.js`.
- **Verificação**: 7 casos no Rhino do pack com Jade simulado; API conferida nos jars. Não visto no jogo.
- **Reverter**: tirar os dois providers e a chave de idioma.

#### 2026-12-24: missões dão muito menos comida (pedido do dono)
- **Pedido**: "As missões estão dando muita comida. Reduza drasticamente".
- **Decisão**: o lanche cai de 478 missões (comida e bebida juntas) para 59, com um item só: 32 dão comida e 27 dão bebida. As 7 recompensas fixas de 4 comidas prontas passam a 1. Os cosméticos ficam nas mesmas 171 missões. Não mudaram: ingrediente, semente, ração, doce de pedra mágica e a comida que já vinha de 1 em 1.
- **Ferramenta**: `SNACK_ONE_IN` em `tools/pack_tools/quest_snacks.py`, que agora também tira só parte do lanche de uma missão.
- **Verificação**: capítulos comparados antes e depois com o leitor de SNBT; só essas recompensas mudaram. Não visto no jogo.
- **Reverter**: em `rewards_for`, voltar o `else` com as duas tabelas; tirar antes o lanche das 59 missões (a ferramenta para se achar sorteio diferente) e rodar de novo. As 7 fixas voltam com `count: 4`.

#### 2026-12-24: mochilas sobem de nível na smithing table (pedido do dono)
- **Pedido**: a mochila recebia upgrade na bancada, fora do padrão do modpack.
- **Causa**: os overrides do pack em `kubejs/data/sophisticatedbackpacks/recipe/` usavam `backpack_upgrade` (bancada) nos 5 níveis, até no de netherite, que no mod já é na smithing table.
- **Decisão**: os 5 viram `smithing_backpack_upgrade`, com os mesmos ids: 1 template (engrenagem no cobre), a mochila anterior e 1 bloco do material (barra no netherite).
- **Custo**: cai, porque a smithing table só tem 3 espaços. Antes eram 5 templates por nível, 2 coroas e 6 blocos no cobre, e 1 fragmento prismático no netherite.
- **Fora**: baús, barris e caixas do Sophisticated Storage, que são blocos e continuam na bancada (convertidos no mesmo dia, ver o registro seguinte).
- **Verificação**: JSON, ids e formato conferidos com a receita do jar. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-24: baús, barris e caixas sobem de nível na smithing table (pedido do dono)
- **Pedido**: passar também o Sophisticated Storage para a smithing table, com o custo aprovado das mochilas, sem perder conteúdo, cor/madeira e upgrades instalados.
- **Situação anterior**: na bancada ainda funcionavam o nível de cobre, o barril de ferro a partir do de cobre e todos os baús duplos. Os outros níveis já estavam desligados (`neoforge:false`) e só subiam com os itens de upgrade do Bibliotecário.
- **Decisão**: 35 receitas em `kubejs/data/sophisticatedstorage/recipe/` (baú, barril, 4 barris limitados e caixa de shulker, 5 níveis cada), com os ids do mod: 1 template (engrenagem no cobre), o item anterior e 1 bloco do material (barra no netherite). As 6 receitas `double_*` da bancada ficam desligadas; o baú duplo usa a mesma receita do simples.
- **Tipo**: `minecraft:smithing_transform`, porque o Sophisticated Storage não tem tipo próprio de smithing. A receita vanilla copia todos os componentes do item (id do conteúdo, cores, madeira, materiais), e o mod sobe os espaços para o padrão do nível novo ao ler o item ou colocar o bloco (`StorageBlockItem.getNumberOfInventorySlots`, `StorageWrapper.promoteSlotNumbersToDefaults`; baú duplo em `ChestBlockEntity.expandAndMoveItemsAndSettings`).
- **Diferenças**: o baú duplo custa o mesmo que o simples (a smithing table gasta 1 de cada) e fica com os espaços de upgrade de um baú duplo montado no chão, não com o dobro que a bancada dava. Um baú vinculado secundário (Ender Linker) também aceita a receita, que o mod barrava: não perde nada, mas o material é gasto à toa.
- **Fora**: transformar baú em caixa de shulker continua na bancada (muda o tipo, não o nível). Os itens de upgrade do Bibliotecário, usados no bloco colocado, continuam à venda.
- **Verificação**: ids, item de base e resultado conferidos com as receitas do jar; cópia de componentes e ajuste de espaços lidos no código descompilado. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-25: morador que cai no vazio volta para a morada (pedido do dono)
- **Pedido**: "quando os npcs caírem no void devem voltar para suas villager homes".
- **Situação anterior**: o morador morria no vazio. Ele é imune a dano, mas o `allowBypassInvulnerability=true` do Easy NPC deixa o dano do vazio passar.
- **Decisão**: o morador entra no resgate que já existia para animal domado (`voidFallGuard.js` barra o dano, `voidFall.js` move no tick seguinte). O destino é a morada ligada a ele.
- **Onde fica a morada**: ao colocar, o lugar vira um ponto de rastreio do Sable, igual ao `/home`, guardado por UUID em `pipinhaNpcHomePoints`. Assim ele acompanha contraption que anda, descarrega, monta ou desmonta. Tirar a morada apaga o ponto.
- **Moradas antigas**: sem ponto salvo, a busca é na posição de casa do NPC e depois nas contraptions carregadas; achou, o ponto é criado.
- **Morada não encontrada**: o morador vai para o chão mais próximo, para não se perder.
- **Verificação**: bytecode do Easy NPC e do Sable, e `run_villager_void.sh`, `run_void_fall.sh` e `run_villager_home.sh` sem falhas. Não visto no jogo.
- **Reverter**: pelo git, os três scripts juntos.

#### 2026-12-25: morador que sumiu volta sozinho para a morada (pedido do dono)
- **Pedido**: os moradores do barco de `Floating Islands` sumiram, e a morada quebrada para forçar a volta também.
- **Achado**: às 08:40 de 2026-12-25 o barco seguiu viagem sem o Aiden, a Veronica e a Haruna, que morreram no vazio. O resgate do vazio só entrou na sessão seguinte, e a morada ficava ligada a um morador morto. O item da morada da Veronica passou pelo convés e parou numa esteira do porão.
- **Decisão**: com um jogador a até 48 blocos da morada e o morador fora do mundo carregado por 3 checagens (de 5 em 5 segundos), um novo nasce nela e fica ligado a ela. O antigo, se ainda existir num chunk descarregado, é removido ao carregar. A amizade fica no jogador e não muda.
- **Morada quebrada**: o item vai direto para o inventário de quem quebrou, e não cai mais no chão.
- **Em aberto**: por que o morador se solta do barco em movimento. O log não mostra a causa.
- **Verificação**: `run_villager_home.sh` e `run_villager_void.sh`. Não visto no jogo.
- **Reverter**: pelo git, `villagerHomeMechanics.js` e os testes.

#### 2026-12-25: gerador portátil sustenta 8 vezes mais estresse (pedido do dono)
- **Pedido**: o gerador portátil deve aguentar mais, sem mudar a velocidade.
- **Causa do excesso**: capacidade real, não o estresse fantasma. No save, o motor gira a 32 RPM e sustentava 64 x 32 = 2048 SU. A hélice tem 25 velas, a 2 SU por vela, e gira a 64 RPM (a engrenagem grande dobra a velocidade): 3200 SU. O chain drive tem custo 0 e não muda a velocidade.
- **Decisão**: capacidade de 64 para 512 SU por RPM nas 16 cores, em `config/simulated-server.toml`. A 32 RPM são 16384 SU, o bastante para essa hélice até no limite de 256 RPM do Create (12800 SU). Continua abaixo do motor a vapor (1024).
- **Verificação**: rede lida no save `Floating Islands`, fórmula da hélice e leitura da capacidade no bytecode. Não visto no jogo.
- **Reverter**: voltar as 16 linhas `*_portable_engine` para 64.0.

#### 2026-12-25: carregamento do mundo mais curto (pedido do dono)
- **Pedido**: "O loading do jogo demora infinitamente", e usar cache no que for possível, como o banco de LODs do Distant Horizons.
- **Causa**: em 6 sessões seguidas, a carga de datapacks levava 3,5 min, e 3 min eram de dois scripts nossos. `normalizeDuplicateItems.js` (105 s) fazia 476 varreduras completas em ~83 mil receitas. `normalizeEquivalentItems.js` (78 s) chamava `recipe.replaceInput`, que lança exceção em toda receita no KubeJS 7, e analisava o mesmo JSON até 18 vezes. A checagem das paletas (`sunlitTownsCheck.js`) segurava a entrada por mais ~7 s.
- **Decisão**: cada script passa uma vez pelas receitas e só age nas que citam um item ou tag dos grupos. A checagem das paletas foi para o `pipinha_society` (`TownPaletteCheck`): roda em segundo plano e guarda o resultado limpo em `local/pipinha_cache/town_palettes.txt`, refeito quando muda uma paleta ou a lista de mods.
- **Sem cache nas receitas**: validar o cache exigiria ler o JSON de todas as receitas, que é quase todo o custo que sobrou. Cache sem essa validação deixaria receita editada sem harmonização, em silêncio.
- **Verificação**: scripts antigos e novos no Rhino do pack, com 63.612 receitas dos jars e do `kubejs/data` e ingredientes simulados: JSON final idêntico, 63,8 s contra 8,9 s. Não visto no jogo. No `logs/kubejs/server.log`, a linha "Added ... modified" deve seguir em 928 receitas modificadas com os mesmos mods.
- **Reverter**: pelo git, os dois scripts, `sunlitTownsCheck.js` e o `pipinha_society` (recompilar).

#### 2026-12-25: moradores perto do próprio ofício e lojas completas (pedido do dono)
- **Pedido**: mais comportamentos como o da Haruna no timão (Ferreiro perto de bigorna, Carpinteiro perto de árvore...), descritos no texto de cada morador nos guias, e conferir se o Ace vende toda árvore, o Taberneiro todo alimento, "e assim por diante".
- **Situação anterior**: só a Haruna tinha comportamento, e só em contraption. A Artesã não tinha nenhum.
- **Comportamento** (`pipinha_skybound`, `WorkplaceGoal`): em terra e a bordo, o morador procura um bloco do ofício a até 16 blocos da morada, fica ao lado dele de 30 a 75 segundos, passeia um pouco e volta. Os blocos de cada um são a tag de bloco `society:workplace/<id>`, em `kubejs/data/society/tags/block/workplace/`. O Ace só conta tronco de árvore de verdade (com folhas), e a Maria prefere os animais. A Haruna continua no timão quando há um.
- **Textos**: uma fala por morador no capítulo de moradores (`quest_voices/`) e uma dica por morador (`relationshipTips.js`), como a da Haruna.
- **Lojas** (`tools/pack_tools/villager_catalog.py`, trocas `<loja>_full_*`): Ace +116 mudas, Taberneiro +1030 pratos e bebidas (4 de cada por dia), Ferreiro +10 (metais e bancadas), Pastora +10, Mercado +6 sementes, Pescadora +3, Bruxa +3.
- **Preço**: o maior entre a regra das lojas, o que o quadro de recompensas paga (até 3 vezes a venda) e, em comida, o que o café paga (+50%). Muda que outra loja já vende copia o custo, a estação e a trava de lá.
- **Fora**: muda de maracujá do Pam's (só na Máquina de Prêmios, como diz a dica), mudas da Botania, itens removidos ou duplicados, produto da demanda da semana e item sem prova de registro (um id inválido derruba a loja inteira). A Banqueira já tinha tudo; o Comerciante segue com escambo limitado; a Artesã já vendia as máquinas do Create.
- **Verificação**: `check_shops.py` com 0 erros, ofertas antigas idênticas, gerador idempotente, jar compilado. Não visto no jogo.
- **Reverter**: apagar as trocas `_full_`, as tags `workplace` e o `WorkplaceGoal` (com a chamada em `NpcsAboard.java`) e recompilar; textos pelo git.

#### 2026-12-25: morador perto de bloco do ofício sempre olha para ele (pedido do dono)
- **Pedido**: todo morador a até 2 blocos de um bloco do próprio ofício deve encará-lo; o Aiden estava de costas para a smithing table.
- **Causa**: o `WorkplaceGoal` só virava o morador sem jogador a até 6 blocos, e só quando ele tinha ido até lá pelo ofício. De perto, o `LOOK_AT_PLAYER` do Easy NPC mandava na cabeça, e no cliente o corpo segue a cabeça.
- **Decisão**: parado a até 2 blocos (na horizontal e na altura) de um bloco da tag `society:workplace/<id>`, o morador encara o bloco, com jogador perto ou não, em terra e a bordo. Vale o bloco que ele foi procurar ou, sem isso, o mais próximo. Andando, em combate ou montado, nada muda. A Haruna no leme continua virada para o leme. Com animal, a Maria segue como antes, a não ser que haja bloco do ofício ao alcance.
- **Verificação**: jar compilado e bytecode do Minecraft e do Easy NPC. Não visto no jogo; log `[npcsAboard] <id>: facing <bloco> <posição>`.
- **Reverter**: tirar o `faceNearbyWork` de `WorkplaceGoal.java` e `NpcsAboard.java`, voltar a virada para o bloco no `tick` e recompilar.

#### 2026-12-25: menos dados parados na memória (pedido do dono)
- **Pedido**: "O jogo não para de congelar", e o pack deve rodar tranquilo com 6 GB.
- **Achado**: falta de heap comprovada. O crash das 09:27 é `OutOfMemoryError: Java heap space` com 6816 MB, e na sessão das 09:47 o servidor atrasou 32 vezes, até 39 s. Fora do heap o Java usa mais uns 4 GB, e com o PC em 14 GB até 3 GB do jogo foram para o swap. Os argumentos de Java de 2026-12-24 seguiam em `null`.
- **Receitas**: o Create: Hydroponics traz 31.063 das 62.874 receitas dos jars, uma por planta, bandeja, solo e etapa. O datapack `moonlight-global-datapacks/zzz_pipinha_memoria` filtra 15.826: areias do BOP e do BWG e a terra e a terra arada `lush` e `sandy` do BWG, que rendem o mesmo que areia, terra e terra arada vanilla. Toda planta continua com um solo vanilla, a terra rica do Farmer's Delight fica (rende mais) e o solo `sandy` fica nas plantas de deserto em que rende mais.
- **Avisos de receita desbloqueada**: o mesmo datapack filtra cerca de 20 mil dos 22 mil avanços, que só alimentam o livro de receitas vanilla (o EMI não usa).
- **Every Compat**: recursos dos 12.600 blocos gerados em `CACHED` (disco) no lugar de `ALWAYS` (memória), em `everycomp-client.toml` e `everycomp-common.toml`. O `hash.txt` dos dois caches foi apagado para forçar a geração.
- **Perfil**: argumentos de Java repostos nas duas cópias do CurseForge, com o app fechado (cópias em `backups/*.antes-memoria-*`). Continua em 6816 MB até o log de GC mostrar que cabe em 6144.
- **Medir**: `mem_recorder.py` grava em `logs/mem/<início>-heap.txt` as classes que mais ocupam o heap, uma vez, 15 min depois de abrir (o jogo para por alguns segundos). Cruzar com `pipinha-gc.log`.
- **Verificação**: filtro conferido contra todas as receitas do jar (nenhuma planta sem solo, nenhum par planta e solo pela metade) e avanços sem pai perdido. O ganho em GB não foi medido; não visto no jogo.
- **Reverter**: apagar a pasta do datapack, voltar os dois modos para `ALWAYS` e `javaArgsOverride` para `null`.

#### 2026-12-25: aviso de RAM crítica no log (pedido do dono)
- **Pedido**: o log deve mostrar sozinho quando a RAM do computador está em estado crítico, sem o dono anotar horário nem o que fazia.
- **Decisão**: `RamWatch` no `pipinha_society`, uma thread própria que lê o `/proc` a cada segundo e escreve no `logs/latest.log` com o prefixo `[ramWatch]`. O `mem_recorder.py` continua para o detalhe do heap, mas precisa ser ligado à mão.
- **Crítico**: 90% da RAM do PC em uso (o `kill-ram-98` fecha o jogo aos 95%) ou 10% dos últimos 10 s com tudo parado à espera de memória (`/proc/pressure/memory`), que pega o swap mesmo com a RAM abaixo de 90%. Sai com menos de 87% e menos de 2%.
- **O que a linha traz**: RAM e swap do PC, RAM e heap do jogo, o resto do PC, o que cresceu no último minuto, onde o jogador está, tela aberta e as 6 últimas ações (tela, teleporte, dimensão), e a pilha da thread de render ou do servidor se estiver parada há 2 s. Repete a cada 30 s, a cada 300 MB a menos e a cada travada.
- **Limite**: o CurseForge roda isolado (flatpak), então o jogo vê o total dos outros programas, não o nome deles. Só funciona em Linux. Travada com a RAM do PC normal não gera linha.
- **Verificação**: jar compilado e o monitor rodado fora do jogo com um `/proc` simulado (subida, travada, processo parado, só swap, volta ao normal). A parte que lê o jogador (`PlayerActivity`) só foi compilada; não visto no jogo.
- **Reverter**: apagar a pasta `ram` do `pipinha_society`, tirar as chamadas de `Society.java` e recompilar.

#### 2026-12-25: cinco cópias inúteis cortadas do heap (continuação de "menos dados parados na memória")
- **Pedido**: o jogo congelou e o `kill-ram-98` o fechou às 11:55. "Deve rodar tranquilamente com 6gb". As receitas e o Every Compat em disco já valiam e não bastaram: 5,6 GB vivos depois do Full GC.
- **EMI**: cada ingrediente de tag criava um stack novo por item da tag, em cada receita (5,7 milhões de `ItemEmiStack`). Stacks e listas iguais agora são o mesmo objeto (`EmiStackPool`); os que a receita mudou (quantidade, chance, resto, componentes) ficam separados.
- **ModernFix com Blueprint**: o ModernFix lista o nome de modelo de cada blockstate (2,8 milhões) para o evento de modelos, e o `DynamicItemModel` do Blueprint (Gallery e Atmospheric) guardava o mapa do evento a sessão inteira. A lista é esvaziada quando o evento acaba (`ModelNames`).
- **KubeJS (Rhino)**: cada thread que roda script descrevia de novo todas as classes Java (1,16 milhão de `NativeJavaMethod`). As threads do mesmo tipo de script dividem uma tabela só, com mapas concorrentes, porque chamada com assinatura explícita (`obj["nome(tipo)"]`) escreve neles.
- **Punchy**: lia todos os modelos JSON do pack e guardava 787 mil ossos, mas só consulta os citados em `rp_geo_map.json`. Só esses são lidos; hoje nenhum mod ou resource pack instalado traz esse arquivo.
- **GeckoLib**: os 1.599 modelos e animações de comida (`assets/food`, quase todos nossos) ficavam prontos na memória. Cada um é lido na primeira vez que aparece (`LazyFoodModels`).
- **Onde**: `pipinha_society`, pacotes `memory` e `mixin.memory` (`society.memory.mixins.json`, `required: false`: se um mod mudar por dentro, a correção dele deixa de valer).
- **Travadas**: com o heap cheio, a marcação do G1 rodou de 26 a 55 s de cada minuto. Explica parte do fps baixo; o resto segue sem prova.
- **Verificação** (fora do jogo, mixins aplicados de verdade nos jars do pack): GeckoLib de 243 para 31 MB, com os mesmos 117.237 cubos ao pedir todos; Punchy de 138 para 5 MB, com ossos idênticos nos modelos mapeados; EMI de 1,5 milhão para 863 stacks em 10 mil receitas de teste, nenhum valor errado; Rhino com 12 threads sem erro. O ganho total no jogo não foi medido.
- **Medir**: `grep memFix logs/latest.log` (uma linha por correção, menos a do KubeJS) e o heap vivo no `pipinha-gc.log`. O perfil segue em 6816 MB até o log mostrar que cabe em 6144.
- **Em aberto**: quem segura os cerca de 1 GB de `byte[]` e a memória fora do heap (cerca de 4 GB). `mem_recorder.py` passou a gravar 400 classes, não 150.
- **Reverter**: tirar `society.memory.mixins.json` do `neoforge.mods.toml` e recompilar, ou repor o jar de `backups/pipinha_society-antes-memoria-2026-12-25/`.

#### 2026-12-25: desconto numa linha só, com o preço antigo riscado (pedido do dono)
- **Pedido**: a Maria mostrava cada item duas vezes (preço normal e com desconto). Deve ser como no villager vanilla: um item, o valor antigo riscado e o novo ao lado.
- **Decisão** (`pipinha_society`, pacote `shop`): quando a cópia `_mercantil_` está visível, a troca original sai da lista do jogador, no cliente e no servidor, e a cópia guarda o preço cheio. Vale para todas as lojas com desconto. Preço antigo ao lado do novo; se o nome do item não deixa espaço, fica acima. Os JSON não mudaram, então o Auto Trader segue com a troca original.
- **Limite**: sem saldo na conta, a loja mostra as moedas físicas, sem riscar nada. Das 387 cópias, só 6 têm moedas diferentes da original; nas outras o desconto só vale pagando pela conta, como já era.
- **Verificação**: mixins aplicados fora do jogo nas 5 classes do Society Trading 1.2.12, com verificador de bytecode. Não visto no jogo.
- **Reverter**: tirar `ShopOfferMixin` e `ShopScreenMixin` do `society.compat.mixins.json` e o `society$hideOriginals` do `ShopDataMixin`, e recompilar.

#### 2026-12-25: moradores respeitam o espaço do jogador e passeiam mais (pedido do dono)
- **Pedido**: a regra da Haruna de dar lugar ao jogador vale para todo NPC, com 2 blocos em vez de 5; depois de algum tempo disputando o espaço, o NPC sai e evita a área por 10 segundos. Ninguém precisa encarar a bancada o tempo todo, menos a Haruna no leme de uma contraption.
- **Espaço** (`pipinha_skybound`, `GiveWayGoal`): jogador parado a até 2 blocos e o NPC sai na hora; quem só passa andando não dispara. Parado é 5 ticks (0,25 s) sem sair de 0,25 bloco, medido em relação ao convés na contraption. A área fica proibida para todos os destinos dele até passar 10 segundos sem jogador nela. Os 3 segundos de espera não valem: o dono recusou duas vezes.
- **Ponto de interesse** (pedido do dono, mesmo dia): em visita ao ofício, com um bloco dele a até 2 blocos, ou no leme (Haruna), o NPC não sai do lugar. **Revogado em 2026-12-26.**
- **Diálogo e loja**: com uma tela aberta a até 5 blocos, a regra não existe; se ele já estava saindo, para. A contagem recomeça ao fechar.
- **Haruna**: no leme ela fica, mesmo com jogador ao lado (revogado em 2026-12-26: com jogador parado a até 2 blocos, ela sai). Se o jogador já está no leme quando ela decide ir, ela não vai até lá.
- **Ofício** (`WorkplaceGoal`): visita de 10 a 25 segundos, encarando o bloco, e passeio livre de 45 a 120 segundos. Substitui a regra "perto de bloco do ofício sempre olha para ele", do mesmo dia.
- **Verificação**: jar compilado. Não visto no jogo; log `[npcsAboard] <nome>: giving way to a player at <posição>`.
- **Reverter**: tempos e distâncias são constantes no topo de `GiveWayGoal.java` e `WorkplaceGoal.java`.

#### 2026-12-25: Distant Horizons de volta (pedido do dono)
- **Pedido**: "Vamos voltar o distant horizons".
- **Aplicado**: `DistantHorizons-3.3.3` (`distanthorizons`) volta a `.jar`, e `rendererMode` volta de `DISABLED` para `DEFAULT` em `config/DistantHorizons.toml`; sem isso nada apareceria. Raio 200 e qualidade média ficam como o dono deixou.
- **Menu inicial**: sai de Saiu e entra na linha do shader em Mudou, em inglês e pt-BR. `README.md` e `READ_FIRST` não citam o mod. Contagem: 438 para 439 jars.
- **Risco**: ele saiu em 2026-12-24 por falta de memória. Na sessão de 2026-12-25 às 12:22, sem ele, o heap vivo foi de 4,9 a 5,4 GB de 6,8. Se travar, baixar primeiro o `lodChunkRenderDistanceRadius`.
- **Verificação**: jar íntegro, `ranges.py` e `mixscan.py` sem acusar o mod. Não visto no jogo.
- **Reverter**: renomear para `.jar.disabled` e desfazer lista, contagens e menu.

#### 2026-12-25: esfera de temperatura mais estreita e gota mais alta (pedido do dono)
- **Decisão**: vinha e folhas ficam na largura da esfera (12 pixels, eram 14), no neutro e no calor (`gen_hud_bars.py`). A gota de molhado sobe 3 pixels (`RenderWetnessGuiMixin`, `pipinha_hudfade`), menos com o termômetro, em que não há esfera embaixo.
- **Verificação**: textura ampliada, antes e depois, e mixin aplicado fora do jogo. Não visto no jogo.
- **Reverter**: `BRANCHES` e `FOLIAGE` pelo git e `PIPINHA$LIFT`.

#### 2026-12-25: vinhas e folhas nas extremidades da esfera de temperatura (pedido do dono)
- **Decisão**: o dono achou feia a versão estreita. Volta o desenho anterior (14 pixels de largura), com vinha, folhas e flores juntas nas laterais e embaixo, e a frente da esfera limpa, no neutro e no calor (`gen_hud_bars.py`). Substitui a parte da esfera do registro "esfera de temperatura mais estreita e gota mais alta"; a gota continua 3 pixels mais alta.
- **Verificação**: textura ampliada, lado a lado com as duas anteriores; só as seis células do neutro e do calor mudaram. Não visto no jogo.
- **Reverter**: `BRANCHES` e `FOLIAGE` pelo git.

#### 2026-12-25: loja do Taberneiro de volta (achado na entrega)
- **Causa**: `farmersrespite:apple_cider`, `hot_cocoa` e `melon_juice` são só fluidos, não itens, e uma oferta inválida descarta a loja inteira ("Failed parsing shops file society_trading:barkeeper" no log das 12:26).
- **Decisão**: as três ofertas saem, e o `villager_catalog.py` tem a lista `NOT_ITEMS`.

#### 2026-12-25: armazenamento sai da Artesã e vai para o Mercado (pedido do dono)
- **Pedido**: redistribuir itens entre as lojas; os upgrades de baú fazem mais sentido no Mercado, e a Artesã fica com as máquinas do Create e as atividades dela.
- **Decisão**: 37 ofertas passam de `librarian.json` para `market.json`, logo depois da mochila: Sophisticated Backpacks (8), Sophisticated Storage (17), Functional Storage (11) e o cofre do Supplementaries. Preço e `trade_id` iguais. A Artesã fica com Create e addons, Refined Storage, etiquetas, name tag e livro.
- **Ids**: o `trade_id` antigo (`librarian_*`, `leatherworker_*`) fica, porque o Auto Trader reencontra a troca por ele quando a posição muda. A busca é só dentro da loja escolhida: Auto Trader que comprava um item movido precisa ser configurado de novo no Mercado.
- **Geradores**: nenhuma das 37 tem cópia `_mercantil_` nem é `_full_`; as tabelas não mudaram.
- **Textos**: descrição das duas lojas e as missões de apresentação do Leon e da Veronica (`quest_voices/`).
- **Fora**: os upgrades de alimentação seguem no Taberneiro.
- **Verificação**: as 348 ofertas das duas lojas são idênticas antes e depois; `check_shops.py`, `gen_quest_voices.py` e `mercantil_discounts.py --check` sem erro. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-25: lojas acompanham o conteúdo do pack e as estações (pedido do dono)
- **Pedido**: impressora na Artesã; Carpinteiro com móveis e blocos de decoração; lojas em dia com os mods atuais; produtos da estação, como roupas do clima e a árvore de natal no inverno.
- **Artesã**: recebe a impressora da Bruxa (mesmo preço, trava e `trade_id`) e 47 peças do Simulated, Aeronautics, Offroad, Create: Components and Additions, Bits 'n' Bobs e Let it Walk. Preço pelo `create_prices.py`, que apontava para um jar antigo do Aeronautics e agora acha o jar pelo nome. Peça sem preço calculável ficou fora (sensores a laser e óptico, óculos de aviador, `gigantic_cogwheel`, `jet_foot`, alavanca do Bits 'n' Bobs).
- **Carpinteiro**: 36 móveis básicos e 41 itens de decoração sempre à venda; seis vitrines diárias (sala, quarto, cozinha e banheiro, luzes, enfeites, madeira) e uma de cada estação, além de 50 enfeites fixos na estação deles. A árvore de natal, que só saía no fim do inverno, vale o inverno todo.
- **Pastora**: guarda-roupa da estação. Inverno com lã, pele e fantasia natalina; primavera com vestido, camisa e coroa de flores; verão com roupa de praia e chapéu de palha; outono com roupa de festa, casaco e chapéu de bruxa. Suéteres (outono e inverno) e chapéus coloridos (primavera e verão) saem 5 por dia.
- **Temperatura**: o cachecol felpudo da Botania protege do frio (1,0) e a coroa de lavanda do calor (1,0, igual à coroa de flores). As demais já tinham valor no pack ou no jar do LSO; boias, broches e bolsas de chapéu ficam neutros.
- **Pescadora e Guilda**: peças de navio do Small Ships; saco de dormir, cordas, gancho, canhão e bala.
- **Ferramenta**: `home_catalog.py` + `home_goods.json`; Pescadora e Guilda no `villager_catalog.py`. Item só entra com loot table ou receita que a última sessão carregou sem erro, ou lido na classe de itens do mod.
- **Limite**: as vitrines têm parte das cores e madeiras, não todas, por causa do limite de 2 MB por loja (ver `erros-comuns.md`).
- **Auto Trader**: nenhuma oferta que já existia virou sazonal. A impressora precisa ser configurada de novo, agora na Artesã.
- **Fora**: pelúcias do Perfect Plushies (o pack as remove) e roupas lendárias do Fauna & Orchestra.
- **Verificação**: `check_shops.py` com 0 erros, ofertas antigas idênticas, geradores idempotentes. Não visto no jogo.
- **Reverter**: apagar as trocas `_home_` e o resto pelo git.

#### 2026-12-25: NPCs animados como jogadores e poses nos blocos de interesse (pedido do dono)
- **Pedido**: NPCs com as animações do Punchy, como outros jogadores, e animações básicas nos blocos de interesse, nada bizarro. A Haruna segura o leme só quando está nele.
- **Punchy** (`pipinha_skybound`, `npc/client`): o Punchy Moves só anima jogador. Cada NPC do Easy NPC com modelo de jogador ganha um `AvatarPlayer`, um jogador que nunca entra no mundo e copia o NPC, e o motor do Punchy Moves posa o modelo do NPC a partir dele (andar, parado, virar no lugar, item na mão). O passo é medido em relação à contraption, para ninguém "correr" parado num barco em movimento.
- **Poses** (`Station`, `StationPose`): os goals decidem no servidor e um attachment sincronizado (`npc_station`, não salvo) leva aos clientes. Leme: duas mãos no aro, 14,4 pixels entre elas para um aro de 18 (nos controles do Let It Walk, nas duas alavancas). Bigorna, mesa de ferraria e tronco, com ferramenta na mão: quatro batidas e uma pausa. Água: mãos para trás. Os outros blocos do ofício: mãos ocupadas em cima do bloco, com pausas.
- **Sem pose**: animal do pastor (ele se mexe e a mão ficaria no ar). Montado, dormindo ou com pose feita no editor do Easy NPC, o NPC fica como antes.
- **Segurança**: se o Punchy Moves falhar com um NPC, o log mostra `[npcAnim]` com o erro e todos voltam à animação do jogo, sem crash.
- **Verificação**: fora do jogo. Jar compilado; mixins aplicados junto com os do Punchy Moves e do Easy NPC nas 4 classes alvo, com verificador de bytecode; poses desenhadas a partir do modelo do jogo, com o volante na medida real. Não visto no jogo.
- **Reverter**: tirar `pipinha_skybound.npc.mixins.json` do `neoforge.mods.toml` e recompilar. Medidas e ritmos são constantes no topo de `Station.java` e `StationPose.java`.

#### 2026-12-25: chama azul sob o barco e itens que voltam do vazio (pedido do dono)
- **Pedido**: o efeito de chama azul do FTB Skies 2 Aero quando o barco fica no limite de baixo, e item que cai no vazio sobe até a altura do jogador e flutua lá com fogo azul, sem virar nada.
- **Chama do barco**: é o desenho do mar do Simulated (`EndSeaRenderer`), que o pack já tinha pelo `end_sea`. Não aparecia porque é desenhado no fim do `renderLevel`: a imagem final do shader (Iris) apaga, e a névoa do vazio cobre. `EndSeaGlow` (`pipinha_skybound`, `endsea`) desenha o mesmo efeito depois dos dois, com ou sem shader, em toda dimensão com `end_sea`.
- **Itens** (`VoidItems`, `voiditem`): caindo abaixo de `min_y - 20`, o item perde a gravidade e sobe na mesma coluna até a altura de quem o jogou (ou do jogador mais próximo). Lá solta a mesma rajada e o mesmo som da vara do vazio do FTB, fica flutuando e solta uma chama por segundo. A altura é a do momento da chegada. Se o jogador está em queda, o item espera.
- **Casos**: item no convés de um barco abaixo do mundo não é puxado; bloco no caminho é atravessado; se a altura do jogador fica dentro do chão, o item sai em cima dele. O item não vai na horizontal até o jogador.
- **Efeito colateral**: o vazio não serve mais de lixeira. O item ainda some depois dos 5 minutos normais do jogo.
- **Verificação**: bytecode do FTB (`FishingHookMixin`, `VoidConversionHandler`), Simulated 1.3.3, Iris e Minecraft; jar compilado. Não visto no jogo. O log mostra `[endsea]` e `[voiditem]` na primeira vez de cada um.
- **Reverter**: apagar os pacotes `endsea` e `voiditem`, o `pipinha_skybound.endsea.mixins.json` e a entrada dele no `neoforge.mods.toml`, e recompilar.

#### 2026-12-25: Maria monta em cavalo domado (pedido do dono)
- **Pedido**: de tempos em tempos a Maria sobe num cavalo domado, que fica parado com ela em cima. Montada, o espaço pessoal dela é de 5 blocos, e dar espaço obriga ela a descer.
- **Passeio** (`pipinha_skybound`, `RideGoal`): cavalo (`Horse`) domado, adulto, sem ninguém em cima, a até 16 blocos e com caminho até ele, com ou sem sela. Fica montada de 30 a 60 segundos e espera de 2 a 5 minutos até o próximo. Burro, mula, camelo e lhama ficam de fora.
- **Cavalo parado**: com um mob em cima, o jogo já desliga os objetivos de movimento do cavalo, mas o `getNavigation()` do passageiro passa a ser o do cavalo. O `holdStill` limpa esse caminho a cada tick, para nenhum objetivo dela o mover.
- **Espaço** (`GiveWayGoal`): montada, vale jogador parado a até 5 blocos do cavalo; ela desce, sai de perto e a área de 5 blocos fica proibida por 10 segundos. A pé e para os outros NPCs continuam os 2 blocos. Diálogo ou loja aberta segue segurando. Bloco do ofício ao lado não segura a Maria montada. Ela não sobe com jogador a até 5 blocos do cavalo.
- **Também desce**: cavalo ferido, na água ou na guia de um jogador. Desce do lado por onde subiu, para não sair do outro lado da cerca. Se o mundo for salvo com ela montada, o passeio recomeça ao carregar e termina normalmente.
- **Texto**: dica `villager_maria_horse`.
- **Verificação**: jar compilado e bytecode do Minecraft, do Horseman e do Sable. Não visto no jogo; log `[npcsAboard] shepherd: on a horse at <posição>` e `off the horse`.
- **Reverter**: tirar o `RideGoal` de `NpcsAboard.java` e recompilar. Tempos e distâncias são constantes no topo de `RideGoal.java` e `GiveWayGoal.java`.

#### 2026-12-25: ilhas massivas, vazios enormes e quase todos os biomas (pedido do dono)
- **Pedido**: as ilhas parecem todas iguais (no save dele, de 8 ilhas, 4 de areia e 2 de neve). Quer mais biomas, ilhas maiores, algumas massivas, espaços massivos de vácuo e o mapa o mais aleatório possível.
- **Achado**: cada ilha ficava presa a uma célula de 900 blocos (raio máximo de 350), então não cabia ilha massiva nem vazio grande. O clima usava 25 pares de temperatura e umidade com 10 de erosão e estranheza, sempre no interior do continente: pântano, floresta florida, mangue e campo de cogumelos nunca nasciam.
- **Formato** (`gen_ilhas_flutuantes.py`, `P`): uma grade larga de 4600 blocos sorteia cada região: 42% ilha massiva (raio de 850 a 1600), 24% vazio aberto, o resto arquipélago (uma ilha por célula de 1150, raio de 60 a 540). Ilha de arquipélago só existe com o centro a 420 blocos da borda da região e da ilha massiva, então nenhuma sai cortada. Até 4200 blocos do 0,0 é sempre arquipélago, com uma ilha inicial de uns 850 blocos na origem (terra para o spawn e lugar para a primeira cidade).
- **Biomas**: 126 climas em `ilhas_climas.json`, em 7 famílias (neve, areia, frio, ameno duas vezes, morno, quente). A família vem da posição na grade (padrão 7x7 deslocado pela seed), então vizinhas nunca repetem. Os climas foram escolhidos com as tabelas do Terralith, BOP, BWG, Atmospheric, Autumnity e Windswept, pesos incluídos: cobrem 238 dos 241 biomas de terra dessas tabelas (faltam `basalt_barrera`, `savanna_slopes` e `scarlet_mountains`, que só podem sair nas massivas). As massivas e a inicial têm clima por ruído, com vários biomas na mesma ilha. Oceano, rio e praia ficam de fora de propósito.
- **Continentalidade**: abaixo do Y 8 continua sendo a distância da costa, que o spawn e o `VacuumBiome` leem no Y 0; acima, é a do clima da ilha.
- **Save `Floating Islands`**: ganhou `datapacks/pipinha_ilhas_layout_antigo`, com o formato de antes, para o mapa continuar igual. Sem ele, chunk novo sairia cortado e o Vácuo cairia sobre ilhas já geradas. Outro mundo de ilhas anterior a esta data precisa da mesma cópia. Para adotar o formato novo: tirar a pasta e regenerar o overworld.
- **Verificação**: `ilhas_check` em 4 seeds (12 km): 17% a 26% de terra, ilhas de até 3100 blocos, maior quadrado vazio de 2500 a 5000 blocos, 147 a 174 biomas por mapa, areia e terra seca em 13% a 31% da terra e neve em 3% a 18%. `cities.sh` em 6 seeds: todas com cidade na célula 0,0; 10 de 34 cidades sorteadas não acham terra (antes, 0); escolha do centro com mediana de 0,9 s (antes 0,3 s), uma vez por célula de 3200 blocos. O modelo de biomas explica 98% dos chunks do save do dono. Nada foi visto no jogo.
- **Reverter**: voltar o gerador e a pasta `pipinha_ilhas` ao commit da951d430 e tirar o datapack do save.

#### 2026-12-25: regen mantém a ilha inteira e o lugar das contraptions (pedido do dono)
- **Pedido**: ilha com algum chunk com claim fica inteira; contraption do Sable fica garantida sobre o vácuo ou sobre ilha segura, sem acabar dentro de bloco nem cair do mapa.
- **Decisão**: `island_guard` em `regen_continuity.py`, chamado pelo `regen_chunks.py` em qualquer modo, só no mundo `pipinha:ilhas_flutuantes`. O terreno novo só é conhecido dentro do jogo, então a garantia é manter o lugar da contraption, não mover a contraption. A posição vem de `world_bounds` nos `sublevels/*.slvls`. Contraption que não dá para ler ou sobre chunk incompleto aborta o regen antes de qualquer escrita.
- **Verificação**: `--dry` no `Floating Islands` e regen numa cópia: 3 ilhas (3148 chunks), 3199 chunks preservados e 128834 apagados, terreno mantido igual byte a byte. Casos simulados: contraption no vazio, sobre ilha sem claim e sobre chunk incompleto. O save não foi regenerado e nada foi visto no jogo.
- **Ainda em aberto:** com o formato novo de ilhas, o `VacuumBiome` do `pipinha_skybound` calcula a costa pelo gerador novo e pinta de Vácuo as ilhas antigas mantidas que ficarem longe das novas. A cama do dono está a bordo, e o `send_to_bed.py` grava a posição do plot (20481035, 125, 20481025) como posição do jogador. Resolver os dois antes do regen.

#### 2026-12-25: dicas e missões acompanham o jogo (pedido do dono)
- **Pedido**: "sempre que atualizarmos algo no jogo deve haver uma nova tip, ou explicação em missões referente a isso", e o que já está escrito tem que ser verdade. Vale para tudo desde o commit af226c517. Regra no `AGENTS.md`.
- **Dicas gerais novas** (12, em `kubejs/assets/society/tips/`): `curio_wheel`, `void_items`, `void_weather`, `storage_smithing`, `storage_market`, `season_shops`, `shop_discount`, `portable_engine`, `distant_horizons`, `home_owner`, `temperature_symbol`, `loot_clothes`. A `island_regions` já tinha entrado com as ilhas.
- **Dicas de morador novas** (3, em `relationshipTips.js`): `villager_space`, `villager_chat`, `villager_return`. A `villager_maria_horse` já tinha entrado com o cavalo.
- **Textos que tinham ficado falsos**: Haruna se afastando do timão, segundo Portable Engine para dar força à hélice (Piloto Automático) e "outro tipo de mundo" (Seu Barco Voador).
- **Missões que ganharam a explicação**: Cair no Vazio (itens), Armazenamento Inicial (Mesa de Ferraria), Basic Shipping Bin (sino e aviso da manhã), Printer (vendida pela Artesã), Guilda, Pescadora e Moradores da vila (casa quebrada e morador que volta).
- **Sem dica, de propósito**: correções internas, memória, e o que o Welcome já explica (estações).
- **Verificação**: `gen_quest_voices.py --check` e `check_relationship_tips.js` sem erro; chaves iguais em inglês e português. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-25: `Floating Islands` regenerado com as ilhas novas (pedido do dono)
- **Pedido**: "Sim! regenere", depois das três correções propostas.
- **Correções**: `VacuumBiome` não toca em chunk que tem bloco (ilha antiga mantida não vira Vácuo); `send_to_bed.py` deixa no lugar quem tem a cama a bordo; `move_pets.py` não move animal que já está em ilha mantida.
- **Origem**: no mundo das ilhas os 5x5 chunks de 0,0 deixam de ser guardados, porque virariam um quadrado do terreno antigo no meio da ilha inicial nova.
- **Seed trocada** (`2724514437746096037`): com a seed original uma ilha nova nasceria por cima da ilha do dono e em volta do barco, com paredes cortadas. A escolhida teve o menor contato entre cerca de 11 mil: 7% dos pontos em volta das ilhas mantidas, contra cerca de 33%. Nenhuma outra dimensão tinha terreno gerado, então nada mais emenda.
- **Aplicado** (jogo fechado): backup `saves/Floating Islands backup-antes-regen-1.21.1-2026-12-25.zip` (`unzip -t` ok); LOD em `saves/Floating Islands dh_backup 2026-12-25/`; datapack `pipinha_ilhas_layout_antigo` tirado; `regen_chunks.py --so-claims-estrito`: 3174 chunks preservados (3 ilhas e o barco), 128859 apagados, 20 animais levados para os claims.
- **Verificação**: ensaio numa cópia; chunks mantidos idênticos byte a byte, barco intacto, 7 moradores no lugar (o oitavo era uma cópia da Artesã caída em y -325). Não visto no jogo.
- **Risco**: a ilha do norte (-496, -976) encosta em terreno novo no oeste e no sul, onde pode haver parede cortada.
- **Reverter**: repor o zip.

#### 2026-12-26: jogador dentro do morador ocupado também ganha espaço (relato do dono)
- **Relato**: parado dentro da Haruna no timão, ela não saiu. O log confirma: às 11:27:31 "at the helm" e nenhum "giving way" dela.
- **Causa**: a exceção do ponto de interesse (2026-12-25) valia a qualquer distância, até com um dentro do outro.
- **Decisão** (`pipinha_skybound`, `GiveWayGoal`): parado a até 0,75 bloco do centro do morador (`SAME_PLACE`), a exceção do timão e do ofício não vale, para todos os moradores. Ao lado, ele continua no lugar. Com diálogo ou loja aberta, nada muda.
- **Ajuste (mesmo dia, pedido do dono)**: o raio passou de 0,75 para 2 blocos, igual ao da regra geral. A exceção do timão e do ofício deixou de existir e o código dela saiu (`SAME_PLACE`, `isBesideWork`, `isBesideHelm`). Só diálogo ou loja aberta segura o morador.
- **Verificação**: jar compilado. Não visto no jogo; log `[npcsAboard] Haruna: giving way to a player at <posição>`.
- **Reverter**: pelo git (o commit `caf6a86ba` tem a versão com 0,75) e recompilar.

#### 2026-12-26: animal domado sem dono volta a ter dono (relato do dono)
- **Relato**: o tooltip mostra o dono do animal domado, mas o renomeado perde.
- **Causa**: não é o nome. Até 2026-12-23 a doma por carinho chamava `player.getUUID()`, que falha no KubeJS 7, depois de marcar o animal como domado: ele ficava `RedomesticateTamed=1` sem `RedomesticateOwner`. O backup de 2026-12-23 mostra os mesmos animais já sem dono e ainda sem nome; a etiqueta veio em 2026-12-24. A ovelha domada em 2026-12-26 tem dono.
- **Decisão**: o primeiro jogador que clica com o botão direito num animal domado e sem dono (com a mão vazia ou qualquer item) vira o dono (`petTaming.js`, chamado em `petFirstInteraction.js`). Só para animais de `#society:tame_by_petting`; quem já tem dono não muda. Na doma, o dono passa a ser gravado antes da marca de domado.
- **Verificação**: `run_pet_adopt.sh`, no Rhino do pack. Não visto no jogo; log `[SOCIETY] pet-adopt`.
- **Reverter**: tirar `adoptOwnerless` dos dois scripts.

#### 2026-12-26: o que encheu a RAM às 14:07 (análise pedida pelo dono)
- **Achado**: não houve um vazamento único; a soma não cabe no PC. No fim, o jogo tinha 11,0 GB na RAM e 0,3 no swap (heap de 6,7 reservado, cerca de 4,6 fora dele) e o resto do PC usava 3,8, de 15,5 GB.
- **Heap**: cheio logo ao entrar no mundo. Às 14:03:35 o Full GC só baixou de 6812 para 5298 MB, e às 14:07:53 de 6290 para 5939.
- **O que subiu até o fim**: a memória fora do heap, cerca de 1,1 GB em 4 minutos, com o heap já no teto. O gravador não estava ligado nesse dia; agora fica sempre ligado (ver a entrada seguinte).
- **Distant Horizons**: não é a causa principal. Sem ele, em 2026-12-25 às 11:55, a RAM encheu igual. O heap vivo era de 4,9 a 5,4 GB sem ele e de 5,2 a 5,9 com ele, em sessões diferentes.
- **Sessão das 13:00**: o resto do PC usava 6,9 GB, contra 3,8 às 14:07.
- **Vulkan**: não entra. O caminho Vulkan do Distant Horizons depende do Minecraft 26.2 ou mais novo, e o Iris ainda não tem suporte.

#### 2026-12-26: jars embutidos e cópias de textura saem da RAM, e o gravador fica sempre ligado (cobrança do dono)
- **Pedido**: o agente não pode depender de o dono lembrar de ligar o gravador; ele é quem tem que saber o que ocupa RAM além do necessário.
- **Como foi achado**: o core dump do `OutOfMemoryError` de 2026-12-25 (cortado em 3,8 GB, só com parte do heap) e os três `logs/mem/*-heap.txt`.
- **Jars embutidos (heap)**: a maior parte do 1 GB de `byte[]` é zip. O carregador abre cada jar embutido (`META-INF/jarjar`) através do zip do mod pai, e o Java guarda o jar inteiro na memória, 3 cópias de cada no core. O `NestedJars` grava cada um uma vez em `.cache/pipinha_nested_jars` e troca a cópia por leitura do arquivo.
- **Texturas (fora do heap)**: o atlas de blocos tem 16384x8192, e as 99 mil imagens, com 4 cópias reduzidas cada, ficavam na RAM depois de ir para a placa de vídeo. As reduzidas das não animadas são liberadas (`SpriteContentsMixin`, `TextureAtlasMixin`); a cheia fica, porque mods leem os pixels dela. O Decocraft responde por cerca de um terço das texturas dos jars.
- **Distant Horizons**: o heap de 2026-12-25 às 17:06, com ele, tinha 396 mil `PalettedContainer`, contra 170 mil sem ele. Fica como está.
- **Gravador**: serviço de usuário `pipinha-mem-recorder` (`install_mem_recorder.sh`), que liga com o PC. O retrato do heap sai aos 15 min ou assim que a RAM chega a 90%, o que vier antes. Guarda as 20 últimas sessões. `JDK_JAVA_OPTIONS=-XX:NativeMemoryTracking=summary` no flatpak do CurseForge separa a memória nativa do Java.
- **Verificação**: carregador real com os 137 jars embutidos do pack: 274 cópias e 255 MB a menos no heap, 28.999 arquivos com o mesmo conteúdo, também depois de uma thread interrompida. A parte das texturas só foi compilada, com os nomes conferidos no jar do jogo. Nada visto no jogo; o log diz os números em `[memFix] nested jars` e `[memFix] ... reduced textures`.
- **Em aberto**: o que cresce fora do heap durante a sessão.
- **Reverter**: tirar a thread `nestedJars` do `Society.java` e os dois mixins do `society.memory.mixins.json`, e recompilar; `systemctl --user disable --now pipinha-mem-recorder`; `flatpak override --user --unset-env=JDK_JAVA_OPTIONS com.overwolf.curseforge`.

#### 2026-12-26: subir de nível pede lingote, não bloco (pedido do dono)
- **Pedido**: mochila e outros itens pediam bloco do minério para evoluir; tem que ser lingote.
- **Decisão**: toda melhoria da smithing table que pedia bloco de metal passa a pedir 1 lingote (1 diamante no nível de diamante, que não tem lingote): mochilas, baús, barris, barris limitados e caixas de shulker, martelos (`addHammerRecipes.js`) e varinhas de construção (`addToolRecipes.js`). Substitui o custo em bloco dos registros anteriores. Template e item anterior não mudam.
- **Irrigadores** (complemento do mesmo dia, pedido do dono): a receita de bancada que evolui o irrigador anterior pede 1 lingote de ouro (ouro) e 1 diamante (diamante) no lugar do bloco (`addMiscRecipes.js`). A receita direta, com troncos e sem o irrigador anterior, continua com bloco, porque não é evolução.
- **Fora**: as outras receitas de bancada que usam bloco, como máquinas e a estação de cerveja de cobre (4 blocos), e o Machado Dente de Dragão, que pede bloco de osso.

#### 2026-12-26: ferramenta e armadura raras no loot, e bem encantadas (pedido do dono)
- **Pedido**: apareciam ferramentas demais nos loots. Os encantamentos bons ficam, quase sempre com Remendo e mais algum, mas achar ferramenta ou parte de armadura tem que ser bem raro.
- **Antes**: 34% do sorteio básico e 49% do rico das cidades eram equipamento, fora o item utilitário fixo de cada baú, as tabelas dos mods e a armadura que saía como cosmético.
- **Decisão**: `loot/rareGearLoot.js` roda depois de todas as tabelas. Contêiner que sorteou equipamento tem 2% de chance de ficar com uma peça só; ela perde maldição e ganha Remendo (90%) e pelo menos mais um encantamento. A armadura sorteada como cosmético (`chestRulesLoot.js`) segue a mesma chance, e outro cosmético entra no lugar. Substitui o "1 equipamento em todo baú" das cidades. Regras em `conventions.md`, seção Cidades.
- **Fora**: baú bônus, roupa, acessório, élitro, armadura de animal, relíquia, livro encantado, ferramenta sem durabilidade (chave do Create), drop de mob e venda de NPC.
- **Dica nova**: `loot_rare_gear`.
- **Verificação**: lógica no Rhino do pack com stubs (2% e 90% medidos em 40 mil sorteios) e assinaturas conferidas nos jars. Não visto no jogo.
- **Reverter**: apagar `rareGearLoot.js` e voltar `chestRulesLoot.js` pelo git. Valores em `RARE_GEAR` no topo do script.

#### 2026-12-26: leão com intervalo no rugido, e bicho grande domado obedece (relato do dono)
- **Relato**: o leão repetia o som de aviso sem parar, e depois de "domado" não aceitava os modos do Redomesticate.
- **Causa**: (1) no Wilder Nature 1.1.8 o aviso repete a cada 2 s, o rugido a cada 1,5 s, e cada leão do bando ruge junto. (2) O leão não estava domado: no save todos têm `RedomesticateTamed = 0`. Ele só é domado com Filé, mas o carinho mostrava corações e concluía a missão dele. (3) Mesmo domado, ele não seguiria: a IA do mod mira o jogador mais próximo (o dono incluso), volta para o centro do bando e dorme. (4) A missão "Companheiros" ainda ensinava o modo no clique de mão vazia, que virou Shift + roda.
- **Decisão**: `pipinha_deerfix` ganhou mixins para leão, elefante, bisão, hipopótamo e casuar: domado, não trata jogador como ameaça nem volta para o bando; o leão que segue não dorme. O som de aviso de leão e casuar tem intervalo de 10 a 15 s, dividido pelos da mesma espécie a até 24 blocos (`WildPet.tryWarnCall`). Carinho em bicho grande selvagem diz qual item doma, e a missão desses só conclui domando. A roda de modos passou a valer para montaria domada pelo Redomesticate. A doma por item dos grandes foi mantida (opção recomendada, aplicada sem resposta do dono). Textos da missão corrigidos e dica `big_animal_taming`.
- **Fora**: o ataque do leão selvagem continua igual, só o som mudou. Cavalos e parentes e músicos seguem sem modo.
- **Verificação**: fora do jogo. Bytecode dos dois mods, alvos dos mixins conferidos no jar instalado, jar compilado, `run_pet_adopt.sh` sem falhas. Exige reiniciar o jogo; não visto no jogo.

#### 2026-12-26: loja da profissão vale mais a pena que a loja comum (pedido do dono)
- **Relato**: como Rancheiro, comprar ração com a Maria valia mais que no Feed Store, que também não vendia nada para avançar na área.
- **Causa**: o preço unitário era igual ao das lojas comuns (16 por ração). Na Pechincha I o arredondamento deixava a Maria mais barata (14 contra 14,4).
- **Decisão**: nas 5 lojas de profissão, item que outra loja vende sai 25% mais barato, com piso na melhor revenda. Ração, minhoca, adubos, feno, manteiga e sementes de uva baixaram.
- **Itens novos**: Feed Store com moedor do Kaleidoscope Cookery (era o do Create, trocado a pedido do dono; 96, valor fixo; a manivela do Create que o girava saiu junto), balde, tesoura mágica, Poção Milagrosa, leitor de humor, cocho, tear, prensa de queijo e máquina de maionese. Farm Co-op com jarra de conserva, Seed Maker, desidratador, forcado e colheitadeira. Bait Shop com vara, armadilha, minhocário, caixa de pesca, radar, lago e defumador de peixe. Vintner com barril e barrica. Grocer com açúcar, sal, garrafa, pote, três panelas e marmitas.
- **Máquina sem preço em outra loja**: valor fixo de pelo menos 1,5 vez os insumos da receita. Continua dando para fabricar.
- **Limite**: no sal alpino com Pechincha III, Grocer e Mercado empatam, porque os dois já estão no valor da melhor revenda. Uva, trigo e hortaliças do Grocer, que nenhuma loja comum vende, ficaram com o preço de antes.
- **Textos**: missões de contrato das 5 profissões, dica `phone_contacts` e descrição das 5 lojas.
- **Verificação**: `check_shops.py` com 0 erros, comparação com todas as lojas comuns nos 4 níveis de Pechincha, em conta e em moeda. Não visto no jogo.
- **Reverter**: voltar pelo git `profession_contacts.py`, `mercantil_discounts.py` e os 5 JSON.

#### 2026-12-26: morador não fica parado em porta nem portão (pedido do dono)
- **Pedido**: a regra que tira o morador de lugar ruim (borda aberta) também vale para portas e portões.
- **Decisão** (`pipinha_skybound`, pacote `npc`): vão é a célula da porta ou do portão, aberto ou fechado, e a célula logo antes e logo depois dela no sentido da passagem (`Deck.isDoorway`). Nenhum destino do pacote (passeio a bordo, ofício, abrir espaço) cai num vão, e a Maria não monta em cavalo parado num. Quem para num vão por 1 segundo sai (`GiveWayGoal`), em terra e a bordo; se não houver para onde ir, tenta de novo a cada 10 segundos. Passar continua liberado.
- **Exceções**: conversa ou loja aberta, a Haruna no timão e NPC configurado para ficar imóvel.
- **Blocos**: `DoorBlock`, `FenceGateBlock`, tags `minecraft:doors` e `minecraft:fence_gates`, portas curtas e altas do Dramatic Doors e os 4 portões de estaca do Cluttered (fora das tags). Alçapão não conta.
- **Dica nova**: `villager_doorway`; changelog do menu atualizado.
- **Verificação**: jar compilado. Não visto no jogo; log `[npcsAboard] <nome>: leaving the doorway at <posição>`.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: blocos de metal e lingotes com preço de venda (pedido do dono)
- **Pedido**: blocos de metal e lingotes de chumbo, prata e bismuto vendem na caixa de envio e mostram o valor, sem que comprar na loja e revender dê lucro.
- **Regra**: minério bruto x 1,35 por lingote, liga pela soma dos lingotes, bloco por 9 lingotes, com teto na compra mais barata (ver `conventions.md`).
- **Lingotes**: bismuto 43, chumbo 65, prata 85 (86 daria lucro: o Ferreiro vende a 128 e o bônus máximo é x 1,5).
- **Blocos puros**: cobre 45, ferro 99, zinco 99, ouro 198, bismuto 387, chumbo 585, prata 765. Cobre, ferro, zinco e ouro já pagavam e não mostravam o valor.
- **Ligas**: netherite 38412 (4 fragmentos e 4 bismutos por lingote), aço do vazio 38412 (o olho de ender não tem preço), aço 297 (3 ferros por lingote), ferro fundido 144 (o lingote já valia 16), ferro industrial 5 (1 ferro faz 2 blocos).
- **Presos no teto**: latão 144, porque o Bibliotecário vende o lingote a 24, e electrum 765, porque a prata de 128 vira electrum só com mana. Os dois valem menos que os insumos da receita: vender o bloco não compensa, usar sim.
- **Caixas de cogumelo e fungo (Hearth and Harvest)**: o preço ia para `global.mushrooms`, que o tooltip não lê. Agora vão para `global.crops`, e as de cogumelo marrom e vermelho passam pelo corte de colheita fácil, como as outras caixas: de 72 para 24 (9 cogumelos valem 27). As de fungo seguem em 144.
- **Verificação**: valores finais por `sell_values.js`, `check_shops.py` e os cenários de `createMetalsTests.js` no Rhino do pack, e conta de revenda pelas lojas e receitas. Não visto no jogo.
- **Reverter**: tirar as entradas de `global.ore` em `globalRegistry.js` e devolver `global.mushrooms` à lista de `globalRegistryStorageBlockPrices.js`.

#### 2026-12-26: item do vazio volta mais cedo e para perto do jogador (pedido do dono)
- **Pedido**: o item voltava longe do jogador e demorava; com uns 5 blocos de queda no vazio já deve voltar, para perto dele.
- **Causa**: o item só virava 20 blocos abaixo do fundo do mundo e subia na própria coluna, sem andar para os lados.
- **Decisão** (`pipinha_skybound`, `VoidItems`): vira com 5 blocos de queda se não há bloco nem contraption abaixo dele (`overVoid`), ou 5 blocos abaixo do fundo do mundo. Sobe até a altura do jogador, vai até 1,5 bloco dele e flutua. Enquanto o jogador anda ou o barco se move, o item acompanha; depois que chega, fica parado ali. Bloco no caminho é atravessado, e se o lugar ao lado está ocupado ele vai até o jogador. Substitui o "não vai na horizontal" de 2026-12-25.
- **Quem recebe**: quem jogou o item ou, se ninguém jogou, o jogador mais próximo.
- **Textos**: missão "Cair no Vazio", dica `void_items` e changelog do menu.
- **Verificação**: assinaturas conferidas nos jars e jar compilado. Não visto no jogo; o log `[voiditem]` mostra a posição e os ticks do primeiro item.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: regen também limpa o mapa do FTB (pedido do dono)
- **Pedido**: o regen deve apagar as partes do mapa do FTB que não serão mantidas, e o `Floating Islands` recebe só essa limpeza, sem regen novo.
- **Decisão**: `tools/pack_tools/clean_ftb_map.py` apaga do mapa cada chunk fora da lista de mantidos, que volta a ficar como nunca explorado. O `regen_chunks.py` chama no fim, em qualquer modo, e passou a abortar com o jogo aberto. Os plots do Sable ficam. Se outro save usa o mesmo mapa (save copiado), o mapa não é limpo e o script avisa.
- **Floating Islands** (jogo fechado): a lista de mantidos veio do `--dry` no backup do regen de 2026-12-25 (os mesmos 3174 chunks), e o que foi mapeado depois do regen ficou. 5102 chunks mantidos no mapa, 27831 apagados.
- **Verificação**: regen completo numa cópia, chunks mantidos idênticos pixel a pixel, restauração do backup testada. Não visto no jogo.
- **Reverter**: com o jogo fechado, extrair `saves/Floating Islands mapa-ftb backup-antes-limpeza-1.21.1-2026-12-26_*.zip` na raiz da instância.

#### 2026-12-26: morador que cede o lugar a bordo sai andando na hora (relato do dono)
- **Relato**: com o jogador parado ao lado, a Haruna solta o timão mas fica um tempo parada antes de se afastar. Vale para todos os NPCs.
- **Causa**: em contraption, o Sable arredonda os pontos do caminho e o jogo não percebe que ela já está no primeiro; ver `erros-comuns.md`. No log de 2026-12-26, 3 saídas do timão ficaram 5,2 s no lugar.
- **Decisão** (`pipinha_skybound`, `AboardGoal.passReachedNode`): ao abrir espaço a bordo, a distância é medida até o lugar real do ponto e o caminho avança. Em terra nada muda. No mesmo dia, a pedido do dono, a correção passou para a classe base e vale também para ir ao timão (`HelmGoal`), ir ao ofício (`WorkplaceGoal`) e passear a bordo (`DeckStrollGoal`). A ida da Maria até o cavalo (`RideGoal`) também recebeu a correção.
- **Verificação**: regra de chegada conferida no bytecode do jogo e do Sable, jar compilado. Não visto no jogo.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: pets de briga atacam de verdade (pedido do dono)
- **Pedido**: lobo, leão e outros animais que atacam, no modo seguir, devem atacar o que o dono bate e quem vier atrás do dono.
- **Causa**: ver [[erros-comuns]], "Pets de briga nunca atacavam".
- **Decisão**: `petAssistOwner.js` lê o autor do dano por `getActual` e, a cada 10 ticks, manda os pets sem briga contra o mob que tem o jogador como alvo. No `pipinha_deerfix`, a meta de seguir espera a briga acabar (até 24 blocos do dono) e o hipopótamo com alvo fica com ameaça 100.
- **Fora**: creeper e ghast continuam poupados, como no lobo vanilla, e a abelha não é mandada, porque morre ao ferroar.
- **Dica nova**: `pet_fighters`.
- **Verificação**: script no Rhino do pack com entidades falsas (a versão antiga falha, a nova passa) e jar compilado. Não visto no jogo; logs `[petassist]`.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: roda de comandos dos pets e assobio (pedido do dono)
- **Pedido**: o Shift + roda do mouse para trocar o modo do pet sai; no lugar, segurar Shift + clique direito no pet do dono abre uma roda com seguir, passear, ficar parado e atacar alvo, com o assobio no centro; e um assobio na roda do Curios traz o último cavalo montado.
- **Causa**: a roda do mouse era pouco visível e não dava como mandar um pet atacar; o cavalo perdido longe do dono não tinha como voltar.
- **Decisão**: um toque rápido de Shift + clique direito com as mãos vazias segue como Carry On; segurar o botão por 5 ticks abre a roda. A roda alcança 15 blocos, assim o pet pode ser chamado para fora da briga. O assobio só funciona pelo clique esquerdo no centro, então abrir a roda só para olhar não faz nada. A ordem de atacar aceita creeper e ghast (a defesa automática continua poupando os dois), nunca domado, jogador ou morador do easy_npc. O alvo fica até morrer, até o pet receber outra ordem ou até o assobio; depois do assobio, o pet ignora brigas por 10 segundos. Cavalo é movido, nunca copiado, e é achado mesmo com o chunk descarregado; a âncora do Horseman vai junto. A corneta de cobre do Horseman troca o UUID do cavalo: aí o assobio traz o cavalo do dono mais próximo. Código: `pipinha_curiosfix` (`PetWheel`, `PetMarks`, `HorseWhistle`), `petModeWheel.js`, `petAssistOwner.js` e `client_scripts/petWheel.js`.
- **Fora**: cavalos e parentes e os músicos da orquestra não têm roda de pet.
- **Dica nova**: `pet_wheel` e `horse_whistle`; a dica `big_animal_taming` foi corrigida (saiu o Shift + roda do mouse).
- **Verificação**: comandos testados no Rhino do pack com entidades falsas, jar compilado e código conferido por bytecode. Não visto no jogo. Nos logs, procurar `[PetWheel]`, `[HorseWhistle]` e `[petassist]`.
- **Reverter**: pelo git e recompilar `pipinha_curiosfix`.

#### 2026-12-26: morador a bordo sem rastreio do Sable abre espaço (pedido do dono)
- **Pedido**: Aiden e Veronica ficaram parados perto do jogador às 14:52 e 14:53 ("nowhere to step aside to"); todos os NPCs devem respeitar o espaço.
- **Causa**: ver [[erros-comuns]], "NPC a bordo tratado como em terra".
- **Decisão** (`pipinha_skybound`, `AboardGoal`): quando o Sable não rastreia o NPC e não há chão do mundo sob os pés, o mod procura a contraption com bloco até 2 abaixo dele. Vale para todos os objetivos do pacote `npc`. Ao abrir espaço, uma busca só cobre todos os lugares possíveis, em vez de 6 por amostra; em lugar apertado vale a borda dos 2 blocos (5 com a Maria montada), sem a folga de 1.
- **Verificação**: bytecode do Sable, blocos e entidades do save e jar compilado. Não visto no jogo; logs `[npcsAboard]` "on a deck Sable does not track" e "nowhere to step aside to", agora com o lugar.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: lingotes de liga vendem e o item mostra o que a caixa paga (pedido do dono)
- **Pedido**: preço para os lingotes de netherite, aço, latão, electrum e aço do vazio, e o valor do item igual ao da caixa de envio.
- **Lingotes**: 1/9 do bloco. Netherite 4268, aço do vazio 4268, electrum 85, aço 33, latão 16. No bônus máximo (x 1,5) o latão paga 24, igual à compra no Bibliotecário, e a prata de 128 que vira electrum paga 128: empatam, sem lucro.
- **Causa do valor errado**: o tooltip lia as listas e a caixa lia `global.trades`. Agora os dois leem `global.trades`.
- **Vale o que a caixa pagava**: picles 216, fruta ancestral do Quark 128 e sacos de chá verde, oolong, branco e amarelo 126 (9 folhas de 14).
- **Nenhum dos dois números servia**: milho do Haunted Harvest (mostrava 5, pagava 28) vale 9; amendoim do Hearth and Harvest (5 e 24) vale 16; pepinos do Cultural Delights e do Youkai (16 e 72) valem 48; berinjela do Cultural Delights (24 e 42) vale 28. São duplicados que escaparam do corte de colheita e agora valem o mesmo que o original.
- **Bebidas (54)**: mostravam o bônus de fazendeiro e a caixa paga o de artesão. O item mostra o de artesão.
- **Bônus**: assinatura, demanda da semana, `industrial_miner`, -30% de metal artificial e arredondamento por unidade entram no valor mostrado.
- **Borboletas e mariposas**: espécie e tamanho são componentes do Longwings na 1.21.1 e o script lia o custom data. Caixa e tooltip usam `global.getLongwingData`.
- **Verificação**: todos os itens de `global.trades` comparados com o tooltip, `check_shops.py`, e a conta da caixa contra a do tooltip no Rhino do pack. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-26: roda do pet com as quatro ordens em todo animal, seguir igual para todos e assobio novo (pedido do dono)

- **Causa**: `petAssistOwner.js` e `petModeWheel.js` gravavam em `global.petAssist` e `global.petApplyMode`. Script de servidor não pode gravar em `global`, e os dois paravam de carregar ali. Sem resposta do servidor, a roda mostrava "não passeia", "não luta" e zero corações para todo pet, e seguir, parar, assobiar e atacar não faziam nada. O teste antigo não pegou porque o `global` dele aceitava escrita.
- **Decisão**: as funções ficam em `global.runtime`. Nenhuma opção da roda some mais: "passear" vale para todo pet (nos `TamableAnimal` fora da whitelist, por uma marca lida no `FollowOwnerGoalMixin`) e "atacar alvo" também (`PetStrike`, meta de prioridade -1, dano do próprio animal ou 2). Entrar na briga sozinho continua só para quem tem ataque próprio. O seguir de todos é o `PetFollow` do `pipinha_deerfix`: acima de 5 blocos volta andando, acima de 12 teleporta; no assobio vem andando de até 24.
- **Visual e som**: ícone do assobio é uma nota, a mão de "ficar parado" foi redesenhada com o contorno inteiro (estava cortada na borda) e o som é um assovio próprio de 2 s, nas duas rodas (`tools/pack_tools/pet_wheel_assets`). A roda do pet diz embaixo que o clique esquerdo escolhe.
- **Fora**: cavalos e parentes e os músicos da orquestra seguem sem roda de pet.
- **Verificação**: `js_harness/run_pet_orders.sh` (Rhino do pack, com `global` travado) e `check_global_writes.py`; jars compilados. Não visto no jogo.

#### 2026-12-26: Vácuo sem estação e com o Distant Horizons a 500 chunks (pedido do dono)
- **Pedido**: no Vácuo não há estação, e o limite de visão do DH vai a 500 (quem usa mais não é afetado), voltando ao valor do jogador só quando ele se aproxima demais de uma ilha.
- **Estação** (`pipinha_skybound`, pacote `vacuum`): somem a linha da estação na tela e no minimapa, a data nos dois calendários, o calor e o frio de estação e o cartão do Legendary Survival, a cor de estação em grama e folhas e o gelo de inverno na água do barco. No KubeJS, `global.getSeasonFromBiome` responde `none`, então animal a bordo não sente frio de inverno.
- **O que segue a data do mundo**: plantação e pesca a bordo e os dias até a próxima estação no relatório da manhã. Mantém a decisão de 2026-12-24: sem isso, a plantação do barco pararia ou cresceria o ano todo.
- **Distant Horizons**: `VacuumSight` e `LodDistance` usam a API do DH, que não grava nada no `DistantHorizons.toml`. O DH refaz todos os LODs quando o raio muda, então sobe com 48 blocos de Vácuo em volta do jogador e só volta quando ele sai do Vácuo, a uns 40 blocos da costa.
- **Custo**: quem usa menos de 500 passa a gastar mais memória e processador no Vácuo.
- **Verificação**: compila, e os alvos dos mixins foram conferidos nos jars do Serene Seasons, SeasonHUD e Legendary Survival. Não visto no jogo; logs `[vacuo] Distant Horizons distance`.
- **Reverter**: tirar os mixins novos do `pipinha_skybound.vacuum.mixins.json`, `VacuumSight` e `LodDistance`, e recompilar.

#### 2026-12-26: conviver com os bichos rende husbandry e afeição (pedido do dono)
- **Pedido**: ficar perto dos animais, interagir, dar ordens, cavalgar e ser seguido devem dar pontos de husbandry, e ser seguido, interagir e cavalgar também aumentam a afinidade.
- **Decisão**: `petBond.js` olha cada jogador a cada 10 segundos e paga a cada minuto somado; ordens da roda e cliques pagam na hora, com espera. Valores em [[conventions]]. Só conta animal domado pelo próprio jogador, e o XP por minuto não multiplica pelo número de animais.
- **Limites**: afeição da convivência até 10 por animal por dia, igual a um carinho simples, para o carinho diário continuar valendo. Ficar perto dá só XP. Pegar no colo não conta.
- **Verificação**: `js_harness/run_pet_bond.sh` e `run_pet_orders.sh`, no Rhino do pack. Não visto no jogo; logs `[petBond]`.
- **Reverter**: apagar `petBond.js` e as chamadas a `petBond` em `petModeWheel.js` e `petFirstInteraction.js`.

#### 2026-12-26: corações extras crescem como flor (pedido do dono)
- **Pedido**: os ícones do Colorful Hearts devem seguir o padrão do pack. O broto, que é o coração base, aumenta de estágio até +2 barras e só depois troca de cor.
- **Decisão**: fileira 1 é o broto do `Overgrown Flowery Hotbar`, sem mudança; a 2 é o broto com botão, a 3 é a flor aberta, e da 4 em diante a flor muda de cor. A absorção segue a mesma regra a partir do broto amarelo.
- **Aplicado**: `tools/pack_tools/gen_heart_flowers.py` gera `kubejs/assets/colorfulhearts` e `kubejs/assets/minecraft/atlases/gui.json`. O mod usa um desenho só e troca a cor; o `gui.json` troca o desenho da primeira cor da lista pelo botão.
- **Cores**: as listas de `config/colorfulhearts.toml` passam para a paleta do pack. As duas primeiras são o botão e a flor da mesma cor, com um dígito de diferença porque o mod usa a cor como nome do sprite. Mudou a config, rodar o gerador de novo.
- **Limite**: com veneno, wither ou gelo o mod só alterna dois desenhos, então ali a vida vai do broto ao botão e recomeça.
- **Verificação**: os 232 sprites que o mod pede existem, e as barras foram conferidas em imagem (`--preview`), com a mesma conta de cor e de fileiras do mod. Não visto no jogo.
- **Reverter**: apagar `kubejs/assets/colorfulhearts` e `kubejs/assets/minecraft/atlases/gui.json`, e voltar o `colorfulhearts.toml`.

#### 2026-12-26: roupas fora da roda do Curios, slot de pernas e tudo visível ao mesmo tempo (pedido do dono)
- **Pedido**: slots cosméticos fora da roda do Curios, um dos dois slots de pé vira slot de pernas, e itens em todos os slots equipados e visíveis juntos (com dois chapéus, um anulava o outro).
- **Roda**: "cosméticos" são os slots de roupa (`head`, `body`, `legs`, `feet`). A coluna cosmética do Curios já não entrava. A regra fica em `ClothingSlots` e vale na tela e no servidor. `back`, `chat_color` e os demais continuam na roda.
- **Pernas**: slot `legs` em `kubejs/data/society/curios`, `feet` com tamanho 1 no `curios-common.toml`, e calças de roupa na tag `curios:legs` pelo `harmonizeClothingCurios.js`. Item que estava no segundo slot de pé volta ao inventário pelo próprio Curios.
- **Causa do "anula"**: equipar funcionava, o desenho é que não. O `HatLayer` do Simple Hats desenha só o primeiro chapéu. O manto de pele sumia com qualquer peitoral. Boné de condutor, chapéu de fazendeiro, capacete de coco e roupa em outros slots (biquíni no cinto) não eram desenhados.
- **Decisão** (`pipinha_curiosfix`): `SimpleHatsHatLayerMixin`, `CustomHeadLayerMixin`, `ConductorCapLayerMixin` e `FurCloakItemMixin`; o `CuriosArmorLayer` olha todos os slots do Curios. Cada peça extra de cabeça é 3% maior, para não piscar. O olho do slot continua escondendo a peça.
- **Verificação**: jar compilado e alvos dos mixins conferidos no bytecode. Não visto no jogo; logs `[CuriosFix/Armor]`.
- **Reverter**: pelo git e recompilar `pipinha_curiosfix`.

#### 2026-12-26: freecam se comporta como espectador (pedido do dono)
- **Pedido**: no freecam, nada de interface (hotbar, vida, fome, temperatura), nada de som e a câmera atravessa blocos.
- **Causa**: a câmera do Freecam é um `LocalPlayer` que roda o tick inteiro de jogador. O `ignoreAll` do `config/freecam.json5` já estava ligado, mas só vale para a colisão do Minecraft; o Sable colide a câmera com as naves por conta própria e toca o som de queda no impacto (`sable$computeCollisionEffects`). O Freecam também mostra o HUD do jogador de propósito.
- **Decisão** (`pipinha_freelook`, sem jar novo): `FreeCameraMixin` dá à câmera um tick só de movimento, sem física nem sons, e `isSpectator` verdadeiro; `GameRendererMixin` pula o HUD inteiro e os avisos (que aparecem ao sair), por fora do Gnetum (prioridade 2000); `MinecraftMixin` e `FreecamCompat` impedem o corpo parado de usar item, largar item (Q), trocar de mão (F) e começar ação do ParCool. Velocidade e tecla não mudaram.
- **Sair pela perspectiva** (pedido do dono, mesmo dia): F5 (`keyTogglePerspective`) e mouse5 (`toggle_first_person` do Shoulder Surfing) saem do freecam. O `FreecamCompat` consome o clique no `ClientTickEvent.Pre` com prioridade `HIGHEST`, antes de o Shoulder Surfing e o jogo lerem as teclas, então a perspectiva de antes volta sem ser trocada.
- **Verificação**: jar compilado e alvos dos mixins conferidos no bytecode. Não visto no jogo.
- **Reverter**: pelo git e recompilar `pipinha_freelook`.

#### 2026-12-26: no freecam o corpo não recebe comando nenhum (pedido do dono)
- **Pedido**: no freecam o personagem ficava se movendo; ele tem que ficar estático e sem receber comandos, fora as animações do Punchy, e segurar E tem que abrir a roda de emotes.
- **Causa**: o corpo não andava. O Freecam já troca a entrada dele por uma vazia, mas o Punchy! Moves (`LocomotionController.direction`) lê W/A/S/D direto do teclado quando o corpo está parado, e tocava a caminhada enquanto a câmera voava. Pelo mesmo motivo, mover a câmera cancelava o emote.
- **Decisão** (`pipinha_freelook`): `KeyMappingMixin` mostra como soltas, para todos os mods, as teclas de andar, pular, agachar, correr, atacar, usar e as do gancho (`rehooked`); só o tick da câmera as lê (`FreecamCompat.mutesKey`, `setCameraReading`). `FreecamCompat.holdStill` zera a entrada depois de todos os mods e corta o embalo no chão, na água e no voo criativo. Números e roda do mouse não trocam o item da mão (`InventoryMixin`). `ControlsUtilMixin` solta os comandos do Create (trem, controle remoto), que leem o teclado cru.
- **Roda de emotes**: não precisou de mudança em `pipinha_eating`; o E é tratado em `KeyboardHandler.keyPress`, fora do bloqueio.
- **Limites**: no ar o corpo termina de cair; agachado continua agachado; naves e veículos seguem levando o corpo. Inventário, chat e menus abrem como antes.
- **Verificação**: jar compilado e alvos dos mixins conferidos no bytecode. Não visto no jogo.
- **Reverter**: pelo git e recompilar `pipinha_freelook`.

#### 2026-12-26: todo animal evolui com a afeição (pedido do dono)
- **Pedido**: leão ficar mais forte com afinidade, como o lobo; tartaruga de minério render mais; todos os animais com a mesma importância, únicos ou com características igualmente boas.
- **Causa**: só 12 companheiros tinham bônus. E o bônus estava quebrado: o port perdeu a linha `types` do último grupo de `PERK_GROUPS`, então gato, ouriço, allay e todo animal fora da lista davam `Cannot call method "indexOf" of undefined`.
- **Atributos (valor aos 10 corações)**: leão e leoa +5 ataque e +6 armadura; elefante, hipopótamo e bisão +4 e +10; casuar, escorpião, besouro e louva-a-deus +3 e +5; raposas, lontra e ganso +2 e +15% de velocidade; tartarugas, caranguejos, tatu, caracol, tatuzinho, gorgulho e javali +10 armadura; burro, mula e lhamas +15% de velocidade e +8 armadura; demais montarias +25% de velocidade; bichos ágeis +20%.
- **Susto**: leão espanta zumbis e jaguatirica espanta creepers, com o raio dos cães e gatos.
- **Efeito no dono**: 28 tipos, um efeito cada. Velocidade, Pressa, Supersalto e Sorte vão a nível II aos 10 corações; nos outros só o alcance cresce.
- **Achados**: 13 pets e 6 bichos de fazenda que só davam leite ou nada (vaca, cabra, búfala, vaca lanosa, bisão, chapple).
- **Pedraruga**: 1, 2 e 3 sorteios extras do minério aos 5, 7 e 9 corações, com a mesma picareta (Fortuna vale), e o carinho do dia faz nascer minério no casco vazio. Domada, só se minera com Shift (`swingThroughPets` do Redomesticate).
- **Verificação**: `run_pet_progress.sh` e `run_pet_bond.sh` no Rhino do pack; atributos de cada mod, itens e textos conferidos nos jars. Não visto no jogo; logs `[petTraits]`.
- **Reverter**: apagar `petTraits.js` e `petAuras.js` e desfazer, pelo git, `PERK_GROUPS`, `husbandryDefinitions.js` e `petMobScare.js`.

#### 2026-12-26: só volta do vazio o item que veio de um jogador (pedido do dono)
- **Pedido**: o dono recebia drops aleatórios (cascalho, mudas de abeto) sem ter largado nada.
- **Causa**: o `VoidItems` devolvia qualquer item sobre o vazio e, sem dono, mandava para o jogador mais próximo. Folha que se decompõe e bloco que cai da ilha não têm dono. O log de 2026-12-26, 17:20, mostra um `terrain_slabs:gravel_slab` voltando assim.
- **Decisão** (`pipinha_skybound`, `VoidItems`): o item ganha a marca `pipinhaVoidItemFromPlayer` ao nascer quando vem de um jogador: largado, inventário cheio, morte, bloco quebrado (e o conteúdo dele), colheita e tosquia com o clique, e criatura em que um jogador bateu. O resto cai e some, como no jogo comum. Máquina (`FakePlayer`) não conta como jogador.
- **Limite**: os itens de árvore derrubada pelo Falling Trees nasciam depois, sem autor, e se perdiam fora da ilha; resolvido na entrada "madeira cortada na beirada volta do vazio".
- **Textos**: missão "Cair no Vazio" e changelog do menu; a dica `void_items` já dizia "deixou um item cair" e continua certa.
- **Verificação**: jar compilado, só a classe `VoidItems` mudou. Não visto no jogo; o log `[voiditem]` mostra o primeiro item que voltou e o primeiro que foi deixado cair.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: vazio das ilhas como mar de fumaça (pedido do dono, em teste)
- **Pedido**: o vazio como um "mar" de fumaça, com volutas; fina em volta das ilhas próximas, para ver por baixo delas, e densa nas distantes e no próprio vazio.
- **Decisão** (`pipinha_skybound`, pacote `voidfog`): `VoidSmoke` desenha fumaça volumétrica por pixel no mesmo ponto da névoa de 2026-12-24, sobre a imagem pronta e com a profundidade do jogo e dos LODs. `void_smoke` calcula numa imagem menor e `void_smoke_blend` leva para a tela sem serrilhar as ilhas. As volutas vêm de um ruído 3D (`SmokeNoise`) feito em segundo plano; os ~4 s até ficar pronto mostram a névoa lisa.
- **Forma**: teto no Y 52, ou 12 blocos abaixo dos olhos. A superfície do mar afunda perto do jogador (até 36 blocos) e sobe até o nível do mar de nuvens a 210 (eram 70 e 520 antes do teste do dono).
- **Cor**: dia, pôr do sol e noite, com a cor da névoa do jogo no horizonte e no fundo.
- **Opções**: `config/pipinha_skybound-client.toml` ou Mods > Pipinha Skybound > Configurar: `style` (`SMOKE` ou `FOG`, a névoa lisa) e `quality` (`LOW`, `MEDIUM`, `HIGH`).
- **Ajuste**: constantes no começo de `void_smoke.fsh` (`NEAR`, `FAR`, `VEIL`, `DENSITY`, `SOFT`); altura, vento e cores em `VoidSmoke.java`. `BROAD`, `CURL` e `WISP` são iguais nos dois.
- **Fora**: fumaça reagindo ao barco ou às ilhas e sombra das ilhas nela.
- **Verificação**: jar compilado; os shaders reais renderizados fora do jogo, numa cena sintética, na RTX 3060. Custo com a tela cheia de fumaça em 1920x1080: 1,1 ms (`LOW`), 2,0 ms (`MEDIUM`) e 2,6 ms (`HIGH`). Não visto no jogo; os logs `[voidsmoke]` mostram o início e o custo de um quadro real.
- **Ajuste depois do primeiro teste do dono**: o vazio saiu liso no jogo porque o shader lia o ruído 3D como zero; reproduzido fora do jogo sem a textura, com o mesmo azul e a mesma faixa no horizonte. A causa exata da ligação perdida não foi isolada: agora `SmokeVolume.bind` liga a textura e o sampler direto no OpenGL depois do `apply` do shader, logo antes do desenho (`VoidSmoke.drawMarch`), e o log `[voidsmoke] noise texture` mostra o que ficou ligado. O dono pediu o vazio denso como nuvem e o fundo das ilhas visível só de perto: `NEAR`, `FAR`, `FLOOR`, `DENSITY` e as luzes mudaram. Shaders conferidos fora do jogo; a ligação ainda não foi vista no jogo.
- **Reverter**: `style = "FOG"`, ou pelo git e recompilar.

#### 2026-12-26: fila de ataques do pet (pedido do dono)
- **Pedido**: na mira de "Atacar alvo", poder marcar mais de um mob, que vão entrando numa fila, até o clique direito fechar; a dica da tela diz "sair", não "cancelar".
- **Decisão**: a mira (`PetAim`, `pipinha_curiosfix`) não fecha mais no clique esquerdo. O servidor guarda a fila de cada pet (`petAssistOwner.js`): alvo morto, perdido ou em outra dimensão passa para o próximo ainda alcançável. Todo alvo da fila tem marca. O mesmo alvo não entra duas vezes. Reabrir a mira com o pet em ordem soma à fila; seguir, passear, ficar parado ou o assobio esvaziam.
- **Alcance**: a ordem de atacar aceita o pet a até 64 blocos do dono (`PET_ATTACK_RANGE` em `petModeWheel.js`), porque ele se afasta lutando com a mira aberta; as outras seguem em 16. O alvo continua a até 15 blocos do dono.
- **Verificação**: `js_harness/run_pet_orders.sh` e `run_pet_bond.sh` sem falha; jar compilado, só `PetAim` e os dois idiomas mudaram. Não visto no jogo; os logs `[petassist] queued` e `next in queue` mostram a fila.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: madeira cortada na beirada volta do vazio (pedido do dono)
- **Pedido**: a madeira de árvore cortada na beirada da ilha volta para quem cortou; folha que se decompõe e cascalho que despenca continuam sem voltar.
- **Achado**: o `TreeEntity` do Falling Trees guarda quem cortou (`owner`) e solta tudo no próprio último tick. Além dele, `treeLeftovers.js` quebrava os troncos que sobram 1 tick depois do corte sem dizer quem foi.
- **Decisão**: `FelledTrees` (`pipinha_skybound`, pacote `voiditem`) sabe qual árvore está no meio do tick; o item que nasce ali ganha a marca do `VoidItems` e o cortador como dono. `treeLeftovers.js` quebra as sobras em nome do jogador, e tronco quebrado por jogador volta para ele, não para o mais próximo. Mudas e outros drops da árvore derrubada vêm junto.
- **Limite**: árvore cortada abaixo de y 2 e sem chão embaixo pode cair até o jogo apagá-la, antes de soltar os itens.
- **Textos**: missão "Cair no Vazio" e changelog do menu; a dica `void_items` continua certa.
- **Verificação**: bytecode do Falling Trees 0.14.0, TreeChop 0.19.3 e Minecraft; jar compilado. Não visto no jogo; os logs `[voiditem] first felled tree` e `[treeleft]` mostram os dois caminhos.
- **Reverter**: apagar `FelledTrees.java`, desfazer `VoidItems.java` e `treeLeftovers.js` pelo git e recompilar.

#### 2026-12-26: todas as rodas do pack com segurar, soltar e clique direito para sair (pedido do dono)
- **Pedido**: o menu de emotes do E funciona como as outras rodas (segurar, soltar para fazer, rolar para trocar de página) com o visual do Punchy; a roda dos animais deixa de pedir o clique esquerdo, que fica só para marcar alvos; toda roda avisa que o clique direito sai.
- **Decisão, roda dos animais** (`PetWheel`): ela abre com Shift + botão direito e fica aberta enquanto um dos dois estiver segurado. Soltar os dois escolhe. Para sair, soltar só o botão e clicar com o direito, com o Shift ainda segurado; assim nada depende de tempo. Nada fica destacado até o mouse andar 8 pixels, então abrir só para ver vida e afeição não assovia.
- **Decisão, emotes** (`pipinha_eating`, `EmoteWheelScreenMixin`, `EmoteWheel`): o emote feito é sempre o destacado no último quadro; o X do centro só fecha; os botões "<" e ">" saíram, porque clique não faz nada ali. A repetição da tecla segurada é descartada (`EmoteKeyRepeatMixin`): ela fecharia o menu e, depois do clique direito, abriria o terminal sem fio do Tom's Storage, que também usa o E.
- **Curios**: clique direito sai sem usar nem devolver itens.
- **Fora**: menus radiais de outros mods (Create, Building Gadgets, ToolBelt, Crafting on a Stick, Controllable).
- **Verificação**: jars compilados, alvos dos mixins conferidos no bytecode e lógica da roda dos animais testada com classes falsas. Não visto no jogo; nos logs, `[EmoteWheel]`, `[PetWheel]` e `[CuriosFix/Wheel]`.
- **Reverter**: pelo git e recompilar os dois mods.

#### 2026-12-26: cada ilha com a fumaça na altura da própria borda (pedido do dono)
- **Pedido**: a fumaça estava baixa demais e numa altura só. De longe só o topo da ilha deve aparecer; da borda para baixo ela quase some, e acima há só uma neblina leve. Líquidos ainda apareciam caindo das ilhas.
- **Altura**: `IslandGroundMixin` lê o chão de cada seção de LOD que o Distant Horizons vai desenhar (sem árvores, plantas e líquidos) e guarda em `IslandHeights`, em células de 16 blocos. `IslandField` mistura a altura das bordas em volta sobre o vazio, e `IslandMap` leva o resultado à placa de vídeo em dois quadrados (4 km fino, 16 km grosso), refeitos em segundo plano quando o jogador anda ou chegam LODs. Substitui o teto fixo no Y 58.
- **Shader** (`void_smoke.fsh`): a fumaça para 2 blocos abaixo da borda (`BELOW_RIM`), desce até 20 no vazio aberto (`SAG`, `OPEN`), fica rala até 10 blocos do jogador e fecha a 72 (`NEAR`, `FAR`). `GLIMPSE` é 0,06 e `MIST` é a neblina leve acima da borda. Os raios também sobem, porque a ilha vizinha pode ser mais alta que o jogador.
- **Líquidos nos LODs**: `HangingLiquids` só apagava a queda com ar embaixo dela; a que ia até o fundo do mundo ficava. Agora usa o ar de cima da ilha quando não há ar embaixo.
- **Ajuste depois do teste do dono**: algumas ilhas ainda mostravam a encosta. Vista da altura das bordas, a fumaça é cruzada de raspão e o cálculo passava por cima dela: agora `void_smoke.fsh` cobre também pelo ponto que o pixel mostra, se ele está abaixo da borda. Saliências, ruínas e pedaços soltos perto da ilha não puxam mais a altura (`IslandHeights.rim`, `IslandField.dropPieces`). Medido com os LODs reais do `Floating Islands` em 10 posições: a pior encosta descoberta foi de 0,287% para 0,008% da tela.
- **Ajuste de 2026-12-27**: ilha metade coberta e metade não, com o corte onde acabam os chunks carregados. Com shader, o Iris desenha os LODs com uma projeção própria (near de uns 29 blocos com 16 chunks, menor ao voar rápido), e a matriz que o Distant Horizons informa limita o near a 7,5. Um LOD a 300 blocos era lido a 79, e a fumaça o tratava como coisa perto do jogador. `IrisLods` refaz a matriz do Iris quando é ele que desenha; sem shader, segue a do Distant Horizons. Vale também para a névoa lisa (`FOG`). Conferido no bytecode dos dois mods e com as matrizes calculadas fora do jogo; não visto no jogo. O log `[voidfog] LODs drawn by` mostra quem desenha e o near.
- **Sem o Distant Horizons**: não há mapa das ilhas, e a fumaça fica numa altura só, perto do Y 42.
- **Verificação**: jar compilado; o mapa feito pelas classes reais e os shaders reais renderizados fora do jogo, com ilhas do Y 66 ao 130. Não visto no jogo; os logs `[voidsmoke] smoke follows the islands` e `[voidliquid]` mostram se ligou.
- **Reverter**: pelo git e recompilar.

#### 2026-12-26: fundo das ilhas dentro da fumaça e líquidos que acabam na beirada (pedido do dono)
- **Pedido**: logo abaixo da superfície, a fumaça em volta das ilhas tão espessa que o fundo delas mal apareça (mas ainda apareça); líquido que vaza da ilha some, com foguinho onde acaba, visto de perto. Troca o "fundo visível só de perto" do teste anterior.
- **Fumaça**: teto no Y 58 (era 52; `SEA` e `FLOOR` compensam, então o mar aberto fica na mesma altura). `SHROUD` é a fumaça extra só na frente do que está dentro dela, e `GLIMPSE` (0,10) é quanto da ilha ainda aparece; longe, nada.
- **Brilho** (pedido depois do teste): o mar cansava a vista quando o vazio enche a tela, então as cores de `VoidSmoke` ficaram mais foscas de dia, no pôr do sol e à noite (uns 15% menos luz e menos contraste), e o horizonte usa 90% da cor da névoa.
- **Líquidos** (`voidliquid`): `FlowingFluidMixin` impede o líquido de correr para um lugar sem chão. Chão é bloco sólido a até 32 blocos abaixo, ou em qualquer altura acima do Y 52. As quedas que já existiam saem quando o chunk carrega (`VoidLiquids`), e a fonte fica. Vale para água, lava e líquidos de mods, nas dimensões de ilhas; blocos de barco ficam fora. `VoidLiquidFlames` solta o fogo azul a até 3 chunks do jogador.
- **Foguinho só embaixo** (2026-12-27, pedido depois do teste): sai só da face inferior do líquido com vazio direto embaixo. Antes valiam também as laterais, e uma queda dentro da ilha ao lado do vazio pegava fogo na altura toda. Queda que termina em rocha e água parada na beirada ficam sem fogo.
- **LODs**: `HangingLiquids` troca por ar, só no desenho, as quedas já gravadas pelo Distant Horizons.
- **Efeito**: roda d'água ou bomba que usava uma queda para fora da ilha perde a água.
- **Verificação**: jar compilado e shaders renderizados fora do jogo. Líquidos, foguinho e LODs não foram vistos no jogo; logs `[voidliquid]`.
- **Reverter**: tirar `voidliquid`, `HangingLiquids`, `HangingLiquidMixin` e as entradas nos mixins e recompilar. As quedas removidas voltam quando a fonte é atualizada.

#### 2026-12-26: afeição dos animais sobe três vezes mais rápido (pedido do dono)
- **Pedido**: estava muito difícil subir a afinidade com os animais.
- **Causa**: carinho do dia valia 10 e a convivência no máximo 10, para 1000 pontos (10 corações): 50 dias no melhor caso de um pet, 100 só com carinho.
- **Decisão**: carinho 30, convivência até 30 por dia (seguir 3, cavalgar 5, ordem ou clique 3), ração comum 20 e de mana 50 (na mão e, a de mana, no cocho), Auto-Petter 15 (segue metade do carinho). São uns 17 dias com convivência e 34 só com carinho. Filhote segue em dobro; com `fostering` o multiplicador foi de 10 para 4, porque 10 sobre a base nova daria 3 corações por dia (fica 120, era 100).
- **Não mudou**: corações exigidos, prêmios, ração cristalizada (1 coração), ordenha e as perdas (fome 15, aperto 25, tesoura mágica, coletora).
- **Verificação**: `js_harness/run_pet_bond.sh`. Não visto no jogo.
- **Reverter**: `PETTING_AFFECTION` e `handleFeed` (`zz_port_globals_misc.js`), `petBond.js`, `autoPetter.js` e `feedingTrough.js`.

#### 2026-12-26: itens do Curios que não apareciam no personagem (relato do dono)
- **Causa 1**: mochila, suéter e sapatos estavam com a visibilidade do slot desligada. O botão do Curios é um ponto de 4 pixels no canto do slot, e no Immersive Interfaces ligado e desligado eram dois marrons quase iguais.
- **Causa 2**: o broche e o brasão do Botania são desenhados rente à pele, então qualquer roupa os cobria.
- **Causa 3**: nenhum mod do pack desenha a lanterna do Curios.
- **Decisão**: ponto do slot escondido em vermelho (`gui/curios/inventory.png` no `pipinha_overrides.zip`); acessórios do Botania por cima da roupa vestida (`BotaniaAccessoryMixin`, `BotaniaPendantMixin`, `AccessoryDepth`); lanterna pendurada na frente do cinto (`LanternRenderer`), tudo no `pipinha_curiosfix`. No save `Floating Islands`, os três slots foram religados, com backup.
- **Continua sem desenho**: cartão do banco e os slots `tools`, que só guardam.
- **Limite conhecido**: o suéter do Etcetera tem modelo próprio, mais justo que um peitoral comum; com peitoral visível no slot normal, ele fica por baixo.
- **Verificação**: jar compilado, alvos dos mixins conferidos no bytecode, save relido. Não visto no jogo; logs `[CuriosFix/Accessory]`.
- **Reverter**: pelo git e recompilar `pipinha_curiosfix`; o save, pelo zip `backup-antes-mostrar-curios-2026-12-26`.

#### 2026-12-26: o assobio do cavalo prioriza quem está com sela (pedido do dono)
- **Pedido**: "o 'chamar cavalo' deve priorizar cavalos que estão com sela".
- **Decisão** (`HorseWhistle`, `pipinha_curiosfix`): a ordem é o último montado, se estiver com sela; o cavalo do dono com sela carregado mais próximo; o com sela mais próximo em área descarregada; e, sem nenhum selado, o último montado e depois o mais próximo, como antes. Na mesma etapa, a dimensão do jogador vem primeiro.
- **Como**: o dado `pipinha_horse_whistle` ganhou a lista `saddled` (dono, dimensão e posição de cada montaria com sela), atualizada quando ela carrega, descarrega, é montada ou morre. Selado que não aparece em 5 segundos sai da lista e a chamada passa para o próximo. Cavalo com sela que outro jogador está montando é pulado, a não ser que seja o último montado (aí vale o aviso de sempre).
- **Limite conhecido**: cavalo com sela em área que não carrega desde esta mudança só entra na lista quando a área carregar uma vez. O último montado de saves antigos conta como selado até carregar.
- **Textos**: dica `horse_whistle`, missão da roda do Curios e linha do menu inicial.
- **Verificação**: jar compilado e bytecode. Não visto no jogo; logs `[HorseWhistle]`.

#### 2026-12-27: paraglider e gancho no Capítulo I, estamina na árvore de Parkour (pedido do dono)
- **Pedido**: paraglider e gancho de madeira são core para atravessar as ilhas e devem ser exigidos para sair do Capítulo I; a árvore de Parkour aumenta a estamina do paraglider como a do ParCool.
- **Decisão**: missões "De ilha em ilha" e "Na carona do vento" no I, liberadas pelas ferramentas de pedra. As três raízes do II, que não dependiam de nada, exigem as duas. Gancho melhor que o de madeira também conta.
- **Receita**: o gancho só existia na Guilda, por 4 sóis e pelo telefone. Ganhou receita (picareta de madeira, 4 gravetos, 2 `#c:ropes`) e o preço caiu para 1 coroa (512).
- **Convites**: em 4 missões do II o item do convite virou opcional, para não travar quem convida o morador antes de o II abrir.
- **Estamina**: a árvore não aumentava a do ParCool; `puffish_attributes:stamina` é a fome. Cada Deep Breath (4) dá `parcool:parcool.max_stamina` +400 e `paraglider:max_stamina` +200, 20% da base de cada mod, e mantém fome e regeneração.
- **Verificação**: atributos conferidos no bytecode, ids e dependências, `check_shops.py`. Não visto no jogo.
- **Reverter**: pelo git (`getting_started`, `ii__building_up_the_farm`, `parkour/definitions.json`, `addToolRecipes.js`, `guild.json`).

#### 2026-12-27: só o gancho do ReHooked (pedido do dono)
- **Pedido**: desabilitar o gancho do ParCool e o do Critters and Companions.
- **Decisão**: os dois itens e o `parcool:hook` (peça que só servia para o do ParCool) em `global.removedItems` (receita, JEI, tags, loot), o do Critters fora da Guilda e de `villager_catalog.py`. `action.parcool.grapple` com `available = false` em `config/parcool-server.toml` e no `serverconfig` do Solito solamente. O do Critters não tem opção: `itemEvents/removedHooks.js` cancela o uso. A tirolesa do ParCool continua.
- **Verificação**: `check_shops.py` e itens nos saves (nenhum jogador tem). Não visto no jogo.
- **Reverter**: pelo git, e `available = true` no save.

#### 2026-12-27: High Jump na árvore de Parkour (pedido do dono)
- **Pedido**: uma melhoria comprada uma única vez que faz o jogador pular 3 blocos.
- **Decisão**: nó `high_jump` depois do Fast Feet IV. `minecraft:generic.jump_strength` +0,28 (0,42 para 0,70 = 3,12 blocos) e `fall_reduction` +2, para o próprio pulo não machucar, nem o carregado. Limite de 13 para 14 pontos e um 13º nível (25000 XP).
- **Efeitos ligados ao pulo**: com a skill, queda de até 3,2 blocos não dá XP de Parkour (pular parado renderia uns 19 XP por pulo), e o rolamento do ParCool só entra a partir de 3,5 blocos.
- **Verificação**: altura calculada com a física do vanilla; operações e atributos conferidos no bytecode do Puffish. Não visto no jogo.
- **Reverter**: pelo git, categoria `parkour` e `parcoolBreakfallGuard.js`.

#### 2026-12-27: livro de missões mais leve no começo (pedido do dono)
- **Pedido**: Companheiros e Profissões junto do Welcome, o piloto automático dentro do III com a mesma estrutura, e textos do Welcome nos Guias, para aprender conforme as missões avançam.
- **Decisão**: Welcome de 29 para 7 caixas (boas-vindas, barco, casa, vazio, moeda, mundo pacífico, JEI). Guias novos: "Vida no Vale" (12) e "Ajustes e Interface" (6). Transporte e Parkour foram para Transporte, os moradores para Moradores e a caixa Profissões para o capítulo de mesmo nome.
- **Progressão**: as caixas de jogo abrem com a missão do tutorial que trata do assunto (enxada, primeira moeda, Haruna...); as de interface e as de pet ficam abertas desde o início.
- **Piloto automático**: as 5 caixas ficam abaixo do III, com o mesmo desenho e ligações; `autopilot.snbt` saiu. Substitui a decisão de 2026-12-24.
- **Progresso**: ids de missões, tarefas e recompensas são os mesmos.
- **Verificação**: ids, dependências, posições e chaves nos dois idiomas; geradores rodados de novo. Não visto no jogo.
- **Reverter**: pelo git, `config/ftbquests/quests`, `ftbquestlocalizer/lang` e os dois geradores.

#### 2026-12-27: item do vazio volta flutuando devagar (pedido do dono)
- **Pedido**: o item parecia ser jogado no jogador; deve vir flutuando levemente, devagar, até chegar nele.
- **Causa**: a subida ia a até 2 blocos por tick, sem aceleração, e a 1 bloco por tick dentro de blocos.
- **Decisão** (`pipinha_skybound`, `VoidItems`): até 0,2 bloco por tick (4 por segundo), com arranque suave e chegada a 0,08. Acima de 16 blocos de distância acelera, até 2, para não perder um barco em movimento: o item segue atrás e chega quando o barco para. Dentro de bloco usa a mesma velocidade, e o empurrão do jogo para fora do bloco é desfeito (`onEntityTicked`).
- **Ajuste**: `DRIFT_SPEED`, `MIN_SPEED`, `SLOWDOWN`, `FAR` e `ACCELERATION` em `VoidItems.java`.
- **Textos**: dica `void_items` e changelog do menu.
- **Verificação**: tempo da volta simulado fora do jogo (3 a 6 s para item 6 a 12 blocos abaixo), empurrão conferido no bytecode do `ItemEntity`, jar compilado. Não visto no jogo.
- **Reverter**: pelo git e recompilar.

#### 2026-12-27: ganchos do ReHooked prendem em contraption do Sable (pedido do dono)
- **Pedido**: o gancho pegar nas contraptions. Ao tentar, o jogo caiu.
- **Causa**: o `clip` do Sable devolve o ponto atingido no plot (a uns 20 milhões de blocos) e o ReHooked usava esse ponto como posição e velocidade do gancho. O gancho voou para lá, o servidor parou esperando chunk e a RAM foi a 100%.
- **Decisão** (`pipinha_skybound`, pacote `hook`, `pipinha_skybound.hook.mixins.json`): o gancho vive em coordenada do mundo, e só o bloco preso fica em coordenada do plot. O ponto preso é sincronizado em relação ao bloco (`PIPINHA$GRIP`), o gancho acompanha a pose da contraption a cada tick e é desenhado na pose do quadro.
- **Jogador**: com todos os ganchos presos na mesma contraption ele vira "tracked" no Sable, que o carrega junto. O pulo para soltar desconta o movimento da contraption, que o Sable já mantém.
- **Solta sozinho**: se o bloco quebra ou se a contraption some, sem ler bloco no plot vazio.
- **Limite**: com ganchos em contraptions diferentes, ou um nela e outro no chão, o jogador só é puxado para o meio, sem ser carregado.
- **Verificação**: causa lida no `latest.log` de 02:41; build; os 4 mixins aplicados às 5 classes do ReHooked com o Mixin 0.8.7 e verificador de bytecode. Não visto no jogo; o log `[shipHook]` marca cada gancho preso.
- **Reverter**: tirar o bloco `[[mixins]]` do `pipinha_skybound.hook.mixins.json` no `neoforge.mods.toml` do mod e recompilar (o travamento volta).

#### 2026-12-27: uma barra de estamina só, a do ParCool (pedido do dono)
- **Pedido**: o dono não achava a linha de estamina na árvore de Parkour. Ela deve ser só da estamina do ParCool, que vira a fonte do paraglider.
- **Causa**: a linha existia e carregava, mas se chamava "Deep Breath", tinha ícone de saturação e misturava fome e regeneração.
- **Skill**: virou "Stamina I a IV" ("Estamina" em pt-BR), com o raio da barra como ícone. Cada nível dá só `parcool:parcool.max_stamina` +400 (20%). Os ids `deep_breath_*` ficam, para não perder o progresso.
- **Paraglider** (`pipinha_skybound`, pacote `stamina`): plugin da API do paraglider (`@ParagliderPlugin`) que lê e gasta a barra do ParCool; a roda verde some. A barra real vive no cliente do dono, então o gasto é lá e o servidor só lê a cópia. 1 de estamina do paraglider vale 2 do ParCool, e uma barra cheia plana o mesmo tempo de antes (cerca de 17 s).
- **Stamina Vessels**: aumentam a barra única, 400 cada. Elixir Energizing recupera a barra; o Enduring dá uma reserva só para planar, gasta antes da barra e perdida ao sair do mundo.
- **Efeito**: esgotar a barra, planando ou no parkour, aplica a exaustão do paraglider (30% mais lento, fecha a elytra) até encher.
- **Verificação**: APIs lidas no código descompilado dos dois mods, jar compilado, JSON validado. Não visto no jogo; o log `[sharedStamina]` marca a primeira vez que o paraglider gasta a barra.
- **Reverter**: pelo git e recompilar.

#### 2026-12-27: High Jump com 2 blocos, 3 no pulo carregado (pedido do dono)
- **Decisão**: `jump_strength` +0,13 em vez de +0,28 (0,55 = 2,03 blocos). O pulo carregado do ParCool soma 0,16 e chega a 3,2. Substitui os 3 blocos no pulo normal.
- **Junto**: a skill passa a ser reconhecida por `jump_strength` a partir de 0,5 no XP de queda (agora sem XP até 3,3 blocos) e em `parcoolBreakfallGuard.js`.
- **Verificação**: altura calculada com a física do vanilla. Não visto no jogo.

#### 2026-12-27: "+5% Stamina" da árvore de Criação dá estamina de verdade (pedido do dono)
- **Decisão**: os 6 nós `stamina+5%` davam fome mais lenta (`puffish_skills:stamina`). Agora cada um dá `parcool:parcool.max_stamina` +100 (5% da base), com o ícone do raio. Todos juntos, +30%.
- **Limite**: o ParCool para a barra em 10000. Só passa disso (em 200) quem tiver tudo: Parkour, Criação e os 15 Stamina Vessels.
- **Verificação**: JSON validado e atributo igual ao da árvore de Parkour. Não visto no jogo.

#### 2026-12-27: botões de modo de jogo, dia, noite e chuva só no criativo (pedido do dono)
- **Pedido**: a primeira fileira da barra lateral do FTB Library, no inventário, era clicada sem querer no survival.
- **Causa**: o mod mostra os quatro botões (`ftblibrary:toggle/*`) para qualquer operador, sem olhar o modo de jogo.
- **Decisão** (`client_scripts/sidebarCheatButtons.js`): condição de visibilidade extra pela API do mod (`SidebarButtonCreatedEvent`). Continuam exigindo operador. No survival a fileira some e as outras sobem. A config `ftblibrary-client.snbt` não muda.
- **Reverter**: apagar o script, a dica `creative_buttons` e a linha do changelog.

#### 2026-12-27: leva de correções do dono (lag, lixeira, animais, quadro e Maria)
- **Lag**: medido com o jogo aberto (150 amostras da Render thread, chuva, 5 a 18 fps, GPU em 29%): o limite é a CPU. O servidor web do KubeJS gira sem pausa e ocupa um núcleo inteiro (`kubejs/config/web_server.json` desligado). O Punchy Moves varria os resource packs a cada tick, 12% da thread (agora a cada 10 s, `PunchyMovesWarningMixin`). Cada partícula de clima do Particle Rain disparava o evento de FOV, com script do KubeJS junto (agora um valor por 50 ms, `ParticleRainFovMixin`). Nenhuma partícula foi cortada. Não medido em tempestade de areia nem depois da mudança.
- **Continua pesado**: heap em 5,5 a 6,1 GB de 6,7 GB, com o GC marcando sem parar, e Distant Horizons com cerca de 3 núcleos.
- **Lixeira**: `TextInputFocus` (`pipinha_curiosfix`) sabe se há campo de texto em uso, em qualquer tela ou mod; as teclas do TrashSlot são ignoradas nesse caso, a de apagar também.
- **Modo do pet**: `CommandableMobMixin` (`pipinha_deerfix`) esvazia `playerSetCommand`, por onde passa todo clique do Redomesticate. Só a roda muda o modo. O clique da mão secundária vazia também é cancelado.
- **Ração na mão**: o cocho marcava animal sem registro como alimentado no dia, mesmo vazio. Agora usa o dia anterior, como `initializeFarmAnimal`.
- **Quadro**: `BountyBoardMixin` (`pipinha_society`) segura a troca de papéis enquanto alguém lê, e enche o quadro antes de abrir a tela no primeiro clique do dia. Papel vencido ainda sai.
- **Maria**: ficava presa entre a porta fechada e as persianas da casa. Quem para numa porta fechada a abre para sair, destino que falhou não se repete, e passeio que termina num vão é cortado antes dele (`GiveWayGoal`). A Maria faz rondas (`WorkplaceGoal`): 6 a 12 s com cada animal, 2 a 6 s até o próximo. O carinho dela é só visual.
- **Verificação**: compilação, alvos dos mixins no bytecode, sintaxe dos scripts e testes `pet_bond`, `pet_orders` e `pet_adopt`. Não visto no jogo.

#### 2026-12-27: cosméticos com preço e com slot certo (pedido do dono)
- **Pedido**: cosmético sem preço na caixa de envio (Chilean Shield) e cosmético que equipa em todos os slots (Witch Pin).
- **Slots**: o Botania põe os 33 `cosmetic_*` em `curios:curio`, a tag que vale para qualquer slot. `tags/botaniaCosmeticSlots.js` tira todos dela e põe cada um só no slot da parte do corpo em que o renderizador do mod o desenha: 24 em `head`, 6 em `necklace`, 1 em `body`, `back` e `belt`. Cosmético novo do Botania entra nessa lista.
- **Preços** (`globalRegistryExtraPrices.js`): todo cosmético e roupa que faltava. Botania a 80, como o Puffy Scarf, que já tinha preço; o resto na faixa das roupas já existentes. O Pearl Necklace e o Antler Helmet seguem o insumo x 1,35.
- **Fora**: item com poder (anéis, pingentes e capas do Botania, Relics, joias do LSO, mochilas, ímãs, lanternas, goggles do Create) continua sem preço.
- **Verificação**: `sell_values.js`, `check_shops.py` e a lista de slots contra o jar. Não visto no jogo.

#### 2026-12-27: contratos do quadro só com o que o jogador já vive, e presentes para moradores (pedido do dono)
- **Pedido**: o quadro pedia maionese antes da primeira máquina de maionese e produto de animal que o jogador não tem. Pedido também contrato de interagir com morador já conhecido.
- **Causa**: o decreto sorteava no pool inteiro da profissão, e o produto em alta da semana entrava com peso 7, feito ou não. No save `Floating Islands`, 2 dos 45 pedidos de rancheiro eram possíveis.
- **Filtro** (`startup_scripts/professions/bountyObjectives.js`): um item só entra se o jogador já o fabricou ou o pegou do chão (estatísticas do vanilla `crafted` e `picked_up`; colheita, leite, ovo e saída de máquina caem como item). Comprado ou achado em baú não conta. Vale também para o produto em alta. Com menos de 12 pedidos da profissão, entram outras coisas que ele já faz; jogador novo, com menos de 4, recebe as colheitas da estação (peixe só se já pescou).
- **Presentes** (pool `npc_gift_objs`): contrato para presentear morador já conhecido, só se ele pode receber presente no dia. Um papel por morador, e um presente cumpre um contrato. `npcInteraction.js` avisa quando o presente é aceito.
- **Como**: `updateBountyBoard.js` grava a lista no NBT do quadro (`pipinhaObjectives`) a cada clique e `BountyCreatorMixin` (`pipinha_society`) sorteia só dela. O quadro continua enchendo antes de abrir e parado durante a leitura.
- **Limite**: o quadro segue o último jogador que abriu. As encomendas pessoais dos moradores (`townOrders.js`) seguem a mesma regra desde o mesmo dia (registro no fim deste arquivo).
- **Verificação**: `run_bounty_objectives.sh` (Rhino e NBT reais, com as estatísticas do save), alvos dos mixins no bytecode e simulação dos papéis (1 ou 2 pedidos cada). Não visto no jogo.

#### 2026-12-27: disparo com todos os ganchos em uso solta o mais próximo do alvo (pedido do dono)
- **Causa**: o ReHooked soltava sempre o primeiro gancho da lista.
- **Decisão** (`pipinha_skybound`, `HookSwap`, `ServerHookHandlerMixin`): sai o gancho mais perto do ponto mirado (ou do fim do alcance). Diferença de até 1 bloco conta como empate e sai o mais antigo. Gancho voando vale pelo ponto onde vai prender; gancho voltando sai antes de todos.
- **Verificação**: regra testada com números e mixin aplicado à classe real. Não visto no jogo; cada troca grava `[hookSwap]` no log.

#### 2026-12-27: slot de paraglider no Curios, aberto com Espaço (pedido do dono)
- **Pedido**: um slot no Curios para o paraglider; com ele lá, segurar Espaço plana, sem mexer na hotbar, mas sem poder usar os itens dela.
- **Como** (`pipinha_curiosfix`, pacote `glide`): slot `paraglider` (tag `paraglider:paragliders`) e um plugin da API do Paraglider que liga o mesmo estado de planar quando a tecla de pulo está segurada. Estamina, altura mínima de queda (1,45 bloco) e correntes de ar são as mesmas. Soltar Espaço fecha. Na mão, ele continua abrindo sozinho e tem prioridade.
- **Hotbar**: clique, ataque, soltar item (Q) e troca de mão (F) ficam bloqueados enquanto plana. Trocar o slot selecionado continua livre.
- **Desenho**: só no cliente, `Player.getItemBySlot` devolve uma cópia aberta do paraglider enquanto se plana pelo slot, porque o Punchy lê o item da mão em dezenas de lugares. O servidor e o inventário seguem com o item real.
- **Verificação**: jar compilado e mixins aplicados às classes reais fora do jogo. Não visto no jogo; a primeira vez por sessão grava `[gliderSlot]` no log.

#### 2026-12-27: encomendas dos moradores só com o que o jogador já vive (pedido do dono)
- **Pedido**: a encomenda pessoal (`townOrders.js`) segue a regra dos contratos do quadro. A do save `Floating Islands` pedia 9 fatias de queijo de grãos, nunca feitas.
- **Regra**: a mesma função do quadro (`global.bountyMade`, em `bountyObjectives.js`). Entre os produtos em alta liberados pelo tier, só entram os que o jogador já fez, a 1,5x o valor.
- **Reserva**: o rancheiro do save não fez nenhum dos 8 produtos em alta e ficaria sem encomenda. Sem nenhum deles feito, o morador pede outro produto da profissão que o jogador já faz (no save, leite e leite de ovelha). Sem nada feito, não há encomenda.
- **Pagamento da reserva**: 1,1x o valor (`TOWN_ORDERS.otherPayFactor`). A loja vende parte desses produtos a partir de 1,15x, então 1,5x daria lucro a quem comprasse e entregasse.
- **Encomenda antiga**: aberta com produto nunca feito, ela sai no próximo clique em quem pediu ou na próxima conversa do dia com outro morador da profissão, sem contar o intervalo de 3 dias. O save não foi editado. Quem já tem os itens no inventário ainda entrega.
- **Verificação**: `run_bounty_objectives.sh` (Rhino e NBT reais, estatísticas do save e valores de venda reais). Não visto no jogo.

#### 2026-12-27: capítulos II a IV.II trancados até fechar o I e escolher a profissão (pedido do dono)
- **Pedido**: trancar os capítulos com número romano até concluir o I e escolher a profissão. O que o jogador junta antes conta; só o resgate espera.
- **Como**: as 13 raízes de II, III, IV, IV.I e IV.II dependem das missões finais do I e de "Escolha sua profissão". Os cinco capítulos usam `progression_mode: "flexible"`, que guarda o progresso e fecha a missão quando as dependências terminam. Vale também entre missões do mesmo capítulo.
- **Profissão**: "Escolha sua profissão" deixou de ser caixa de "Entendido!" e fecha sozinha ao assinar um contrato (estágio `profession_chosen`, em `global.syncProfessions`). Recomeçar com o Crystal of Regret não tranca de novo.
- **Opcional**: "Escolheu as habilidades erradas?" não conta para fechar o I. O cristal custa 20 sóis na Bruxa, que só vem depois do Nether.
- **Saves**: missão já concluída continua concluída.
- **Verificação**: bytecode do FTB Quests e simulação das dependências. Não visto no jogo.
- **Reverter**: pelo git, `config/ftbquests/quests/chapters`, `ftbquestlocalizer/lang`, `aiden_ace.txt` e `zz_port_globals_misc.js`.

#### 2026-12-27: moradores com personalidade própria (pedido do dono)
- **Pedido**: personalidades distintas. Aiden amoroso, um gigante fofinho; a Bruxa deslocada; Leon rabugento e grosso no começo, mais bacana conforme a afinidade sobe. Registrar a personalidade e o jeito de falar de cada NPC para os próximos textos.
- **Registro**: `personagens.md`, com a ideia central, a fala, o que cada um repara e o que nunca diz. O `README.md` de `quest_voices/` aponta para lá.
- **Textos trocados**: conversa do dia, apresentação e presentes de Aiden, Evelyne e Leon; saudações de profissão dos três, que serviam para qualquer morador; missões de Aiden (era ríspido) e Evelyne (dava bronca); algumas falas deles no chat. Os outros moradores já batiam com a ficha e ficaram como estavam, menos uma fala da Maria que supunha o gênero de quem joga.
- **Tradução**: a conversa do dia só existia em inglês. As falas trocadas ganharam português; as outras seguem em inglês.
- **Dica**: `villager_leon_grumpy`.
- **Verificação**: números, itens, teclas e cores das missões comparados com o texto anterior; geradores e testes de chat e saudação sem erro. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-27: a paixão do Aiden pelo Leon depende da profissão do jogador (decisão do dono)
- **Decisão**: com o jogador Ferreiro, o Aiden é o par dele, e a paixão pelo Leon não aparece em nenhum texto (diálogos, chat, presentes, missões, dicas). Nas outras profissões, o Aiden continua apaixonado pelo Leon, como em `personagens.md`.

#### 2026-12-27: capítulo 0, "A Queda" (pedido do dono)
- **Pedido**: o Welcome vira um capítulo 0 que conta a história do pack pela boca dos moradores e instrui a manter a Haruna no barco, usar o mapa e explorar; o capítulo do barco termina dizendo que a meta é ter todos os moradores a bordo e uma área da profissão.
- **Nome**: o resgate do vazio se chama Laço Celeste (Sky Loop), no par da Âncora Celeste. Ele só age no vazio, então cair numa ilha machuca: é a regra do jogo e o motivo da história.
- **Como**: mesmo arquivo e ids (`welcome.snbt`), então missão feita continua feita. Quatro caixas novas: registro da tripulação, Haruna no leme, mapa e exploração. Uma nova no fim de "Seu Barco Voador". As travas dos capítulos II a IV.II não mudaram.
- **Outros textos**: abertura do Capítulo I, de "Escolha sua profissão" e de "O tempero da vida"; o gancho do Aiden; a Haruna em "Reunindo os moradores".
- **Fora desta entrega**: a Maria no lugar do Taberneiro no telefone e as falas de relação amorosa. O capítulo 0 não cita pares.
- **Verificação**: gerador de vozes sem erro e idempotente, ids e dependências conferidos, chaves nos dois idiomas. Não visto no jogo.
- **Reverter**: pelo git, junto com `quest_voices/prologue.txt`.

#### 2026-12-27: a Maria no lugar do Taberneiro no telefone (pedido do dono)
- **Pedido**: o `barkeeper`, que só existia no telefone, vira a Maria, responsável por garantir que todos comam, como Ace responde pelos convites.
- **Como**: a loja continua separada da loja da Pastora e com o id `barkeeper` (ofertas, descontos do Mercantil e limites diários dependem dele). Mudaram o nome (`Meals`), o retrato, a descrição e o ícone no JEI/EMI. Nenhuma oferta, preço ou limite mudou, e ela segue liberada desde o começo, sem precisar do convite da Maria.
- **Textos**: missão "Refeições da Maria" (era "Taberneiro", contada pelo Leon) agora na voz da Maria e com o ícone dela; dica `barkeeper` reescrita.
- **Fora**: falar com a Maria continua abrindo direto a loja de Pastora; as refeições ficam só no telefone.
- **Verificação**: `check_shops.py` e `gen_quest_voices.py --check` sem erro. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-27: a profissão é o antecedente e traz um par (pedido do dono)
- **Pedido**: cada profissão tem um par romântico entre os moradores, que divide o trabalho com quem joga, e as falas ficam mais próximas e amorosas conforme a afinidade sobe. Do dono: Maria (Rancheiro e Fazendeiro), Haruna (Pescador e Catador), Aiden (Ferreiro).
- **Escolha nossa**: Ace para Dono de Vinícola (faz os barris) e Carlos para Cozinheiro (tempero, comida e dança). Leon combinava com os dois, mas a decisão de hoje mantém o Aiden apaixonado por ele.
- **Como**: `global.professionPartners`, `professionBackground` e `professionPartner` em `townLines.js`. Fala única ao ver o contrato, depois 70% das conversas do dia em três níveis (0 e 1, 2 e 3, 4 e 5 corações); os outros 30% seguem com a conversa de sempre. No chat, o par também escreve como par, com o dobro da frequência do papo furado.
- **Mais de uma profissão**: vale a do primeiro contrato assinado. Em save que já tinha várias, vale a primeira da lista. O Crystal of Regret abre o campo de novo.
- **Ferreiro e Catador**: não existem como profissão (Mineração e Catador são árvores comuns a todos). As falas estão prontas e passam a valer quando `blacksmith` e `scavenger` entrarem em `global.professionIds`. Com Ferreiro, o chat já esconde a paixão do Aiden pelo Leon; falta tirar dos diálogos, presentes, missões e dicas quando a profissão for criada.
- **Textos**: dica `villager_partner`; "Escolha sua profissão" explica o par.
- **Verificação**: `run_town_lines.sh`, `run_villager_chat.sh`, `run_dialog_shop.sh`, `townLinesCoverage.py`, `check_shops.py`, dicas e geradores sem erro. Não visto no jogo.
- **Reverter**: apagar os `*_romance_*.json` e as fontes novas, e voltar o resto pelo git.

#### 2026-12-27: altura própria para o jogador e os moradores (pedido do dono)
- **Alturas** (blocos, do pé ao topo da cabeça): Aiden 2,14; Ace 2,10; Carlos 1,90; Leon 1,85; Evelyne 1,80; jogador 1,75; Caroline 1,70; Veronica 1,65; Haruna 1,60; Maria 1,50. As de jogador, Ace e Maria são do dono; as outras, escolha nossa.
- **Como** (`pipinha_skybound`, pacote `stature`): só o desenho muda, junto com roupa, item na mão e nome. Hitbox, câmera e primeira pessoa ficam como eram.
- **Verificação**: compilação. Não visto no jogo.

#### 2026-12-27: o par da profissão no lugar do contato que só existia no telefone (pedido do dono)
- **Pedido**: tirar os NPCs de profissão que só existiam no telefone e pôr o par responsável por aquela profissão, num menu separado da loja dele, como os convites de Ace.
- **Quem ficou com o quê**: Maria com `farm_coop` (Farm Supplies) e `feed_store` (Ranch Supplies), Haruna com `bait_shop` (Fishing Supplies), Ace com `vintner` (Winery Supplies), Carlos com `grocer` (Kitchen Supplies). Os ids internos continuam: ofertas, Pechincha e limites dependem deles. Nenhuma oferta, preço ou limite mudou.
- **Telefone**: mesmo lugar e mesma condição (contrato assinado), sem precisar do convite do par. Mudaram nome, retrato, descrição e ícone no JEI/EMI.
- **Pessoalmente**: quem segue a profissão escolhe entre a loja do morador e os insumos ao falar de novo com o par no mesmo dia (`global.professionShopDialog`, menus `<npc>_profession_shop_*`). Ace também oferece nas falas do dia de Dono de Vinícola, que já terminavam em menu. Com Rancheiro e Fazendeiro juntos, a Maria mostra os dois. Quem não segue a profissão vê tudo como antes.
- **Fora**: a primeira conversa do dia com Maria, Haruna e Carlos continua abrindo a loja deles direto. Ferreiro e Catador não têm loja de insumos porque ainda não existem como profissão.
- **Textos**: missões de contrato das 5 profissões, missão do Cafe Manager e dica `phone_contacts`.
- **Verificação**: `run_town_lines.sh`, `check_shops.py`, `gen_profession_dialogs.py --check`, `gen_quest_voices.py --check` e comparação das trocas das 5 lojas antes e depois. Não visto no jogo.
- **Reverter**: apagar os `*_profession_shop_*.json` e `profession_shop_texts.json`, e voltar o resto pelo git.

#### 2026-12-27: profissões Ferreiro e Catador (pedido do dono)
- **Pedido**: criar as duas, com contrato, loja, talentos e bounties, nos moldes das outras cinco.
- **Árvores**: Ferreiro usa Mineração e Catador usa Catador. As duas continuam abertas a todos, sem perder nenhum nó. Cada uma ganhou Especialidade I e II, dois níveis e dois pontos a mais (Mineração 14, Catador 8), e +50% de experiência para quem segue a profissão.
- **Talento do Ferreiro**: agachar ao minerar faz o metal sair em lingotes, com 0, 15 ou 30% de chance de um a mais. Consertar equipamento foi descartado: as ferramentas do pack não gastam. Toque Suave não rende nada, para o minério não ser recolocado e quebrado de novo.
- **Talento do Catador**: agachar mostra a distância e a direção do baú de loot mais perto que ainda não foi aberto (16, 24 ou 32 blocos).
- **Pares**: 11 combinações novas. Com Ferreiro, minérios rendem algo do outro ofício; com Catador, baús de loot novos rendem.
- **Assinatura**: o Ferreiro assina os 8 blocos de metal em alta que fabrica; o Catador, as antiguidades dos baús que abre. Nenhuma loja vende nem aceita esses itens como pagamento.
- **Contratos e encomendas**: pools `smithing_objs` (mais `geologist_objs`) e `scavenger_objs`. Item de baú não entra nas estatísticas do vanilla, então o que sai de um baú novo fica anotado em `pipinhaScavengerFinds`, para todos, e conta como vivido.
- **Lojas**: `forge_supplies` (Aiden) e `expedition_supplies` (Haruna), 25% mais baratas que a loja comum. A Pechincha do Ferreiro deixa de fora carvão, cobre e redstone, que revendidos dariam lucro.
- **Cristal da Ambição**: 6 vagas extras em vez de 4; as novas custam 524.288 e 1.048.576, seguindo a dobra de preço.
- **Aiden e Leon**: some para quem tem a profissão Ferreiro, mesmo como segunda. Além da conversa entre os dois no chat, saíram 5 conversas do dia do Aiden, 1 do Leon e 1 mensagem direta de cada um. Missões, dicas e presentes foram conferidos e não citavam a paixão.
- **Saves**: os ids entraram no fim da lista; contratos, vagas, par e pontos gastos continuam como estavam.
- **Verificação**: `run_profession_talents.sh` (estava quebrado, consertado), `run_town_lines.sh`, `run_villager_chat.sh`, `run_catador_loot.sh`, `run_bounty_objectives.sh`, `run_profession_titles.sh`, `run_dialog_shop.sh`, `check_shops.py` e geradores. Não visto no jogo.
- **Reverter**: pelo git.

#### 2026-12-27: troca de gancho só na direção em que o jogador olha (pedido do dono)
- **Pedido**: o gancho mais próximo só deve ser o escolhido se estiver na orientação em que o jogador está olhando; um gancho atrás ou na direção oposta não pode ser puxado só por estar fisicamente mais perto.
- **Decisão** (`pipinha_skybound`, `HookSwap`): só entram na escolha os ganchos cujo ponto de apoio está à frente dos olhos do jogador (`(ponto - olhos) · olhar > 0`). Entre esses continua quem está mais perto do ponto mirado, com a mesma tolerância de 1 bloco para o mais antigo. Se nenhum estiver à frente, sai o mais antigo, como no ReHooked original. Gancho voltando continua saindo antes de todos.
- **Textos**: dica `hook_swap` e linha do changelog atualizadas nos dois idiomas.
- **Verificação**: jar compilado, regra conferida com números (gancho atrás mais perto é ignorado, mais perto à frente vence, empate no mais antigo, nenhum à frente cai no mais antigo), `unzip -t`. Não visto no jogo; o log `[hookSwap]` agora mostra também `facing`.
- **Reverter**: pelo git e recompilar.

#### 2026-12-27: paraglider do slot só abre em espaço livre (pedido do dono)
- **Pedido**: o paraglider aberto pelo slot do Curios segurando Espaço só pode abrir quando NÃO existe colisão perto do jogador: até 3 blocos para baixo e 1 bloco de distância horizontal nas laterais, contando blocos de contraption do Sable como chão firme. Também precisa desacelerar a queda enquanto plana. O pedido anterior tinha sido entendido ao contrário (só abrir perto do chão) e foi corrigido.
- **Decisão** (`pipinha_curiosfix`, `GliderSlot.hasCollisionNear`, `SableGround`): antes de abrir, procura qualquer colisão de bloco numa caixa de 1 bloco para cada lado em volta do jogador e de 3 blocos para baixo dos pés, subindo até a altura do corpo. Se achar qualquer colisão, não abre; só abre em ar livre. Blocos em contraption do Sable entram na mesma conta: `Sable.HELPER.getAllIntersecting` acha as contraptions na caixa, o `BoundingBox3d.transformInverse` leva a caixa ao plot e `getBlockCollisions` procura colisão lá. O paraglider na mão continua igual, sem essa checagem.
- **Queda**: o estado `PARAGLIDING` do Paraglider já zera `fallDistance` e limita a velocidade vertical a -0,05 (ou mais devagar) em `PlayerMovement.applyMovement`; abrir pelo slot passa pelo mesmo estado.
- **Textos**: dica `paraglider_slot` e linha do changelog do slot nos dois idiomas.
- **Verificação**: jar compilado contra Sable 2.0.6 (jar + `sable-companion-common`), `unzip -t` e classes do `SableGround` no jar. Geometria conferida fora do jogo com `AABB.intersects`: 3 blocos abaixo e lateral a 1 contam como colisão, acima disso não. A contraption não foi testada no jogo; a primeira vez que bloquear grava `[gliderSlot] collision within ...` no log.
- **Ajuste em 2026-12-30** (pedido do dono): o limite lateral caiu de 1 para 0,5 bloco (`CLEAR_SIDEWAYS`), medido do centro do jogador como antes. Os 3 blocos para baixo não mudaram.
- **Reverter**: pelo git e recompilar `pipinha_curiosfix`.

#### 2026-12-27: até 3 cordas no mesmo conector ou guincho (pedido do dono)
- **Pedido**: o jogador pode conectar até 3 cordas no mesmo item que as usa (polia/guincho e conector).
- **Como** (`pipinha_skybound`, pacote `rope`, 9 mixins em `pipinha_skybound.rope.mixins.json`): `RopeStrandHolderBehavior` passa a guardar até 3 cordas por suporte (lista no NBT, `PipinhaStrands`/`PipinhaRopeIds`/`PipinhaOwnedIds`, mantendo os campos antigos sincronizados com a primeira). O `RopeItem` só anexa enquanto houver menos de 3 dos dois lados; nenhuma corda é quebrada ou substituída para abrir espaço. Tesoura e pacote de quebra cortam só a corda mais nova; o guincho recolhe todas juntas; o renderizador e o rastreamento desenham/sincronizam todas; as duas pontas continuam independentes ao mover a contraption (`afterMove` reata cada corda no destino).
- **Limite**: 3 no total por suporte, contando as cordas próprias e as que chegam de outros conectores/guinchos.
- **Textos**: dica `multi_rope` nova em `en_us` e `pt_br`; linha no changelog do menu nos dois idiomas.
- **Verificação**: jar compilado e `unzip -t`, varredura `ranges.py`/`mixscan.py` sem problema para o jar, mixins aplicados num harness fora do jogo aos 9 alvos (9 classes carregadas e transformadas sem erro, `afterMove` presente em `RopeConnectorBlock` e `RopeWinchBlock`). Não visto no jogo; exige reiniciar o jogo.
- **Correção depois do primeiro teste no jogo (2026-12-27)**: o primeiro jar compilou contra o DataFixerUpper 6.0.8 (onde `DataResult` é classe) e no jogo roda o 8.0.16 (onde é interface). O `read` e o `write` do NBT dos suportes lançavam `IncompatibleClassChangeError`: ao carregar o mundo os 10 `rope_connector` de sublevels e os 4 `rope_winch` do mundo principal falharam e foram pulados (as cordas antigas sumiram e o save seguinte gravou os suportes sem a corda); ao colocar corda nova, o save crashou. `build.sh` agora põe `datafixerupper-8.0.16.jar` antes do classpath e tira o `6.0.8`; o bytecode do mixin tem 6 `invokeinterface` em `DataResult.result()` e nenhum `invokevirtual`. O save de teste ficou com as cordas antigas perdidas; o backup de 16:00 (anterior ao jar quebrado) está íntegro para restauração.
- **Reverter**: pelo git e recompilar `pipinha_skybound`.

#### 2026-12-28: troca de gancho só ao prender, Shift mantém os antigos e W/S move o ponto de espera (pedido do dono)
- **Pedido**: sem Shift, um disparo novo só substitui os ganchos antigos quando o gancho novo prende; se errar, os antigos continuam. Com Shift, os antigos ficam e o jogador fica pendurado no meio deles. Enquanto estiver pendurado em vários ganchos, mirar num gancho e usar W/S move o personagem para mais perto ou para mais longe dele. A primeira versão usava a roda do mouse; o dono pediu para trocar por W/S, com uma opção nas configurações e a explicação nas missões.
- **Substituição ao prender** (`pipinha_skybound`: `HookReplace`, `ServerHookHandlerMixin`, `HookEntityMixin`): no `lambda$shootFromRotation$9` do `SPlayerHookHandler`, sem Shift o `removeHook` nativo é cancelado no disparo e o gancho novo é marcado com `pipinha$replaceOnCatch`; no `tickShot` do servidor, quando ele passa a `PULLING`, todos os ganchos mais antigos da lista são soltos (retraem e saem do handler) — um erro de tiro nunca chega a `PULLING`, então os antigos ficam. Com Shift continua o fluxo nativo de capacidade, com o `HookSwap` escolhendo quem cede entre os ganchos à frente do olhar.
- **W/S na corda** (`HookPullBias`, `HookMove`, `HookMoveEvents`, `HookMovePayload`, `PlayerHookHandlerMixin`): cada `CPlayerHookHandler`/`SPlayerHookHandler` guarda um `Vec3` de deslocamento do centro de puxada; `getPullCenter` devolve o meio dos ganchos `PULLING` mais esse deslocamento, limitado ao raio até o gancho mais distante, só com 2 ou mais ganchos puxando. A cada tick do cliente, se a opção estiver ligada, sem tela aberta e com o jogador vivo, lê `player.input.forwardImpulse` (+1 com W, -1 com S; menus, Freecam e mods que zeram a entrada também param), procura o gancho `PULLING` mais perto do raio do olhar (até 1,5 bloco de distância perpendicular), desliza o alvo 0,15 bloco por tick (3 blocos/s) na direção do gancho (positivo = para perto, negativo = para longe), sem ultrapassar o gancho nem o raio, e manda `HookMovePayload` a cada tick com movimento; o servidor valida jogador, 2+ ganchos puxando e o gancho mirado, limita o passo a 0,5 bloco e aplica o mesmo ajuste. O deslocamento zera ao adicionar/remover gancho e quando resta menos de 2 puxando. Só é registrado quando `rehooked` está carregado, evento de cliente só no cliente.
- **Configurações**: `SkyboundClientConfig` (antes `VoidFogConfig`) registra a config de cliente e a tela de config do mod; a seção `[hooks]` tem `move_on_rope = true` (`config/pipinha_skybound-client.toml` e Mods > Pipinha Skybound > Configurar), com tradução em `en_us` e `pt_br`. Desligada, W/S não mexe no ponto de puxada e não manda pacote.
- **Textos**: dica `hook_swap` reescrita para o disparo sem/com Shift; dica nova `hook_move` em `en_us` e `pt_br`, citando a opção nas configurações; missões "De ilha em ilha" e dos Ganchos de Ferro agora explicam W/S (e a dos Ganchos de Ferro já explicava o Shift); linha do changelog do menu nos dois idiomas.
- **Verificação**: jar compilado, `unzip -t`, `ranges.py`/`mixscan.py` sem problema para o jar; alvos e descritores dos mixins conferidos no bytecode do `SPlayerHookHandler`/`HookEntity`; contas de `HookMove` conferidas fora do jogo com stubs (mira, passo por tick, limite de 0,5 bloco por pacote, não passar do gancho, limite do raio, eixo vertical, gancho único e reset), `SkyboundClientConfig` compilado e chaves de config/idioma validadas. Não visto no jogo; os logs `[hookSwap]` (disparo, troca ao prender) e `[hookMove]` (W/S no cliente e no servidor, limitados a 2 linhas por segundo) marcam cada passo. Exige reiniciar o jogo.
- **Reverter**: pelo git e recompilar `pipinha_skybound`.

#### 2026-12-28: leva de decoração MOA, Beyond Outdoors e This Rocks!

- **Pedido**: misturar ao pack os 10 mods novos que o dono colocou em `mods/` (tradução, receitas e loot, harmonização, lojas, dica e protocolo de mods). A regra de que todo mod novo é misturado ao pack ficou escrita em `conventions.md`, seção "Protocolo de mods".
- **Entram** (nenhuma dependência nova; todos só trazem `en_us` no jar, ou nenhum idioma nos ids novos): MOAdecor ART 1.21.1.B (`moa_art`, MOA: ART 1.0.0), MOAdecor BATH 1.21.1.C (`moa_bath`, MOA: BATH 1.0.0), MOAdecor COOKERY 1.21.1.B (`moa_cookery`, MOA: COOKERY; o metadata diz `1.20.1.`), MOAdecor ELECTRONICS 1.21.1.A (`moa_decor_electronics`, MOA: ELECTRONICS; metadata `1.21.1.`), MOAdecor HOLIDAYS 1.21.1.A (`moa_holidays`, MOA: HOLIDAYS 1.0.0), MOAdecor LIGHTS 1.21.1.A (`moa_lights`, displayName MOA_LIGHTS 1.0.0), MOAdecor SCIENCE 1.21.1.A (`moa_science`, MOA: SCIENCE 1.0.0), MOAdecor TOYS 1.21.1.A (`moa_toys`, MOA: TOYS 1.0.0), Beyond Outdoors 1.0.1 (`beyondoutdoors`, metadata 1.0.0) e This Rocks! 1.21-1.8.0 (`rocks`, `${file.jarVersion}`). `mods_instalados.tsv` ganhou 10 linhas `novo_1.21.1`; contagem 439 → 449 em `INDEX.md`, `PLANO.md` e `state.md`.
- **Tradução**: `kubejs/assets/<ns>/lang/pt_br.json` nos 10 namespaces (1.545 chaves), e `en_us.json` só onde o jar estava errado: 100 ids com barra do Beyond Outdoors (`beyondoutdoors:radiantresort/...` etc.) e `laptop_gris` do Electronics (o jar tinha a chave quebrada `laptop_grisG`). Todos os ids dos 10 mods conferem em pt-BR e inglês.
- **Dados**: os 8 MOAdecor antigos ainda usavam formato legado. Em `kubejs/data/moa_decor_electronics` foram convertidas 172 receitas (`recipe/`) e criadas 155 loot tables de bloco (`loot_table/blocks/`, todos os 155 blockstates do jar); em `kubejs/data/moa_bath` entrou a receita legada `l_bano_discapacitados`; em `kubejs/data/minecraft/tags/item/tag_laptop_negra_canal.json` o id errado `laptop_blanca_codigo` deu lugar ao `laptop_negra_noticiero_1` que o jar registra. Os outros mods já vêm no formato singular de 1.21 (`recipe/`, `loot_table/`, `tags/item/`); o `tags/items/tag_hojas` duplicado do COOKERY é inofensivo.
- **Harmonização**: 224 itens dos mods novos feitos com lã entraram em `kubejs/data/society/tags/item/sheep_products.json` (pelúcias, toalhas, enfeites e fantasias de lã), então também viram presente que a Veronica gosta; o `emptyContainerLoot.js` reconhece os ids em espanhol dos containers novos (`refrigerador`, `lavabo` e `fre_` como pia, `ala_` na cozinha, `caj_` como gaveta) e os três testes novos passam no `run_loot_fill.sh`. Conferidas as configs de compat (`everycomp-entries.toml`, `recipe-category-sort-order.ini`, `sophisticatedcore-common.toml` e `soundBlacklist`/`soundTickBlacklist` do Sound Physics Perfected): nenhuma entrada nova necessária; todas as receitas novas são tipos vanilla.
- **Loja**: 79 itens novos entraram em `tools/pack_tools/home_goods.json`, em grupos já existentes do Carpinteiro (casa básica, vitrines de estação e grupos do dia; `pool` da vitrine de inverno foi de 30 para 36), sem `global.trades` nem venda na Caixa de Envio, seguindo a decoração de 2026-12-23. `home_catalog.py --write` regravou `carpenter.json` com 472 trocas e 1832 KB de NBT (limite 1843 KB); `check_shops.py` passou a ler também receitas, loot e tags em `kubejs/data` como prova forte (ids só presumidos caíram de 263 para 148 com os blocos convertidos do Electronics) e fecha em 45 lojas, 5.318 trocas, 0 erros; `mercantil_discounts.py --check` sem diferença.
- **Menu e textos**: 10 linhas novas em Novidades nos dois idiomas do FancyMenu, parágrafos do `README.md`, `READ_FIRST.txt` e `READ_FIRST_PT-BR.txt`, dica `home_decor_blend` em `en_us` e `pt_br`.
- **Verificação**: `unzip -t` e metadata dos 10 jars, `ranges.py`/`mixscan.py` sem problema, paridade das chaves de idioma, validação de todos os JSON novos e convertidos, `home_catalog.py` sem problema, `check_shops.py` (0 erros), `mercantil_discounts.py --check`, `tools/pack_tools/js_harness/run_loot_fill.sh` (0 falhas). Não visto no jogo; o log atual (`latest.log`) é anterior aos jars. Olhar no jogo: os 10 mods no Mod List, nomes em português, receitas e loot do Electronics e do BATH (cuba, receita de banheiro acessível), trocas do Carpinteiro (tamanho do pacote da loja), geração de pedrinhas, gravetos e gêiseres do This Rocks! e os containers novos ganhando loot nas cidades.
- **Reverter**: pelo git (apagar os arquivos novos em `kubejs/assets`, `kubejs/data` e `tips/home_decor_blend.json`, e reverter `home_goods.json`, `carpenter.json`, `check_shops.py`, `emptyContainerLoot.js`, `lootFillTests.js`, `sheep_products.json`, textos e docs); os jars em `mods/` são do dono.

#### 2026-12-30: só a primeira interação do dia é carinho (relato do dono)

- **Causa**: o carinho do dia já valia uma vez só, mas o clique seguinte parecia outro: a convivência (`petBond.js`) contava o clique e dava coração, 3 de afeição e 3 de XP, e o painel de corações vinha com o balanço da mão.
- **Decisão**: clique direito não conta mais como convivência (as ordens da roda seguem contando) e, depois do carinho do dia, a mão vazia só mostra os corações. Vale para todo animal. Dica `pet_company` e missão "Companheiros" corrigidas.
- **Verificação**: `run_pet_bond.sh` e `run_pet_adopt.sh`; o balanço da mão só foi conferido por leitura. Não visto no jogo.
- **Reverter**: `petFirstInteraction.js`, `petBond.js` e `player.swing()` em `zz_port_globals_misc.js`.

#### 2026-12-30: todas as contraptions do Sable no mapa grande

- **Pedido**: "Quero poder ver as contraption do sable pelo mapa (mapa, não minimapa)".
- **Causa**: o Create Aeronautics: FTB Chunks já desenha o ícone de navio, mas o servidor (`ShipMapSyncManager.collectShips`) descarta toda contraption sem Contraption Claim Block a bordo.
- **Decisão**: o `pipinha_skybound` (pacote `shipmap`) soma as sem bloco de claim à lista de cada jogador. Elas não têm dono, então todos veem, e a dica do ícone sai sem a linha "Dono". As com claim seguem visíveis só para a equipe. No minimapa nenhuma aparece, nem as com claim, que antes apareciam. Mesmo ícone do mod; o desenho no formato real ficou de fora.
- **Verificação**: jar compilado, `unzip -t`, `ranges.py`/`mixscan.py`, alvos dos mixins e fórmulas de direção e velocidade conferidos no bytecode do mod 1.2.1. Não visto no jogo; o log `[shipMap]` diz quantas foram para o mapa.
- **Reverter**: apagar o pacote `shipmap`, o `pipinha_skybound.shipmap.mixins.json` e as entradas dele no `neoforge.mods.toml`, e recompilar.

#### 2026-12-30: espaço pessoal do jogador só a bordo de contraption do Sable (pedido do dono)

- **Pedido**: "Fora da contraption sable não deve haver o 'espaço pessoal' do jogador." Revoga, em terra, a regra de 2026-12-25 e a dos 5 blocos da Maria montada.
- **Decisão** (`pipinha_skybound`, `GiveWayGoal` e `RideGoal`): vale onde o NPC está. Em terra, ele não sai por causa de jogador parado, a Maria não desce do cavalo por isso e pode montar com jogador perto. A bordo, nada muda (2 blocos; 5 com a Maria montada). Sair de porta e portão continua em terra e a bordo, porque não depende do jogador.
- **Textos**: dicas `villager_space` e `villager_maria_horse` e changelog do menu corrigidos em `en_us` e `pt_br`.
- **Verificação**: jar compilado e conferido. Não visto no jogo.
- **Reverter**: tirar os testes de `ship`, `avoidedShip` e `this.ship()` ligados a jogador em `GiveWayGoal.java` e `RideGoal.java`, e recompilar.

#### 2026-12-30: linha de subprocesso só para item de duas etapas ou mais (pedido do dono)

- **Pedido**: a resina de carvalho mostrava "Subprocessos: 126 moedas (+6300%)", e ela é um processo só. Subprocesso quer dizer várias etapas, cada uma somando um pouco de valor.
- **Causa**: `globalProcessValue.js` comparava a saída de qualquer máquina com o ingrediente, e na torneira o ingrediente era o tronco (2 moedas), que nem é consumido.
- **Decisão**: a linha só aparece quando todo ingrediente com preço da receita já passou por um processo que agregou valor (`PROCESSED_INPUTS`). De 371 itens ficam 4: espresso, tecido manaweave, picles de cenoura dourada e sidra de maçã. O valor mostrado continua sendo o ganho da última máquina. Preços não mudam.
- **Alternativas**: dar a linha também aos envelhecidos dos barris, ou tirar só dos itens de árvore e tronco. O dono não respondeu à pergunta e valeu a opção recomendada.
- **Verificação**: scripts de startup executados fora do jogo. Não visto no jogo.
- **Reverter**: tirar `PROCESSED_INPUTS` e `singleStep` do script.

#### 2026-12-30: uma cara por ilha, sem platôs de grama repetidos (pedido do dono)

- **Pedido**: "parece que eu passo por uns 5 platôs diferentes com a mesma cara só que com o nome pouco diferente... eu queria ver uma ilha de cada cor, ou várias ilhas repletas de árvores/construções diferentes".
- **Causa**: as 7 famílias de clima eram por temperatura, duas delas amenas, e o TerraBlender troca o bioma do mesmo clima conforme o mod, então uma ilha amena virava plains + prairie + field + highland. No save (68 mil chunks), neve e gelo eram 29% da terra e o verde comum 13%. Nas massivas, o clima por ruído puxava para o meio-termo.
- **Decisão** (`gen_ilhas_flutuantes.py`, `ilhas_climas.json`): 312 climas em 13 famílias por aparência (neve, selva, gelo, pântano, conífera, areia, bosque, rocha vermelha, estranha, savana, outono, rocha, flores), 24 em cada. Em 18 a maioria dos biomas possíveis, somando todos os mods, tem a cara da família; os outros 6 trazem os que ficariam de fora (o gramado aberto entra na família do bosque). A grade é 13x13 (`x + 5z`), então uma ilha nunca repete a família das 8 vizinhas. As massivas e a inicial usam manchas da mesma grade, com a borda entortada (`PATCH`).
- **Save atual**: a forma das ilhas não muda, então o `Floating Islands` não precisa do formato antigo. Ilha já gerada fica como está; 9 das 46 estão pela metade e continuam com outro bioma, num corte reto.
- **Verificação**: `ilhas_check` (codecs reais) em 2 seeds de 12 km, antes e depois: mesma terra, custo por amostra de 74 para 81 us, vizinhas com a mesma cara de 5% e 7% para 0%, verde comum de 18% e 20% para 14% e 7%. O modelo dos mods cobre 236 biomas. Em troca, cada 12 km mostram menos nomes de bioma (de 159 e 179 para 126 e 135). Nada foi visto no jogo.
- **Reverter**: voltar pelo git o gerador, o JSON e a pasta `pipinha_ilhas`.

#### 2026-12-30: livro de missões reorganizado (pedido do dono)

- **Pedido**: "A Queda" no lugar de "Seu Barco Voador", o barco dentro de "Primeiros Passos", sem a missão que exige Redstone Link nem a "Mais Empuxo" do piloto automático, e Companheiros e Profissões nos Guias.
- **Decisão**: `airship.snbt` sai e as 9 caixas dele vão para `getting_started.snbt` com os mesmos ids, então missão feita continua feita. Elas são `optional`: não trancam os capítulos II a IV.II nem contam para terminar o I, como já era. Saem "Propulsores Laterais" (`1A536A624CDB9EF3`) e "Mais Empuxo" (`007C4A4A05C279ED`); as duas caixas que vinham depois de "Mais Empuxo" herdam a trava dela, e "Piloto Automático" passa a explicar as hélices laterais.
- **Verificação**: ids, dependências, textos e sobreposição de caixas conferidos por script. Não visto no jogo.
- **Reverter**: voltar pelo git `config/ftbquests/quests`, `airship_guide/`, `build_pet_guide.py`, `quest_voices/` e os textos do localizer.

#### 2026-12-30: buscas de item acham pelo nome em português e em inglês (pedido do dono)

- **Pedido**: com o jogo em português, procurar "Corda" ou "Rope" tem que dar o mesmo resultado.
- **Decisão**: no `pipinha_langfilter` (o mod de idioma que já existe, sem jar novo). Ao carregar o idioma, ele guarda os textos curtos cujo inglês é diferente (`EnglishNames`), e cada busca passa a comparar com "nome atual + nome em inglês". O que aparece na tela não muda. Com o jogo em inglês, nada é guardado.
- **Buscas cobertas**: EMI, JEI, inventário criativo e livro de receitas, baús (Quark), Sophisticated Storage e Backpacks, Refined Storage (grades e gerenciador de autocrafters), Tom's Storage, Stock Keeper do Create (e do Factory Logistics), Classic Pipes, Functional Storage, lojas (Society Trading e Farming for Blockheads), bancadas (Chipped, Rechiseled, Sawmill, Decocraft, Fantasy's Furniture, Tanuki Decor, livros de receita do Let's Do), Patchouli, FTB Library e Filter System, CreativeCore, Trofers e o destaque do More Overlays.
- **Limite**: vale para nome de item e de fluido. Busca por tooltip, tag e mod segue como era.
- **Custo**: cerca de 12 MB de heap e uma leitura a mais dos `en_us.json` a cada troca de idioma ou F3+T.
- **Mixins**: `pipinha_langfilter.search.mixins.json` é `required: false` e `defaultRequire: 0`: se um desses mods mudar por dentro, a busca dele volta a aceitar só o português, sem erro. Ao atualizar um deles, conferir o alvo.
- **Verificação**: os 34 alvos transformados pelo Mixin de verdade contra os jars do pack, todos com o gancho aplicado; 46.935 nomes de itens e blocos achados pelos dois idiomas com os textos reais. Não visto no jogo. O log diz `[enSearch] N English names ready`.
- **Reverter**: tirar o segundo bloco `[[mixins]]` do `neoforge.mods.toml` do mod e recompilar; apagar a dica `search_both_names`.

#### 2026-12-30: saco de dormir usado pela roda do Curios volta para o slot dele (pedido do dono)

- **Causa**: o Comforts gasta o item ao pôr o saco no chão, então o elo entre a hotbar e o slot do Curios (`HandLinks`) terminava como "item gasto". Ao acordar, o saco cai como item e era pego como um item comum da hotbar.
- **Decisão** (`pipinha_curiosfix`): o `HandLinks` guarda de qual slot do Curios e da hotbar o saco saiu (salvo com o jogador). Ao ser pego (`Inventory.add`), ele volta para o slot do Curios e para a hotbar, ligado como antes. Se o lugar na hotbar foi ocupado, volta só para o Curios; se o slot do Curios foi ocupado, é pego como item comum. Vale para toda a tag `comforts:sleeping_bags`, dormindo direto ou colocando com Shift.
- **Verificação**: jar compilado e alvo do mixin conferido no bytecode. Não visto no jogo; logs `[CuriosFix/Wheel] sleeping bag placed` e `sleeping bag back`.
- **Reverter**: pelo git e recompilar `pipinha_curiosfix`.

#### 2026-12-30: todo pet ataca sozinho, menos os de rancho (pedido do dono)
- **Pedido**: com exceção dos animais de rancho, todo animal domado tem ataque passivo. O shiba domado só atacava mandado.
- **Causa**: o `petAssistOwner.js` só mandava sozinho o pet com `OwnerHurtTargetGoal` ou `MeleeAttackGoal`. O shiba do Quark não tem nenhuma das duas, nem gato, ouriço, furão e a maioria dos bichos pequenos.
- **Decisão**: a regra se inverte: todo domado entra, e fica fora só a lista `RANCH_ANIMALS` (os bichos de fazenda da doma por carinho) e a família do cavalo, que não tem roda. Sem ataque próprio e filhotes usam o `PetStrike`, o mesmo da ordem da roda. Abelha entra, sem ferrão. Substitui o "Fora" da abelha de 2026-12-26.
- **Limites**: sem ordem, quem usa o `PetStrike` larga a briga a mais de 24 blocos do dono (senão ficaria para trás) e não começa briga carregando alguém. Creeper e ghast seguem só por ordem.
- **Verificação**: `run_pet_orders.sh` (Rhino do pack) e metas do shiba lidas no jar do Quark. Não visto no jogo.

#### 2026-12-30: todos os animais têm fome (pedido do dono)
- **Pedido**: todos os animais devem ter fome; só os de `#society:husbandry_animal` tinham.
- **Decisão**: a mesma regra para todo animal que recebe carinho (`global.isPettableAnimal`), domado ou selvagem: um dia sem comer avisa, dois dias é fome (nome vermelho, e o carinho tira 15 de afeição em vez de dar). Pet com fome não traz achados no carinho; alimentado, ainda traz no mesmo dia.
- **Como matar a fome**: qualquer item de `#society:animal_feed` na mão, uma vez por dia, ou o Comedouro, que agora atende qualquer animal no alcance (inclusive selvagens, peixes e morcegos, que gastam ração). A comida própria do animal (osso, peixe, trigo) não conta, como já era nos de fazenda.
- **Saves antigos**: o pet começa como alimentado ontem no primeiro contato (`petHunger` no `persistentData`), para não aparecer faminto de uma vez.
- **Não mudou**: o humor do pet segue fixo, e o Acariciador Automático (`auto_petter`) segue só para os de fazenda.
- **Verificação**: `run_pet_progress.sh` (só a parte dos achados). Não visto no jogo.
- **Reverter**: pelo git, em `zz_port_globals_misc.js`, `petTraits.js` e `feedingTrough.js`.

#### 2026-12-30: os primeiros corações dos animais rendem mais (pedido do dono)
- **Pedido**: antes de uns 4 corações o animal quase não dava nada, e dali em diante dava muito. O topo (vários itens, só qualidade boa) está certo e fica.
- **Causa**: o primeiro achado do carinho do dia pedia de 3 a 6 corações na maioria dos animais, e a qualidade só começava com 6 (`getHusbandryQuality`).
- **Decisão**: o primeiro achado que pedia 3 ou 4 corações sai com 1, e o que pedia 5 ou 6 sai com 2. Chance e quantidade iguais. A qualidade 1 começa com 3 corações, ainda limitada pelo humor.
- **Não mudou**: os achados das faixas seguintes, os prêmios raros (ovo de sniffer, Totem de Crescimento), ovos grandes (4), Tesoura Mágica, ovo natural, atributos e efeitos (5), e a qualidade de 6 corações para cima.
- **Verificação**: `run_pet_progress.sh` e comparação da tabela de achados e de qualidade antes e depois. Não visto no jogo.
- **Reverter**: `minHearts` em `husbandryDefinitions.js` e a linha `hearts >= 3` de `getHusbandryQuality`.

#### 2026-12-30: roupa no Curios dá os mesmos atributos do slot de armadura (pedido do dono)
- **Causa**: o Curios só lê o componente de atributos dele (`curios:attribute_modifiers`), nunca os atributos normais do item, então "+2 de armadura" não valia nada lá. O LSO soma a temperatura do item no Curios, mas não o forro costurado (`Coat`), e nomeia o modificador pelo item, então dois chapéus iguais contavam uma vez.
- **Decisão** (`pipinha_curiosfix`, `WornAttributes` e `WornTemperature`): no `CurioAttributeModifierEvent`, toda peça vestível soma o que daria no slot de armadura dela, com um id por slot do Curios. Soma com a armadura vestida. Substitui a regra antiga de que roupa no Curios não dava pontos de armadura.
- **Fora**: encantamentos que não são atributo (Proteção e afins) e poderes que o mod da peça procura só no slot de armadura (bota de neve do Windswept, chapéu do fazendeiro do Hearth and Harvest, bota fofa do Fauna and Orchestra e outros). Os bônus de conjunto do Let's Do já contam no Curios.
- **Verificação**: jar compilado e conferido; log `[CuriosFix/Worn]` no `latest.log` ao vestir ou tirar. Não visto no jogo.
- **Reverter**: tirar o registro de `WornAttributes` em `CuriosFix` e recompilar.

#### 2026-12-30: quanto mais alto, mais frio (pedido do dono)
- **Causa**: o LSO já esfriava com a altitude, mas pouco (-6 a cada 64 blocos acima de y 64). Num clima neutro (20) o frio (abaixo de 10) só chegava perto de y 171, acima do chão das ilhas (y 60 a 150). A conta usava a distância até y 64 sem sinal, então descer também esfriava.
- **Decisão**: `Altitude Modifier` vai a -9 no `legendarysurvivaloverhaul-common.toml` (frio por volta de y 135 no clima neutro) e o `AltitudeModifierMixin` (`pipinha_society`) só conta a altura acima de y 64. Abaixo disso a altitude não muda a temperatura, então o fundo das cavernas ficou menos frio. Nether e End seguem sem efeito de altitude.
- **Verificação**: conta lida no bytecode do LSO, jar compilado e alvo do mixin conferido. Não visto no jogo.
- **Reverter**: voltar o valor a -6, tirar `AltitudeModifierMixin` de `society.compat.mixins.json` e recompilar.

#### 2026-12-30: inverno que se sente, e forro nível II dispensa fonte de calor (pedido do dono)
- **Pedido**: na 1.20.1 o frio era absurdo e aqui o inverno passou sem ser notado. A partir da proteção térmica II o jogador não deve precisar de fonte de calor por perto.
- **Causa**: os valores do inverno eram os mesmos da 1.20.1 (-7/-12/-7), mas aqui a roupa do Curios soma com a armadura. Couro com forro I, lã e lanterna dão uns 17 graus, e o corpo só congela abaixo de 7,5.
- **Decisão**: inverno do LSO em -15/-26/-15 (`legendarysurvivaloverhaul-common.toml`). Em clima ameno, só com o kit inicial o dia limpo fica no limite e a noite e a neve pedem calor; com lã por cima, só a neve pede. Forro Térmico ou de Aquecimento II ou III nas quatro partes do corpo (armadura ou slot equivalente do Curios) soma +36 de resistência ao frio (`curiosHeldTemperature.js`, `COLD_WARD`), que cobre noite de neve em bioma nevado até perto de y 150. Vale o ano todo.
- **Não mudou**: valores dos forros e proteção contra o calor. O subsolo fica uns 2 a 3 graus mais frio o ano todo, porque o LSO usa lá a média das estações.
- **Verificação**: conta feita com as fórmulas lidas no bytecode do LSO; sintaxe do script e JSON conferidos. Log `[curiostemp] cold ward`. Não visto no jogo.
- **Reverter**: voltar os três valores do inverno e tirar `updateColdWard`.

#### 2026-12-30: a Tesoura Mágica funciona em todo animal domado (pedido do dono)
- **Pedido**: os animais de outros mods, domados, devem dar com a Tesoura Mágica os drops que dariam se fossem abatidos, como os vanilla.
- **Causa**: `husbandryTools.js` e o ramo dos pets de `handleHusbandryBase` só deixavam a tesoura chegar em `#society:husbandry_animal`.
- **Decisão**: todo pet domado (`global.isSocietyPet` e `global.isTamedAnimal`) segue as regras dos de fazenda: 5 corações, uma vez por dia, 7 de afeição, 15 XP, qualidade e talentos. O drop vem da tabela que o próprio animal usa ao morrer (`getLootTable()`), e o jogador conta como quem abateu, para sair também o que exige morte por jogador (náutilo). Selvagem fora da fazenda mantém o clique normal.
- **Sem drop**: quem não solta nada ao morrer (lobo, raposa, axolote, abelha, os do Fauna and Orchestra e boa parte dos do Critters and Companions) avisa que não tem nada para soltar, sem gastar afeição nem dar XP. Nenhum drop novo foi inventado. **Substituído em 2026-12-31**: todo animal dá algo.
- **Não mudou**: a Coletora Automática (`auto_grabber`) segue só para os de fazenda.
- **Verificação**: Rhino do pack com stubs e tabelas lidas nos jars. Não visto no jogo.
- **Reverter**: pelo git, em `husbandryTools.js`, `globalAnimalHandlers.js` e `zz_port_globals_misc.js`.

#### 2026-12-30: cosmético do loot sai uma vez só, e o conjunto começado vem primeiro (pedido do dono)

- **Pedido**: muito cosmético repetido. Peça achada ou que o jogador já tem nunca mais aparece; quem tem uma peça de um conjunto tem mais chance de achar as que faltam; o guia explica que cosmético é um só, para guardar ou vender.
- **Decisão**: `loot/uniqueCosmetics.js` guarda por jogador (`persistentData`, `pipinhaCosmeticsFound`) tudo o que ele achou, pegou, veste ou viu num baú aberto. O sorteio só usa o que falta, e metade dele (`setChance`) vai para os conjuntos começados. Peça repetida vinda da tabela de qualquer mod é trocada por uma nova. Com tudo achado, não sai cosmético. Cada cor é uma peça.
- **Vale para**: baús, escavações, pesca e caixas da pesca, arqueologia, cofres, presentes, drop de mob, saco de chapéu aberto e o cosmético das missões. A tabela `quest_cosmetic` virou uma recompensa `custom` que o script sorteia de `society:cosmetic/*`. Os talentos do Catador que dobram uma pilha do baú pulam roupa.
- **Fora**: loja, receita e presente fixo (pet, lago de peixes), que não são sorteio; equipamento de combate segue o `rareGearLoot.js`.
- **Conjuntos**: por nome (`_helmet`, `_chestplate`, `_leggings`, `_boots`) ou na lista `sets`. Roupa nova com outros nomes entra na lista.
- **Limite**: peça guardada antes desta regra só conta depois que o baú dela for aberto uma vez.
- **Verificação**: `tools/pack_tools/js_harness/run_unique_cosmetics.sh` (Rhino do pack). Não visto no jogo; log `[uniqueCosmetics]`.
- **Reverter**: pelo git, junto com `chestRulesLoot.js`, `catador.js`, `quest_cosmetic.snbt` e `quest_snacks.py`.

#### 2026-12-30: cavalgada inclinada e moradores que trabalham com o corpo todo (pedido do dono)
- **Pedido**: jogador cavalgando parecia parado, só com o balanço; inclinar um pouco e aproximar as mãos. Moradores com gestos mais reais, a Maria se abaixando para a galinha e se esticando para o cavalo. A Haruna está perfeita. Estudar emotes e Punchy e documentar como padrão.
- **Padrão**: `../animacoes-personagens.md`.
- **Cavalgada**: tronco inclinado pelo quadril (24 graus no galope, 15 no trote, 11 no balanço) e mãos juntas nas rédeas, em todas as montarias da regra. Antes o corpo inteiro girava 7 graus com as pernas. A pose parada não mudou.
- **Maria**: o carinho ganhou pose própria (`PET`), que substitui o "Sem pose: animal do pastor" de 2026-12-25. Ela segue o bicho que andou, ele espera quando ela chega a 3 blocos, e ela se aproxima até alcançar. Vira para o animal também com jogador perto, como já era com os blocos.
- **Outros ofícios**: bancada (`WORK`) e martelada (`STRIKE`) com tronco, quadril, pernas e cabeça. Todas as poses da Haruna ficaram como estavam.
- **Verificação**: jar compilado e poses desenhadas fora do jogo com o modelo do Minecraft (mão a menos de 1 pixel da altura do alvo, pés no chão). Não visto no jogo; log `[npcAnim] Maria: Station[motion=PET, ...]`.
- **Reverter**: pelo git, em `make_riding.py` (e rodar de novo) e no pacote `npc` do `pipinha_skybound` (e recompilar).

#### 2026-12-30: mais estruturas por ilha, conforme o tamanho (pedido do dono)
- **Pedido**: aumentar a geração de estruturas por ilha, com algumas ainda vazias e mais estruturas quanto maior a ilha, sem exagero.
- **Achado**: as casas, torres e ruínas do Moog's Voyager e as `society:*` (estábulo, ferraria, galinheiro) usam a `GenericJigsawStructure` do Moog's Structure Lib, que só aceita 3 blocos de desnível entre os centros de até 5x5 chunks. No relevo das ilhas isso passa em 0,0% dos chunks: nos 355 mil chunks do `Floating Islands` não nasceu nenhuma casa do Moog's nem estrutura `society:*`. Só vinham as miudezas sem a checagem (feno, poste, poço). O Structurify não alcança as estruturas do Moog's, que têm sorteio próprio.
- **Decisão**: `IslandStructureTerrainMixin` no `pipinha_cityspacing` (1.0.0, mesmo nome de jar): só no gerador `pipinha:ilhas_flutuantes`, raio de 1 chunk e até 10 blocos de desnível. O vazio reprova na checagem, então a borda fica livre e a ilha com mais interior ganha mais. Spacing, vilas e o mundo Padrão não mudaram.
- **Estimativa** (relevo real do save, fora do jogo): até 50 chunks, continua vazia; 401 a 1000 chunks, de 13 para ~16 estruturas de superfície; 1001 a 2500, de 29 para ~35; acima disso, de 62 para ~76.
- **Saves**: só chunks novos. Perto da borda do que já foi gerado pode nascer construção cortada.
- **Verificação**: jar compilado, alvos do mixin conferidos no bytecode. Não visto no jogo; o log deve ter `[islandstructures] terrain check relaxed`.
- **Ajustar ou reverter**: `PIPINHA_HEIGHT_RANGE` no mixin (maior, mais estruturas) e `build.sh`; para reverter, tirar o `pipinha_cityspacing.structures.mixins.json` do `neoforge.mods.toml` e recompilar.

#### 2026-12-30: buff da roupa segue o ofício dela (pedido do dono)
- **Pedido**: os buffs das roupas devem vir do contexto do modpack, por exemplo do que o Rancheiro faz.
- **Decisão**: `professions/workClothes.js` soma chance aos perks de `SPECIALTY_PERKS` conforme as peças vestidas (armadura e Curios, sem Cosmetic Armor). Vale para todos e dobra para quem segue a profissão, porque efeito de profissão nunca tranca conteúdo.
- **Ofícios**: Fazendeiro (colheita e semente), Rancheiro (produto animal e gêmeos), Pescador (peixe), Dono de Vinícola (bebida e qualidade), Cozinheiro (prato), Ferreiro (minério), Catador (achado de baú).
- **Saíram**: Graça do Golfinho do conjunto de fazendeiro do Kaleidoscope (tag `farmer_armor`) e resistência a empurrão do conjunto de pele do Meadow (`furSetKnockbackResistance = 0`).
- **Ficaram**: bônus dos mods que já combinam (chef, vinicultor, Brewfest, jardineira, chapéu de fazendeiro, praia) e o clima do LSO.
- **Limite**: o Ferreiro só tem peças de cabeça; o pack não tem avental ou bota de ferreiro.
- **Verificação**: Rhino do pack com stubs. Não visto no jogo.
- **Reverter**: apagar os três `workClothes.js` e desfazer `professionLoot.js` e `meadow-common.toml` pelo git.

#### 2026-12-30: jogador pendurado em gancho segura a corrente, com a segunda mão travada (pedido do dono)
- **Pedido**: animação de quem está pendurado em gancho, e ao se mover para frente ou para trás; hoje parece queda. Uma mão agarra a corrente e a mão principal da configuração fica livre; o slot da segunda mão desabilitado.
- **Animação** (`pipinha_skybound`, `HangPose` e `HangAnimator`): pendurado, avançando (puxada com o corpo), recuando (solta corrente) e recolhido rápido. Vale para todo jogador à vista. A corrente agora termina na mão, e não na cintura. Em primeira pessoa ela continua na cintura e o braço não aparece.
- **Segunda mão** (`Hanging`): enquanto um gancho puxa, o item dela não é usado (inclui escudo e totem), não troca pela tecla e não sai nem entra no slot em nenhuma tela. O item fica no lugar, some da mão e escurece na barra. Efeito que outro mod dá só por o item estar ali (ex.: luz dinâmica) continua.
- **Conserto junto**: `PlayerHookHandlerMixin` não aplicava desde 2026-12-28, então o W/S nos ganchos e o acompanhamento de barco voador não funcionavam; ver `erros-comuns.md`.
- **Textos**: dica `hook_hand` e changelog nos dois idiomas.
- **Verificação**: jar compilado, mixins do pacote `hook` aplicados às classes reais fora do jogo, poses desenhadas com o modelo do Minecraft. Não visto no jogo; log `[hookPose]`.
- **Reverter**: tirar os mixins `Hanging*` e o `HookChainMixin` do `pipinha_skybound.hook.mixins.json` e o registro de `Hanging` e `HangingClient` no `PipinhaSkybound`, e recompilar.

#### 2026-12-30: nome dos biomas no mapa, antes de gerar o terreno (pedido do dono)

- **Pedido**: ver no mapa um texto flutuante com o bioma de cada parte da região, mesmo não gerada (ex.: a ilha amarelada vista de longe é deserto, praia ou terracota?).
- **Decisão**: o `pipinha_skybound` (pacote `biomemap`) faz o mapa aberto pedir ao servidor os quadrados que mostra. O servidor pergunta o bioma de superfície à fonte de biomas do mundo (Terralith e regiões do TerraBlender incluídas), sem carregar nem gerar chunk, numa thread própria de prioridade baixa. Vale em toda dimensão e em todo zoom; no minimapa não aparece.
- **Vazio**: nas Ilhas Flutuantes só conta como terra onde a continentalidade em Y 0 é 0.45 ou mais (`SHORE` em `BiomeForecast`), o meio do `CONT_PTS` do `gen_ilhas_flutuantes.py`: mudar os dois juntos.
- **Já explorado**: o bioma gravado no mapa do FTB Chunks vence a previsão, porque ilha gerada antes da troca de climas de 2026-12-30 guarda o bioma antigo. Ilha que só aparece pelo Distant Horizons com LOD antigo pode ter outra cara no horizonte: o nome é o do que vai ser gerado.
- **Texto**: um nome por mancha, na parte mais larga dela, as maiores primeiro e sem sobrepor. Mancha pequena demais para o zoom só ganha nome ao aproximar. Fica por baixo de waypoints e ícones.
- **Verificação**: jar compilado, `unzip -t`, `ranges.py`, `mixscan.py`, alvo do mixin conferido no bytecode; previsão e posição dos nomes rodadas fora do jogo com o gerador real das ilhas e os biomas do Minecraft puro (10 a 35 ms por quadrado de 32x32 pontos). Os 300 biomas do pack têm nome em português. Não visto no jogo; log `[biomeMap]`.
- **Reverter**: apagar o pacote `biomemap`, o `pipinha_skybound.biomemap.mixins.json` e a entrada dele no `neoforge.mods.toml`, e recompilar.

#### 2026-12-30: corda, gancho e ParCool não se misturam (pedido do dono)

- **Pedido**: sem ParCool enquanto escala corda ou está no gancho; teleportar ou passar para uma corda solta o gancho, e vice-versa.
- **ParCool** (`pipinha_skybound`, `Grip.NoParkour`): `TryToStart` e `TryToContinue` são cancelados com o jogador numa corda ou com gancho puxando, então ação em andamento também termina.
- **Corda e gancho** (`RopeGrip`, no cliente): agarrar corda recolhe todos os ganchos, inclusive os no ar; gancho que prende solta a corda (disparo que erra não solta). Vale para as cordas do Climbable Ropes (corda pendurada e corda do êmbolo) e para a tirolesa delas e do Simulated.
- **Teleporte** (`PlayerTeleportMixin`, `RopeReleasePayload`): comando, waystone, pérola e portal soltam os dois. Os ganchos são apagados em vez de recolhidos, porque recolher faria o gancho cruzar o mundo atrás do jogador. Correção de posição do servidor não conta como teleporte.
- **Textos**: dica `hook_rope` e changelog nos dois idiomas.
- **Verificação**: jar compilado e os três mixins novos aplicados às classes reais fora do jogo. Não visto no jogo; log `[grip]`.
- **Reverter**: tirar `PlayerTeleportMixin`, `RopeRideMixin` e `RopeRideDispatcherInvoker` do `pipinha_skybound.hook.mixins.json` e os registros de `Grip`, `RopeReleasePayload` e `RopeGrip` no `PipinhaSkybound`, e recompilar.

#### 2026-12-30: um caminho por profissão nos capítulos numerados (pedido do dono)

- **Pedido**: os capítulos com número romano pediam o conteúdo inteiro do pack. Cada profissão passa a ter a própria árvore, quem joga avança só com ela, mas sem poder pular conteúdo. O genérico, como o Create, fica fora da regra.
- **Como**: II, III e IV têm um tronco comum e 7 ramos. O ramo começa numa missão invisível que fecha com o estágio `profession_<id>`, então só aparece para quem assinou aquele contrato. A última missão de cada capítulo exige o tronco inteiro e um ramo inteiro.
- **Ordem**: o III abre com o II fechado, e o IV com o III. Antes os três abriam juntos depois do I. IV.I (Create) e IV.II (Botania) seguem abrindo depois do I e da profissão, e não são exigidos. O I é anterior à escolha da profissão e continua comum.
- **Missões novas**: vários ofícios quase não tinham missão nesses capítulos. Os ramos foram completados com itens que já existem no pack.
- **Maestrias**: ficaram opcionais. Elas pedem nível 12 em todas as árvores, o que impediria avançar com uma profissão só.
- **Mais de uma profissão**: os dois caminhos aparecem, e um completo já basta. O Cristal do Arrependimento esconde o caminho antigo.
- **Limite conhecido**: o capítulo não recebe o visto de completo do FTB Quests, porque os ramos das outras profissões continuam existindo, escondidos. Quem marca o fim é a missão "Fim do Capítulo". Marcar os ramos como opcionais daria o visto, mas mostraria "Opcional" em missão exigida.
- **Saves**: ids mantidos, então missão feita continua feita. Quem já estava no III ou no IV precisa fechar o anterior para continuar.
- **Verificação**: bytecode do FTB Quests e simulação das 7 profissões (`check_profession_paths.py`). Não visto no jogo.
- **Reverter**: voltar pelo git os três capítulos, `lang/en_us.snbt`, os textos do localizer e `professionCrystals.js`.

#### 2026-12-30: a primeira conversa do dia já pergunta qual loja abrir (pedido do dono)

- **Relato**: como Rancheiro, a Maria não ofereceu os Insumos do Rancho; a loja comum dela abriu direto. O pedido original era como o Ace, com as opções na conversa.
- **Causa**: em 2026-12-27 o menu ficou só para a segunda conversa do dia. A primeira terminava em `openshop @p <npc>`. Valia para Maria, Haruna, Carlos e Aiden. No Ace, só as falas de Dono de Vinícola traziam os insumos, e as outras não.
- **Decisão**: quem segue a profissão do par recebe, na própria fala do dia, as opções do menu `<npc>_profession_shop_*`. O `npcInteraction.js` (`showSuppliesTalk`) troca o final da fala na hora de enviar ao jogador; nenhum arquivo de diálogo mudou. Quem não segue a profissão continua como antes. Se a montagem falhar, a fala comum aparece e o erro vai para o log.
- **Fora**: apresentação, resposta a presente e entrega de encomenda continuam terminando sem loja, como para todos os moradores.
- **Textos**: a dica `phone_contacts` e as missões de contrato de Fazendeiro, Rancheiro, Pescador, Ferreiro e Catador mandavam falar de novo depois da conversa do dia; corrigidas em inglês e português.
- **Verificação**: `run_supplies_talk.sh` passa todas as falas do dia dos 5 moradores pelo código real e relê o resultado com as classes do SVDialog. Não visto no jogo.
- **Reverter**: tirar o bloco `SUPPLIES TALK` e o uso dele em `npcInteraction.js`, e voltar os textos das missões.

#### 2026-12-30: bloco e caixa valem os 9 itens de dentro (pedido do dono)

- **Relato**: alguns blocos pagam bem menos que os 9 itens somados.
- **Causa**: cinco valores cadastrados errados em `globalRegistry.js`, e caixas que perdiam no arredondamento do corte de colheita (o item e a caixa são arredondados em separado; o saco de cereja vinha de um valor já pela metade).
- **Decisão**: caixa de fruta de mana 1024 para 2304, bloco de bambu 9 para 45, bambu reforçado 81 para 405, bloco de mel 24 para 32 (4 garrafas), bloco de pérola 512 para 576, saco de cereja 36 para 72. Outras 26 caixas subiram 3 moedas (passo 2c de `globalPriceBalance.js`, que só aumenta).
- **Metais**: já estavam certos (ferro 11, bloco 99). Um lingote artificial na receita marca o bloco inteiro, que vende por 30% a menos.
- **Fora**: bloco de bengala doce (50) e saco de café do Youkai (90) aceitam o item barato do outro mod; subir pela versão de 30 daria lucro. Compactados que pagam mais que o conteúdo e os que não têm preço seguem como estavam.
- **Textos**: dica `metal_blocks` em inglês e português.
- **Verificação**: receitas dos jars contra `sell_values.js`, e `check_shops.py` sem erro. Não visto no jogo.
- **Reverter**: voltar os cinco valores e tirar o passo 2c.

#### 2026-12-30: fome e sede no ritmo de no máximo 3 refeições por dia (pedido do dono)

- **Relato**: comia umas 25 vezes por dia de jogo; o certo é no máximo 3, com o pack travado no difícil.
- **Causa**: o dia do pack dura uns 36 minutos reais (vanilla: 20), o LSO soma gasto próprio ao do vanilla e cobra 6 de exaustão por ponto de vida curado. Só correr dava cerca de 0,76 de exaustão por segundo, 1 ponto de fome a cada 5 segundos.
- **Fome**: fator único de 0,15 em `FoodData.addExhaustion` (`pipinha_eating`, `FoodDataMixin`). Vale para tudo: correr, pular, quebrar, atacar, cura, frio, ultimine e efeito Fome. Valor negativo (efeito que devolve fome) não muda.
- **Sede** (config do LSO): base 0,03 para 0,01; correndo 0,1 para 0,03; pulo 0,15 para 0,02; bloco 0,07 para 0,01; ataque 0,3 para 0,05; calor 0,2 para 0,05. O efeito Sede da água suja não mudou.
- **Estimativa** (dia sem dormir, 40% correndo, 40% andando, 300 pulos, 500 blocos, 60 ataques, 15 de vida curada, frio o dia todo): fome de cerca de 220 para 33 pontos; sede de cerca de 80 para 21 pontos, ou 31 com calor o dia todo. Água purificada devolve 10 por garrafa.
- **Não mudou**: valor das comidas e bebidas, dano por fome e desidratação, dificuldade.
- **Verificação**: bytecode do LSO e do vanilla, jar compilado e conta acima. Não visto no jogo.
- **Reverter**: tirar `food.FoodDataMixin` do `pipinha_eating.mixins.json`, recompilar, e voltar os seis valores do LSO.

#### 2026-12-30: cantil e outros itens de nível saem da bancada (pedido do dono)

- **Pedido**: o Cantil Grande pedia irídio na bancada; o certo é a smithing table com o template de irídio. Há mais itens fora do padrão.
- **Causa**: as receitas de fábrica do Legendary Survival Overhaul, FTB Stuff, Supplementaries e a varinha de netherite não tinham sido convertidas.
- **Decisão**: 16 receitas novas em `addToolRecipes.js`, sempre template do nível + item anterior + 1 barra (ou diamante): Cantil Grande, casacos de resfriamento e aquecimento 2 e 3, geradores de pedregulho e basalto (ferro a netherite), porta e alçapão de irídio, varinha de netherite. As de bancada, inclusive as que faziam o gerador do zero, saem por id em `removeRecipes.js`.
- **Varinha infinita**: passa a vir da varinha de netherite, não da de diamante, porque as duas pediriam os mesmos três itens. Custa um template e uma barra a mais.
- **Custo**: o cantil pedia 1 fragmento e couro; agora pede o Cantil, 1 barra e 1 template. A porta e o alçapão também passam a gastar um template cada.
- **Fora**: casaco térmico (junta dois casacos), martelo automático (já pede o martelo do nível), irrigadores e estações de cerveja (receitas do pack com vários insumos), melhorias de pilha do Sophisticated e itens da Botania.
- **Dica**: `gear_smithing`.
- **Verificação**: scripts rodados no Node com evento simulado (sem combinação repetida) e ids conferidos nos jars. Não visto no jogo.
- **Reverter**: tirar as receitas dos dois scripts e a dica.

#### 2026-12-30: grupo quebrado com o Ultimine volta inteiro do vazio (pedido do dono)

- **Pedido**: umas 20 madeiras cortadas juntas pelo Ultimine caíam no vazio e se perdiam; devem voltar como os outros itens.
- **Causa**: o FTB Ultimine recolhe os drops do grupo e solta tudo como itens novos no primeiro bloco. O `VoidItems` só lembrava o último bloco quebrado no tick, a mais de 3 blocos dali, e os itens novos ficavam sem a marca de jogador.
- **Decisão** (`pipinha_skybound`, `VoidItems`): guarda todos os blocos que os jogadores quebraram ou usaram no tick (`HAND_SPOTS`). Vale para qualquer bloco do grupo, não só madeira; a madeira continua indo para quem cortou.
- **Limite**: item sem marca (muda de folha que se decompõe) que se junta no chão ou no ar com um igual de jogador pode ficar com a pilha, e ela não volta.
- **Textos**: nenhum mudou; missão, dica `void_items` e changelog já diziam que o que você quebra volta.
- **Verificação**: bytecode do FTB Ultimine 2101.1.15; jar compilado, só `VoidItems` mudou. Não visto no jogo; o log `[voiditem] first item from a group` mostra o caminho.
- **Reverter**: pelo git e recompilar.

#### 2026-12-30: estamina extra só no primeiro raio da barra (pedido do dono)

- **Pedido**: as skills de estamina devem aparecer só como o primeiro raio demorando mais para ser gasto, sem a barra tomar espaço da GUI.
- **Situação**: o ParCool já desenha sempre 10 raios; o bônus fazia todos renderem mais por igual.
- **Decisão** (`pipinha_skybound`, `StaminaBarMixin` e `StaminaBarScale`): o raio da esquerda, o primeiro a ser gasto, guarda o bônus inteiro; os outros 9 valem sempre 200, um décimo da base. Muda só o desenho: total, gasto e recuperação são os mesmos. Vale também para os Stamina Vessels, que usam o mesmo atributo.
- **Textos**: dica `shared_stamina`, skill de Criação, missão do Parkour e changelog diziam que a barra ficava maior.
- **Verificação**: jar compilado e conta conferida fora do jogo. Não visto no jogo.
- **Reverter**: tirar `StaminaBarMixin` do `pipinha_skybound.parcool.mixins.json` e recompilar.

#### 2026-12-30: fumaça de fogueira no Laço Celeste (pedido do dono)

- **Pedido**: a tela de quem cai é invadida e preenchida por fumaça de fogueira; em terceira pessoa, e para quem olha outro jogador, o personagem é consumido por ela.
- **Decisão** (`pipinha_skybound`, pacote `skyloop.client`): só no cliente, sem pacote de rede. `SkyLoopSmoke` calcula a fumaça de cada jogador pela altura e pela velocidade; `ScreenSmoke` preenche a tela das bordas para o centro, embaixo do HUD; `BodySmoke` sobe pelo corpo, dos pés à cabeça, e não aparece na primeira pessoa do próprio jogador. Texturas `big_smoke_*`, as da fogueira do jogo.
- **Tempo**: nas ilhas começa no Y 40, em queda livre sem nada embaixo, para ser vista antes do mar de fumaça cobrir quem cai; fica completa em `min_y - 56` (cerca de 3 s) e se abre em 2 s depois do teleporte. O corpo some antes da tela. Planando, só começa abaixo do mundo.
- **Ligação**: `RESCUE_DEPTH` repete o `VOID_FALL_DEPTH` do `voidFall.js`. Mudou um, muda o outro e recompila.
- **Particle Core**: ele faz o tick das partículas em outra thread, então a posição da fumaça do corpo sai na hora do desenho.
- **Verificação**: jar compilado, só o pacote novo entrou; queda simulada e prévias da tela e do corpo feitas fora do jogo, com as texturas reais. Não visto no jogo; o log `[skyloop]` mostra quanto de fumaça havia em cada resgate.
- **Reverter**: apagar o pacote `skyloop`, a dica e a linha do changelog, e recompilar.

#### 2026-12-30: corda nova nasce com a tensão das que já estão na âncora

- **Decisão** (`pipinha_skybound`, `RopeHelper.stretch` e `createRope` do `RopeStrandHolderBehaviorMixin`): o esticamento é o comprimento atual dividido pelo natural. A corda nova usa o da mais esticada entre todas as das duas pontas, encurtando o comprimento natural sobre a mesma distância. Sem outra corda, ou com todas frouxas, nada muda.
- **Textos**: dica `rope_tension` e linha do changelog.
- **Verificação**: lida no código. Não visto no jogo.
- **Reverter**: em `createRope`, usar `distance` no lugar de `restLength`, e recompilar.

#### 2026-12-30: roda do Curios marca a hotbar e troca o item que estiver no slot

- **Marca** (`pipinha_curiosfix`, `HotbarMarks`): o slot ligado à roda usa a arte e a posição da marca que o Create dá aos itens da toolbox, sempre acesa, porque o slot do Curios nunca fica fora de alcance. A camada `pipinha_curiosfix:hotbar_marks` está no `additionalLayerIds` do `autohidehud-client.toml`, para sumir com a hotbar.
- **Troca** (`HandLinks.take`): o slot selecionado não precisa mais estar vazio. Item comum que estava nele vai para o primeiro espaço livre, hotbar antes do resto; sem espaço, nada é trocado e a tela avisa. Item da roda que estava nele volta a ficar só no Curios, como já era.
- **Textos**: dica `curio_wheel`.
- **Verificação**: lida no código. Não visto no jogo; log `[CuriosFix/Wheel] moved`.
- **Reverter**: tirar o registro de `HotbarMarks` e a camada do toml; a troca, pelo git em `HandLinks`; recompilar.

#### 2026-12-30: agachar a bordo de contraption em movimento

- **Causa**: o Sable testa se a pose cabe com o convés onde ele estava no começo do tick, mas o jogador já andou junto. O convés conta como obstáculo, nenhuma pose cabe e o jogo mantém a antiga: a câmera não desce.
- **Decisão** (`pipinha_skybound`, `PoseRoom` e `PlayerPoseMixin`): só quando o Sable recusa a pose, uma segunda conta usa a posição certa do convés e ignora os 0,0625 bloco junto dos pés. Teto baixo continua impedindo.
- **Textos**: nenhum, é correção de defeito.
- **Verificação**: lida no código. Não visto no jogo; log `[PoseRoom]`.
- **Reverter**: tirar `PlayerPoseMixin` do `pipinha_skybound.aboard.mixins.json` e recompilar.

#### 2026-12-30: gancho não é recolhido com o paraglider aberto

- **Causa**: a tecla de pulo mantém o paraglider aberto e também solta os ganchos, e segurada ela repete o clique.
- **Decisão** (`pipinha_skybound`, `GlideHooks`): planando, as teclas de soltar todos e de recolher o gancho são ignoradas; lançar continua valendo. Tecla que vinha segurada só volta a contar depois de solta, mesmo que o voo já tenha acabado.
- **Textos**: dica `glide_hook`.
- **Verificação**: lida no código. Não visto no jogo; log `[glideHooks]`.
- **Reverter**: tirar o registro de `GlideHooks` no `PipinhaSkybound` e recompilar.

#### 2026-12-30: bolas de slime nos baús de loot

- **Decisão** (`chestRulesLoot.js`, `slimeChance` 0,25 e `slimeBalls` 1 a 2): vale para todo baú de loot, cidades incluídas. Baú que já sorteou bola de slime não ganha outra.
- **Textos**: dica `loot_slime`.
- **Verificação**: lida no código. Não visto no jogo.
- **Reverter**: `slimeChance` em 0.

#### 2026-12-30: slab de terreno dropa a própria slab

- **Causa**: no Terrain Slabs, a slab gerada pelo mundo só dropava a si mesma com Toque Suave.
- **Decisão** (`kubejs/data/terrain_slabs/loot_table/blocks/`): as 50 loot tables do mod são trocadas por uma sem condição, com 2 itens na slab dupla. As de pedra (`terrain_*_slab`, como andesito e arenito) dão a slab vanilla correspondente quando ela existe.
- **Textos**: dica `terrain_slabs`.
- **Verificação**: os 50 arquivos batem com os do jar 3.1.2. Não visto no jogo. Ao atualizar o mod, conferir se entrou slab nova.
- **Reverter**: apagar a pasta.

#### 2026-12-30: animais grandes sobem escadas

- **Causa**: o vanilla pede a área inteira do corpo livre na altura do nó. Quem tem mais de 1 bloco de largura nunca achava caminho em escada que sobe para leste ou para o sul.
- **Decisão** (`pipinha_deerfix`, `StairRide`, `StairCells` e `WalkNodeEvaluatorMixin`): o nó também vale quando a frente do corpo já está sobre os próximos degraus. É para todo mob que anda, não só para pet; os estreitos já subiam. Muda só o caminho, e o corpo ainda precisa caber.
- **Textos**: dica `animal_stairs`.
- **Verificação**: lida no código. Não visto no jogo; log `[StairRide]`, uma vez por espécie.
- **Reverter**: tirar `WalkNodeEvaluatorMixin` do `pipinha_deerfix.mixins.json` e recompilar.

#### 2026-12-30: missão "Construção de barcos" sai, "Içar velas" fica

- **Decisão**: "Construção de barcos" (`3BC6467B02D74FAC`, capítulo Transporte), que pedia um Pequeno Barco e falava dos biomas de oceano, foi removida com os textos; nenhuma missão dependia dela. "Içar velas" (`4513A91DA55E8069`, Capítulo II) continua, e a fala da Haruna diz que quase não há oceano entre as ilhas e que o barco é para os lagos maiores. O mod Small Ships não muda.
- **Verificação**: id ausente de capítulos, textos e fontes. Não visto no jogo.
- **Reverter**: voltar a missão no `transportation.snbt` e os textos pelo git.

#### 2026-12-31: controle da terceira pessoa (Shoulder Surfing 5.3.1)

- **Pedido**: em terceira pessoa ficava ruim de controlar, a ponto de atrapalhar o teste das animações.
- **Causa**: a câmera é solta do corpo (`decoupled_camera`), e vários mods usam a direção do corpo como se fosse a da mira. A compat do Sable com o Shoulder Surfing mira classes que a 5.3 renomeou.
- **Decisão**: a câmera continua solta, para dar para ver o personagem de frente, e cada caso é acertado (`pipinha_freelook`, pacotes `shoulder`, `mixin/ss`, `mixin/rehooked` e `mixin/parcool`):
  - A pé e planando: `turning_speed_multiplier` de 0,25 para 0,6. O corpo vira em cerca de 3 ticks.
  - ParCool: a escolha da tecla de lado usava o seno de um ângulo em graus.
  - Gancho: disparar, soltar (Shift+C) e andar na corda com W/S viram o corpo para a mira antes.
  - Montado: cavalo e parecidos seguem iguais. Porco, strider, ghast feliz, náutilos e canhão do Small Ships, guiados pelo olhar, prendem o corpo à câmera.
  - Barco, carro, trem e assento: WASD não gira mais o corpo, e a câmera recebe o giro que o veículo dá ao jogador.
  - Naves do Sable: a câmera gira com o convés, para no casco e converte a direção ao sentar e levantar; a mira não alcança entidade atrás do casco.
- **Sable x Create**: em trem e contraption do Create a câmera gira junto com quem está sentado. De pé, o Create não gira o jogador nem em primeira pessoa, e desde 2026-12-31 a câmera para nos blocos dela (ver "tudo que valia só para contraption do Sable").
- **Textos**: dica `third_person` e linha do menu inicial.
- **Verificação**: compilado; pontos de injeção conferidos no bytecode dos jars instalados. Não visto no jogo; log `[shoulder]` a cada troca de veículo. Exige reiniciar o jogo.
- **Reverter**: pelo git, recompilar `pipinha_freelook` e voltar `turning_speed_multiplier` a 0,25.

#### 2026-12-31: ganchos do ReHooked prendem em contraption do Create (pedido do dono)
- **Pedido**: o gancho não funcionava nas contraptions do Create; o que vale para as do Sable vale sempre para as do Create.
- **Causa**: os blocos da contraption do Create ficam dentro de uma entidade, e o raio do ReHooked só procura bloco no mundo.
- **Decisão** (`pipinha_skybound`, pacote `hook`: `CreateHit`, `CreateHooks`, `CreateRide`, `client/HookDraw`): o raio também procura nas contraptions carregadas e fica com o ponto mais próximo. O gancho guarda o id da entidade e o bloco local, e segue a posição e a rotação dela. Vale para qualquer `AbstractContraptionEntity`: trem, elevador, pistão, rolamento, carrinho, e também a montada em cima de uma nave do Sable.
- **Jogador**: com todos os ganchos na mesma contraption, ele anda o que ela andou no tick, antes do puxão. Encostado nela, o Create já o leva para os lados, e o mod só cuida da altura. Ao pular para soltar, leva o embalo.
- **Montar e desmontar**: pistão, elevador e rolamento só são contraption enquanto montados. O gancho preso no bloco passa para a contraption quando ela monta e volta para o bloco quando ela desmonta.
- **Limite**: igual ao do Sable. Com ganchos em contraptions diferentes (dois vagões contam como duas), o jogador é puxado para o meio, sem ser carregado. Se a contraption descarrega ou atravessa portal, o gancho solta.
- **Verificação**: build; os mixins aplicados às 5 classes do ReHooked com o Mixin 0.8.7 e verificador de bytecode; conta de carregar com as classes do Create, 400 ticks andando e girando, 0,03 bloco de desvio. Não visto no jogo; log `[createHook]` em cada etapa.
- **Reverter**: no `VectorHelperMixin`, tirar a chamada de `CreateHooks.nearest` (devolver só `ShipHooks.toWorld(entity.level(), hit)`) e recompilar; o gancho volta a atravessar as contraptions do Create.

#### 2026-12-31: tudo que valia só para contraption do Sable vale para as do Create (pedido do dono)
- **Pedido**: o que se aplica às contraptions do Sable se aplica sempre às do Create.
- **Base** (`pipinha_skybound`, pacote `hull`): `Hull` é o corpo que se move, `SableHull` ou `CreateHull`. Os blocos do Create ficam dentro de uma entidade, então cada contraption ganha um lugar só dela depois da borda do mundo (x a partir de 30,2 milhões), e `HullLevel` responde pelos blocos nesse lugar. `CreateDecks` diz quem está em cima, no que se bate e quem é levado. Código novo que olhe para contraption usa `Hull`, não `SubLevel`.
- **ParCool**: todas as ações que olham bloco, inclusive o gancho do ParCool com o indicador e o esconder em bloco. O jogador recebe o `HullLevel` só durante a ação.
- **Moradores**: abrem espaço, passeiam, visitam o ofício e a Haruna vai aos controles do trem. O jogo não acha caminho dentro da entidade, então `DeckWalk` procura e segue. Contraption parada há 5 s conta como terra firme (menos trem), senão o morador nunca sairia de um elevador.
- **Chunks** (`CreateChunkLoader`): a contraption montada há mais de 5 s fica carregada, com a mesma área das do Sable (7x7 chunks) e a mesma opção `contraption_chunk_loader.enabled`. Custa memória por contraption isolada; as que ficam perto dividem os chunks.
- **Casa** (`CreateAnchors`): `/sethome` e a casa do morador acompanham a contraption; quem usa `/home` espera no lugar até ela carregar.
- **Também**: tick sem pulo para quem é levado, item que cai no vazio, fumaça do Laço Celeste, queda no vazio, claim automático, mapa grande, chão do paraglider e câmera da terceira pessoa.
- **Não coube**: corda (guincho e conector são `create:non_movable` e a corda é física do Sable); tirolesa do ParCool presa na contraption (os ganchos perdem a corda ao montar); chamar de volta morador sumido cuja casa está na contraption (o bloco está guardado e não pode ser escrito); bloco de claim.
- **Não precisa**: vácuo e líquidos no vazio (só excluem os chunks da nave, e o Create não tem), agachar (o Create não recusa a pose), rede sobrecarregada (não há rede girando dentro da contraption), Âncora Celeste (não tomba), trem no mapa e em chunk descarregado (o próprio Create faz).
- **Verificação**: build; mixins do ParCool e o acesso ao campo do nível aplicados com o Mixin 0.8.7 e verificador de bytecode; conta de posição contra a do Create, 2000 casos, desvio de 0,001 bloco; testes dos scripts em `tools/pack_tools/js_harness`. Não visto no jogo; logs `[parcoolsable]`, `[npcsAboard]`, `[home]`, `[voidfall]` e `Create contraption`.
- **Reverter**: pelo git, recompilar `pipinha_skybound`, `pipinha_curiosfix` e `pipinha_freelook`.

#### 2026-12-31: andar na corrente do gancho usa a animação da corda do Simulated (pedido do dono)
- **Pedido**: a pose parada na corrente ficou boa, a de andar ficou horrível; usar a mesma animação das cordas do Simulated.
- **Decisão** (`pipinha_skybound`, pacote `hook`): saem as poses de puxar, soltar corrente e recolhido rápido. Em qualquer movimento na corrente o corpo recebe a pose da tirolesa do Simulated, que é a `setHangingPose` do Create, chamada direto (`SkyhookPoseInvoker`) e não copiada. A parada continua igual. A mão livre segue usando item e atacando.
- **Andando ou parado**: medido pelo comprimento da corrente, que não muda quando a contraption leva ou gira o jogador. Vale para gancho no mundo, no Sable e no Create.
- **Fora**: a escalada com as duas mãos, que aparece ao subir a corda de mãos vazias, é do Climbable Ropes e ocuparia a mão principal, que o dono pediu livre.
- **Verificação**: build; fora do jogo, com o modelo do Minecraft, a parada saiu igual à anterior em 3000 casos e a de andar igual à do Create em 800 quadros (diferença menor que 0,0001 pixel); mixin aplicado à classe real do Create com o Mixin 0.8.7. Não visto no jogo. Exige reiniciar o jogo.
- **Reverter**: pelo git, `HangPose`, `HangAnimator` e `pipinha_skybound.hook.mixins.json`, apagar o `SkyhookPoseInvoker` e recompilar.

#### 2026-12-31: neve encostada na slab, sem camada flutuando (pedido do dono)
- **Pedido**: a camada fina de neve às vezes flutua sobre a slab; deve acompanhar a slab ou não estar lá.
- **Causa**: nevando de novo no mesmo ponto, o Snow! Real Magic! trocava a slab pela versão coberta dele (`snowrealmagic:slab`, com a neve já encostada) e a primeira camada ficava sobrando em cima. No save, 7.269 casos em 220 das 813 regiões.
- **Decisão**: a neve encostada fica e a camada que sobra sai. A tag `snow_layer_cannot_survive_on` (`kubejs/data/minecraft`) impede neve nova sobre a slab já coberta; o `SnowRealMagicSlabMixin` não troca a slab que já tem neve em cima; o `SnowOnSlabs` tira a camada que sobra quando o chunk carrega (os dois no `pipinha_lostcityfix`).
- **Desempenho**: nada por tick nem no desenho. No carregamento, só a seção que tem slab coberta é percorrida.
- **Outras coberturas**: folhas caídas, pétalas e trevos já descem com a slab; líquen, teia e flores de azaleia só aparecem presos em parede ou teto. Nenhum tapete de musgo sobre slab nas regiões lidas.
- **Verificação**: build; mixin aplicado à classe real com o Mixin 0.8.7; contagem no save, só leitura. Não visto no jogo; log `[snowslab]`. Exige reiniciar o jogo.
- **Reverter**: pelo git, apagar a tag, os 2 arquivos Java e o `pipinha_lostcityfix.snow.mixins.json`, voltar o `neoforge.mods.toml` e recompilar. A neve já retirada não volta.

#### 2026-12-31: Distant Horizons refazendo LOD longe da vista, sem pausa (lag, pedido do dono)
- **Medido** com o jogo aberto (sessão das 02:21): placa de vídeo sobrando (espera de 0 a 2% no render), Render thread em 91 a 93% de um núcleo e `DH-Regen Queue` em 97 a 99% de outro, com 38 min de CPU acumulados. O G1 marcava em 51% do tempo com 3 threads, porque o heap vivo é de 5,4 GB em 6,8 GB. 3,4 GB do jogo estavam em swap.
- **Causa da thread**: `FullDataUpdatePropagatorV2` repete a consulta ao banco sem pausa enquanto as seções mais próximas já estão em geração. Com `SURFACE_THEN_CHUNKS`, `INTERNAL_SERVER` (desde 2026-12-23) e `surfaceRegenMaxDistancePercent = -1.0` (sem limite), havia 95.231 seções na fila, nenhuma a menos de 3.200 blocos, com raio visível de 800. O servidor gerava e gravava chunks de verdade para isso.
- **Decisão**: `surfaceRegenMaxDistancePercent = 1.5` (1.200 blocos com raio 50, cobre as diagonais do que se vê) e `RegenPaceMixin` (`pipinha_skybound`, pacote `lod`), 2 s de pausa entre consultas na própria thread. No Vácuo o raio sobe para 500 e a geração volta, já com a pausa.
- **Não é novo**: a mesma thread já ocupava 79% de um núcleo em 2026-12-27 e 8% em 2026-12-29. Não está provado que ela explique sozinha a queda de FPS.
- **A base continua mais pesada**: 7 a 13 fps nela contra 11 a 35 fora, na mesma sessão. Em 2026-12-27 já eram 5 a 18.
- **RAM**: heap ao entrar no mundo igual ao de 26 a 30/12 (5,3 GB); nenhum vazamento novo. Fora do jogo, 22 processos do Claude Code somavam 2,2 GB.
- **Verificação**: build, conteúdo do jar e consulta numa cópia do banco. Não visto no jogo. Exige reiniciar o jogo.
- **Reverter**: voltar o valor para `-1.0`, apagar o `RegenPaceMixin` (classe e linha do `lod.mixins.json`) e recompilar.

#### 2026-12-31: a Tesoura Mágica nunca volta vazia, em nenhum animal (pedido do dono)
- **Pedido**: todos os animais dão algo com a Tesoura Mágica, também os que não soltam nada ao morrer; quem pode sortear vazio também não sai de mãos vazias.
- **Levantamento**: classes de animal e tabelas de abate lidas nos 449 jars e no jogo base. Sem drop nenhum: 73 tipos `Animal`, `WaterAnimal` ou `AmbientCreature`, mais allay, cupim, kalappa e lobed skipper, que não são dessas classes.
- **Decisão**: `global.magicShearsDrops` (`husbandryDefinitions.js`) diz o que cada animal dá quando a tabela vem vazia, por não ter drop ou por sorteio. Quem tem drop raro (chifre da cabra, asa da libélula, concha do náutilo) recebe um item comum, não o raro. O valor segue o dos drops comuns.
- **Animal que entrar depois**: sem linha na lista, `global.getMagicShearsFallback` escolhe pelo tipo: aquático farinha de osso, voador ou morcego pena, pequeno (menos de 0,9 bloco) pele de coelho, os demais couro. Os peixes que só soltam farinha de osso às vezes usam esse padrão.
- **Pilha vazia**: a tabela que sorteia zero devolve uma pilha de quantidade 0, que contava como drop. Agora é descartada antes da conta.
- **Regras**: as mesmas para todos (5 corações, uma vez por dia, 7 de afeição, 15 XP, qualidade, talentos). O aviso `no_drops` saiu, porque não acontece mais. A Coletora Automática com Tesoura Mágica usa a mesma função, então o animal de fazenda também não sai vazio nela.
- **Não mudou**: o que cai ao abater. Nenhuma tabela de loot foi tocada.
- **Verificação**: a função no Rhino do pack, com stubs, nos 203 tipos; itens conferidos nos jars. Não visto no jogo; log `[magicShears]` com `tableDrops` e `drops`. Exige reiniciar o jogo.
- **Reverter**: pelo git, `husbandryDefinitions.js`, `globalAnimalHandlers.js`, `zz_port_globals_misc.js` e os textos.

#### 2026-12-31: contraptions desenhadas de cima no minimapa e no mapa grande (pedido do dono)

- **Pedido**: "queria que elas aparecessem, não que houvesse um ícone", e "o ícone está muito distante de onde está mesmo essa contraption". Revoga o ícone de 2026-12-30 e o "nenhuma no minimapa".
- **Causa da posição errada**: o ícone usava o centro da caixa de colisão. O Create alarga essa caixa em volta do eixo do rolamento, então o centro é sempre o rolamento. A ponte giratória do recorte tem o pivô em 327, -314 e o meio em 316, -302. Nas do Sable o ponto era o centro de massa, até 3 blocos fora do meio.
- **Decisão**: o servidor faz a vista de cima de cada contraption (bloco mais alto de cada coluna) e manda uma vez a cada jogador; o cliente pinta com as cores e a sombra do FTB Chunks. O que está montado nela (hélice, leme) entra no desenho. Ela fica abaixo dos outros ícones. A dica do mouse continua no mapa grande.
- **Lugar**: perto do jogador vale a pose que o jogo está desenhando; longe, a que o servidor manda 4 vezes por segundo.
- **O que gira deitado** (moinho, hélice): um desenho por lado, feito quando aquele lado fica para cima pela primeira vez.
- **Custo**: o desenho só é refeito quando um bloco vira outro, no máximo uma vez por segundo. Dirigível de 1138 blocos: alguns milissegundos e 315 bytes.
- **Limites**: contraption que o servidor descarregou não aparece, como antes. Trem segue com o desenho do Create.
- **Verificação**: as classes do jar rodadas fora do jogo com a ponte e os dois dirigíveis do save (área desenhada igual à do Sable, com menos de 1 bloco de diferença); os mixins aplicados de verdade nas classes dos mods. Não visto no jogo; o log `[shipMap] drew` diz o tamanho e o tempo de cada desenho.
- **Reverter**: pelo git, o pacote `shipmap`, o `pipinha_skybound.shipmap.mixins.json` e os textos, e recompilar.

#### 2026-12-31: Gancho de Pêndulo, o gancho do ParCool de volta (pedido do dono)

- **Pedido**: reativar o gancho do ParCool, com identidade que remeta ao movimento de pêndulo, de presente na missão em que o jogador faz o primeiro gancho e com slot próprio no Curios. Revoga a parte do ParCool em "só o gancho do ReHooked" (2026-12-27); o do Critters segue fora.
- **Nome**: `parcool:grappling_hook` é "Gancho de Pêndulo" / "Pendulum Hook", e a peça `parcool:hook` é "Ponta de Gancho" / "Hook Tip". O ícone do slot vazio é um gancho na corda com o arco do balanço. A textura do item não mudou.
- **Presente**: segunda recompensa da missão "De ilha em ilha" (`2D7A40F6B8913CE5`). Quem já concluiu a missão pode resgatar. As receitas do mod voltaram, para quem perder o seu.
- **Slot** (`pipinha_curiosfix`, pacote `pendulum`): `pendulum_hook`, separado do slot `hook`. O ParCool só aceitava o gancho na mão principal; vestido, a tecla X lança e solta (categoria do ReHooked, que a câmera livre já silencia). Na mão, atacar continua funcionando.
- **Usar**: preso na corda, o botão de usar só puxa o jogador; não coloca bloco nem usa o item da mão.
- **Terceira pessoa** (`pipinha_freelook`, `parcool/GrappleMixin`): sai para a mira, como o do ReHooked.
- **Já valia**: prende em contraption do Sable e do Create (`pipinha_skybound`, 2026-12-31) e não se mistura com corda, gancho puxando ou paraglider aberto.
- **Limite**: o marcador de onde o gancho vai prender só aparece com ele na mão, para não ficar sempre na tela de quem o veste.
- **Config**: `action.parcool.grapple` com `available = true` em `config/parcool-server.toml` e no `serverconfig` do Solito solamente.
- **Textos**: missão, dica `pendulum_hook`, menu inicial, e o slot do ReHooked em português, que dizia "Anzol", agora é "Gancho". A fonte da fala do `/sethome` em `quest_voices/prologue.txt` estava velha e foi igualada ao texto do jogo.
- **Verificação**: jars compilados; os mixins aplicados à classe real do ParCool fora do jogo, junto com o do `pipinha_skybound`; `check_shops.py`, `check_profession_paths.py`, `gen_quest_voices.py`. Não visto no jogo; log `[pendulum]`.
- **Reverter**: pelo git, recompilar `pipinha_curiosfix` e `pipinha_freelook`, e `available = false` no save.
