# Estado atual

O que está pronto, em andamento e pendente na migração para a 1.21.1. O plano completo e as fases F0 a F11 estão em `../migracao/PLANO.md`. O progresso detalhado, launch por launch, fica em `HANDOFF.md` na raiz da instância.

## Alto nível

A migração saiu da fundação e entrou na reta final. A instância 1.21.1 (NeoForge 21.1.265, KubeJS 2101, **488 mods** no Mod List (483 no log de 2026-12-15, mais BOP e Better Caves; 6 jars entraram em 2026-12-19, e o `pipinha_lostcityfix` em 2026-12-21), **449 jars** hoje (em 2026-12-28 entraram os 8 MOAdecor, o Beyond Outdoors e o This Rocks!; o Distant Horizons saiu em 2026-12-24 e voltou em 2026-12-25), depois da troca de 2026-12-23, em que entraram 10 e saíram 6, e do C2ME em 2026-12-24, dia em que o Sound Physics Perfected também substituiu o Sound Physics Remastered) abriu com boot limpo em 2026-11-12, e desde então o trabalho é converter conteúdo: **configs**, **dados**, **scripts KubeJS**, **quests**, **Lost Cities**, **save** e **menu**. A razão do pack existir nesta versão é o **Create Aeronautics**, que não tem versão para 1.20.1; o pacote completo (Aeronautics, Simulated, Offroad), o **Aeronautics Camera Sync** e o **Sable** já estão em `mods/`. Em 2026-12-19 o barco inicial das Ilhas Flutuantes ganhou escadas que ficam no ar (Quark) e a lista de itens do EMI, que falhava no carregamento, passou a carregar (`pipinha_emifix`, em teste).

O grosso do código já foi convertido. O port estático do **KubeJS** fechou em 379 de 379 scripts com sintaxe Rhino válida (commit `10f2eb5e`), e os launches seguintes serviram para caçar o que só aparece em execução: formato de receita 1.21, ciclo de tags, loot com LootJS 3.7, ids de mods renomeados, itens do mod `society` que não existem mais. Cada launch gerou um lote de correções e um commit na branch **1.21.1**; desde 2026-11-20 a própria pasta da instância é a worktree.

O **save** "Solito solamente" foi convertido em cópia, com a origem intacta por md5, e o **validator** passou. Como o dono reinstalou o **Botania** (via Botania Revived, mesmo mod id) e o port do **Fantasy's Furniture**, o save foi refeito sem as linhas desses dois no mapa de ids. O que falta de verdade é: abrir o jogo uma vez para ler `logs/kubejs/*.log`, fechar **F6** (quests) e **F7** (o que o mod `society` fazia), terminar **F8** (Lost Cities), e então **F10** e **F11**.

Do lado dos mods, o quadro mudou bastante em 2026-11-13. Saíram **Splendid Slimes** e **Splendid Cogs**, sem port. Voltaram **Botania** e **Botania Seeds** (as 16 sementes recriadas em KubeJS). Entraram os sucessores escolhidos pelo dono: **Redecorate** no lugar do Re:Deco, **Redomesticate** no lugar do Domestication Innovation, **Quartz Arsenal** no lugar do Refined Storage Addons, **Youkai's Homecoming**, **Fantasy's Furniture** e **Sunrise Gardening** no lugar do Sturdy Farmland.

Entre 2026-11-16 e 2026-11-20 o dono adicionou mais quatro mods, e a instância ficou com **388 jars**. **Let it Walk!** traz máquinas que andam para o Create, com pernas, pés e controles de piloto movidos pela física do Sable, e o **Let it Walk: Remote Control** é o controle de mão que pilota esses andadores à distância depois de ligado aos controles de bordo. **Create Waystones Integration** deixa as contraptions do Create carregarem **waystones**: em movimento a pedra recusa teleporte e, ao montar de novo, continua funcionando no lugar novo com o mesmo nome. **FTB Stuff & Things** traz máquinas e blocos pequenos: martelos e auto-martelos, peneiras (sluice), geradores de pedregulho e basalto, blocos comprimidos, ferro fundido, jarros e barris. A lista completa de jars está em `../migracao/mods_instalados.tsv`.

Em 2026-12-13 e 2026-12-14 o dono trouxe uma leva de **construção e decoração** (14 mods novos, 16 jars com as dependências, **420 jars** hoje): **Chipped** e **Rechiseled** (com `Rechiseled: Chipped` e `Rechiseled: Create`) para variantes de blocos (desde 2026-12-16 o Every Compat não gera mais variantes deles para madeiras de outros mods, ver `decisions.md`), **Create: Hydroponics**, **Create: Interiors**, **Macaw's Furniture**, **Storage Delight**, **Kaleidoscopic** (blocos nas cores dos corantes), **Terrain Slabs**, **Rustling Leaves**, **Seamless Sleep**, **Punchy! x Tiny Takeover** e **Sophisticated Backpacks Create Integration**, mais **Athena** e **JinxedLib** de dependência. Na mesma sessão ele ligou o **Iris com o shader Complementary Reimagined**, subiu o **Distant Horizons para raio 100** e deixou **38 resource packs** ativos; o estado virou o padrão em `options.txt`, `options_canonical.txt`, `packs_canonical.txt` e `atalhos.md` (ver `decisions.md`, 2026-12-14).

Em 2026-12-14 ele trocou o **Lithosphere** pelo **Terralith 2.6.2**: o jar do Lithosphere foi renomeado para `.jar.disabled` e o Terralith entrou com o Lithostitched 1.8.1 que já estava no pack. O `Solito solamente` foi regenerado no modo estrito (47 chunks preservados, 10.869 apagados; backup `saves/Solito solamente backup-antes-regen-terralith-1.21.1-2026-12-14.zip`) e os chunks mantidos foram convertidos da altura 576 do Lithosphere para os 384 do Terralith (`height_576_to_384.py`), sem perder bloco. O spawn e o resto do mundo agora são Terralith; a base fica nos claims antigos, com costura na borda (ver `decisions.md`, 2026-12-14). Um novo regen em 2026-12-17 (sobre o estado já Terralith e já subido) apagou os 3.083 chunks regenerados desde então.

Em 2026-12-16 a base do `Solito solamente` (19 chunks mantidos) subiu **18 blocos** com `tools/pack_tools/shift_kept_chunks.py`: a cidade nova do Lost Cities em volta nasceu nos níveis 2 e 3 por causa do terreno mais alto do Terralith, e a base estava no nível 0. O chão da base agora fica em Y 89 (ver `decisions.md`, 2026-12-16). Falta o dono entrar e olhar as bordas.

Em 2026-12-17 o `Solito solamente` foi regenerado de novo no modo estrito (jogo fechado): 47 preservados, **3.083 apagados**, backup `saves/Solito solamente backup-antes-regen-cidades-1.21.1-2026-12-17.zip`. Assim o terreno novo em volta já nasce com as regras de cidade de 2026-12-16 (sem horta e sem posto de gasolina; a raridade das cidades não muda neste save, que ficou com o sorteio antigo por `enabled=false`). A base manteve a subida de 18 blocos (chão em Y 89). Aguarda o dono entrar e conferir as bordas e as cidades.

Em 2026-12-15 o dono trouxe uma leva de **geração de mundo**: **Biomes O' Plenty**, **Oh The Biomes We've Gone** e **YUNG's Better Caves**, com TerraBlender, CorgiLib e Oh The Trees You'll Grow de dependência (**427 jars**). As madeiras e frutas novas seguem as equivalentes do pack (preço no Shipping Bin, troncos crus, extrator de seiva, tronco de cogumelo, desidratador, conserva, barril de vinho) e as mudas crescem o ano todo; o Every Compat continua sem os módulos do Chipped e do Rechiseled (ver `decisions.md`, 2026-12-16).

## Baixo nível

```py title:Fases
F0 = "concluída (2026-11-11)"          # instância nova no CurseForge
F1 = "concluída (2026-11-11, boot limpo em 2026-11-12)"  # 364 jars
F3 = "concluída, com sobras"           # configs mescladas; relics e ~100 'manual'
F4 = "concluída, com sobras"           # dados no formato 1.21; 988 JSON para a F8
F5 = "port estático pronto (379/379)"  # falta ler os logs do dono
F6 = "em andamento"                    # 30 capítulos, ícones restaurados
F7 = "em andamento"                    # society: VillageLoot, EmbersTextAPI
F8 = "em andamento"                    # paletas e loot prontos; perfis e estruturas faltam
F9 = "cópia convertida, validator PASS"# refeita após Botania, Fantasy's Furniture e Sunrise
F10 = "em parte"                       # packs pesados disponíveis mas não selecionados (2026-12-13); menu já existe, falta fechar a lista
F11 = "em parte"                       # main virou a 1.21.1 (2026-11-21); Modpack.zip novo pendente
```

```py title:Ambiente
minecraft = "1.21.1"
neoforge = "21.1.265"
kubejs = "2101"                        # Rhino 2101; proibido const/let no topo de bloco
render = ["Sodium", "Iris"]            # Sodium preso no 0.8.13 até sair o Veil 4.5.3 (decisions.md, 2026-12-13)
shader = "Complementary Reimagined r5.6.1 + Clrwl 1.0.5"  # ligado no Iris (dono, 2026-12-13)
distancia = "Distant Horizons 3.3.3"   # raio 200; voltou em 2026-12-25 a pedido do dono
packs = 52                             # resourcePacks do options.txt (atalhos.md)
menu = "FancyMenu 3.9.1"
aeronautics = "bundled 1.3.3"          # + aero_cam_sync 1.4.0 + sable 2.0.6 + veil 4.3.2 (jarjar do Sable)
memoria = 6816                         # minecraftinstance.json; args de Java repostos em 2026-12-25, ver decisions.md
```

```py title:Ferramentas
tools = ["modcheck", "configport", "dataport", "kjsport", "lcport", "pack_tools", "questport", "saveport"]
rerun_forbidden = ["tools/kjsport/mechanical.py"]   # regenera do OLD e apaga o port manual
rerun_careful = ["tools/dataport/port_data.py"]     # não conhece renomes de pasta de mod
tag_cycle_scanner = "python3 tools/dataport/tag_cycles.py ."
```

```py title:RenomesDeMod
# Aplicados no pack, nos dados e no id_map do save
miners_delight = "miners_delight -> minersdelight"
largemeals = "largemeals -> large_meals"
domesticationinnovation = "domesticationinnovation -> redomesticate"
numismatics_utils = "numismatics_utils -> numismaticsutils"
bonsaitrees3 = "bonsaitrees3 -> bonsaitrees4"        # pareamento fraco
sturdy_farmland = "dew_drop -> sunrisegardening"
redeco = "redeco -> redecorate"
crabbersdelight = "crabbersdelight *_kebob -> *_kebab"
vinery = "vinery *_crate -> *_bag, cherries -> cherry"
trials = "trials:* -> minecraft:*"
```

```py title:FuncoesDesligadas
# Sem API equivalente no KubeJS 7 ou sem mod na 1.21.1; o dono foi avisado
maxDamage = 21                          # 21 itens em modifyItems.js sem maxDamage/digSpeed/attackDamage
minimap_heads = false                   # FTB Chunks sem EntityIcons
noSneakEating = false                   # bloqueio de beber fluido agachado
hay_golem_fertilizer = false            # mod ausente
bountiful_role_tag = false              # Bountiful 8 usa componentes
fish_pond_clipboard = false             # escrita na prancheta do Create
dew_drop_fertilizer = false             # virou Sunrise Gardening
```

```py title:SaveConvertido
origem = "saves/ intocado, md5 conferido"
convert = "tools/saveport/convert_save.py"   # scan + dry-run antes da cópia real
validator = "PASS 7/7"
removidos = ["verdantvibes", "splendid_slimes", "species", "balloonbox", "meadow sheep_cheese_block/inky_wool"]
sturdy_farmland = "terra arada -> farmland, aspersores -> ar"
```

#### Regras de negócio

- Toda decisão de conteúdo passa por `../context/decisions.md`; decisão nova do dono entra datada e com o porquê.
- Commit e push na `main` (a 1.21.1 desde 2026-11-21), sempre por unidade fechada; a branch `1.20.1` não é tocada.
- O agente não roda o jogo nem cliente headless. Verificação leve é jar, dado, grep e `logs/latest.log`.
- `options.txt`, atalhos, idioma, escala de GUI e resource packs só mudam quando o dono autoriza.
- Nenhum arquivo de dados `meadow:` pode usar um id da lista antiga do `DataFixerMixin`, senão duplica receita e derruba a criação do mundo.
- Tags do pack nunca incluem `#forge:x` quando o jar do mod cria a ponte `forge` para `#c:x`, porque fecha ciclo e derruba todo o `ServerEvents.tags`.
- Receita nova ou convertida entra por `global.toRecipe121` (em `000_recipe121.js`) e testa `Item.exists` antes de registrar.
- Item do pack que some da 1.21.1 sai da receita, da loja e da quest; se tem equivalente instalado, o equivalente entra no lugar.
- Renome de namespace de mod exige três passos: pack, `kubejs/assets` e `tools/modcheck/namespace_renames.tsv`.
- Não rodar `tools/kjsport/mechanical.py` de novo, e rodar `port_data.py` só sabendo que ele recria pastas com os nomes antigos.
- Loot usa LootJS 3.7: `addTableModifier`, `addTypeModifier`, `addBlockModifier` e `customAction` no lugar de `apply`.
- Todo baú de loot passa por `loot/chestRulesLoot.js` (básico fora das cidades, moedas, cosmético (qualquer item de Curios ou de slot de armadura) em 30% dos baús desde 2026-12-22, por tipo desde 2026-12-24 (45% roupa, 35% acessório, 20% chapéu), sem repetir peça para o mesmo jogador desde 2026-12-30, 1 ou 2 bolas de slime em 25% dos baús desde 2026-12-30, bônus de quem tem metade da árvore de profissão), desde 2026-12-16; aguarda teste do dono.
- Todo container gerado tem loot desde 2026-12-22: sem limite por andar, e os vazios ganham tabela pelo contexto em `loot/emptyContainerLoot.js` (log `[lootFill]`); aguarda teste do dono.
- Cidades do Lost Cities sem farmland nem horta desde 2026-12-16 (`towns/no_farmland.py`): vale para chunks gerados depois disso; cidades já geradas nos saves só mudam com o regen. Aguarda teste do dono.
- Cidades do Lost Cities sem posto de gasolina desde 2026-12-16 (citystyles `vila`, `centro`, `industrial`, `hoteis`): vale para chunks gerados depois disso; postos já gerados nos saves só saem com o regen. Aguarda teste do dono.
- Fora das cidades, desde 2026-12-22, o Lost Cities só gera casa solta de 1 chunk e rara (uma a cada ~630 blocos no Padrão), sem grupos (`towns/countryside.py`); vale para chunks novos. Aguarda teste do dono.
- Cidades do Lost Cities raras desde 2026-12-16 (`pipinha_cityspacing`): mundo novo tem uma cidade perto do 0,0 e as outras a pelo menos 2000 blocos de borda a borda, também nas Ilhas Flutuantes desde 2026-12-19; saves que já existiam ficam com o sorteio antigo.
- Tipo de mundo Ilhas Flutuantes desde 2026-12-16 (`moonlight-global-datapacks/pipinha_ilhas`, perfil `pipinha_ilhas` do Lost Cities, levitite e Âncora Celeste na Artesã). Desde 2026-12-24 é o único tipo da tela Criar Mundo, e o jogador começa no convés do barco inicial (`islandStartBoat.js`, log `[islandboat]`), no lugar do kit de levitite; as missões do barco inicial, no Capítulo I, ensinam a cuidar do primeiro barco, ajuste por ajuste; a trilha do piloto automático fica no fim do III. Aguarda teste do dono. Água desde 2026-12-17: lagos e lagoas (mais em brejo e bioma úmido, nenhum em bioma seco), poças nas cavernas, nascentes que caem pela borda e cascatas do fundo, só no mundo de ilhas. Calibrado só por simulação; aguarda o dono criar um mundo e testar. Desde 2026-12-25, em mundo novo: ilhas massivas, arquipélagos e vazios de milhares de blocos, com 312 climas em 13 aparências desde 2026-12-30, uma por ilha (ver `decisions.md`); o save `Floating Islands` guarda o formato anterior num datapack próprio. O mapa de teste `Floating islands` foi regenerado do zero em 2026-12-18 com esse layout (seed e nome mantidos, backup `saves/Floating islands backup-antes-regen-1.21.1-2026-12-18.zip`), aguardando o dono abrir.
- Casas, torres e ruínas do Moog's e `society:*` aceitam até 10 blocos de desnível nas Ilhas Flutuantes desde 2026-12-30 (`pipinha_cityspacing`): mais construções quanto maior a ilha, só em chunks novos. Aguarda teste do dono.
- Vazio das ilhas: bioma Vácuo, sem clima nem estação e com o Distant Horizons a pelo menos 500 chunks (2026-12-26), e mar de fumaça abaixo do jogador, com o fundo das ilhas quase invisível e sem água nem lava caindo (2026-12-26, no lugar da névoa lisa de 2026-12-24, que segue como opção); item vindo de um jogador que cai 5 blocos sobre o vazio volta e flutua ao lado do jogador com fogo azul (2026-12-26), e morador que cai ou some volta para a casa dele (2026-12-25). Aguarda teste do dono.
- Moradores (2026-12-25, `pipinha_skybound`, pacote `npc`): visitam o ofício, só a bordo de contraption, do Sable ou do Create em movimento (desde 2026-12-31), abrem espaço na hora quando o jogador para a até 2 blocos (na bancada e no timão também; nunca com diálogo ou loja aberta), não ficam parados em porta ou portão, são animados pelo Punchy Moves, a Haruna segura o timão, a Maria monta em cavalo domado e se abaixa ou se estica para o carinho, e os outros trabalham com o corpo todo (2026-12-30, `../animacoes-personagens.md`). Aguarda teste do dono.
- Lojas (2026-12-25): armazenamento no Mercado, impressora e peças de addons do Create na Artesã, vitrines e enfeites da estação no Carpinteiro, roupas da estação na Pastora, peças de navio na Pescadora, equipamento de viagem na Guilda e desconto com o preço antigo riscado. Aguarda teste do dono.
- Mochilas, baús, barris e caixas de shulker sobem de nível na smithing table (2026-12-24). Desde 2026-12-30 também o cantil, casacos do LSO, geradores do FTB Stuff, porta e alçapão de irídio e varinha de netherite. Aguarda teste do dono.
- Script de startup roda duas vezes por sessão, então preço e contador precisam de flag de idempotência.
- Texto para o jogador é em pt-BR; código e comentário em inglês.
- Roupa de mod novo ganha valor de temperatura do LSO na mesma entrega (ver [[conventions]], Harmonização).
- Animal de mod novo ganha doma na mesma entrega: caixa no `tools/pack_tools/pet_guide/content.json` e, se for de fazenda, cão, gato ou bicho pequeno, entrada em `tame_by_petting`; senão, grupo em `taming` (quando não tem doma própria). Depois `build_pet_guide.py` (ver [[decisions]], 2026-11-20 e 2026-11-25).
- Doma por carinho (2026-11-25): 65 animais de fazenda, cães, gatos e bichos pequenos são domados com um clique de mão vazia (`petTaming.js`), sem a doma por item; montarias e bichos grandes mantêm a doma própria. Diagnóstico `[SOCIETY] pet-tame` ativo até o dono confirmar no jogo.
- Carinho e corações para todo animal domado (2026-11-25): domado fora das tags de pet e husbandry passa a ganhar carinho diário e HUD de corações; o clique de mão vazia depois do carinho do dia mostra os corações. Falta o dono confirmar no jogo (besouro e lobo).
- Progressão por afeição em todos os animais (2026-12-26): atributos, efeito no dono, achados e minério da pedraruga; aguardando o dono testar no jogo.
- Comandos e montaria para todo domado (2026-11-26): clique de mão vazia do dono troca seguir/ficar/passear em 82 animais (montarias, allay e músicos do Fauna and Orchestra fora); quem segue some ao montar e volta aos pés ao descer ou teleportar. Falta o dono testar no jogo.
- Todo texto novo (menu, quests, docs) sobre o pack de origem se resume à linha de crédito de rodapé, sem outras menções.
- Skills do Puffish (2026-11-21): nós espelho dos 25 livros na árvore própria e reaplicação dos comandos das skills no login e no desbloqueio (`skillPerkSync.js`); aguardando o dono testar no jogo.
- Roupa de mod novo entra nos slots do Curios por regra automática em `harmonizeClothingCurios.js` (2026-11-21); armadura de verdade fica fora. A peça no Curios dá os mesmos atributos do slot de armadura (2026-12-30, `pipinha_curiosfix`); aguardando o dono testar.
- Lanterna (ou qualquer item que dá luz) num slot do Curios ilumina o jogador como se estivesse na mão, pelo `pipinha_curiosfix` com o Sodium Dynamic Lights (2026-12-16); aguardando o dono testar. A partícula de fogo que o dono vê com a lanterna ainda não tem origem conhecida: o rastreador temporário `[CuriosFix/Particles]` registra no `latest.log` quem cria partículas no corpo do jogador.
- Item de Curios no corpo (2026-12-26, `pipinha_curiosfix`): broches, brasões e pingentes do Botania ficam por cima da roupa, a lanterna pende na frente do cinto, e slot escondido tem ponto vermelho no canto; aguardando o dono testar.
- Roda do Curios (2026-12-24, `pipinha_curiosfix`): segurar o Alt esquerdo a pé e sem usar nada abre a roda com os itens equipados (ferramentas primeiro, 6 por página, sem vazios, sem a coluna cosmética e sem os slots de roupa `head`, `body`, `legs` e `feet`); soltar em cima de um item põe ele no slot selecionado da hotbar (desde 2026-12-30, item comum que estava nele vai para um espaço livre do inventário, e item da roda é substituído), sem tirar do slot do Curios (como a toolbox do Create). As duas pontas guardam o mesmo item e ficam travadas (`HandLinks`), e o slot da hotbar ganha a marca vermelha da toolbox (`HotbarMarks`, 2026-12-30); com ao menos um deles na hotbar, na mão ou não, o centro da roda ganha o botão de devolver todos depois de 0,25 s: soltar o Alt sem mover o mouse devolve. Os 6 slots `tools` aceitam qualquer item e só guardam: ficam inativos no Curios, sem efeito, luz nem desenho no corpo. O Alt também é da lista de habilidades do Relics e do Free Look do Shoulder Surfing, que a pé cedem para a roda. Aguarda teste do dono.
- Mob hostil só nasce em caverna ou outra dimensão: `surfaceHostileSpawns.js` barra na superfície do overworld o que vier de patrulha, cerco, estrutura ou mod (2026-11-21).
- Preços do Create na Artesã (2026-11-26): `tools/artisan_shop/create_prices.py` calcula pela receita sobre 2 vezes o valor de venda, ignorando a trava de netherite só na loja; ao mexer em receita do Create ou dos addons, rodar `--out`, conferir e depois `--write`.
- Opção de diálogo que abre loja ou seletor usa `dialogshop shop|selector <id>` (2026-11-26), nunca `openshop` direto. A loja abre 4 ticks depois da opção, por cima da entrada vazia `end`. Diálogo não pausa o jogo (`config/dialog-common.toml`, `isPauseScreen = false`), fala de profissão termina como a conversa do dia e o avanço com Ctrl reenvia o comando final (`client_scripts/dialogSkipCommands.js`, 2026-12-22, aguarda teste do dono). A chave no JSON é `commands` (SVDialog 1.6); `command` é ignorada.
- Profissões que mudam o jogo (2026-12-19): implementado, aguarda teste do dono.
- Ferreiro e Catador (2026-12-27): implementados, sem commit, para o próximo patch; aguardam teste do dono. Exige reiniciar o jogo.
- Vilas de villagers com até 9 tentativas de lugar no Structurify (2026-12-22, sets de vila vanilla, BWG, Windswept e Terralith): vale para chunks novos, aguarda teste do dono.
- Cavaleiro com movimento na montaria (2026-12-22): galope com sobe e desce e corpo inclinado (cavalos, burro, mula), balanço lateral (camelo, lhamas, elefante, girafa) e trote curto (porco, strider, frostbiter, cochonilha), respiração parado e inclinação nas curvas e rampas. Aguarda o dono olhar no jogo.
- Waystone no centro de cada bioma (2026-12-22): `biomeWaystones.js` e `biomeWaystonesPlace.js` (fila em `startup_scripts/forgeEvents/biomeWaystonesChunks.js`) põem um waystone por região de bioma, no centro ou dentro da estrutura de superfície da região, na variante do bioma; registro em `pipinhaBiomeWaystones` no persistentData do overworld, log `[biomeWaystones]` (BWS_DEBUG ligado). Implementado, aguarda teste do dono.

- Conector de Corda e Guincho de Corda seguram até 3 cordas cada (2026-12-27, `pipinha_skybound`, pacote `rope`); a mais nova sai primeiro na tesoura/quebra e o guincho recolhe todas. O primeiro jar quebrava o NBT por causa do DFU 6.0.8 na compilação (cordas antigas do save de teste se perderam; backup de 16:00 íntegro); `build.sh` corrigido e jar recompilado contra o DFU 8.0.16. Aguarda teste do dono.
- Contraptions do Sable e do Create desenhadas de cima no minimapa e no mapa grande do FTB Chunks (2026-12-31, `pipinha_skybound`, pacote `shipmap`): blocos, tamanho e giro reais, no lugar do ícone; com bloco de claim, só a equipe vê; trens ficam com o Create. Não visto no jogo.
- Nome dos biomas no mapa grande (2026-12-30, `pipinha_skybound`, pacote `biomemap`): o servidor prevê os biomas pelo gerador, sem gerar chunk, e o mapa do FTB Chunks escreve o nome de cada mancha, explorada ou não. Não visto no jogo.
- Fumaça do Laço Celeste (2026-12-30, `pipinha_skybound`, pacote `skyloop`): na queda no vazio a fumaça de fogueira toma a tela e engole o personagem (terceira pessoa e outros jogadores), e se abre no alto. Não visto no jogo.
- Busca de item pelos dois nomes (2026-12-30, `pipinha_langfilter`, pacote `search`): com o jogo em português, o nome em inglês também acha o item em todas as buscas. Não visto no jogo.
- Ganchos do ReHooked (2026-12-28, `pipinha_skybound`, pacote `hook`): sem Shift o disparo novo só solta os antigos quando prende (se errar ficam), com Shift os antigos ficam e o jogador pende no meio, e W/S mirando num gancho com 2+ ganchos move o ponto de espera para perto/longe, com a opção `hooks.move_on_rope` nas configurações (padrão ligada) e explicação nas missões. Logs `[hookSwap]` e `[hookMove]`; aguarda teste do dono. Pendurado, o jogador segura a corrente com uma mão e o slot da segunda mão fica travado (2026-12-30). Corda, gancho e ParCool não acontecem juntos, e teleporte solta gancho e corda (2026-12-30, log `[grip]`). Com o paraglider aberto o gancho é lançado, mas não recolhido (2026-12-30, log `[glideHooks]`). Prende em contraption do Sable (log `[shipHook]`) e do Create (2026-12-31, log `[createHook]`). Não visto no jogo.
- Gancho de Pêndulo (2026-12-31, `pipinha_curiosfix`, pacote `pendulum`): o gancho do ParCool balança o jogador, tem slot próprio no Curios (`pendulum_hook`), tecla X e vem na missão "De ilha em ilha". Log `[pendulum]`. Não visto no jogo.
- Cordas (2026-12-30, `pipinha_skybound`): corda nova nasce com a tensão da mais esticada das duas pontas. Não visto no jogo.
- Contraption do Create em tudo que valia só para a do Sable (2026-12-31, `pipinha_skybound`, pacote `hull`): lista do que entrou e do que não coube em `decisions.md`. Não visto no jogo.
- Agachar a bordo de contraption em movimento baixa a câmera (2026-12-30, `pipinha_skybound`, `PoseRoom`). Não visto no jogo.
- Animais de 1 bloco de largura ou mais sobem escadas (2026-12-30, `pipinha_deerfix`, `StairRide`). Não visto no jogo.
- Neve encostada nas slabs, sem camada flutuando (2026-12-31, `pipinha_lostcityfix`, `SnowOnSlabs`). Não visto no jogo.
- Slabs do Terrain Slabs dropam a própria slab, sem Toque Suave (2026-12-30, 50 loot tables em `kubejs/data/terrain_slabs`). Não visto no jogo.
- Missão "Construção de barcos" fora do capítulo Transporte (2026-12-30); "Içar velas" fica no Capítulo II. Não visto no jogo.
- Decoração MOA, Beyond Outdoors e This Rocks! (2026-12-28): textos em pt-BR dos 10 mods, receitas e loot tables legados dos MOA consertados, 224 itens de lã novos na tag de presentes `#society:sheep_products`, 79 móveis e enfeites no Carpinteiro (vitrines sazonais e do dia), containers novos reconhecidos pelo `emptyContainerLoot.js`, dica `home_decor_blend` e textos do menu; aguarda teste do dono.

## Anotações

O que foi feito em 2026-12-24 e 2026-12-25 e ainda não foi visto no jogo?
> A leva de lojas, moradores, vazio, ilhas novas, roda do Curios e cortes de memória. O roteiro do que olhar está no `HANDOFF.md`, e o porquê de cada item em `decisions.md`.
> **Ainda em aberto:** antes de regenerar o `Floating Islands` com o formato novo de ilhas, resolver o Vácuo pintado sobre ilha antiga e a posição da cama a bordo (ver `decisions.md`, "regen mantém a ilha inteira").

O que o dono adicionou em 2026-12-15 e ainda não foi visto no jogo?
> A leva de geração de mundo. BWG, Oh The Trees, CorgiLib e TerraBlender já carregaram sem erro no log de 2026-12-15; BOP e Better Caves entraram depois. Falta abrir o jogo com os 6, criar um mundo novo e conferir biomas, cavernas, preços das madeiras e frutas novas e o extrator de seiva num pinheiro do BOP/BWG.

O que o dono adicionou em 2026-12-13 e ainda não foi conferido a fundo?
> A leva de construção e decoração (Chipped, Rechiseled, Create: Hydroponics, Create: Interiors, Macaw's Furniture, Storage Delight, Kaleidoscopic, Terrain Slabs, Rustling Leaves, Seamless Sleep, Punchy! x Tiny Takeover e Sophisticated Backpacks Create Integration) carregou no Mod List da sessão de 2026-12-13, com Athena e JinxedLib de dependência. O `everycomp-entries.toml` já tem as variantes do Chipped, Macaw's, Rechiseled e Storage Delight, e o JEI ordena as categorias novas. Falta o dono conferir no jogo as receitas da bancada de entalhe, as bandejas hidropônicas, os móveis, as folhas caídas e o sono com animação. O shader Complementary Reimagined e o Distant Horizons em 100 também são do dono: se pesar demais, é só baixar no menu do Iris/DH (o padrão em `options_canonical.txt` acompanha). Em 2026-12-14 ele trocou o Lithosphere pelo Terralith; o `Solito solamente` foi regenerado no modo estrito (47 chunks preservados, 10.869 apagados) e os chunks mantidos foram convertidos de 576 para 384 blocos, mas ainda não há log de sessão com o Terralith. Em 2026-12-17 o save foi regenerado de novo (47 preservados, 3.083 apagados) para o terreno novo já nascer com as regras de cidade sem horta e sem posto. Falta o dono entrar no `Solito solamente` para conferir a borda dos claims, as cidades, o spawn novo e se o log não reclama de seção/altura; um mundo de teste limpo também ajuda a ver os biomas.

O que foi feito em 2026-12-13 e ainda não foi visto no jogo?
> O Quadro de Recompensas volta a gerar contratos. A 1ª tentativa (commit de 2026-12-13) falhou ao gravar o decreto: `ItemStack#set` + `DecreeData` morre no conversor JSON do KubeJS (`Unsure how to convert 'DecreeData(...)' to JSON!`, visto no `kubejs/server.log`), e o quadro seguiu vazio. Agora o componente é escrito direto no NBT (`components -> bountiful:decree_data -> ids`), os papéis vencidos saem da lista do `bounty_inv` e o recuo do `lastUpdated` continua. No `Solito solamente` o quadro da base ainda está com `armorer`; o primeiro clique deve mostrar os contratos e escrever `[bountyboard] decree set to <profissão|estação>` no log.

O que foi feito em 2026-11-29 e ainda não foi visto no jogo?
> Sunrise Gardening 1.4 (quebra de planta, colheita no clique e Ultimine sobre solo arado voltam a dropar), waypoints da 1.20.1 de volta no mapa do Solito (10, mais o "Revisitar aqui"), config do LSO da 1.20.1 ativo (correr não aquece mais), as 7 máquinas da Artesã sem a trava da Sala da Caldeira, `dialogshop` com log `[dialogshop]` e nova tentativa, e ModernFix com `dynamic_resources` e `deduplicate_location`.
> **Ainda em aberto:** o frasco vazio (`minecraft:glass_bottle`) parando em 16: nenhum mod nem config do pack muda o stack dele (jars, configs e save conferidos); o script do pack agora fixa 64 e `kubejs/server_scripts/debug/bottleStackCheck.js` loga `[bottlestack]` no login com o limite real de cada pilha; conferir texturas e modelos estranhos depois do `dynamic_resources`; ler `[dialogshop]` na próxima conversa com a Artesã na Feira do Livro.

O que foi feito em 2026-11-20 e 2026-11-21 e ainda não foi visto no jogo?
> Ficou sem teste no jogo: caixas do capítulo "Companheiros" com o propósito de cada animal, doma universal de 61 animais, EMI na crafting station, saída e clique duplo da crafting station, tags de comida, câmera livre montada, roupas no Curios, temperatura segurada do LSO, skills do Puffish, hostis só fora da superfície, porta alta do Dramatic Doors e cidades no modo LEGACY do Lost Cities. O histórico de cada item está em `history.md`.

A migração está perto do fim?
> Sim, no papel. F0, F1, F3 e F4 estão fechadas e a F5 está pronta em modo estático; F6, F7, F8 e F9 andam em paralelo, e F10 e F11 dependem do dono.

O que separa o estado atual da entrega?
> O dono abrir o jogo para o agente ler os logs, fechar as quests e o que o mod `society` fazia, terminar o Lost Cities e refazer o save depois do Botania.

Por que o save foi refeito mais de uma vez?
> Porque cada rodada trouxe decisão nova do dono: Botania de volta, Fantasy's Furniture instalado, Sunrise Gardening no lugar do Sturdy Farmland. Refazer a cópia é barato, a origem fica intacta e o validator confirma.

Por que o Botania voltou se tinha saído em 2026-11-12?
> A remoção partiu de "não há port". Existe o Botania Revived, port não oficial com o mesmo mod id `botania` e todos os ids da 1.20.1. O dono pediu de volta exatamente como era, e o Botania Seeds foi recriado em KubeJS porque não tem port.

O que ainda depende do dono no jogo?
> Ver a câmera do Sable com o Shoulder Surfing 5.3.1, a mana das máquinas do Botania (listener no mod bus), os tooltips de preço e moeda, os textos flutuantes, a chave do carro, as plushies, a aposta da corrida de porcos e as 34 tarefas de quest marcadas como `ftbquests:missing_item`.

O FTB Stuff & Things já conversa com o resto do pack?
> Ainda não. Martelos, peneiras, geradores de pedregulho e blocos comprimidos entraram com as receitas do próprio mod; nenhuma receita, tag ou loja do pack usa esses itens ainda, e o ferro fundido não está ligado às tags de lingote.

Ovo, carne, peixe e leite valem "qualquer um da espécie" nas receitas?
> Sim desde 2026-11-20, pelas famílias de `harmonizeFoodTags.js` e pelos alvos novos de `normalizeEquivalentItems.js` (ver [[conventions]], Harmonização). **Ainda em aberto:** confirmar no jogo; o `logs/kubejs/server.log` deve ter a linha `[sunlit] harmonizeFoodTags:` com o tamanho de cada família, e as receitas de `veggiesdelight:compat/culturaldelight/*` não devem mais aparecer com `is not allowed to be empty`.

**Ainda em aberto:** a prova de que o listener de mana do Botania chega ao mod bus; o Sable com o Shoulder Surfing 5.3.1 (os mixins de compat miram classes renomeadas); o extrusor 1.21, que só aceita blocos laterais, com `blackstone` e `cobbled_limestone` sem substituto escolhido; o Fantasy's Furniture nas paletas, se o port mantiver os ids; os 11 mods próprios a portar; a lista de resource packs na F10; e o ajuste do `export_curseforge.py` antes de gerar o zip.

O que ainda falta decidir com o dono?
> Quatro coisas: **Ainda em aberto:** substitutos de hyper_experience (CEI 2 não tem), sap e aloe_gel (Central Kitchen 1.21 não registra) e o ovo do Species (mod ausente), cujas receitas o guard pula; o vidro da estufa, hoje `minecraft:glass` x24 no lugar do vidro do More Minecarts (reversível, avisar o dono); nomes com a origem (Crystal, Flux, Singing Frog, Market) e o link da wiki; e a F11, que só vai para a `main` e gera Modpack.zip novo com confirmação do dono.

Comida e bebida de mods diferentes viram um item só?
> Sim desde 2026-12-22: todo gêmeo de comida ou bebida vira o canônico ao entrar no inventário, no loot e na saída de receita (`globalCanonicalItems.js`, `canonicalItemSwap.js`, `canonicalItemLoot.js`), e missões, bounties e cardápio pedem o canônico (ver `decisions.md`). **Ainda em aberto:** confirmar no jogo; o `logs/kubejs/server.log` deve ter a linha `[sunlit] normalizeDuplicateItems: N JSON recipes rewritten`.
