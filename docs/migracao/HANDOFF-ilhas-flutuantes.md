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

## Pendente (só no jogo, pelo dono)
1. Criar mundo em sobrevivência: o botão Tipo de Mundo mostra "Ilhas Flutuantes"; log
   `[worldCreationLock] pipinha:ilhas_flutuantes selected: Lost Cities profile pipinha_ilhas`.
2. Mundo abre sem erro de datapack (procurar `pipinha:ilhas`, `lithostitched`, `DelegatingStructure`,
   `Failed to parse` no `latest.log`); nasce numa ilha (`[islandkit] ... ground y N`).
3. Olhar ilhas de tamanhos variados, fendas entre biomas, cavernas, vilas e cidades sem estrutura
   flutuando no fundo do mundo. Ajustes de forma: mudar `P`/`BORDERS` no gerador e rodar de novo
   (mundo já criado só muda nos chunks novos).
4. Mundo normal continua igual (o modificador de estruturas vale para todos os mundos).
