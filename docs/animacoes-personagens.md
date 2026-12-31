# Animações de personagem: o padrão do pack

Vale para jogador e morador, em terceira pessoa. Animação nova ou refeita segue este documento. Comida e inventário têm docs próprias (`animacoes-de-comida.md`, `animacoes-inventario.md`).

## Alto nível

A referência são os **emotes** e os clipes do **Punchy Moves**. O que faz os dois parecerem vivos é sempre a mesma coisa: **o corpo inteiro trabalha**. Quando a mão faz algo, o quadril já saiu do lugar, o tronco inclinou, o ombro acompanhou e a cabeça reagiu um pouco depois. Boneco com só os braços se mexendo parece parado, mesmo que o braço esteja certo.

Todo gesto tem quatro tempos: **preparo** (um movimento curto para o lado contrário), **ação** (rápida), **passagem** (vai um pouco além do ponto) e **assentamento** (volta devagar). Entre um ciclo e outro existe **pausa**, porque quem trabalha para, olha e recomeça.

E o gesto obedece ao **alvo**. Galinha é baixa: a pessoa abre as pernas, desce e se curva. Cavalo é alto: ela sobe o ombro, inclina pouco e estica o braço. A mesma animação nos dois casos fica errada em pelo menos um.

## O que medimos nas referências

Clipes do `Fluid-Foolish-1.0.1.zip` (o pack do Punchy Moves) e os nossos emotes. Ângulos em graus, posições em pixels do modelo.

| Clipe | Duração | Tronco | Cabeça | Braço que age | Pernas e quadril |
|---|---|---|---|---|---|
| `idle` | 3,9 s | balança 2 | 3 a 4 | 3 | quadril anda 0,4 px |
| `sprint_add` | fixo | inclina 8 | | 5 para dentro | quadril 1,6 px à frente |
| `punch_right` | 0,79 s | gira 27 | 18 | 175, e o ombro avança 5,5 px | perna 10, recua 2 px |
| `axe_mining_right` | 0,42 s | gira 51 | 51, contra o tronco | 80 | pernas 16, trocadas |
| `sword_attack_1` | 0,83 s | gira 52 | 23 | 167 | perna 27, sobe 2 px |
| `bucket_empty_filling_up_two_handed` | 1,21 s | desce 1 px | 10 | 94 | |
| `shuuba_dance` | 4,13 s | inclina 18 a 23, gira 20 | contra-inclina 16 | 137 | pernas 15, desce 3 px |
| emotes do chat | 1,8 a 3,3 s | 7 a 32 | 8 a 40 | 60 a 172 | pulo, passo ou agachada |

O que tiramos daí:

- O braço vai longe, o tronco vai de 8 a 30 e a cabeça compensa: ela continua olhando para o alvo.
- **Ombro também anda.** O Punchy desloca o braço de 1 a 5 pixels para alcançar. Girar só no eixo deixa o braço curto.
- O quadril quase nunca fica parado: de 0,5 a 3 pixels.
- Golpe acelera até bater. O resto entra e sai macio.

## Baixo nível

Existem dois caminhos, e a escolha depende do alvo.

```py title:QualCaminho
clipe_json  # jogador, ou gesto sem alvo: emote, cavalgada
            # gerado por script em tools/pack_tools, nunca editado à mão
            # sai em kubejs/assets/punchy_moves (animations + compat)
codigo      # alvo de altura e distância variáveis: bloco, animal, corrente do gancho
            # pipinha_skybound, pacotes npc/client (morador) e hook/client (jogador)
```

```py title:Curva  # Curve.java e gen_chat_emotes.py, as mesmas quatro
SOFT  # começa e termina devagar: o padrão
IN    # acelera até bater: martelada, mão que pousa
OUT   # sai rápido e assenta: erguer a ferramenta
BACK  # passa um pouco do ponto e volta: tronco e cabeça
```

```py title:BodyPose  # o corpo inteiro de um morador, em graus e pixels do modelo
lean: float       # inclina para a frente, a partir do quadril
twist: float      # + gira para a direita dele
tilt: float       # + tomba para a esquerda dele
drop: float       # quadril desce; as pernas abrem sozinhas e os pés ficam no chão. Negativo = ponta do pé
ahead: float      # quadril vai para a frente
nod, headTilt     # somados a para onde a cabeça já olha
rightShrug, leftShrug  # ombro sobe
rightHand, leftHand    # PONTO onde a mão encosta; o ângulo do braço é calculado
leanToReach(...)  # quanto inclinar para a mão chegar no ponto
```

```py title:Station  # decidido no servidor, sincronizado para os clientes
motion: Motion    # STEER, STRIKE, TEND, WATCH, WORK, PET
halfWidth: float  # pixels: meia distância entre as mãos, ou meia largura do animal
height: float     # pixels acima dos pés: onde a mão encosta
forward: float    # pixels à frente dos pés
```

As poses de corpo inteiro moram em `WorkPose.java`:

- **PET** (carinho, 80 ticks): prepara, pousa a mão, faz três passadas, dá dois tapinhas, afasta o tronco e olha o bicho. Os corações saem no tick 20 de cada ciclo, então mudar o ciclo exige mudar `PET_INTERVAL_TICKS` e `PET_DELAY_TICKS` no `WorkplaceGoal`.
- **WORK** (bloco do ofício, 130 ticks): a mão direita trabalha e a esquerda segura, depois troca, depois a pessoa se afasta e confere.
- **STRIKE** (bigorna e tronco, 26 ticks por golpe): o tronco abre para trás, desce junto com a ferramenta e volta. Quatro golpes e uma pausa em que a mão livre limpa a testa.

**STEER**, **WATCH** e **TEND** são da Haruna, que o dono aprovou como estão. Ficam em `StationPose.java` e não mudam sem pedido.

A **cavalgada** é `tools/pack_tools/riding_animations/make_riding.py`:

```py title:rider
lean   # tronco: galope 24, trote 15, balanço 11, com 2 a 4 de oscilação
rise   # pixels fora da sela
hands  # onde ficam as rédeas: (meia distância, altura abaixo do pescoço, à frente do quadril)
nod    # cabeça, quase reta: quem inclina é o tronco
grip   # coxas
```

O **jogador pendurado em gancho** é `HangPose.java` (pacote `hook/client`). Parado, a pose é nossa. Andando na corrente, é a da tirolesa do Simulated:

```py title:HangPose
side: float     # mão que segura: a contrária da mão principal da configuração
grip: vetor     # do ombro para a corrente, um pouco acima dele; a corrente é desenhada até a palma
moving: float   # 1 andando na corrente (para qualquer lado e em qualquer velocidade), 0 parado
busy: float     # 1 enquanto a mão livre ataca, usa ou mira: ela fica com a pose do jogo e do Punchy
```

O Simulated não tem pose própria: quem está na corda dele recebe a `setHangingPose` do `PlayerSkyhookRenderer` do Create. O `HangAnimator.java` chama esse mesmo método (`SkyhookPoseInvoker`), com a mão que segura a corrente, e mistura com a pose parada.

`HangAnimator.java` acompanha cada jogador à vista e mede quanto o comprimento da corrente mudou no tick. Assim, contraption do Sable ou do Create, voando ou girando com o jogador, não parece movimento. A pose entra depois do último passo do Punchy (prioridade 3200), senão fica a queda dele.

O jogo **soma** a pose sentada (`pose`) com a de movimento (`moving`). O script calcula a pose final e desconta a sentada. Por isso a pose parada continua a mesma, e o jogador só se debruça quando a montaria anda.

#### Regras de negócio

- O corpo inteiro participa: tronco, quadril, ombros e cabeça. Pose só de braço não entra mais.
- A mão encosta no alvo. Defina o ponto e deixe o cálculo achar o ângulo, em vez de chutar o ângulo.
- Pé não sai do chão nem atravessa ele, e o quadril do cavaleiro não sai da sela.
- A cabeça olha para o alvo e reage de 2 a 4 ticks depois do tronco.
- As mãos nunca fazem a mesma coisa ao mesmo tempo, a não ser nas rédeas e no leme.
- Pendurado em gancho, uma mão nunca solta a corrente e a mão principal nunca é usada pela pose.
- Todo ciclo fecha no valor em que começou, senão dá um pulo.
- Ciclo de trabalho tem pausa.
- Entrar e sair da pose é mistura de 8 ticks, nunca corte.
- Pose parada, andando e correndo são conferidas separadamente.
- Animal em carinho espera parado, e a pessoa chega perto o bastante para alcançar.

#### Como conferir sem abrir o jogo

- Emotes: `python3 -I tools/pack_tools/gen_chat_emotes.py --preview PASTA` desenha os quadros.
- Moradores: montar o `PlayerModel` do jar do jogo, chamar `StationPose.apply` tick a tick e medir a distância da palma ao alvo, os pés em `y = 24` e o maior salto entre dois quadros.
- Cavalgada: somar `pipinha_ride_seat` ao clipe e desenhar por cima de uma caixa do tamanho do cavalo.

## Anotações

- Por que o morador não usa um clipe do Punchy?
	> Porque o clipe tem altura fixa. Com o alvo mudando de galinha para cavalo, a mão ficaria no ar ou dentro do bicho.
- A Haruna no viveiro de peixes segue o padrão novo?
	> Não. Todas as poses dela ficaram como estavam.
- E a Maria montada?
	> O cavalo dela fica parado, então ela usa a pose sentada do jogo.
- **Ainda em aberto:** a caixa do animal é quadrada e o corpo não, então a distância até a pele é estimada (`BODY_HALF_LENGTH` e `BODY_HALF_WIDTH` em `Station.java`). Animal de mod com formato estranho pode pedir ajuste.
