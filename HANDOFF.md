# HANDOFF: migração para 1.21.1

O que já foi feito está em `docs/context/history.md` (uma linha por unidade) e o estado atual em `docs/context/state.md`, cuja seção "## Anotações" lista o que o dono precisa testar no jogo. Este arquivo guarda só as decisões do dono que continuam valendo e o que ainda está aberto e não está em `state.md`. Plano completo: `docs/migracao/PLANO.md`. Origem (só leitura): `../Society: Sunlit Valley`.

## Decisões do dono que continuam valendo

- Motivo da 1.21.1: o Create Aeronautics. Sucessores aprovados e instalados: Botania Revived (o Botania voltou como estava na 1.20.1; o Botania Seeds foi recriado em KubeJS), Fantasy's Furniture (port não oficial), Youkai's Homecoming, Redomesticate, Refined Storage Quartz Arsenal, Sunrise Gardening (no lugar do Sturdy Farmland) e Redecorate (no lugar do Re:Deco).
- Splendid Slimes e Splendid Cogs seguem fora do pack (sem port).
- Save "Solito solamente": a cópia convertida é o mundo principal. O original, a 1.20.1 e a `main` não são tocados. "Mapa solo" é só mundo de teste.
- Options e atalhos: só com autorização do dono, e só `key_*` e configs de tecla. A tecla V do Punchy Moves fica sem tecla e não deve ser religada. O dodge do ParCool também fica sem tecla.
- Resource packs: cada zip da 1.20.1 foi trocado pela versão 1.21.1 na mesma posição (autorizado em 2026-11-12).
- Mods próprios: triar um por um. Se o bug ainda existe na 1.21.1, portar para NeoForge ou refazer em KubeJS. Mostrar a lista ao dono antes de portar.
- Identidade: o pack é Pipinha's Village. Só a linha de crédito cita a origem.
- Entrega (F11): a 1.21.1 é a `main` desde 2026-11-21, com commit e push autorizados pelo dono, nunca force-push. A 1.20.1 fica na branch `1.20.1`, que não é tocada. Modpack.zip novo só com confirmação do dono.

## Pendente

### Decisões do dono

- Substitutos sem equivalente: hyper_experience (CEI 2 não tem), sap e aloe_gel (Central Kitchen 1.21 não registra) e ovo do Species (mod ausente). As receitas que dependem deles são puladas pelo guard.
- Extrusor: blackstone e cobbled_limestone seguem sem substituto (já está em `state.md`).
- Nomes de itens com o nome da origem (Crystal, Flux, Singing Frog, Market) e link da wiki (conferir: a wiki pode já estar como "Society Wiki").
- Vidro da estufa: `minecraft:glass` x24 no lugar do vidro do More Minecarts. Decisão reversível, avisar o dono.
- Tapper da wise oak: o item de lótus negra foi reposto ou segue removido? (conferir)
- Itens sem receita a decidir: gnome, quality_washer, mana_sprinkler, relics:blazing_flask, quark:slime_in_a_bucket e conchas do unusualfishmod.
- Itens sem par no save convertido, que somem: verdantvibes (103 plantas), spawner do splendid_slimes, meadow sheep_cheese_block e inky_wool, species, balloonbox e botania:lexicon. Decidir se ficam ou se são trocados.
- Bountiful: quadro de recompensas não restaurado. Potes do Supplementaries (1 item cada) e o texto da prancheta do Create ("No verão, plante cotton, tomate, e wheat") também não (conferir).
- Cinemática: qual cena faltou no pacote do Cinematic Interactions 0.18.30 (o terminal do Tom's já foi refeito).

### Técnico

- Memória, salto súbito de cerca de 3 GB (causa em aberto): ler `logs/mem/*.tsv` e `*-jumpN.txt` da próxima sessão e cruzar com `logs/latest.log` (waystone, `/home`, terreno novo).
- Memória, congelamentos: na próxima sessão jogada, começar por `grep -A 16 "\[ramWatch\]" logs/latest.log` (RAM do PC, o que cresceu, o que o dono fazia e onde o jogo parou). Ver `decisions.md`, "aviso de RAM crítica no log".
- Memória: argumentos de Java repostos em 2026-12-25 nas duas cópias do perfil. Na próxima sessão, conferir se valeram (existe `pipinha-gc.log` novo em `curseforge/minecraft/`), ler `logs/mem/*-heap.txt` e o heap vivo no log de GC e, se couber, baixar o perfil de 6816 para 6144 MB; se não couber, cortar o que o histograma apontar. Ver `decisions.md`, "menos dados parados na memória".
- Memória, segundo corte (2026-12-25): na próxima sessão, `grep memFix logs/latest.log` deve ter as linhas de EMI, ModernFix, Punchy e GeckoLib; comparar o heap vivo no `pipinha-gc.log` com 5,6 GB e o `NativeJavaMethod` do `logs/mem/*-heap.txt` com 1,16 milhão. Se o vivo ficar abaixo de ~4,7 GB, baixar o perfil para 6144. Se não, falta achar quem segura os `byte[]` (~1 GB): só um heap dump responde. Ver `decisions.md`, "cinco cópias inúteis".
- F3: `config/relics/**` (formato pode ter mudado) e os ~100 arquivos "manual" de `tools/configport/REPORT.md` (conferir).
- F4/F5: sobram cerca de 1400 referências a mods ausentes em tabelas e 221 texturas sem par (`tools/kjsport/IDSCAN.md`). Corrigir só o que aparecer no log (conferir).
- F6: conferir se alguma quest ainda cita Splendid Slimes ou Splendid Cogs (já está em `state.md`).
- Bugs de mods que não são nossos, a reportar aos autores (conferir se já foram reportados): erro do Small Ships 2.0.2 ao fechar o mundo; Sunrise Gardening 1.4 (jar patcheado: `culturaldelights` -> `culturaldelightx` em CommonModEvents; original em `backups/sunrisegardening-1.4.original.jar`; autor: github.com/Chakyl/sunrise-gardening); Iron's RPG Tweaks 2.2.3 e Tanuki Decor 21.1.0.2 (jars patcheados, originais em `backups/`).
- Diagnósticos temporários a remover depois que o dono confirmar: `PAINT_DEBUG` e o log "sending" em `paintHud.js` e `checkAnimal`; `global.ARTISAN_DEBUG` (`[artisandebug]`); `[fovdebug]` em `parcoolFastRunFov.js`; `[harvestdebug]` em `harvestDebug.js`; `[parcooluse]` e `BREAKFALL_GUARD_DEBUG` do ParCool; `[bottlestack]` em `kubejs/server_scripts/debug/bottleStackCheck.js`; `[dialogshop]` em `kubejs/server_scripts/npcs/dialogShopCommand.js` (`DIALOG_SHOP_DEBUG`); `[pricecheck]` em `kubejs/server_scripts/debug/priceCheck.js` (comida sem preço; usar a lista para fechar os 37 itens UNRESOLVED de `tools/priceaudit/REPORT.md`).
- Scripts de startup novos (`petMobScare.js`, `petGuideInteract.js`) só entram depois de reiniciar o jogo.

### Testes no jogo sem retorno do dono (conferir se já foram vistos)

- Carinho e HUD do animal; botão 5 e F5 (câmera); cena do terminal do Tom's; ticks das máquinas; Face Note (botão direito com a nota na mão); nomes dos NPCs na loja; ícones coloridos de moeda no tooltip; orientação dos móveis; casa cortada a oeste e sudoeste da cama (-10227 78 8339); plantação do Solito; ParCool (guarda de queda e breakfall); entrada no mundo sem modo seguro (Iron's e Tanuki); deerfix e skinfix (sessão com a Mojang fora); FOV da corrida rápida; enxada em área.
- Profissões que mudam o jogo (2026-12-19): talentos, assinatura, demanda da semana, encomendas e chapéus. O log usa o prefixo `[professions]`.

## Cuidados que seguem valendo

- Não rodar `tools/kjsport/mechanical.py`: ele regenera do OLD e apaga o port manual.
- `tools/dataport/port_data.py` não conhece todos os renames de pasta de 2026-11-13 (miners_delight, domesticationinnovation etc.). Rodar de novo recria as pastas antigas.
- Nenhum arquivo de dados `meadow:` pode usar o id antigo da lista do DataFixer (`meadow:fire_log` -> `meadow:firewood`).
- Regen de chunks só em modo `--so-claims-estrito`, sempre com backup zip antes.
- Tags do pack nunca incluem `#forge:x` quando o jar faz forge -> c (checar com `tools/dataport/tag_cycles.py`).
- No KubeJS (Rhino 2101), nunca `const` dentro de laço nem nome de topo repetido entre scripts (checar com `tools/kjsport/find_dup_toplevel.js`).

## Em andamento: erros de geração de mapa (2026-12-06)

Save: `saves/Solito solamente`. Backup `saves/Solito solamente backup-antes-erros-geracao-1.21.1-2026-12-06.zip` (verificado) feito com o jogo fechado; consertos de save aplicados em 2026-12-06 (ver itens).

### Itens
1. Casa cortada -10651 78 8327: `sunlit:multi_cabin1` (scattered), parte `top` não gera no LC 8.4.6. Duas investigacoes por bytecode: logica top/floor igual na 7.5.5 e 8.4.6; paleta do top valida. FEITO. Causa (CFR autorizado pelo dono): Scattered.generateScatteredBuilding do LC 8.4.6 gera andares 0..floors-1 e top = floor >= floors, entao o topo de 37 predios espalhados nunca gerava (parts2 descartado). Datapack: copias `*_scat` por `towns/scattered_floors.py` (originais intactos, usados pelas cidades rural/vila), validate.py com regra de scattered, `--check` e validate OK. Save APLICADO: `retrofit_scattered_tops.py` colocou 21 telhados (a cabana relatada em -666,520/521 incluida); fazendas grandes e villager_1 do save ja tinham telhado. Falta o dono olhar no jogo.
2. Praça com centro 1 bloco acima -10220 72 8340 (chunk -639,521). Layout `waystone_rua` (parks.py) um nivel acima; 26 no save (`tools/pack_tools/scan_park_raised.py`, novo). Causa: parte do slot fountains em chunk de rua (fountainType), o rebaixamento so roda em PARK (sunlitTownsLife.js:636). Chunks novos FEITO: sunlitTownsLife.js rebaixa fonte/canteiro/poco/waystone_rua em rua (fountainType via getId/getName), log TOWN_FOUNTAIN_DEBUG ligado ate o dono confirmar. Save APLICADO: 26 rebaixadas.
3. Suportes flutuantes -10210 72 8396: casa de NPC com andar de cima 5 blocos sobre o ar. Desenho do blueprint `blacksmith_basic.bp`. Dono escolheu colunas de tora (npc.py + retrofit no save). Datapack FEITO: `towns/overhang_posts.py` aplicado (so toras nas bordas de balanco >= 3, idempotente, validate OK; bank_r 8-10 por chunk, smith_b 7 por rotacao). Regeracao via npc.py rejeitada (deriva). Save APLICADO: `retrofit_posts.py --base 714c12f02^` (o padrao HEAD da diff vazia depois do commit): 172 colunas em 12 casas.
4. Textura faltando: `meadow:pine_table` pedia `tablecloth`, que o Foundation 1.1.0 não tem. FEITO: Meadow 1.4.10 -> 1.4.11 (Modrinth, mesmo nome de arquivo do CF; antigo em `backups/`), sem blocos removidos. Falta o dono reiniciar e olhar as mesas.
5. Torre flutuante -10207 72 8386 (`mvs:azelea_house`): `avoidStructuresAdjacent` agora true em config/ e defaultconfigs/ (script atualizado). Save APLICADO: serverconfig do save com adjacencia; `fix_floating_structures.py fix` escreveu 155 chunks. 4 grandes ficaram para revisao do dono (stonehenge_grassy, wooden_wheat_farm, lilliput_lane, exploration_plant).

6. Pet: modo (passear/esperar/seguir) pela rolagem do mouse olhando o pet, no lugar do clique direito; e erro em petAssistOwner.js#81. FEITO no codigo (petModeWheel.js startup+server, petFirstInteraction.js, tag society:pet_mode_exclude gerada pelo build_pet_guide.py); SyntaxCheck 417/417 OK. Falta teste do dono.
- Estruturas flutuantes: dono escolheu remover as de dentro da cidade; fix_floating_structures.py remove as de cidade (11), pula 4 para revisao; testado em copia (PASS, bug de referencias corrigido). APLICADO.

- Pipeline towns: caminhos e registry.json da 1.21.1 corrigidos; validate.py OK.

### Depois (jogo fechado)
- FEITO: backup e os quatro consertos do save.
- FEITO: telhados no save (21).
- Commit via commit-operator; history.md e state.md.

## Pendente (2026-12-24): LOD do Distant Horizons nas ilhas flutuantes

- Pedido: o LOD desenha a ilha como ela é, sem coluna até o vazio. Mexer só nisso.
- Feito: mixins em `custom-mods/pipinha_skybound/src/com/pipinha/skybound/lod`, jar compilado em `mods/`, LOD antigo movido para `saves/Floating Islands dh_backup 2026-12-24/`. Causas em `docs/context/erros-comuns.md`.
- Falta: o dono abrir `Floating Islands` e olhar as ilhas ao longe, de lado e por baixo. Depois, `grep -nE "islandlod|skybound.lod" logs/latest.log`: a linha `[islandlod]` prova só o mixin da superfície; erro de mixin citando `pipinha_skybound.lod` indica alvo errado.

## Pendente (2026-12-24): névoa sobre o vazio

- Feito: pacote `voidfog` do `pipinha_skybound`, jar compilado em `mods/`. Detalhes e ajustes em `docs/context/decisions.md`.
- Falta: o dono olhar em `Floating Islands`. Depois, `grep -nE "voidfog|void_fog" logs/latest.log`: `lod depth texture` diferente de -1 e `gl error 0` indicam que a névoa leu os LODs.

## Pendente (2026-12-25): gerador do barco sobrecarregado ao reabrir o mundo

- Feito: pacote `kinetic` do `pipinha_skybound`, jar compilado em `mods/`. Causa em `docs/context/erros-comuns.md`.
- Falta: o dono reiniciar o jogo, ligar o gerador no barco, sair do mundo e entrar de novo. Depois, `grep -n "ContraptionStress" logs/latest.log`: a linha mostra o estresse antes e depois da correção. Se o erro voltar sem essa linha, a causa é outra.

## Pendente (2026-12-25): teste do dono da leva de lojas, moradores, Distant Horizons e esfera

- Feito e publicado; detalhes em `docs/context/decisions.md`. Falta o dono reiniciar e olhar no jogo.
- Depois: `grep -n "giving way\|nowhere to step\|Haruna:" logs/latest.log`, `grep -n "Failed parsing shops" logs/latest.log` (deve vir vazio) e a memória com o Distant Horizons no `pipinha-gc.log`.

## Pendente (2026-12-25): segunda leva do dia

- Feito na árvore de trabalho e ainda **sem commit**: lojas, NPCs, vazio, ilhas novas, `regen_chunks.py`, dicas, missões e docs. O porquê de cada item está em `docs/context/decisions.md`.
- Falta o dono reiniciar o jogo e olhar:
  1. NPC abre espaço assim que você para a até 2 blocos, e fica parado na bancada, no timão ou com diálogo ou loja aberta.
  2. NPCs andando como jogadores, Haruna com as mãos no timão, Maria no cavalo domado.
  3. Item jogado no vazio sobe e flutua com fogo azul; chama azul sob o barco no limite de baixo, com e sem shader.
  4. Lojas: Mercado (armazenamento), Artesã (impressora), Carpinteiro e Pastora (estação), Pescadora e Guilda.
  5. Mundo novo de ilhas: ilhas massivas, vazios grandes e biomas variados.
- Depois: `grep -nE "npcsAboard|npcAnim|endsea|voiditem" logs/latest.log` e `grep -n "Failed parsing shops" logs/latest.log` (deve vir vazio).
- **Ainda em aberto:** antes do regen do `Floating Islands` com o formato novo, corrigir o `VacuumBiome` sobre ilhas antigas e a posição que o `send_to_bed.py` grava para cama a bordo.
