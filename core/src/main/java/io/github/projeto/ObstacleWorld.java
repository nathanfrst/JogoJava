package io.github.projeto;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Gera a vegetação perto da câmera e resolve colisões com árvores e arbustos. */
public class ObstacleWorld implements Disposable {
    private static final float CHUNK_SIZE = 8f;
    private static final int SOLID_PLANTS_PER_CHUNK = 2;
    private static final int SMALL_BUSHES_PER_CHUNK = 4;
    private static final long WORLD_SEED = 20261123L;
    private static final float MOVE_STEP = .1f;
    private static final float VIEW_MARGIN = 3f;
    private static final float COLLISION_MARGIN = 1f;
    private static final Obstacle.Kind[] SOLID_KINDS = {
        Obstacle.Kind.TREE_A, Obstacle.Kind.TREE_B,
        Obstacle.Kind.TREE_C, Obstacle.Kind.BUSH
    };

    private final Map<GridPoint2, Array<Obstacle>> chunks = new HashMap<>();
    private final Array<Obstacle> visibleObstacles = new Array<>();
    private final Array<Obstacle> nearbyObstacles = new Array<>();
    private final Rectangle spawnClearing;
    private final Map<Obstacle.Kind, TextureRegion> sprites = new HashMap<>();
    private final Map<Obstacle.Kind, TextureRegion> shadows = new HashMap<>();
    private Texture plantTexture;
    private Texture plantShadowTexture;

    public ObstacleWorld(float spawnX, float spawnY) {
        spawnClearing = new Rectangle(spawnX - 2f, spawnY - 2f, 5f, 5f);
    }

    private static int chunkAt(float position) {
        // floor também funciona em posições negativas.
        return MathUtils.floor(position / CHUNK_SIZE);
    }

    private Array<Obstacle> getOrCreateChunk(int chunkX, int chunkY) {
        GridPoint2 coordinates = new GridPoint2(chunkX, chunkY);
        Array<Obstacle> obstacles = chunks.get(coordinates);
        if (obstacles == null) {
            obstacles = generateChunk(chunkX, chunkY);
            chunks.put(coordinates, obstacles);
        }
        return obstacles;
    }

    private Array<Obstacle> generateChunk(int chunkX, int chunkY) {
        // A semente por posição mantém a vegetação igual ao voltar ao mesmo lugar.
        long seed = WORLD_SEED ^ ((long) chunkX * 73856093L) ^ ((long) chunkY * 19349663L);
        RandomXS128 random = new RandomXS128(seed);
        Array<Obstacle> obstacles = new Array<>();

        for (int index = 0; index < SOLID_PLANTS_PER_CHUNK; index++) {
            float x = chunkX * CHUNK_SIZE + 1f + random.nextFloat() * 6f;
            float y = chunkY * CHUNK_SIZE + 1f + random.nextFloat() * 6f;
            Obstacle.Kind kind = SOLID_KINDS[random.nextInt(SOLID_KINDS.length)];
            Obstacle plant = new Obstacle(x, y, kind);
            if (!plant.rect.overlaps(spawnClearing) && !overlapsSolid(plant.rect, obstacles)) {
                obstacles.add(plant);
            }
        }

        for (int index = 0; index < SMALL_BUSHES_PER_CHUNK; index++) {
            float x = chunkX * CHUNK_SIZE + random.nextFloat() * CHUNK_SIZE;
            float y = chunkY * CHUNK_SIZE + random.nextFloat() * CHUNK_SIZE;
            Obstacle bush = new Obstacle(x, y, Obstacle.Kind.SMALL_BUSH);
            if (!overlapsSolid(bush.rect, obstacles)) {
                obstacles.add(bush);
            }
        }
        return obstacles;
    }

    private boolean overlapsSolid(Rectangle body, Array<Obstacle> obstacles) {
        for (Obstacle obstacle : obstacles) {
            if (obstacle.isSolid() && body.overlaps(obstacle.rect)) {
                return true;
            }
        }
        return false;
    }

    public void refresh(Viewport viewport) {
        float centerX = viewport.getCamera().position.x;
        float centerY = viewport.getCamera().position.y;
        int minX = chunkAt(centerX - viewport.getWorldWidth() / 2f - VIEW_MARGIN);
        int maxX = chunkAt(centerX + viewport.getWorldWidth() / 2f + VIEW_MARGIN);
        int minY = chunkAt(centerY - viewport.getWorldHeight() / 2f - VIEW_MARGIN);
        int maxY = chunkAt(centerY + viewport.getWorldHeight() / 2f + VIEW_MARGIN);

        visibleObstacles.clear();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                visibleObstacles.addAll(getOrCreateChunk(x, y));
            }
        }

        // O iterador permite remover regiões distantes durante a própria visita.
        Iterator<GridPoint2> iterator = chunks.keySet().iterator();
        while (iterator.hasNext()) {
            GridPoint2 coordinates = iterator.next();
            if (coordinates.x < minX || coordinates.x > maxX
                || coordinates.y < minY || coordinates.y > maxY) {
                iterator.remove();
            }
        }
    }

    private Array<Obstacle> getNearbyObstacles(Rectangle body) {
        int minX = chunkAt(body.x - COLLISION_MARGIN);
        int maxX = chunkAt(body.x + body.width + COLLISION_MARGIN);
        int minY = chunkAt(body.y - COLLISION_MARGIN);
        int maxY = chunkAt(body.y + body.height + COLLISION_MARGIN);

        // Reaproveita a lista em cada consulta de colisão.
        nearbyObstacles.clear();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                nearbyObstacles.addAll(getOrCreateChunk(x, y));
            }
        }
        return nearbyObstacles;
    }

    public boolean canStand(Rectangle body) {
        return !overlapsSolid(body, getNearbyObstacles(body));
    }

    public void move(Rectangle body, float movementX, float movementY) {
        // Passos pequenos impedem que o corpo atravesse um tronco entre dois frames.
        float longestMovement = Math.max(Math.abs(movementX), Math.abs(movementY));
        int steps = Math.max(1, (int) Math.ceil(longestMovement / MOVE_STEP));
        for (int step = 0; step < steps; step++) {
            moveAxis(body, movementX / steps, true);
            moveAxis(body, movementY / steps, false);
        }
    }

    private void moveAxis(Rectangle body, float movement, boolean horizontal) {
        if (movement == 0f) {
            return;
        }
        if (horizontal) {
            body.x += movement;
        } else {
            body.y += movement;
        }

        for (Obstacle obstacle : getNearbyObstacles(body)) {
            if (obstacle.isSolid() && body.overlaps(obstacle.rect)) {
                stopAtObstacle(body, obstacle.rect, movement, horizontal);
            }
        }
    }

    private void stopAtObstacle(Rectangle body, Rectangle obstacle,
                                float movement, boolean horizontal) {
        if (horizontal) {
            if (movement > 0f) {
                body.x = obstacle.x - body.width;
            } else {
                body.x = obstacle.x + obstacle.width;
            }
        } else if (movement > 0f) {
            body.y = obstacle.y - body.height;
        } else {
            body.y = obstacle.y + obstacle.height;
        }
    }

    public void reset() {
        chunks.clear();
        visibleObstacles.clear();
        nearbyObstacles.clear();
    }

    public Array<Obstacle> getObstacles() {
        return visibleObstacles;
    }

    public void prepareSprites() {
        if (plantTexture == null) {
            loadSprites();
        }
        for (Obstacle obstacle : visibleObstacles) {
            obstacle.setSprite(sprites.get(obstacle.getKind()));
            obstacle.setShadow(shadows.get(obstacle.getKind()));
        }
    }

    private void loadSprites() {
        plantTexture = loadTexture("Mapa/TX Plant.png");
        plantShadowTexture = loadTexture("Mapa/TX Shadow Plant.png");
        for (Obstacle.Kind kind : Obstacle.Kind.values()) {
            sprites.put(kind, new TextureRegion(plantTexture,
                kind.sourceX, kind.sourceY, kind.imageWidth, kind.imageHeight));
            if (kind.solid) {
                shadows.put(kind, new TextureRegion(plantShadowTexture,
                    kind.sourceX, kind.sourceY, kind.imageWidth, kind.imageHeight));
            }
        }
    }

    private Texture loadTexture(String fileName) {
        Texture texture = new Texture(Gdx.files.internal(fileName));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    @Override
    public void dispose() {
        if (plantTexture != null) {
            plantTexture.dispose();
        }
        if (plantShadowTexture != null) {
            plantShadowTexture.dispose();
        }
        sprites.clear();
        shadows.clear();
        reset();
    }
}
