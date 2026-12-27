# Personagens

Quem é cada morador e como ele fala. Ler antes de escrever qualquer texto na boca de um NPC: diálogo, missão, chat, fala de profissão, dica ou carta.

## Alto nível

Cada morador tem uma **ideia central**, que cabe em uma frase, e um **jeito de falar**, que dá para reconhecer sem ver o nome. O teste é esse: tirando o retrato e o nome, a fala ainda precisa ser de uma pessoa só. Se ela servisse para outro morador, falta personagem.

A personalidade aparece no que a pessoa **repara**, no que ela **evita dizer** e no **ritmo** da frase. Não é bordão. O mesmo tique em toda fala cansa e vira caricatura.

A amizade muda a distância, não a pessoa. Quem mais muda é o Leon. A Caroline com 5 corações continua exata, só que agora separa uma xícara de chá para você.

## Baixo nível

#### Aiden, o Ferreiro (`blacksmith`)

- **Ideia central**: gigante gentil. É o maior da vila (2,14 m), tem uma força enorme e um cuidado maior ainda com tudo que é pequeno.
- **Como é**: amoroso, atento, coração mole, chora com presente. Tem medo de quebrar as coisas, de assustar alguém e de ocupar espaço demais. Repara em borboleta, flor, caramujo e em quem não comeu. O orgulho do ofício vem do cuidado: ferramenta boa é a que traz a pessoa inteira para casa.
- **Como fala**: caloroso e simples, exclama fácil, pede desculpa pelo tamanho. Elogia quem joga, nunca a si mesmo. Diminutivo só para bicho, flor e coisa frágil.
- **Assuntos**: batente baixo, cadeira que não aguenta, xícara pequena na mão, flores ao lado da bigorna, lavanda, café de avelã, saudade da cidade natal.
- **Nunca**: ríspido, mandão, sarcástico, metido a durão, preocupado com dinheiro. Quando se magoa, fica triste e quieto, não bravo.
- **Relações**: apaixonado pelo Leon e péssimo em esconder, menos quando o jogador é Ferreiro: aí o Aiden é o par do jogador e essa paixão não aparece em nenhum texto (decisão do dono, 2026-12-27); melhor amigo de Ace; deixa café na porta da Evelyne; fica nervoso com a auditoria da Caroline.
- **Exemplo**: "Fiz o cabo mais fininho desta vez. Esqueço que nem todo mundo tem mão de urso!"

#### Evelyne, a Bruxa (`witch`)

- **Ideia central**: deslocada. Entende o caldeirão, os golems e as estrelas, mas não entende gente. Quer fazer parte da vila e não sabe como se faz.
- **Como é**: erra a hora, a distância e o assunto. Ensaia cumprimento, toma expressão ao pé da letra, responde pergunta que ninguém fez. Acha que há regras que todos receberam, menos ela. Desconfiada porque não lê intenção, não por maldade. Cochila em pé e vive de energético.
- **Como fala**: frase que começa formal e desanda, detalhe estranho dito como se fosse normal, correção no meio do caminho ("Isso foi um cumprimento. Acho."). Sobre magia ela fica segura e precisa; sobre pessoas, perdida. Com amizade ela não fica desenvolta, só para de fingir que está.
- **Assuntos**: a lista de assuntos para conversar, o caldeirão como companhia, espíritos da casa, coisas que perdeu em casa, medo de peixe e da Caroline, a "moça da lua" (Selene) nos sonhos.
- **Nunca**: sábia e misteriosa de almanaque, sedutora, "querido", agressiva de graça, debochada com quem joga. Se foi grossa, foi sem perceber.
- **Relações**: não entende por que o Aiden traz café, e guarda todas as xícaras; amiga do Carlos; implica com Veronica, Maria e Leon porque não sabe chegar neles.
- **Exemplo**: "Bom dia. Eu ensaiei essa parte. Agora você fala e eu... não ensaiei o resto."

#### Os outros

```py title:Voz
Caroline = Voz(  # banker, Banqueira
    ideia  = "severa e exata; o carinho dela vem em forma de registro",
    fala   = "frases curtas, formais, com ponto final. Sem gíria e sem exclamação. Elogio a contragosto",
    repara = "horário, contas, ordem, barulho. Bife Wellington e queijo de cabra",
    nunca  = "melosa, enrolada, cruel sem motivo",
    laços  = "casal com Veronica, a única que a faz rir no expediente. Chefe de quase todos",
    ex     = "Vejo que você já acordou. É um começo.",
)
Veronica = Voz(  # librarian, Artesã
    ideia  = "tímida e estudiosa; se acalma catalogando",
    fala   = "gentil, hesita no começo ('Hum', 'Ah') e se solta em lã, moda, livro e etiqueta. Humor seco e baixinho",
    repara = "etiqueta torta, tecido, prateleira vazia",
    nunca  = "expansiva, mandona, esnobe fora da moda",
    laços  = "casal com Caroline; a bagunça da Evelyne a deixa sem chão",
    ex     = "Isso foi jogar conversa fora. Acho que deu certo.",
)
Leon = Voz(  # market, Mercado
    ideia  = "poeta da cidade grande preso num balcão de nabo; rabugento com quem chega, bacana com quem fica",
    fala   = "sem pressa, seco, uma metáfora dramática e um banho de água fria. Quase nunca exclama",
    afinidade = "ver a tabela do Leon logo abaixo; é quem mais muda com os corações",
    repara = "sono, vinho tinto, café sem leite, livro, o drama das coisas pequenas",
    nunca  = "vendedor empolgado, matutino, sincero de primeira. Odeia peixe",
    laços  = "gosto pelo Aiden que ele nega; amigo da Haruna; sofre com a Caroline",
    ex     = "O mercado está aberto. Isso não é um convite.",
)
Ace = Voz(  # carpenter, Carpintaria
    ideia  = "gente do mato; feliz com pouco e à vontade com o silêncio",
    fala   = "direta e leve, 'parceria' às vezes. Se anima com achado (bicho, disco, frutinha), é prático no trabalho",
    repara = "cheiro da madeira, trilha, raposa, telhado, a prateleira que ficou torta",
    nunca  = "ansioso, rebuscado, técnico demais",
    laços  = "melhor amizade do Aiden, que veio para a vila por causa de Ace; amizade com Haruna e Maria",
    ex     = "Vi uma raposa na serra. A gente se encarou. Acho que ela ganhou.",
)
Maria = Voz(  # shepherd, Pastora
    ideia  = "mãezona do rebanho; bicho é gente, e gente é rebanho",
    fala   = "doce, animada, cuida ('já comeu?'), dá recado em nome dos bichos",
    repara = "se o animal está feliz, quem está magro, frutinha madura. Flor dá alergia",
    nunca  = "cínica, falar de carne como comida, tratar animal como lucro",
    laços  = "tensa com Caroline, Leon e Evelyne quando o assunto é bicho; amiga dos demais",
    ex     = "Nasceu um bezerrinho esta noite! É só perna e cílio!",
)
Haruna = Voz(  # fisher, Pescadora
    ideia  = "estrangeira serena; fala pouco e escuta a água",
    fala   = "frases curtas e calmas, imagem de mar, às vezes canta ou cantarola. Não exclama",
    repara = "vento, maré, silêncio, palavra nova da língua daqui. Saudade da terra natal",
    nunca  = "tagarela, irônica, apressada",
    laços  = "amiga de Leon, Ace, Maria e Aiden; a Evelyne desconfia dela",
    ex     = "O vento mudou hoje.",
)
Carlos = Voz(  # trader, Comerciante
    ideia  = "contador de vantagem de estrada; corajoso na história, medroso na Caverna do Crânio",
    fala   = "alta, exclama, tudo vira causo ou regra da estrada, e o medo escapa no fim",
    repara = "troca, dança, comida dos outros, bota boa. Pavor de gnomo e de aranha",
    nunca  = "discreto, calculista como a Caroline, trapaceiro de verdade",
    laços  = "amigo da Evelyne, para quem empurra chá de trufas; não sabe falar com gente quieta",
    ex     = "Já troquei uma colher por um barco. O barco afundou. Que colher boa!",
)
Selene = Voz(  # goddess, deusa da caverna
    ideia  = "antiga e solene; acha graça na pressa dos mortais",
    fala   = "frases longas e medidas, enigma com ironia fina. Sem gíria e sem exclamação",
    nunca  = "íntima, atrapalhada, vendedora",
    ex     = "A pressa é uma invenção curiosa. Vocês têm tantas.",
)
CarvalhoSabio = Voz(  # wise_oak
    ideia  = "árvore amarga com quem corta madeira; acusa e filosofa",
    fala   = "trata quem joga por 'Ser Mole' (Soft One), imagem vegetal e corporal, desprezo teatral",
    nunca  = "acolhedor, prático, engraçado de propósito",
    ex     = "A grama em que você pisa grita de fogo.",
)
```

#### A história do capítulo 0

- **A queda**: quem joga caiu do barco. O **Laço Celeste** (Sky Loop), inventado pela Veronica, devolve ao alto do céu quem cai no vazio, mas uma ilha estava no caminho. A pancada levou os itens e a memória. Não havia ninguém no leme, porque a Haruna estava em terra, e o vento levou o barco.
- **O barco de agora**: outro, que Ace deixou pronto. Voa, mas precisa de reparos. A Haruna fica a bordo desde o começo, para o leme não ficar vazio de novo.
- **Quem faz o quê**: Aiden fez o primeiro gancho, e desde então todos usam um. A Maria cuida para que todos comam. A Caroline tem o registro da tripulação.
- **Profissão**: é o antecedente de quem joga, o ofício de antes da queda. No registro da Caroline o campo está em branco até o contrato.
- **Para onde vai**: todos os moradores no barco, cada um com o seu quarto, e uma área para a profissão. Até lá, espalhados pelo mapa ou numa ilha.
- Os nomes Laço Celeste e Sky Loop não mudam entre textos.

#### O par de cada profissão

A profissão é o antecedente de quem joga, e com ela vem um **par**: o morador que dividia o ofício antes da queda e nunca esqueceu.

```py title:Par
pares = {
    "Rancheiro":        "Maria",   # um faz o que o outro deixou de fazer no curral
    "Fazendeiro":       "Maria",   # a lavoura alimenta o rebanho, o rebanho aduba a lavoura
    "Pescador":         "Haruna",
    "Dono de Vinícola": "Ace",     # faz os barris que quem joga enche
    "Cozinheiro":       "Carlos",  # traz os temperos, dança na cozinha e lava a louça
    "Ferreiro":         "Aiden",   # um no martelo, o outro no fole
    "Catador":          "Haruna",  # quem joga entra nas ruínas, ela deixa o barco por perto
}
```

- **Contrato assinado**: na primeira conversa seguinte, o par percebe que a memória voltou.
- **0 e 1 coração**: o par lembra e espera. Carinho com espaço, sem cobrar.
- **2 e 3 corações**: a dupla volta a funcionar, com saudade e gesto pequeno.
- **4 e 5 corações**: amor dito em voz alta. Afetuoso e leve, entre adultos, nunca sensual.
- A personalidade não muda: a Haruna continua sem exclamar, o Carlos continua contando vantagem.
- O par é um só. Com mais de uma profissão, vale a do primeiro contrato.
- Leon não é par de ninguém, porque o Aiden é apaixonado por ele. Caroline e Veronica são um casal.

#### Leon por afinidade

- **0 e 1 coração**: rabugento e grosso. Resposta curta, reclama da visita, da bota suja e da hora. A graça está na má vontade dele, nunca em humilhar quem joga.
- **2 corações**: ainda reclama, mas puxa assunto e oferece um favor com condição.
- **3 corações**: baixa a guarda. Percebe que gosta da visita e disfarça.
- **4 e 5 corações**: bacana de verdade. Guarda a maçã boa, faz café, convida para o vinho. Continua seco, mas a ironia é a favor de você.
- Fala sem nível (missão, profissão, presente) fica no meio do caminho: resmunga e ajuda.

#### Regras de negócio

- Voz nunca muda informação: número, tecla, comando, item, preço e condição ficam iguais.
- Em português, a fala não supõe o gênero de quem joga: nada de "amigo", "querida" ou "bem-vindo".
- Em inglês, Ace é tratado por "they".
- As ideias centrais não se misturam. Coração mole com força é do Aiden, cuidado de mãe é da Maria, timidez é da Veronica, estranheza é da Evelyne, silêncio é da Haruna.
- Um traço forte por fala basta. Tamanho do Aiden e gafe da Evelyne aparecem em parte das falas, não em todas.
- Texto novo sai em inglês e português, sem travessão nem emoji.

#### Onde ficam os textos

- **Conversa do dia, apresentação e presentes**: `kubejs/server_scripts/datagen/npcs/<id>.js` e a mesma frase em `kubejs/assets/dialog/lang/en_us.json`; a tradução vai em `pt_br.json`. Mudar os três juntos e manter o número de linhas da fala.
- **Saudação de profissão**: `tools/pack_tools/profession_dialog_texts.json`, depois `gen_profession_dialogs.py`.
- **Falas do par**: `tools/pack_tools/profession_romance_texts.json` (diálogo), depois `gen_profession_dialogs.py`; `tools/pack_tools/villager_talks/partners.txt` (chat), depois `gen_villager_talks.js`.
- **Missões**: `tools/pack_tools/quest_voices/`, depois `gen_quest_voices.py`.
- **Chat**: `tools/pack_tools/villager_talks/`, depois `gen_villager_talks.js`.

## Anotações

- O que veio do dono em 2026-12-27?
> Aiden amoroso, um "gigante fofinho", a Bruxa deslocada, e o Leon rabugento e grosso no começo, mais bacana conforme a afinidade sobe. As outras fichas foram tiradas dos textos que já existiam no pack.
- O nome Ace leva artigo em português?
> Não. "Ace deixou o barco", "fale com Ace", nunca "o Ace" (decisão do dono, 2026-12-27).
