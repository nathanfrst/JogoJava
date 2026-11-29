package io.github.projeto;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Slime que anda diretamente em direção à posição atual do jogador. */
public class Enemy extends GameObject {
    private static final float PIXEL_SCALE = 1f / 32f;
    private static final float SPEED = 1.5f;
    // A colisão considera o corpo; a imagem também possui áreas transparentes.
    public static final float HITBOX_WIDTH = 12 * PIXEL_SCALE;
    public static final float HITBOX_HEIGHT = 8 * PIXEL_SCALE;
    private static final float FOOT_OFFSET = 11 * PIXEL_SCALE;

    private final Player player;
    private final Vector2 direction = new Vector2();

    public Enemy(float x, float y, Texture texture, Player player) {
        super(x, y, HITBOX_WIDTH, HITBOX_HEIGHT, texture);
        this.player = player;
    }

    @Override
    public void update(float deltaTime) {
        player.getCenter(direction);
        direction.sub(rect.x + rect.width / 2f, rect.y + rect.height / 2f);

        // Normalizar mantém a velocidade igual em todas as direções.
        float distanceToPlayer = direction.len();
        float movement = Math.min(SPEED * deltaTime, distanceToPlayer);
        direction.nor();
        direction.scl(movement);
        rect.x += direction.x;
        rect.y += direction.y;
    }

    @Override
    public void draw(Batch batch) {
        float imageWidth = texture.getWidth() * PIXEL_SCALE;
        float imageHeight = texture.getHeight() * PIXEL_SCALE;
        float imageX = rect.x + rect.width / 2f - imageWidth / 2f;
        float imageY = rect.y - FOOT_OFFSET;
        batch.draw(texture, imageX, imageY, imageWidth, imageHeight);
    }

    public static Enemy spawn(Rectangle arenaBounds, Texture texture, Player player) {
        int edge = MathUtils.random(3);
        float left = arenaBounds.x;
        float bottom = arenaBounds.y;
        float right = left + arenaBounds.width;
        float top = bottom + arenaBounds.height;
        float imageWidth = texture.getWidth() * PIXEL_SCALE;
        float imageHeight = texture.getHeight() * PIXEL_SCALE;
        float horizontalMargin = (imageWidth - HITBOX_WIDTH) / 2f;
        float x;
        float y;

        // Escolhe uma das quatro bordas e coloca a imagem fora da tela.
        switch (edge) {
            case 0: // Acima.
                x = MathUtils.random(left, right);
                y = top + FOOT_OFFSET;
                break;
            case 1: // À direita.
                x = right + horizontalMargin;
                y = MathUtils.random(bottom, top);
                break;
            case 2: // Abaixo.
                x = MathUtils.random(left, right);
                y = bottom - imageHeight + FOOT_OFFSET;
                break;
            default: // À esquerda.
                x = left - imageWidth + horizontalMargin;
                y = MathUtils.random(bottom, top);
                break;
        }

        return new Enemy(x, y, texture, player);
    }
}
