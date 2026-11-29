package io.github.projeto;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;

/** Desenha somente a grama que está na área visível da câmera. */
public class TerrainRenderer implements Disposable {
    private static final int TILE_PIXELS = 32;
    private static final int ATLAS_COLUMNS = 8;
    private static final int GRASS_VARIATIONS = 32;
    private static final float TILE_SIZE = 32f / 48f;

    private final Texture grassTexture;
    private final TextureRegion[] grass = new TextureRegion[GRASS_VARIATIONS];

    public TerrainRenderer() {
        grassTexture = new Texture(Gdx.files.internal("Mapa/TX Tileset Grass.png"));
        grassTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        for (int index = 0; index < grass.length; index++) {
            int sourceX = (index % ATLAS_COLUMNS) * TILE_PIXELS;
            int sourceY = (index / ATLAS_COLUMNS) * TILE_PIXELS;
            grass[index] = new TextureRegion(grassTexture, sourceX, sourceY, TILE_PIXELS, TILE_PIXELS);
        }
    }

    public void draw(Batch batch, Viewport viewport) {
        float centerX = viewport.getCamera().position.x;
        float centerY = viewport.getCamera().position.y;
        int minX = (int) Math.floor((centerX - viewport.getWorldWidth() / 2f) / TILE_SIZE) - 1;
        int maxX = (int) Math.floor((centerX + viewport.getWorldWidth() / 2f) / TILE_SIZE) + 1;
        int minY = (int) Math.floor((centerY - viewport.getWorldHeight() / 2f) / TILE_SIZE) - 1;
        int maxY = (int) Math.floor((centerY + viewport.getWorldHeight() / 2f) / TILE_SIZE) + 1;

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                int variation = grassVariant(x, y);
                batch.draw(grass[variation], x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
    }

    private static int grassVariant(int x, int y) {
        boolean hasFlowers = variationAt(Math.floorDiv(x, 7), Math.floorDiv(y, 7), 891L) > .7
            && variationAt(x, y, 912L) > .5;
        int row = (int) (variationAt(x, y, 816L) * 4);
        int column = (int) (variationAt(x, y, 415L) * 4);
        if (hasFlowers) {
            column += 4;
        }
        return row * ATLAS_COLUMNS + column;
    }

    private static double variationAt(int x, int y, long seed) {
        // Converte os 53 bits selecionados em um número entre 0 e 1.
        return (mixCoordinates(x, y, seed) >>> 11) / 9007199254740992.0;
    }

    private static long mixCoordinates(int x, int y, long seed) {
        // Esta mistura numérica mantém a aparência da grama fixa para cada posição.
        // Fica isolada aqui porque só serve para variar a imagem, não para as regras do jogo.
        long value = seed ^ (x * 0x632be59bd9b4e019L) ^ (y * 0x9e3779b97f4a7c15L);
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }

    @Override
    public void dispose() {
        grassTexture.dispose();
    }
}
