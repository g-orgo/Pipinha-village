# Vozes das missões

Cada missão com dono é contada por um morador: retrato, nome e o texto na fala dele.
Fonte: `*.txt` desta pasta. Aplicar: `python3 -I tools/pack_tools/gen_quest_voices.py` (`--check` só confere).
Rodar de novo depois de `build_pet_guide.py` ou `build_airship_guide.py`, que regravam os textos dos capítulos deles.

Continuam com o narrador: Welcome, as caixas que saíram dele para os Guias, Seu Barco Voador, regras de bundle e missões de interface ou configuração.

## Formato

```
= ID_DA_MISSAO personagem
English line | Linha em português
- list item | - item de lista
link: clickable line | linha clicável (só onde a missão já tem uma)
+ opening line | fala de abertura (o texto original da missão fica igual, embaixo)
```

- Cada linha é um parágrafo. Linhas de lista (`- `) ficam coladas.
- `%` se escreve `%%` (o FTB Quests passa o texto por `String.format`).
- `&6texto&r` destaca itens, comandos e números. Toda cor aberta fecha com `&r`.
- Nada de travessão nem emoji. Os símbolos que o original já usa ficam.

## Regras do texto

- Primeira pessoa, falando com "você", sem supor o gênero de quem joga.
- A informação é a mesma da missão: números, teclas, comandos, itens e condições não mudam e não somem.
- A voz aparece na escolha das palavras e em um comentário curto, não em enrolação. No máximo uns 30% maior que o original.
- Quem vende um item diz "eu vendo", "na minha loja". Outro morador é citado pelo nome (o Mercado é o Leon).
- Aberturas variadas. Não começar toda missão com saudação nem com o próprio nome.

## Personagens

- `maria` (Pastora: cultivo, bichos): doce, animada, exclama, fala dos bichinhos com carinho. Adora mossberry e frutinhas, não come carne.
- `leon` (Mercado: vendas, cozinha, bebidas): sonolento e irônico, faz o mínimo, odeia acordar cedo, mas entende do assunto.
- `caroline` (Banqueira: dinheiro): formal, severa, exata. Elogio só a contragosto. Frases curtas, sem gíria.
- `aiden` (Ferreiro: ferramentas, armas, minérios): caloroso e prestativo, orgulho do ofício, fala de forja e martelo.
- `ace` (Carpinteiro: construção, madeira, estradas): prático, tranquilo, do mato, humor seco. Trata por "parceria" às vezes.
- `veronica` (Artesã: armazenamento, máquinas, Create): estudiosa, gentil, meio tímida, adora catalogar, lã e livros.
- `carlos` (Comerciante: Caverna do Crânio, escambo): vendedor exibido, conta vantagem e deixa escapar que tem medo da caverna.
- `evelyne` (Bruxa: magia, Nether, golems): explosiva e dramática, desconfiada, morre de medo da Caroline, orgulhosa da pesquisa.
- `haruna` (Pescadora: pesca, barcos): serena, poética e contida, saudade da terra natal, frases calmas.
- `selene` (Deusa da caverna): antiga, solene, enigmática, com ironia fina sobre a pressa dos mortais.
- `wise_oak` (Carvalho Sábio): árvore falante, amarga com quem corta madeira, chama quem joga de "Ser Mole" (Soft One).
