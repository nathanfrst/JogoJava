package io.github.projeto;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.Locale;

/** Coordena a partida: lê o teclado, atualiza os objetos e desenha o resultado. */
public class GameScreen extends ScreenAdapter {
    private static final float WORLD_WIDTH = 16f;
    private static final float WORLD_HEIGHT = 9f;
    private static final float DAMAGE_PER_SECOND = 1f;
    private static final float ENEMY_SPAWN_INTERVAL = .75f;
    private static final int MAX_SPAWN_ATTEMPTS = 8;
    private static final int ATTACK_FRAME_COUNT = 14;

    private final Batch batch;
    private final BitmapFont font;
    private final RunRecords records;

    private final TerrainRenderer terrain = new TerrainRenderer();
    private final GameOverPanel gameOverPanel = new GameOverPanel();
    private final PlayerAnimations playerAnimations = new PlayerAnimations();
    private final Texture enemyTexture = new Texture(Gdx.files.internal("slime.png"));
    private final Array<Texture> attackTextures = loadAttackTextures();
    private final Animation<Texture> attackAnimation = new Animation<>(1f / 12f, attackTextures);
    private final Music music = Gdx.audio.newMusic(Gdx.files.internal("Audio/nightsplitter.mp3"));
    private final Sound slashSound = Gdx.audio.newSound(Gdx.files.internal("Audio/slash.wav"));

    // O mundo usa unidades do jogo. A interface usa pixels da janela.
    private final Viewport gameViewport = new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT);
    private final Viewport uiViewport = new ScreenViewport();
    private final GlyphLayout textLayout = new GlyphLayout();
    private final Vector2 inputMovement = new Vector2();
    private final Vector2 cameraCenter = new Vector2();
    private final Rectangle attackView = new Rectangle();

    private final ObstacleWorld obstacleWorld = new ObstacleWorld(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f);
    private final Player player = new Player(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f,
        playerAnimations, attackAnimation, slashSound, obstacleWorld);
    private final Array<Enemy> enemies = new Array<>();
    private final Array<GameObject> worldObjects = new Array<>();

    private float enemySpawnTimer;
    private double elapsedSeconds;
    private int score;
    private boolean resultSaved;
    private boolean newScoreRecord;
    private boolean disposed;

    public GameScreen(GdxGame game) {
        batch = game.getBatch();
        font = game.getFont();
        records = game.getRecords();
    }

    @Override
    public void show() {
        resetGame();
    }

    @Override
    public void resize(int width, int height) {
        gameViewport.update(width, height, false);
        updateCamera();
        uiViewport.update(width, height, true);
    }

    @Override
    public void render(float deltaTime) {
        // deltaTime é o tempo, em segundos, desde o frame anterior.
        if (player.isAlive()) {
            updateRunningGame(deltaTime);
        } else {
            updateGameOver(deltaTime);
        }

        draw();
    }

    private void updateRunningGame(float deltaTime) {
        if (Float.isFinite(deltaTime) && deltaTime > 0f) {
            elapsedSeconds += deltaTime;
        }
        processInput();
        updateGameObjects(deltaTime);
        checkCollision(deltaTime);

        if (player.isDead()) {
            finishRun();
        }
    }

    private void updateGameOver(float deltaTime) {
        finishRun();
        player.update(deltaTime);

        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            resetGame();
        }
    }

    private void resetGame() {
        resultSaved = false;
        newScoreRecord = false;
        elapsedSeconds = 0d;
        obstacleWorld.reset();
        player.reset(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f);
        updateCamera();

        enemies.clear();
        enemySpawnTimer = 0f;
        score = 0;

        music.stop();
        music.setLooping(true);
        music.play();
    }

    private void processInput() {
        inputMovement.setZero();
        if (Gdx.input.isKeyPressed(Input.Keys.W)) {
            inputMovement.y += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.S)) {
            inputMovement.y -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.A)) {
            inputMovement.x -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.D)) {
            inputMovement.x += 1f;
        }

        inputMovement.nor();
        player.changeDirection(inputMovement);
    }

    private void updateGameObjects(float deltaTime) {
        float left = gameViewport.getCamera().position.x - gameViewport.getWorldWidth() / 2f;
        float bottom = gameViewport.getCamera().position.y - gameViewport.getWorldHeight() / 2f;
        attackView.set(left, bottom, gameViewport.getWorldWidth(), gameViewport.getWorldHeight());
        player.aimAtEnemies(enemies, attackView);
        player.update(deltaTime);
        updateCamera();

        updateEnemySpawning(deltaTime);
        for (Enemy enemy : enemies) {
            enemy.update(deltaTime);
        }
    }

    private void updateEnemySpawning(float deltaTime) {
        enemySpawnTimer += deltaTime;
        if (enemySpawnTimer >= ENEMY_SPAWN_INTERVAL) {
            enemySpawnTimer -= ENEMY_SPAWN_INTERVAL;
            spawnEnemy();
        }
    }

    private void spawnEnemy() {
        // Se o ponto sorteado estiver bloqueado, tenta outra posição na borda.
        for (int attempt = 0; attempt < MAX_SPAWN_ATTEMPTS; attempt++) {
            Enemy enemy = Enemy.spawn(gameViewport, enemyTexture, player);
            if (obstacleWorld.canStand(enemy.rect)) {
                enemies.add(enemy);
                return;
            }
        }
    }

    private void checkCollision(float deltaTime) {
        removeDefeatedEnemies();
        applyContactDamage(deltaTime);
    }

    private void removeDefeatedEnemies() {
        for (Attack attack : player.getAttacks()) {
            for (int index = enemies.size - 1; index >= 0; index--) {
                Enemy enemy = enemies.get(index);
                if (attack.canHit(enemy)) {
                    enemies.removeIndex(index);
                    score++;
                }
            }
        }
    }

    private void applyContactDamage(float deltaTime) {
        int touchingEnemies = 0;
        for (Enemy enemy : enemies) {
            if (player.overlaps(enemy)) {
                touchingEnemies++;
            }
        }

        if (touchingEnemies > 0) {
            float damage = DAMAGE_PER_SECOND * touchingEnemies * deltaTime;
            player.subLife(damage);
        }
    }

    private void updateCamera() {
        player.getCenter(cameraCenter);
        gameViewport.getCamera().position.set(cameraCenter.x, cameraCenter.y, 0f);
        gameViewport.getCamera().update();
        obstacleWorld.refresh(gameViewport);
    }

    private String getDisplayTime() {
        long wholeSeconds = (long) elapsedSeconds;
        long minutes = wholeSeconds / 60;
        long seconds = wholeSeconds % 60;
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }

    private void finishRun() {
        if (resultSaved) {
            return;
        }

        newScoreRecord = records.submit(score, elapsedSeconds);
        resultSaved = true;
        music.stop();
    }

    private void draw() {
        ScreenUtils.clear(Color.BLACK);
        drawWorld();
        drawInterface();
    }

    private void drawWorld() {
        gameViewport.apply();
        batch.setProjectionMatrix(gameViewport.getCamera().combined);
        batch.begin();

        terrain.draw(batch, gameViewport);
        obstacleWorld.prepareSprites();
        for (Obstacle obstacle : obstacleWorld.getObstacles()) {
            obstacle.drawShadow(batch);
        }
        player.drawShadow(batch);
        for (Attack attack : player.getAttacks()) {
            attack.draw(batch);
        }
        drawObjectsInDepthOrder();

        batch.end();
    }

    private void drawObjectsInDepthOrder() {
        worldObjects.clear();
        for (Obstacle obstacle : obstacleWorld.getObstacles()) {
            if (obstacle.isSolid()) {
                worldObjects.add(obstacle);
            } else {
                // Os arbustos pequenos ficam embaixo dos personagens.
                obstacle.draw(batch);
            }
        }
        worldObjects.addAll(enemies);
        worldObjects.add(player);

        // Desenha primeiro quem está mais acima, permitindo passar atrás das árvores.
        worldObjects.sort((first, second) -> Float.compare(second.rect.y, first.rect.y));
        for (GameObject object : worldObjects) {
            object.draw(batch);
        }
    }

    private void drawInterface() {
        uiViewport.apply();
        batch.setProjectionMatrix(uiViewport.getCamera().combined);
        batch.begin();

        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        if (player.isDead()) {
            gameOverPanel.drawDimBackground(batch, width, height);
        }

        drawStatusText(width, height);
        if (player.isDead() && player.isDeathAnimationFinished()) {
            gameOverPanel.draw(batch, font, width, height, score,
                getDisplayTime(), records, newScoreRecord);
        }

        batch.end();
    }

    private void drawStatusText(float width, float height) {
        String lifeText = String.format(Locale.ROOT, "Vida: %.1f", player.getLife());
        font.draw(batch, lifeText, 20f, height - 54f);
        font.draw(batch, "Score: " + score, 20f, height - 20f);

        textLayout.setText(font, "Tempo: " + getDisplayTime());
        font.draw(batch, textLayout, (width - textLayout.width) / 2f, height - 20f);

        textLayout.setText(font, "Recorde: " + records.getBestScore());
        font.draw(batch, textLayout, width - textLayout.width - 20f, height - 20f);
    }

    private Array<Texture> loadAttackTextures() {
        Array<Texture> textures = new Array<>();
        for (int frame = 0; frame < ATTACK_FRAME_COUNT; frame++) {
            String fileName = String.format("Player/Slash/slash_%02d.png", frame);
            textures.add(new Texture(Gdx.files.internal(fileName)));
        }
        return textures;
    }

    @Override
    public void hide() {
        finishRun();
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;

        finishRun();
        obstacleWorld.dispose();
        terrain.dispose();
        playerAnimations.dispose();
        gameOverPanel.dispose();
        enemyTexture.dispose();
        for (Texture texture : attackTextures) {
            texture.dispose();
        }
        music.dispose();
        slashSound.dispose();
    }
}
