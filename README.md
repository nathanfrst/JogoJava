# JogoJava

Jogo de sobrevivência feito em Java com libGDX. O jogador anda por um campo de
grama, árvores e arbustos enquanto slimes se aproximam. O ataque é automático.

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
- W, A, S e D movimentam o jogador.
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
| `GameScreen` | Coordenação da partida, teclado, colisões, câmera e desenho. |
| `GameObject` | Base comum para posição, tamanho, colisão e desenho. |
| `Player` | Vida, movimento, escolha do alvo e ataques do jogador. |
| `PlayerMotion` | Direção, deslocamento e estados parado, andando e morto. |
| `PlayerAnimations` | Carregamento das imagens e escolha dos quadros do jogador. |
| `Enemy` | Perseguição direta e nascimento dos slimes nas bordas da tela. |
| `Attack` | Área de acerto, animação e duração de um golpe. |
| `Obstacle` | Dados e desenho de uma árvore ou arbusto. |
| `ObstacleWorld` | Geração da vegetação por regiões e colisão com objetos sólidos. |
| `TerrainRenderer` | Desenho da grama visível. |
| `RunRecords` | Leitura e gravação dos recordes. |
| `GameOverPanel` | Fundo escurecido e resultados após a morte. |

O módulo `lwjgl3` contém `Lwjgl3Launcher` e `StartupHelper`. O segundo é um auxiliar
de compatibilidade fornecido pelo libGDX. Seu código e sua licença são preservados;
ele não contém as regras da partida.

## Como o mapa funciona

O mundo usa unidades próprias, enquanto os textos da interface usam pixels.
`rect` é o retângulo usado para posição e colisão. Uma imagem de árvore pode ser
maior que seu retângulo, pois a colisão deve considerar o tronco, não toda a copa.

`ObstacleWorld` divide o mapa em regiões de 8 por 8 unidades, chamadas de chunks.
Um `HashMap` associa as coordenadas `(x, y)` de cada região à sua lista de plantas.
As regiões distantes são descarregadas. A semente depende da posição da região,
então a vegetação fica igual ao voltar ao mesmo lugar.

O movimento é dividido em passos pequenos e verifica um eixo por vez. Isso evita
atravessar um tronco entre dois frames. Os slimes seguem a direção do jogador e
respeitam essas colisões; eles não calculam caminhos para contornar as árvores.

`TerrainRenderer` escolhe uma variação de grama para cada posição. A mistura
numérica está isolada em `mixCoordinates`; ela apenas mantém a aparência do chão
estável e não participa do combate ou das colisões.

## Onde ajustar os valores

| Valor | Local |
| --- | --- |
| Vida inicial e intervalo dos ataques | Constantes no início de `Player`. |
| Velocidade do jogador | `PlayerMotion.SPEED`. |
| Velocidade dos slimes | Constante `SPEED` de `Enemy`. |
| Alcance do ataque automático | `Player.ATTACK_RANGE`. |
| Dano por segundo de contato | `GameScreen.DAMAGE_PER_SECOND`. |
| Intervalo fixo de nascimento dos slimes | `GameScreen.ENEMY_SPAWN_INTERVAL`. |
| Quantidade de árvores e arbustos por região | Constantes de `ObstacleWorld`. |

Imagens, sons e fonte ficam em `assets`. Os recursos gráficos são carregados uma
vez e liberados com `dispose` quando deixam de ser usados. Os testes de lógica
ficam em `core/src/worldCheck/java/io/github/projeto/WorldLayoutTest.java`.
