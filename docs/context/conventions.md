# Convenções do pack

Regras que valem para o Pipinha's Village 1.21.1. Vieram da 1.20.1 e foram adaptadas. Quando a regra depende de mod ou formato que mudou, a nota diz como ficou. Item marcado **a portar** ainda não existe no código da 1.21.1 e precisa ser portado antes de a regra valer.

## Alto nível

O pack é de fazenda, comércio e vida na cidade. O jogador mexe em **saves** que já têm mundo gerado, então a primeira preocupação é não estragar o que ele construiu. Depois vêm as **cidades** (baús, casas, moradores, hortas), a **economia** (preços, etapas de processamento, lojas e profissões) e a **harmonização** entre mods, para que itens equivalentes entrem nas mesmas receitas, tags e lojas.

O código é em inglês, comentários incluídos. O texto para o jogador é em pt-BR e segue o tom original do pack. A 1.20.1 de origem só aparece na linha de crédito "baseado no Society: Sunlit Valley".

## Baixo nível

```py title:Ambiente
minecraft = "1.21.1"
neoforge = "21.1.265"
kubejs = "2101"                # scripts KubeJS para 1.21
render = ["Sodium", "Iris"]    # Embeddium e Oculus ficaram de fora
menu = "FancyMenu 3.9.1"
```

```py title:Formato de dados 1.21
recipe_folder = "recipe/"      # antes era "recipes/"
tag_folder = "tags/item/"      # tags de item
result_key = "id"              # resultado de receita; antes era "item"
item_extra = "components"      # antes era nbt (data components)
```

```py title:Caminhos e arquivos protegidos
tools_dir = "tools/"           # antes era `sunlit_tools/` (a porta ainda é a-portar)
tools = ["modcheck", "configport", "dataport", "kjsport", "lcport", "pack_tools"]
options_file = "options.txt"   # nunca alterar sem pedido do dono
server_files = ["servers.dat", "usernamecache.json", "usercache.json"]  # intocáveis
```

```py title:Modos de regen
modo_padrao = "--so-claims-estrito"      # desde 2026-11-11 (a portar na 1.21.1)
modos_antigos = ["--so-claims", "--apenas-forceload --so-predio", "--politica-solo"]
claim_max = 1000000000                   # max_claimed_chunks e max_force_loaded_chunks
```

```py title:Bônus sazonal
seasonal_tag = "sereneseasons:<estacao>_crops"   # planta sazonal no próprio mod
bonus_tag = "society:<estacao>_bonus_crops"      # colheita do ano todo ou de árvore
seasonal_bonus_crate = 0.08                      # caixa de envio, só colheita crua
```

```py title:Preços e etapas
step_factor = 1.35             # x1,35 por etapa desde 2026-10-29 (era x1,25)
seasonal_extra = 0.08          # acréscimo sazonal extra desde 2026-10-29 (era 10%)
```

```py title:Rhino (KubeJS)
forbidden_in_block = ["const", "let"]   # "redeclaration of var" em qualquer bloco aninhado, inclusive dentro de função
use_instead = "let no topo da função, atribuído dentro do bloco"   # detalhes em erros-comuns.md
time_call = "overworld.getLevelData().getGameTime()"   # getGameTime() não existe
```

## Regras de negócio

#### Saves e regen

- Regen de chunk de save ativo só roda com o jogo fechado, e sempre com backup antes. O backup vai para `saves/` com o nome do save, a versão e a data.
- Só o save `Solito solamente` é regenerado. O save `Nosso mapa` não entra nessa regra.
- Mantém-se sempre o chunk de cada jogador e o chunk da cama e do spawn dele.
- Mantém-se todo chunk com claim do FTB Chunks, com forceload incluso.
- Mantém-se o chunk que tem animal do jogador: carinho do Society, dono ou domado, golem feito pelo jogador, animal na guia, nome dado com name tag ou passageiro de um desses. NPC de cidade e nome gerado não contam.
- Jogador, cama, baú e tempo de chunk habitado não seguram nada no modo atual.
- Casa não pode ficar cortada. Quando um chunk é mantido, o prédio que cruza a borda também é mantido.
- O regen começa com `--dry` para conferir os números. Depois, é preciso informar quantos chunks foram preservados e apagados em cada save e onde ficou o backup.
- Nether e End não são tocados.
- Antes de apagar, o regen leva cada animal domado que está fora dos claims do dono para dentro deles (`move_pets.py`), num lugar seguro, com a âncora do Horseman junto. Animal do jogador sem dono vai para o claim mais próximo. Dono sem claim: o animal fica e o relatório diz.
- O regen termina mandando cada jogador para a cama com `send_to_bed.py`. Quem não tem cama fica onde está. Os animais não vão para a cama.
- A primeira entrada depois de um regen espera a geração em volta dos chunks com forceload, então pode demorar.
- O mapa de LOD do Distant Horizons (`data/DistantHorizons.sqlite`) sai do save antes do regen, senão mostra as cidades antigas de longe.
- Se a worldgen mudar a altura do mundo (mod/datapack que sobrescreve `data/minecraft/dimension_type/overworld.json`), os chunks mantidos precisam ser convertidos para a altura nova: em 2026-12-14 o Lithosphere (576) saiu e o `height_576_to_384.py` ajustou os 47 chunks mantidos do `Solito solamente` (seções vazias fora, heightmaps de 10 para 9 bits, `PostProcessing` em 24). Sem isso o chunk antigo não encaixa na altura nova.
- Se a worldgen nova deixar os chunks mantidos num nível diferente do terreno ou da cidade gerada em volta, eles sobem ou descem inteiros com `tools/pack_tools/shift_kept_chunks.py`, jogo fechado e backup antes. Primeiro o dono entra uma vez perto da base (para gerar os vizinhos), depois `measure` sugere o deslocamento pelas bordas e `apply --dy N` move blocos, biomas, heightmaps, block entities, ticks, anexos, entidades, POI, waystones, lanternas de pets, NPCs do Easy NPC e jogador (posição, cama, toolbox), com faixa de deepslate abaixo de Y -50 e luz recalculada pelo jogo. O `shift_kept_chunks.log` do save impede aplicar duas vezes sem `--force`. A base é mais de um grupo de claim: passar `--cluster` de cada grupo e `--chunks` para lote mantido sem claim.
- Claim automático: só o que é sensível faz claim ao ser colocado por um jogador real. Entram camas, qualquer máquina do Create e dos addons (menos copycats), todo bloco com inventário de 3 espaços ou mais (baú, barril, fornalha, armadilha) e os mods de máquina e armazenamento da lista `AUTO_CLAIM_MODS` (`global.autoClaimReason`, em `startup_scripts/zz_port_globals_misc.js`). Mobília, luminária, estátua, placa, estandarte e saco de dormir não fazem claim, abrir baú nunca faz, e nada faz claim a bordo de uma contraption do Sable (`kubejs/server_scripts/blockEvents/autoClaimChunk.js`). Mod novo de máquina sem inventário próprio entra na lista. Mexeu: rodar `tools/pack_tools/js_harness/run_auto_claim.sh`.
- Casa cortada na borda de um claim se resolve depois, com jogo fechado, por `fix_cut_houses.py`, que vira o pedaço de fora em lote de grama no nível da rua. Restaurar o vizinho do backup não serve, porque o chão antigo fica em outra altura. Todo regen apaga de novo esses lotes (não têm claim) e a seed volta a gerar a meia casa, por isso o `clear` registra cada lote em `tools/pack_tools/lotes_limpos.tsv` e o `regen_chunks.py` mantém esses lotes em qualquer modo (2026-11-18: a meia casa do -642,522, limpa na 1.20.1, voltou após o regen de 13/11). Mesmo assim o `scan` roda depois que o dono jogar perto da base, para pegar casas cortadas novas.
- Backups são mantidos em uma cópia só. O anterior é substituído. Backups e caches de save nunca entram no `Modpack.zip`.
- Save convertido da 1.20.1 ou editado por ferramenta passa por `tools/saveport/sunrise_soil.py` com o jogo fechado e backup antes, senão a lavoura do Sunrise não cresce.

#### Cidades

- Todo baú comum de cidade tem um drop de mob, uma comida ou uma bebida (nunca as duas), `warm_string` e `cold_string`, um equipamento vanilla, um material e de 1 a 3 itens temáticos. O baú rico tem de 4 a 6 itens de qualquer nível, sem comida nem bebida.
- Todo baú de loot fora das cidades (estruturas de mods, dungeon, mineshaft) recebe o que faltar do básico: um drop de mob, uma comida ou uma bebida e `warm_string` e `cold_string`. Todo baú pode ter moedas (60%, de 6 a 32 spurs) e um cosmético (30%): qualquer item que vai num slot do Curios ou num slot de armadura (o que o Cosmetic Armor aceita), sorteado primeiro por tipo (45% roupa, 35% acessório, 20% chapéu, `cosmeticTypes`), depois por mod e por item, com raridade pesando menos e as cores da mesma peça dividindo um peso só; bolsa de chapéu sorteada pela tabela do baú vira um cosmético de qualquer tipo; roupa que o filtro de armadura barraria entra em `cosmeticClothes`; armadura de combate (conjunto com defesa de couro para cima) só até ouro e sempre encantada; ficam fora os slots utilitários (corantes, cartões, calendários, ganchos, crafting on a stick, medidor de banco, radar de peixe), mochilas, blocos (cabeças, abóbora), lanternas, élitro e itens criativos (`cosmeticDeny*` em `CHEST_RULES`). Jogador com pelo menos metade da árvore da própria profissão (nós liberados no Puffish) sempre ganha moedas (24 a 96 spurs), um cosmético e drops de mob extras, até moedas, cosméticos e drops de mob passarem do resto do baú. O baú bônus e containers com menos de 9 slots ficam de fora (`kubejs/server_scripts/loot/chestRulesLoot.js`, log `[chestRules]`).
- Create só aparece em baú de oficina e de depósito. Nenhum item sem uso prático entra no baú.
- Baú de cidade não repete item dentro do mesmo baú.
- Todo container gerado tem loot, sem limite por andar (2026-12-22; a regra antiga de 2 ou 3 por andar saiu do `sunlitTownsLife.js` e do `polish.py`). Container que a geração deixou vazio e sem tabela ganha uma pelo contexto: geladeira e freezer `fridge` (comida gelada e bebida), móvel de cozinha `kitchen`, pia, lavatório, vaso e armário de banheiro `bathroom`, guarda-roupa e cômoda `clothing`, escrivaninha e arquivo `office`; o resto (baú, barril, gaveta, caixote) copia a tabela do container com loot mais perto no mesmo chunk (mesmo andar primeiro), senão gaveta e armário viram `bedroom` e o resto `home`. Cada container é conferido uma vez (marca persistente `pipinha_loot_checked`), então baú saqueado não reenche; container colocado por jogador, chunk com claim e plot de contraption do Sable ficam de fora. Funil, ejetor, dispensador, vaso decorado e lixeira nunca recebem loot (`kubejs/server_scripts/loot/emptyContainerLoot.js`, chamado na geração da cidade e no retrofit de cada chunk do overworld, log `[lootFill]`). Mexeu: rodar `tools/pack_tools/js_harness/run_loot_fill.sh`.
- Mochila nunca sai de baú de cidade. Ela entra só no baú bônus.
- Cidade não tem farmland nem horta (2026-12-16). Horta e vinhedo de 1 chunk não geram mais. Toda outra farmland de construção (lote da fazenda grande, quintal de casa, topo de hotel) vira caminho de terra (`dirt_path`), e a plantação que ficava nela vira ar. Isso é feito pelo `tools/pack_tools/towns/no_farmland.py` depois dos `complexes`, e o `validate.py` acusa se sobrar algo. Semente de abóbora e melancia continua só no baú.
- Cidade é rara em mundo novo (2026-12-16): no máximo uma por célula de 3200 blocos, com pelo menos 2000 blocos entre as bordas de duas cidades e uma cidade perto do 0,0. Quem faz é o mod próprio `pipinha_cityspacing` (mixin no sorteio de centro do Lost Cities e do planejador de rodovias), só no estilo `sunlit:towns`. Vale no mundo padrão e, desde 2026-12-19, nas Ilhas Flutuantes, onde o centro é um ponto da célula em que a cidade cabe numa ilha (`IslandCities.java`). Save que já existia fica com o sorteio antigo: em `data/pipinha_cityspacing.properties`, `enabled` é a regra do mundo padrão e `islands` a das ilhas, e chave ausente vale `false`; trocar num save jogado corta cidade na borda dos chunks gerados.
- Cidade não tem posto de gasolina (2026-12-16): `sunlit:gasstation/*` e `sunlit:multi_gasstation` não entram nos seletores de nenhum citystyle. Os arquivos do prédio ficam no datapack sem uso.
- Casas variam o material, para não repetir a mesma fachada. Terracota vira concreto com cor sorteada, e a tinta e o tema do bloco seguem o mesmo sorteio. Concreto em pó nunca entra nas cidades, porque faz a casa desmoronar ao gerar.
- Casas têm três variações de cor (`_c1` e `_c2`) além da original, trocadas por `recolor` ou `swap_material` (**a portar** em `houses.py` e `remodel.py`).
- Interiores: chaminé e lareira são maciças de tijolo, sem duto aberto nos andares. Escada tem bocas de alçapão. Móvel solto cai no chão (`lift_onto_ground`) e não flutua.
- Fauna e moradores são espaçados. Cada cidade tem um ponto de spawn, com distância mínima entre grupos e quantidades reduzidas. Villager só nasce em profissão que abre loja do pack, sempre com um iron golem e 3 blocos livres de altura acima dele.
- Andar de cima que avança 3 blocos ou mais sobre ar aberto ganha troncos de madeira dos suportes nas pontas da borda externa e a cada 3 blocos, nunca na frente de porta, escada ou caminho. `overhang_posts.py` faz isso no datapack e `retrofit_posts.py` nas casas já geradas nos saves.
- Baú bônus e kit inicial têm o mesmo conteúdo fixo: copper backpack, picareta e machado de pedra (2026-12-19, antes eram de ferro), 3 pães, cantil vazio e uma waystone (2026-12-24). Mudou um, muda o outro (`spawn_bonus_chest.json` e `startingKit.js`). O kit vai para o inventário quando não há baú bônus fechado perto do jogador; no barco inicial ele sempre vai. Fora dessa regra, todo jogador novo recebe sempre a armadura de couro completa com o Thermal Coat comum do Legendary Survival Overhaul (`custom_data={Coat:"thermal1"}`, "Resistência Térmica I"), vestida nos espaços de armadura vazios e o resto no inventário; ela não entra no baú bônus (2026-12-22; era de ouro por engano até 2026-12-24).
- Bilhete da cidade: todo jogador novo ganha, junto do kit, um papel escrito do Candlelight com a coordenada da cidade do Lost Cities mais próxima (`startingKit.js`, textos `pipinha.city_note.*` em `en_us` e `pt_br`). A coordenada vem do `CityLocator` do `pipinha_cityspacing`, que pergunta ao próprio Lost Cities. Sem cidade em 12800 blocos, o bilhete não mostra número nenhum.
- Papel escrito (`candlelight:note_paper_written`) sai sempre de `global.getNotePaperItem(autor, texto, título)`, com três componentes `Text.translatable`, nunca texto já traduzido: cada jogador lê no próprio idioma. A tela mostra uma página só, de 14 linhas com 114 px, e corta o resto sem avisar. Texto novo ou alterado passa por `tools/pack_tools/js_harness/run_note_papers.sh`. Moeda no texto é `§f●§r`, como no resto do pack.
- Nada bloqueado nasce nas cidades. Itens em `global.removedItems`, `hiddenItems` e `stripTags` são limpos dos baús, e `itemcheck.BANNED` e `bad_item` / `bad_crop` valem na geração (**a portar**).
- Fora das cidades o Lost Cities só põe uma casa solta de vez em quando, nunca grupo (2026-12-22): a lista `scattered` do `sunlit:towns` só tem as 6 casas de 1 chunk (cabanas, casa na árvore, food truck, casa de aldeão), em áreas de 24x24 chunks com chance 0.15 (vezes o `scatteredChanceMultiplier` do perfil). Bairro, grupo de cabanas, fazenda com celeiro, acampamento, porto ribeirinho e fazenda 6x6 ficam só dentro das cidades. Quem garante é `tools/pack_tools/towns/countryside.py`, rodado depois do `complexes.py` e do `cozy_expansion.py`, que voltam a pôr grupos na lista.
- Lost Cities roda com `generateSpawners` falso.
- Lost Cities roda com `streetGenerationMode = LEGACY` no `sunlit_cozy` (o traçado da 1.20.1: rua em volta de todo prédio). O `HIERARCHICAL_GRID_V1`, padrão do 8.4, não volta: deixa lote aberto 1 bloco acima da rua, quadra sem estrada e casa virada para o nada. O modo fica gravado no save (`data/LostCityWorldGenData.dat`); trocar num save jogado é com `tools/pack_tools/lc_street_mode.py`, jogo fechado e junto com o regen das cidades.
- Estrutura de mod de superfície não nasce dentro da cidade: ela entra em `avoidStructures` do `lostcities-server.toml` (gerado por `tools/pack_tools/lc_avoid_structures.py`, com `avoidFlattening = true` e `avoidStructuresAdjacent = true`, para a cidade também não ocupar os chunks vizinhos ao início da estrutura), e a cidade deixa a área dela no terreno natural. Depois de um regen, `fix_floating_structures.py scan` confere se sobrou estrutura flutuando nos chunks mantidos. Estrutura que já flutua dentro de uma cidade é removida pelo `fix` (classe town); estrutura de terreno flutuando desce, ou fica para revisão se o preenchimento for grande.

#### Gameplay e economia

- Durabilidade é infinita, e a morte custa durabilidade. A conta da durabilidade fica no script de ajuste de gameplay. Ferramenta da tag `SunlitWear` segue a mesma regra.
- Config `unbreakable` órfã não é usada.
- Animal de fazenda, cão, gato e bicho pequeno é domado só com carinho: um clique com a mão vazia (`kubejs/startup_scripts/petTaming.js`, tag `#society:tame_by_petting` gerada da lista `tame_by_petting` do `content.json` do guia). O item de doma convencional desses animais é recusado e as definições do Redomesticate deles ficam desligadas. Montaria, bicho grande e músico do Fauna and Orchestra mantêm a doma própria (ver [[decisions]], 2026-11-25).
- Todo animal do pack (qualquer `Animal`, `WaterAnimal` ou `AmbientCreature`, vanilla ou de mod, domado ou não) recebe o carinho diário e mostra os corações. Fora de `#society:husbandry_animal` ele conta como pet (sem fome, humor fixo); o critério único é `global.isSocietyPet` / `global.isPettableAnimal` em `petTaming.js`. Animal selvagem só recebe carinho com a mão vazia (item na mão mantém o uso normal); pet com dono aceita item que não seja de uso. Clique de mão vazia depois do carinho do dia mostra os corações sem impedir o sentar/seguir.
- Todo animal é domável. Quem não é domado com carinho nem tem doma própria usa a doma universal do Redomesticate: definição em `kubejs/data/society/redomesticate/taming/` e tag `#society:tameable/<grupo>` com entradas opcionais, gerados pelo `build_pet_guide.py` a partir do `content.json` do guia. O item de doma nunca é comida de cruza do animal, item da lista do `animalBreeding.js` nem item de uso do Society, porque a doma gasta o item e cancela o clique. Ficam fora peixes, monstros, NPCs, golens e o allay. Cada animal domável tem caixa no capítulo "Companheiros".
- Todo animal domado alterna entre seguir, ficar e passear com o clique de mão vazia do dono (comandos do Redomesticate, tag `redomesticate:command_whitelist` gerada pelo `build_pet_guide.py`). Animal cujo clique de mão vazia já faz outra coisa (montar, devolver instrumento) entra em `command_exclude` do `content.json`. Todo domado que segue some ao montar e volta aos pés do dono ao descer ou teleportar (`global.sunlitDogFollowTick`); montaria nunca entra nessa conta. O `pets_follow_teleports` do Amendments fica desligado, porque ele ignora o modo do pet e puxa quem está em "passear".
- Shift + clique direito com as duas mãos vazias pega o animal no colo (Carry On) e tem prioridade sobre carinho, doma e corações; sem Shift, o clique segue o carinho de sempre. Se o Carry On não puder pegar (longe, grande demais, lista negra), o clique volta ao fluxo normal (`petFirstInteraction.js`).
- Pet que luta (lobo, cão de mod, raposa, qualquer domado com meta de ajudar o dono ou ataque corpo a corpo) ataca o que o dono acerta e quem fere o dono, inclusive animal domado do próprio dono ou de outro jogador, e fica preso nesse alvo até ele morrer: só para se for posto para sentar/ficar (ou se o alvo sumir: outra dimensão, descarregado, a mais de 64 blocos). Sentado ou parado não vai (`server_scripts/entities/petAssistOwner.js`). Creeper, ghast, suporte de armadura e jogadores ficam de fora. Animal domado do próprio dono só vira alvo com Shift + golpe, porque sem Shift o golpe atravessa o pet (`swingThroughPets` do Redomesticate).
- Galinha, pato, ganso e peru não botam ovo sozinhos (`entityModification/modifyChicken.js` segura o `EggLayTime`). Ovo sai só de ave domada: carinho do dia (ovo comum; o ovo grande segue com 4 corações), Magic Shears (5 corações) ou, com 5 corações e alimentada, uma chance pequena de botar sozinha, no máximo 1 vez por dia (`ageLastNaturalEgg`). O galinheiro do Farm & Charm saiu do pack e a ração de galinha não solta ovo (`chickenEffectEggChance = 0`).
- Pegar galinha com a mão vazia e carregá-la na cabeça fica desligado: `chickenGliding = false` em `config/hearthandharvest-common.toml`. O `Grab Chickens` do Quark também segue desligado.
- ParCool 4.x tranca as ações numa árvore própria; no pack ela fica desligada (`enable_skill_tree = false` em `config/parcool-server.toml` e no `serverconfig` de cada save), porque a progressão de parkour é a árvore do Puffish, como na 1.20.1 (ParCool 3.4, sem árvore).
- ParCool: as opções da 1.20.1 (3.4) que não existem no 4.x ficam em `kubejs/startup_scripts/forgeEvents/parcoolBreakfallGuard.js`: rolagem só em queda de 3 blocos ou mais (`lowest_fall_distance_for_breakfall = 3.0`) e vault só no chão (`enable_vault_in_air = false`). As que têm equivalente: corrida rápida automática ao correr (`fast_run` input `ALWAYS` = `Auto`), cambalhota desligada (`trick_jump` available = false = `can_Flipping = false`), breakfall perfeito com janela de 5 ticks (`breakfall_just_time_input_tick = 5`). A animação em primeira pessoa fica ligada (`enable_first_person_view_animation = true` em `config/parcool-animation.toml`): no 4.x é ela que libera o giro de câmera do rolamento e do hang down, que a 1.20.1 tinha (`enable_camera_rotation_roll = true`). Config de servidor muda em `config/parcool-server.toml` e no `serverconfig` do Solito juntos.
- ParCool: o FOV não reage à corrida rápida (`kubejs/startup_scripts/forgeEvents/parcoolFastRunFov.js` tira o modificador `parcool:modi.fast_run` da conta do FOV). Sprint, poções e o resto da velocidade continuam abrindo o FOV como no vanilla.
- ParCool: no ar, clicar com o botão direito num bloco não usa o bloco (porta, alçapão, botão, alavanca, baú), porque o mesmo botão é o agarrar do ParCool (`kubejs/startup_scripts/forgeEvents/parcoolAirborneUse.js`). O item na mão continua funcionando (pôr bloco pulando, balde na queda), e escada, trepadeira, andaime, água, montaria, voo e elytra seguem como no vanilla.
- ParCool: o vault (pulo automático ao correr contra um obstáculo de 1 a 1,5 bloco, que no 4.x não tem tecla) só acontece em cerca, portão de cerca e muro, de qualquer mod (tag de bloco `#society:parkour_vaultable`, em `kubejs/data/society/tags/block/parkour_vaultable.json`). Contra qualquer outro bloco o personagem para, como no vanilla (`kubejs/startup_scripts/forgeEvents/parcoolVaultFencesOnly.js`, log `[parcoolvault]` no máximo 1 por segundo por lado). Bloco parecido com cerca que ficar de fora entra nessa tag.
- Velocidades de Puffish Skills foram reduzidas e não voltam a subir: `fast_feet` de 0,25 para 0,075, `quick_feet` de 0,2 para 0,1, `farming` de 0,05 para 0,03.
- Quark: o botão de chest tem slot target 9. O sort falhava em armário de 9 e 18 slots, então `sunlit_sortfix` corrige a aceitação de itens (**a portar**).
- Preço de colheita crua vem da etapa de processamento, não do item cru. Colheita crua recebe fator `/3` ou `/1,5`, e item raro segue sem mudança.
- Cada etapa de processamento soma valor sobre o custo dos ingredientes. A etapa usa x1,35 desde 2026-10-29 e o insumo sazonal leva acréscimo extra.
- Bônus sazonal da caixa de envio é de 8% desde 2026-10-29 (era 20%). Vale só para colheita crua com tag do Serene Seasons, na estação dela. Colheita do ano todo não recebe bônus.
- Produto processado não recebe bônus sazonal na venda, porque o peso sazonal já entra no preço pela etapa.
- Colheita de planta que cresce o ano todo usa a tag `society:<estação>_bonus_crops` (`bonusSeasonCrops` em `handleSeasonTags.js`). Ela dá o bônus, não muda o crescimento e não conta como insumo sazonal.
- Itens de mods externos entram na economia pela mesma regra dos itens do pack, com as exceções do arquivo de preços. Colheita externa entra em `EASY_CROPS`/`NORMAL_CROPS` de `globalPriceBalance.js`, e o item canônico recebe o preço do duplicado que substitui.
- Produto artesanal das máquinas da Society (conserva, barril, chá e sidra envelhecidos) segue a fórmula original do pack. Não recalcular esses preços pela regra das etapas.
- Saída do Seed Maker não é etapa de processamento. A venda de uma operação (3 colheitas) nunca passa do valor das colheitas. Conferir com `seed_maker_audit.py` ao mexer em receita ou preço (**a portar**).
- Preço de processado e de caixa segue sem bônus de venda. Tooltip mostra o bônus sazonal e o bônus de subprocesso só para item que tem esse bônus, sem texto genérico.
- Nenhuma oferta, nem a cópia `_mercantil_`, custa menos do que a caixa de envio paga no melhor caso (valor depois do `globalPriceBalance.js`, x estação, x maior bônus de venda das árvores). Se a regra de 1,5 ou o desconto der menos que isso, vale o melhor caso. Conta em `tools/pack_tools/shop_prices.py`. Mudou preço de loja ou de venda: rodar `mercantil_discounts.py` e depois `check_shops.py`.
- Insumo vendável em loja do Mercantil custa `ceil(1,5 * valor de venda * quantidade)`. Insumo sem venda usa o preço unitário das lojas que já o vendem, em lotes maiores.
- Profissão é uma só por jogador, salvo vagas compradas. As árvores de profissão ficam desbloqueadas para todos. Árvore Mercantil vale para todas as profissões (ver `decisions.md`).
- Missão quase não dá comida (2026-12-24): 59 das 1237 dão um lanche, que é uma comida ou uma bebida de pouca saciedade, nunca as duas (`SNACK_ONE_IN`), e comida pronta fixa sai de 1 em 1. Outras 171 dão um cosmético (55% roupa, 25% chapéu, 20% acessório; só visual, sem armadura de combate nem item com poder), sorteados das tabelas `quest_snack_food`, `quest_snack_drink` e `quest_cosmetic`. Ficam de fora a missão só de checkmark, a invisível, a que já sorteia ou deixa escolher, e 5 em cada 12 das outras (`SKIP_SLOTS`). Depois de qualquer gerador de capítulo (`pet_guide`, `airship_guide`) ou missão nova, rodar `python3 tools/pack_tools/quest_snacks.py` (idempotente). Item novo nas tabelas usa o id canônico (`globalCanonicalItems.js`).
- Missão ligada à obrigação de um morador é contada por ele: retrato, nome e texto em primeira pessoa. Escrever em `tools/pack_tools/quest_voices/` (ver o `README.md` de lá) e rodar `python3 -I tools/pack_tools/gen_quest_voices.py`, também depois de `pet_guide` ou `airship_guide`. Regra de bundle, interface e configuração ficam com o narrador.
- Efeito novo de profissão nunca bloqueia conteúdo: ele dá bônus, nunca tranca loja, receita ou quest. Produto de `WEEKLY_DEMAND` não pode ser vendido em nenhuma loja.
- Culinária, Vinicultura e demais árvores têm um ponto e um nível a mais por nó de Especialidade. Mining, adventuring, parkour, mastery, mercantil e books não mudaram.
- Preparo culinário gera XP repetível: `4` por item de comida/bebida produzido, `3` por corte confirmado na tábua e `1` por ação que coloca insumo numa estação culinária. O primeiro preparo de cada prato ainda paga ao Cozinheiro o bônus `15 + valor/10` (teto 120) e moedas, uma vez por prato por jogador; compras em loja não contam.
- Dificuldade fica travada em Difícil. Ninguém troca. Mobs hostis podem ser desligados pelo botão ao lado da dificuldade, sem apagar mobs que já existem.
- Criar Mundo: todo mundo novo é Ilhas Flutuantes com o perfil `pipinha_ilhas` do Lost Cities, em qualquer modo de jogo, criativo incluído, e também em "Recriar" um mundo de outro tipo (desde 2026-12-24). Tipo de Mundo e Personalizar ficam escondidos e o botão Cities desativado (`kubejs/startup_scripts/forgeEvents/worldCreationLock.js`, log `[worldCreationLock]`). Mundo que já existe em outro tipo continua abrindo.
- Ilhas Flutuantes: o datapack `moonlight-global-datapacks/pipinha_ilhas` e o perfil `config/lostcities/profiles/pipinha_ilhas.json` são gerados por `tools/pack_tools/gen_ilhas_flutuantes.py`; não editar à mão. Rodar de novo ao atualizar o Terralith (a regra de superfície e as fronteiras de bioma vêm dele) ou o `sunlit_cozy.json`, e depois de qualquer mudança conferir com `sh tools/pack_tools/ilhas_check/run.sh SAIDA [SEED]` (carrega o datapack com os codecs reais do Minecraft e do Lithostitched num container, sem abrir o jogo; erro de formato ali travaria todos os mundos) e `ilhas_preview.py CSV PNG` (tamanhos, vãos, biomas vizinhos). Mudou ilha, perfil de cidade ou a grade: rodar também `sh tools/pack_tools/ilhas_check/cities.sh [SEEDS] [CÉLULAS]`, que escolhe as cidades com o código real do mod e mostra tamanho, distâncias e a primeira cidade até o barco.
- Barco inicial das Ilhas Flutuantes: a fonte é `schematics/barco_inicial.nbt` (schematic do Create). Depois de exportar de novo, rodar `python3 -I tools/pack_tools/build_start_boat.py`, que gera `kubejs/data/pipinha/structure/barco_inicial.nbt` e o bloco gerado do `islandStartBoat.js`. Schematic guarda dado preso ao lugar de origem (controlador da correia, ids das cordas do Simulated), por isso o arquivo cru não serve como estrutura. Se o convés mudar, ajustar `START_BOAT_DECK`.
- Cair no vazio nunca fere nem mata o jogador: `voidFall.js` leva ele ao topo da mesma coluna e `voidFallGuard.js` barra o dano do vazio e o da queda seguinte (log `[voidfall]`). Vale em toda dimensão. A montaria volta junto, com todos a bordo e ainda montados, e animal domado que cai sozinho volta ao chão mais próximo ou ao dono; morador (humanoide do Easy NPC) volta para a morada dele (`global.runtime.villagerHomeSpot`, no `villagerHomeMechanics.js`; teste `js_harness/run_villager_void.sh`); item, mob selvagem e veículo vazio se perdem. Veículo de mod que não é criatura, bote nem carrinho entra em `VOID_FALL_VEHICLES` (cadeira e assento não entram). Dimensão nova com teto entra em `VOID_FALL_ROOFED` se o tipo dela não tiver `has_ceiling`. Mexeu nos dois: rodar `tools/pack_tools/js_harness/run_void_fall.sh`.
- Queda depois de um resgate do vazio não conta distância (`fallDistance` negativo até pousar), então não dá XP de parkour nem rolagem do ParCool. Mecânica nova que derruba ou teleporta o jogador segue a mesma regra.
- Casa do jogador: `/sethome` e `/home` (`homeCommand.js`), uma por jogador, sem custo nem espera, no chão ou em estrutura Sable. O lugar é um tracking point do Sable, que acompanha a estrutura ao andar, descarregar, montar e desmontar. Mexeu: rodar `tools/pack_tools/js_harness/run_home.sh`.
- FTB Ultimine não funciona em árvore nem em plantação: tag de bloco `ftbultimine:excluded_blocks`, montada por regra em `tags/ultimineNoPlants.js` (troncos, folhas, mudas e todo bloco com a propriedade `age`). Mod novo de planta entra sozinho.
- Contraption com física nunca se perde no vazio: toda dimensão com vazio embaixo tem um mar em `kubejs/data/pipinha/end_sea/<dimensão>.json` (o End vem do Simulated). Dimensão nova com vazio ganha o dela: `start_y` 6 abaixo do `min_y` (nunca dentro do mundo, senão empurra contraption em caverna) e `depth_gradient` 0,25 (com 1, contraption muito funda é arremessada para o céu). O ponto de parada é `start_y - 1/depth_gradient` e fica acima do gatilho do `voidFall.js` (`min_y - 56`).
- Capítulo "Seu Barco Voador" e as caixas "O Barco Inicial", "O Caminho de Casa" e "Cair no Vazio" do Welcome: textos só em `tools/pack_tools/airship_guide/content.json`, depois `build_airship_guide.py` (preserva as recompensas e o `order_index` que já estão no capítulo). O capítulo só trata do barco inicial: construir barco do zero fica fora. A trilha do piloto automático é o capítulo "Piloto Automático" (`autopilot.snbt`), logo depois do II: título e textos no mesmo `content.json`; posição, tarefas e recompensas direto no capítulo. O barco inicial pode ser melhorado: os textos só desaconselham mudanças drásticas.
- Ofício do morador: ele fica perto dos blocos da tag `society:workplace/<id>` (`kubejs/data/society/tags/block/workplace/`). Bloco novo de ofício entra na tag, sem recompilar. Mudou o ofício de alguém, muda também a fala dele em `quest_voices/` e a dica em `relationshipTips.js`.
- Loja completa: Ace vende toda muda e o Taberneiro toda comida e bebida, pelo `tools/pack_tools/villager_catalog.py --write` (dono das trocas `_full_`). Rodar de novo ao entrar mod de árvore ou comida ou ao mudar preço, e depois `check_shops.py`.
- Conversa de morador (chat): textos só em `tools/pack_tools/villager_talks/*.txt`, depois `gen_villager_talks.js` e `js_harness/run_villager_chat.sh`. Fala nova não contradiz `relationshipTips.js` nem os diálogos, e em português não supõe o gênero do jogador nem o do item (`{item}` sem artigo). Nenhuma fala para o jogador pede resposta.
- Com a opção de hostis desligada, não existe mob hostil nenhum, sem exceção (decisão do dono, 2026-12-24). Não criar exceção no `HostileSpawnGuard` sem ele pedir.
- Data e duração de estação vêm do plano do mundo (`SeasonPlans`, no `pipinha_society`), nunca do `sub_season_duration`. Chuva ou seca nunca passa de 2 semanas (pedido do dono, 2026-12-24). Texto novo com data usa semanas, sem "early", "mid" ou "late".
- Mob hostil só nasce em caverna (overworld abaixo de y 50, afogado abaixo de y 30) ou em outra dimensão (`surfaceHostileSpawns.js`). Raid, ovo e comando continuam. Drop de mob que só aparecia na superfície sai de baú de loot.
- Dia claro é de 15 minutos: o relógio segura 9 de cada 25 ticks entre os ticks 1300 e 12000 (**a portar** em `sunlitLongerDay.js`, com o tempo lido por `getLevelData().getGameTime()`).

#### Harmonização e KubeJS

- Ao portar ou corrigir uma funcionalidade que já existia na 1.20.1, consultar primeiro o código correspondente da instância `../Society: Sunlit Valley/kubejs/` e preservar seu comportamento na 1.21.1, salvo decisão explícita do dono. Registrar nos docs as diferenças de API e as adaptações feitas; a origem é somente leitura.
- Itens equivalentes de mods diferentes entram nas mesmas receitas, tags e lojas. Todo insumo novo precisa de uso prático.
- Mexeu em loja, seletor, diálogo de NPC ou jar de mod com blocos: rodar `python3 -I tools/pack_tools/check_shops.py` (7 segundos, sem abrir o jogo) e entregar com 0 erros. Se mexeu em diálogo, rodar também `tools/pack_tools/js_harness/run_dialog_shop.sh`. Bloco de construção novo entra nas tabelas de `tools/pack_tools/carpenter_catalog.py`, não direto no JSON.
- Upgrade de ferramenta é na smithing table (template do tier + item base + material), nunca na bancada com moeda. Vale também para os ganchos do Rehooked (`addToolRecipes.js`): madeira -> ferro (template de ferro + barra de ferro), ferro -> diamante (template de diamante + diamante) e diamante -> blaze/ender/vermelho (template de netherite + vara de blaze, olho do ender ou fragmento prismático). As receitas de bancada do mod saem por id em `removeRecipes.js`, para o filtro não pegar as novas.
- Mochila do Sophisticated Backpacks também sobe na smithing table, em `kubejs/data/sophisticatedbackpacks/recipe/`: cobre (engrenagem + bloco de cobre), ferro, ouro e diamante (template do tier + bloco do material) e netherite (template + barra). Usar sempre o tipo `sophisticatedbackpacks:smithing_backpack_upgrade`, nunca `e.smithing`: é ele que ajusta os espaços e mantém o conteúdo.
- Baú, barril, barril limitado e caixa do Sophisticated Storage seguem a mesma regra e o mesmo custo, em `kubejs/data/sophisticatedstorage/recipe/`, com o tipo `minecraft:smithing_transform` (o mod não tem tipo próprio; ele mesmo ajusta os espaços e o conteúdo vai junto nos componentes). Receita de subir nível na bancada fica desligada com `neoforge:false`, inclusive as `double_*`.
- Árvore de materiais (`addToolRecipes.js`): pedra/couro -> cobre (engrenagem) -> ferro; prata é par do ferro (template de ferro) e aço é par do ouro (template de ouro, vem de ferro ou prata e segue para diamante); electrum sai do diamante com o template do Oreganized. Só o primeiro estágio sai da bancada, inclusive lança, faca de cozinha, tesoura da Botania e martelos (Just Hammers e FTB Stuff). Mod novo com ferramenta ou armadura: tirar por id as receitas de bancada dos estágios seguintes em `removeRecipes.js` e encaixar o material nessa árvore. Chumbo não tem ferramenta de material (só o bush hammer, peça única).
- Carne e peixe entram na tag da espécie real (`harmonizeMeatTags.js`): pato, ganso, peru, pelicano e casuar em `c:foods/raw_chicken`; búfalo, bisão e veado em `c:foods/raw_beef`; javali em `c:foods/raw_pork`; cabra e carré de cordeiro em `c:foods/raw_mutton`; peixe branco em `c:foods/raw_cod`, salmão e truta em `c:foods/raw_salmon`, atum inteiro em `c:foods/raw_tuna`. O mesmo vale para os cozidos (`c:foods/cooked_*`).
- Cada ingrediente tem uma família de tags sinônimas na 1.21.1 (`c:foods/x`, `c:x`, `farm_and_charm:x`, `forge:x` que sobrou da 1.20.1, tag do próprio mod), e todas recebem os mesmos itens (`harmonizeFoodTags.js`). Famílias: ovo cru (qualquer ovo de ave, inclusive os grandes e os da Society), ovo frito, cada carne crua e cozida, bacon, carne genérica, cada peixe, peixe genérico, leite pequeno (`society:small_milk`, garrafa), leite grande (`society:large_milk`, balde), qualquer leite (`c:drinks/milk` e afins), queijo, manteiga, e tags que só existiam na 1.20.1 (pão, pimenta, soja, morango, trigo). A família só ganha itens, nunca referência de tag, para não formar ciclo.
- Mod novo de comida: conferir se as carnes, peixes, ovos e leites dele estão em alguma família, e se as tags que as receitas dele pedem estão na lista de sinônimos.
- Prato que pede o item vanilla (`minecraft:chicken`, `minecraft:cod`, `minecraft:egg`, `minecraft:milk_bucket`, `farmersdelight:milk_bottle` etc.) passa a pedir a tag da família, só em receita com pelo menos dois insumos distintos (`normalizeEquivalentItems.js`). Assar, cortar ou moer um frango continuam dando produto de frango. Ovo de pata e de gansa nomeados no bolo de pata e de gansa continuam pedindo o próprio ovo.
- Tag genérica (`c:foods/raw_meat`, `c:raw_meat`) só tem carne de verdade. Inseto, perna de aranha, carne podre, hambúrguer vegano e pratos compostos saem dela.
- Recheio de rolinho de repolho e de asa de morcego é carne vermelha moída, vegetal ou cogumelo, nunca peixe.
- Perna de caranguejo de mod (`crabbersdelight:crab_legs`) e as do Quark valem nos pratos de caranguejo do Quark Delight.
- Mula do Vinery fica fora. No lugar entra a mula vanilla. `spawnWithMules` fica falso, e um `vinery:mule` que entrar no mundo vira mula vanilla com os mesmos dados. Não reaplicar patch no jar da Vinery.
- Carvão, carvão vegetal e blocos deles valem um pelo outro em toda receita. Gelo e cubo de gelo valem um pelo outro só em comida e bebida.
- Receita sem schema no KubeJS 6 (Create, Botania, Let's Do, Youkai etc.) tem o JSON reescrito, porque `replaceInput` não age nela. `replaceInput` só é chamado quando a receita cita o item exato.
- Idioma: a lista só mostra `en_us` e `pt_br`, filtrada por mixin no cliente. Os arquivos de tradução dos mods continuam nos jars.
- Rhino: `const` e `let` dentro de qualquer bloco aninhado (`if`, `try`, `for`), em qualquer função e tipo de script, dão `redeclaration of var`. Declarar no topo da função. Lista completa de armadilhas em [[erros-comuns]].
- Bloco novo com item ou textura de bloco mexida: rodar `python3 tools/pack_tools/item_icons/check_item_icons.py` (com `--fix` quando acusar modelo de item ignorado). No KubeJS 2101 o modelo de item dentro de `.item(...)` de um bloco é ignorado e textura com chave troca o bloco para `block/cube`; detalhes em [[erros-comuns]].
- `Map` e `Set` guardados em `global` podem chegar como lista em outro script. Testar `Array.isArray()` antes de chamar `.get()`. Dado que atravessa scripts vai como texto (`"moedas|porcentagem"`).
- Script de startup roda duas vezes por sessão (cliente e servidor). Script que multiplica preço precisa de flag de idempotência (`global.priceBalanceApplied`).
- `global.extractinatorRecipes` é lista de `{ input, output }`, não `Map`.
- Água purificada mata 5 gotas de sede (`hydration` 10, saturação 1,5), na garrafa e no gole purificado do cantil e do cantil grande. Override em `kubejs/data/legendarysurvivaloverhaul/legendarysurvivaloverhaul/thirst/consumables/` (mesmo caminho do jar do LSO, que vem com 6). Nos cantis, o gole de água comum continua 3.
- Roupa vestível (armadura de pano, chapéu, Curios de vestir) de qualquer mod tem valor de temperatura do LSO em `kubejs/data/<mod>/legendarysurvivaloverhaul/temperature/items/`, na escala do próprio LSO (peça de 0,5 a 3,5; peito maior, bota menor). Lã, suéter, gorro e pele vão em `cold_resistance` (protege do frio); palha, boné, óculos escuros e roupa leve de trabalho vão em `heat_resistance`. Peças equivalentes de mods diferentes têm o mesmo valor (chapéu de palha 3,0, chapéu de chef 1,0). Mod novo com roupa entra nessa tabela na mesma entrega. Fantasia e máscara ficam neutras.
- A temperatura das peças conta na armadura vestida e nos slots do Curios (o próprio LSO soma os dois). O slot do Cosmetic Armor é só aparência e não protege (decisão do dono, 2026-11-20).
- Item quente ou frio (lanterna +1,5, lanterna de alma -1,5, qualquer item com `temperature` no LSO) conta pendurado no slot do Curios e segurado em qualquer mão, uma vez por pilha. O LSO sozinho não conta item de Curios na mão nem a mão secundária; `kubejs/server_scripts/curiosHeldTemperature.js` completa isso e reaplica os modificadores do Curios depois de entrar no mundo (2026-11-21).
- Roupa de qualquer mod veste também no slot equivalente do Curios: cabeça em `curios:head`, peito em `curios:body`, pés em `curios:feet` (`harmonizeClothingCurios.js`, regra automática sobre todo item vestível). Armadura de verdade fica fora: todo item `minecraft:` (couro, cota, ferro, ouro, diamante, netherite, tartaruga, cobre do VanillaBackport), Botania, Create, Aquaculture, Mapperbase e as peças avulsas da lista do script (casca de caracol, bota do Soul Sucker, elmo das marés, mochila do Quark, baldes de madeira). Mod novo com armadura entra nessa lista na mesma entrega. No Curios a peça não dá pontos de armadura, mas conta a temperatura do LSO. Calça não tem slot no Curios.
- Item vestido no Curios é peça a mais, nunca troca o visual da armadura: o `pipinha_curiosfix` desenha a roupa do Curios por cima da peça do slot normal (modelo um pouco maior quando o slot normal está ocupado) e impede o Simple Hats de esconder o capacete quando há chapéu ou chifre no Curios. Só o Cosmetic Armor troca o visual.
- Itens de mesma origem são unificados: canônico Kaleidoscope, depois Farmer's Delight, depois `society:`, depois addons do FD, depois o resto. Item que o pack remove nunca é canônico. Toda comida e bebida com gêmeo em outro mod converte, mesmo sem Kaleidoscope (mirtilo vira `society:blueberry`); só sementes e flores ficam apenas na tag. Mod novo com comida entra no mapa na mesma entrega, e missão, bounty e cardápio sempre pedem o canônico (2026-12-22).
- Botões de mouse do JEI ficam sem tecla. Os lookups de receita e uso ficam só em R e U.

- Cavaleiro anima na montaria pelo Punchy Moves: regras `passenger_state` em `kubejs/assets/punchy_moves/compat/pipinha_riding.json` e clipes em `kubejs/assets/punchy_moves/animations/pipinha_riding.animation.json`, gerados por `tools/pack_tools/riding_animations/make_riding.py` (nunca editar o JSON à mão). Montaria nova de mod entra numa das três listas do script (cavalos, altas e pequenas). Toda regra leva `pose` sentada (sem ela o cavaleiro fica de pé) e `speed_threshold` de 0,122 ou mais (abaixo disso ele se mexe parado). Barco, carrinho, assento e contraption ficam fora.

#### Memória e desempenho
Meta: rodar com 6 GB dedicados, num PC de 16 GB. Os casos que geraram estas regras estão em `decisions.md`, 2026-12-25.
- **Conteúdo em massa carrega sob demanda**: modelo, animação ou textura que vem às centenas não fica pronto na memória. Modelo novo de comida entra no namespace `food` (`assets/food`), que já é lido só quando a comida aparece (`LazyFoodModels`).
- **Receita gerada só quando muda algo**: mod que multiplica receitas (planta x solo x bandeja, por exemplo) tem as combinações de mesmo rendimento filtradas no datapack `moonlight-global-datapacks/zzz_pipinha_memoria`. Antes de filtrar, conferir que toda planta ou item continua obtenível.
- **Avanço de receita desbloqueada não entra**: só alimenta o livro de receitas vanilla, o EMI não usa, e o mesmo datapack já os filtra.
- **Tag grande em muitas receitas custa caro no EMI**: cada receita lista todos os itens da tag. O `EmiStackPool` junta as cópias iguais, mas não as que têm quantidade, chance ou componentes próprios; nessas, preferir tag pequena.
- **Recurso gerado fica em disco**: mod que gera recursos ao abrir (Every Compat, Moonlight) usa `CACHED`, não `ALWAYS`.
- **Cache de mod nosso tem fim**: mapa ou lista estática é esvaziada quando o evento, o mundo ou o recarregamento acaba, e nunca guarda o objeto do evento.
- **Entrou ou atualizou mod**: contar receitas, modelos e blocos que ele traz. Se for EMI, ModernFix, Blueprint, Punchy, GeckoLib ou KubeJS/Rhino, conferir as linhas `[memFix]` no log: as correções são `required: false` e param de valer sem erro visível se o mod mudar por dentro. A do KubeJS não escreve no log.
- **Medir antes de concluir**: heap vivo é o que sobra depois do `Pause Full` no `pipinha-gc.log`; `logs/mem/*-heap.txt` diz quais classes ocupam; `[ramWatch]` no `latest.log` mostra a RAM do PC. Baixar o `-Xmx` sem reduzir o heap vivo piora as travadas.
- **Argumentos de Java somem do perfil**: o `javaArgsOverride` do CurseForge já voltou a `null` mais de uma vez, sem causa conhecida. Conferir antes de medir.

#### Mods fora do pack

- Mod desativado não volta sem registro em `decisions.md`.
- Saíram em 2026-11-12: Botania, Splendid Slimes e Splendid Cogs.
- Ficam na lista "fora" da migração: Radium, Sodium Options API, Create: Extra Gauges, Redecorate, Farmer's Cutting: Quark e PowerfulJS.
- Os mods da 1.20.1 que saíram antes (V-Minus, JourneyMap, JMI, Xaero's World Map, ConstructionSticks, animal_pen, Better Days) e as regras que dependem deles estão em `## Anotações`.
- Not Enough Animations saiu e foi trocada por Punchy Moves (2026-11-11).

#### Protocolo de mods (entrada e saída)

- Vale para todo jar que entra, sai, troca de versão ou vira `.jar.disabled` em `mods/`, seja pelo dono ou pelo agente. O hook local `.claude/hooks/mods_drift.py` avisa no prompt quando `mods/` e `mods_instalados.tsv` divergem.
- Troca só de versão atualiza a linha do jar em `docs/migracao/mods_instalados.tsv` e registra em `history.md`; menu inicial e textos do pack só mudam se o jogador perceber diferença.
- Primeiro o jar é conferido sem abrir o jogo: `unzip -t`, `META-INF/neoforge.mods.toml` (mod id, versão, dependências, lado cliente ou servidor), `python3 -I tools/modcheck/ranges.py mods 21.1.265` e `python3 -I tools/modcheck/mixscan.py mods`. Se o dono já jogou depois da troca, o `logs/latest.log` mostra o mod no Mod List e sem erro.
- Na saída, antes de tirar o jar, procurar quem depende dele (outros `neoforge.mods.toml`) e os usos do namespace em `kubejs/`, `config/`, quests e lojas, para não deixar receita, loja ou missão quebrada.
- A lista de jars fica em `docs/migracao/mods_instalados.tsv`: linha nova com origem `novo_1.21.1` (mod) ou `dependencia_nova` (biblioteca), ou linha removida. O mod que existia na 1.20.1 também tem o status atualizado em `docs/migracao/mods_1.21.1.tsv`.
- As contagens de jars acompanham a lista: `docs/context/INDEX.md` (linha do `mods_instalados.tsv`), `docs/migracao/PLANO.md` (status de F0 e F1) e `state.md` quando cita o total.
- O menu inicial é o changelog do FancyMenu, só em português e inglês (decisão do dono): `config/fancymenu/assets/changelog_pt_br.markdown` e `changelog_en_us.markdown`. Mod que entra ganha uma linha em "Novidades" (New); mod que sai vai para "Saiu" (Removed) e perde a linha de "Novidades" se tinha uma.
- A linha do changelog segue o tom do pack: `+ Nome do Mod: o que ele traz para quem joga`, sem versão e sem jargão de mod. Bibliotecas e mods sem efeito visível para o jogador não entram no menu.
- Mod de destaque entra também nos parágrafos de apresentação do `README.md`, do `READ_FIRST.txt` e do `READ_FIRST_PT-BR.txt`; mod que sai é tirado desses textos se estava citado.
- Mod com teclas novas: depois que o dono abrir e fechar o jogo, regenerar o `atalhos.md` com `python3 tools/pack_tools/restore_options.py --md`. O `options.txt` não é tocado sem pedido do dono.
- Mod novo passa pela harmonização: itens equivalentes nas mesmas tags, receitas e lojas, e as configs de compat que já cobrem os vizinhos (`config/everycomp-entries.toml`, `config/jei/client/recipe-category-sort-order.ini`, `config/sophisticatedcore-common.toml`, `soundBlacklist` em `config/SoundPhysicsPerfected.json5`), como na leva de 2026-12-14.
- Toda entrada ou saída de mod ganha registro datado em `decisions.md` (pedido, mods com versão e mod id, dependências, menu inicial, verificação, como reverter), uma linha em `history.md` e, se muda o que está implementado, `state.md`.
- O relatório ao dono diz o que foi conferido e como, e lista o que olhar no jogo: o mod carrega, o texto novo aparece no menu inicial e as receitas ou lojas ligadas a ele funcionam.

## Anotações

> Adaptação do arquivo de convenções da 1.20.1 (553 linhas). Regras que dependiam de mods que não existem na 1.21.1 foram removidas, como listado abaixo.

**Dropadas por dependerem de mod que saiu do pack:**

- Regra de mapa duplo (JourneyMap, JMI, Xaero's World Map), dependente de mapa ativo; o FTB Chunks é o único mapa.
- Regra de `animal_pen` e de `ConstructionSticks`.
- Regra do V-Minus (recarga por dimensão): a causa era o próprio mod.
- Regra de Botania (receitas e Cluttered) e de Splendid Slimes e Splendid Cogs.
- Regra de Better Days: o mod não estava instalado, e `config/betterdays-*.toml` era só resíduo.
- Regra de Not Enough Animations em terceira pessoa, trocada por Punchy Moves.

**Ainda em aberto:**

- As regras de regen para o save convertido (F9) ainda não foram revalidadas na 1.21.1.
- Os itens **a portar** precisam de porta antes de valer, e a lista está em `state.md`.
- `farmersdelight:fried_egg` vende por 20 em `globalRegistryExtraPrices.js`, mas pela regra seria 5.
- Immersive Eating: confirmar se continua no pack antes de portar as animações de comida.

Data da regra: 2026-10-03 (regen), 2026-10-06 (baús, hortas), 2026-11-11 (claims e regen estrito), 2026-11-18 (animais para dentro dos claims).
