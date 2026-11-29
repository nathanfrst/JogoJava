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
    private static final int ATTACK_FRAME_COUNT = 14;

    private final Batch batch;
    private final BitmapFont font;
    private final RunRecords records;

    private final Texture background = new Texture(Gdx.files.internal("Mapa/bgd.png"));
    private final GameOverPanel gameOverPanel = new GameOverPanel();
    private final PlayerAnimations playerAnimations = new PlayerAnimations();
    private final Texture enemyTexture = new Texture(Gdx.files.internal("slime.png"));
    private final Array<Texture> attackTextures = loadAttackTextures();
    private final Animation<Texture> attackAnimation = new Animation<>(1f / 12f, attackTextures);
    private final Music music = Gdx.audio.newMusic(Gdx.files.internal("Audio/nightsplitter.mp3"));
    private final Sound slashSound = Gdx.audio.newSound(Gdx.files.internal("Audio/slash.wav"));

    // O mundo usa unidades do jogo. A interface usa pixels da janela.
    private final Viewport gameViewport = new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT);
    private final ScreenViewport uiViewport = new ScreenViewport();
    private final GlyphLayout textLayout = new GlyphLayout();
    private final Vector2 inputMovement = new Vector2();
    private final Rectangle arenaBounds = new Rectangle(0f, 0f, WORLD_WIDTH, WORLD_HEIGHT);

    private final Player player = new Player(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f,
        playerAnimations, attackAnimation, slashSound, arenaBounds);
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
        background.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        resetGame();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        gameViewport.update(width, height, true);
        arenaBounds.setSize(gameViewport.getWorldWidth(), gameViewport.getWorldHeight());
        player.keepInsideArena();
        // Em janelas estreitas, reduz a interface para os textos não se sobreporem.
        uiViewport.setUnitsPerPixel(Math.max(1f, 800f / width));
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
        removeDefeatedEnemies();
        applyContactDamage(deltaTime);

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
        player.reset(arenaBounds.width / 2f, arenaBounds.height / 2f);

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
        player.aimAtEnemies(enemies);
        player.update(deltaTime);

        updateEnemySpawning(deltaTime);
        for (Enemy enemy : enemies) {
            enemy.update(deltaTime);
        }
    }

    private void updateEnemySpawning(float deltaTime) {
        enemySpawnTimer += deltaTime;
        if (enemySpawnTimer >= ENEMY_SPAWN_INTERVAL) {
            enemySpawnTimer -= ENEMY_SPAWN_INTERVAL;
            enemies.add(Enemy.spawn(gameViewport, enemyTexture, player));
        }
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

        // A área adicional repete o fundo, mantendo a proporção dos detalhes.
        float repeatsX = arenaBounds.width / WORLD_WIDTH;
        float repeatsY = arenaBounds.height / WORLD_HEIGHT;
        batch.draw(background, 0f, 0f, arenaBounds.width, arenaBounds.height,
            0f, 1f, repeatsX, 1f - repeatsY);
        player.drawShadow(batch);
        for (Attack attack : player.getAttacks()) {
            attack.draw(batch);
        }
        drawObjectsInDepthOrder();

        batch.end();
    }

    private void drawObjectsInDepthOrder() {
        worldObjects.clear();
        worldObjects.addAll(enemies);
        worldObjects.add(player);

        // Desenha primeiro quem está mais acima para manter a profundidade entre personagens.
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
        background.dispose();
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
