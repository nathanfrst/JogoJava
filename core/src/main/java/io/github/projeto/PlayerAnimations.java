package io.github.projeto;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/** Carrega as imagens e escolhe o quadro adequado para cada estado do jogador. */
public final class PlayerAnimations implements Disposable {
    public static final int FRAME_WIDTH = 48;
    public static final int FRAME_HEIGHT = 64;
    public static final int FRAME_COUNT = 8;
    private static final int DIRECTION_COUNT = 6;
    private static final float PIXEL_SCALE = 1f / 32f;
    private static final float FOOT_X = 24f;
    private static final float FOOT_Y = 43f;
    private static final float IDLE_DURATION = 1.12f;
    private static final float WALK_DURATION = .64f;

    // Cada linha representa uma direção; cada coluna representa um quadro.
    private final Array<Texture> textures = new Array<>();
    private final TextureRegion[][] idleFrames;
    private final TextureRegion[][] walkFrames;
    private final TextureRegion[][] deathFrames;
    private final TextureRegion[][] deathShadows;
    private final TextureRegion shadow;

    public PlayerAnimations() {
        idleFrames = loadAtlas("Idle/idle.png", DIRECTION_COUNT);
        walkFrames = loadWalkDirections();
        deathFrames = loadAtlas("Death/death_normal.png", DIRECTION_COUNT);
        deathShadows = loadAtlas("Death Shadow/death_normal.png", DIRECTION_COUNT);
        shadow = loadShadow();
    }

    private TextureRegion[][] loadWalkDirections() {
        String[] directionNames = {"down", "left_down", "left_up", "up", "right_up", "right_down"};
        TextureRegion[][] frames = new TextureRegion[DIRECTION_COUNT][];
        for (int direction = 0; direction < directionNames.length; direction++) {
            String fileName = "Walk/walk_" + directionNames[direction] + ".png";
            frames[direction] = loadAtlas(fileName, 1)[0];
        }
        return frames;
    }

    private TextureRegion[][] loadAtlas(String fileName, int rows) {
        Texture texture = loadTexture(fileName);
        int expectedWidth = FRAME_WIDTH * FRAME_COUNT;
        int expectedHeight = FRAME_HEIGHT * rows;
        if (texture.getWidth() != expectedWidth || texture.getHeight() != expectedHeight) {
            throw new IllegalArgumentException("Dimensões inesperadas na animação: " + fileName);
        }
        return TextureRegion.split(texture, FRAME_WIDTH, FRAME_HEIGHT);
    }

    private TextureRegion loadShadow() {
        Texture texture = loadTexture("Shadow.png");
        if (texture.getWidth() != FRAME_WIDTH || texture.getHeight() != FRAME_HEIGHT) {
            throw new IllegalArgumentException("Dimensões inesperadas na sombra do jogador");
        }
        return new TextureRegion(texture);
    }

    private Texture loadTexture(String fileName) {
        Texture texture = new Texture(Gdx.files.internal("Player/" + fileName));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.add(texture);
        return texture;
    }

    public static int frameIndex(PlayerMotion.State state, float time) {
        float duration;
        switch (state) {
            case IDLE:
                duration = IDLE_DURATION;
                break;
            case WALK:
                duration = WALK_DURATION;
                break;
            default:
                duration = PlayerMotion.DEATH_DURATION;
                break;
        }

        int frame = (int) (Math.max(0f, time) / duration * FRAME_COUNT);
        if (state == PlayerMotion.State.DEAD) {
            // A morte para no último quadro; as outras animações se repetem.
            return Math.min(frame, FRAME_COUNT - 1);
        }
        return frame % FRAME_COUNT;
    }

    public TextureRegion getFrame(PlayerMotion motion) {
        int direction = motion.getFacing().ordinal();
        if (motion.getState() == PlayerMotion.State.WALK) {
            return walkFrames[direction][motion.getWalkFrame()];
        }

        int frame = frameIndex(motion.getState(), motion.getStateTime());
        if (motion.getState() == PlayerMotion.State.IDLE) {
            return idleFrames[direction][frame];
        }
        return deathFrames[direction][frame];
    }

    private void drawFrame(Batch batch, TextureRegion frame, Rectangle body) {
        // Alinha os pés da imagem ao retângulo de colisão.
        float x = body.x + body.width / 2f - FOOT_X * PIXEL_SCALE;
        float y = body.y - (FRAME_HEIGHT - FOOT_Y) * PIXEL_SCALE;
        float width = FRAME_WIDTH * PIXEL_SCALE;
        float height = FRAME_HEIGHT * PIXEL_SCALE;
        batch.draw(frame, x, y, width, height);
    }

    public void drawShadow(Batch batch, Rectangle body, PlayerMotion motion) {
        TextureRegion image = shadow;
        if (motion.getState() == PlayerMotion.State.DEAD) {
            int direction = motion.getFacing().ordinal();
            int frame = frameIndex(motion.getState(), motion.getStateTime());
            image = deathShadows[direction][frame];
        }
        drawFrame(batch, image, body);
    }

    public void draw(Batch batch, Rectangle body, PlayerMotion motion) {
        drawFrame(batch, getFrame(motion), body);
    }

    @Override
    public void dispose() {
        for (Texture texture : textures) {
            texture.dispose();
        }
        textures.clear();
    }
}
