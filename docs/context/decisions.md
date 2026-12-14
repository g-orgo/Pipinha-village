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
Muitos baús em cada andar deixavam as cidades cheias de loot sem sentido. No máximo 2 containers com loot por andar (3 em andar grande), baú ou barril primeiro.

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
- Como: o society_trading não tem preço por jogador, então cada troca ganha 3 cópias com desconto logo depois dela, liberadas por stage (`mercantil_<grupo>_<n>`, mantidos por `global.syncMercantilStages` no login e a cada 100 ticks). A troca original fica intacta, porque o Auto Trader descarta trocas com stage. Quem tem desconto vê o preço normal e o preço com desconto lado a lado.
- Fora do desconto: trocas com stage_required/stage_removed/limit, trocas abaixo de 10 spurs e tudo da Guilda.
**Ainda em aberto:** confirmar com o dono se ver os dois preços lado a lado é aceitável e se 10/15/25% está no tom certo.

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
**Ainda em aberto:** `normalizeDuplicateItems.js` usa só `replaceInput`, então os grupos não valem nas receitas de mods sem schema.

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
