# HANDOFF: mapa de ilhas flutuantes (pedido de 2026-12-16)

Implementado em 2026-12-16, sem commit (a sessão paralela não commita). Registro completo em
`docs/context/decisions.md`, "2026-12-16: tipo de mundo Ilhas Flutuantes".

## Feito
- Tipo de mundo `pipinha:ilhas_flutuantes` ("Ilhas Flutuantes"): datapack global
  `moonlight-global-datapacks/pipinha_ilhas`, gerado por `tools/pack_tools/gen_ilhas_flutuantes.py`
  (calibração com `tools/pack_tools/ilhas_preview.py OUT.png [--res N]`).
- Perfil `config/lostcities/profiles/pipinha_ilhas.json` (gerado pelo mesmo script).
- `kubejs/startup_scripts/forgeEvents/worldCreationLock.js`: Tipo de Mundo alterna Padrão e Ilhas fora
  do criativo; Ilhas seleciona o perfil `pipinha_ilhas`.
- `kubejs/server_scripts/playerEvents/islandStartKit.js`: 3 levitite + 1 Gyroscopic Propeller Bearing
  (substitui o "skybound anchor", que não existe em nenhum jar) no primeiro login.
- Artesã: `librarian_aeronautics_levitite` por 1 coroa; o bearing já era vendido (4 cogs).
- Nome do tipo em `kubejs/assets/pipinha/lang/*.json` e na dedicatória do changelog (4 idiomas).
- Água (2026-12-17, sem commit): lagos e lagoas em chão natural (nenhum em bioma seco, lagoas extras
  em brejo e bioma úmido), poças nas cavernas, nascentes na borda e nas encostas que caem no vazio e
  cascatas do fundo. Features no próprio `pipinha_ilhas` (`data/pipinha/worldgen/configured_feature`,
  `placed_feature`, `tags/block/ilhas_*`, `neoforge/biome_modifier/ilhas_agua_*`), geradas pelo
  `gen_ilhas_flutuantes.py` (chances em `W`); só agem no mundo de ilhas (filtro: ar em y -64).
  Aquíferos continuam desligados. Os 2 baldes do plano B não entraram. Simulação:
  `ilhas_preview.py OUT.png --agua` (lagos em pontos brancos e contagem por tamanho de ilha).

## Pendente (só no jogo, pelo dono)
1. Criar mundo em sobrevivência: o botão Tipo de Mundo mostra "Ilhas Flutuantes"; log
   `[worldCreationLock] pipinha:ilhas_flutuantes selected: Lost Cities profile pipinha_ilhas`.
2. Mundo abre sem erro de datapack (procurar `pipinha:ilhas`, `lithostitched`, `DelegatingStructure`,
   `Failed to parse` no `latest.log`); nasce numa ilha (`[islandkit] ... ground y N`).
3. Olhar ilhas de tamanhos variados, fendas entre biomas, cavernas, vilas e cidades sem estrutura
   flutuando no fundo do mundo. Ajustes de forma: mudar `P`/`BORDERS` no gerador e rodar de novo
   (mundo já criado só muda nos chunks novos).
4. Mundo normal continua igual (o modificador de estruturas e os de água valem para todos os mundos;
   no normal, nenhum lago, poça ou cascata nova deve aparecer).
5. Água nas ilhas (chunks novos): lagos e lagoas no interior das ilhas grandes, mais em brejo e
   selva, nenhum em deserto, savana ou badlands, congelados em bioma frio; poças no chão de
   cavernas; fios de água saindo da borda e das encostas e caindo no vazio; cascatas caindo do fundo
   das ilhas. Conferir que nenhum lago abre para o vazio, que cidade do Lost Cities e vila não têm
   lago cortando rua ou prédio, e que o FPS segue bom perto das cachoeiras. Ajustes: `W` no
   gerador (número maior = mais raro; `BORDA` é o número de tentativas por chunk) e rodar de novo.
   Erros de datapack aparecem no `latest.log` com `pipinha:ilhas_`.
