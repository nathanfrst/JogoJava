# JogoJava

Jogo de sobrevivência feito em Java com libGDX. O jogador se movimenta em uma
arena limitada à área visível enquanto slimes se aproximam. O ataque é automático.

## Executar

O projeto usa Java 25. Na pasta do projeto, execute no PowerShell:

```powershell
.\gradlew.bat lwjgl3:run
```

Para compilar e executar os testes de lógica:

```powershell
.\gradlew.bat core:check lwjgl3:classes
```

Para gerar o JAR executável em `lwjgl3/build/libs`:

```powershell
.\gradlew.bat lwjgl3:jar
```

## Controles e regras

- Espaço inicia a partida.
- W, A, S e D movimentam o jogador dentro das bordas da arena.
- O ataque é direcionado automaticamente ao slime mais próximo dentro do alcance.
- Cada slime derrotado vale um ponto.
- O contato com slimes reduz a vida. A partida termina quando a vida chega a zero.
- R reinicia depois da morte.
- O intervalo de nascimento dos slimes é fixo: 0,75 segundo durante toda a partida.
- Os melhores resultados de pontuação e tempo ficam salvos ao fechar o jogo.

## Por onde começar a leitura

1. `Lwjgl3Launcher`: abre a janela e inicia o libGDX.
2. `GdxGame`: cria a fonte, o objeto de desenho e os recordes compartilhados.
3. `ControlScreen`: apresenta as instruções e inicia uma partida ao apertar Espaço.
4. `GameScreen`: coordena o que acontece a cada frame.
5. `Player` e `Enemy`: mostram como funcionam movimento, ataque e dano.

No método `GameScreen.render`, primeiro o jogo atualiza a partida ou a animação
de morte. Depois chama `draw` para desenhar o mundo e a interface. Um frame é uma
atualização da imagem. `deltaTime` informa quantos segundos passaram desde o frame
anterior; multiplicar a velocidade por esse tempo mantém o movimento consistente.

O cronômetro também fica em `GameScreen`, no campo `elapsedSeconds`. Ele conta o
tempo enquanto o jogador está vivo e não altera a frequência de nascimento dos slimes.

Alguns tipos usados são do próprio libGDX: `Vector2` guarda dois valores, como uma
direção; `Rectangle` representa uma área; `Array` é uma lista; `TextureRegion` é
um recorte de imagem; `Batch` reúne os desenhos; e `Viewport` ajusta a câmera e as
coordenadas ao tamanho da janela.

## Responsabilidade das classes

Os arquivos abaixo ficam em `core/src/main/java/io/github/projeto`.

| Classe | Responsabilidade |
| --- | --- |
| `GdxGame` | Inicialização e recursos compartilhados entre as telas. |
| `ControlScreen` | Tela inicial com instruções e recordes. |
| `GameScreen` | Coordenação da partida, teclado, combate, câmera e desenho. |
| `GameObject` | Base comum para posição, tamanho, colisão e desenho. |
| `Player` | Vida, movimento, escolha do alvo e ataques do jogador. |
| `PlayerMotion` | Direção, deslocamento e estados parado, andando e morto. |
| `PlayerAnimations` | Carregamento das imagens e escolha dos quadros do jogador. |
| `Enemy` | Perseguição direta e nascimento dos slimes nas bordas da tela. |
| `Attack` | Área de acerto, animação e duração de um golpe. |
| `RunRecords` | Leitura e gravação dos recordes. |
| `GameOverPanel` | Fundo escurecido e resultados após a morte. |

O módulo `lwjgl3` contém `Lwjgl3Launcher` e `StartupHelper`. O segundo é um auxiliar
de compatibilidade fornecido pelo libGDX. Seu código e sua licença são preservados;
ele não contém as regras da partida.

## Como o mapa funciona

O mundo usa unidades próprias, enquanto os textos da interface usam pixels.
`rect` guarda a posição e o tamanho do jogador, dos slimes e dos ataques. Os
retângulos permitem verificar os acertos dos golpes e o dano por contato.

O fundo é uma única imagem, `assets/Mapa/bgd.png`, carregada por `GameScreen`
e repetida com `TextureWrap.Repeat` para preencher toda a janela sem esticar os
detalhes. O `ExtendViewport` usa uma área mínima de 16 por 9 unidades e amplia
a largura ou a altura conforme a proporção da janela, sem faixas pretas. A câmera
fica centralizada nessa área e não acompanha o jogador.

Em janelas estreitas, a interface diminui de escala para manter os textos de
vida, pontuação e recorde separados.

`Player` soma o deslocamento à posição e usa `MathUtils.clamp` para manter seu
corpo dentro do retângulo `arenaBounds`, com uma pequena margem para a imagem,
antes de calcular os ataques. Ao redimensionar a janela, `GameScreen.resize`
atualiza esse mesmo retângulo e chama `keepInsideArena` para ajustar a posição
imediatamente. O reinício coloca o jogador no centro da área atual. Os slimes
continuam surgindo fora das bordas a cada 0,75 segundo e seguem diretamente o
jogador, sem calcular caminhos.

## Onde ajustar os valores

| Valor | Local |
| --- | --- |
| Tamanho mínimo da arena | `GameScreen.WORLD_WIDTH` e `WORLD_HEIGHT`. |
| Imagem do fundo | `assets/Mapa/bgd.png`. |
| Vida inicial e intervalo dos ataques | Constantes no início de `Player`. |
| Velocidade do jogador | `PlayerMotion.SPEED`. |
| Velocidade dos slimes | Constante `SPEED` de `Enemy`. |
| Alcance do ataque automático | `Player.ATTACK_RANGE`. |
| Dano por segundo de contato | `GameScreen.DAMAGE_PER_SECOND`. |
| Intervalo fixo de nascimento dos slimes | `GameScreen.ENEMY_SPAWN_INTERVAL`. |

Imagens, sons e fonte ficam em `assets`. Os recursos gráficos são carregados uma
vez e liberados com `dispose` quando deixam de ser usados. Os testes de lógica
ficam em `core/src/worldCheck/java/io/github/projeto/WorldLayoutTest.java`.
