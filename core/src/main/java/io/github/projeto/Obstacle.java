package io.github.projeto;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Uma árvore ou um arbusto, com uma imagem e uma área de colisão. */
public class Obstacle extends GameObject {
    private static final float PIXELS_PER_UNIT = 48f;
    private static final float FOOT_OFFSET = .12f;

    public enum Kind {
        TREE_A(true, 16, 8, 128, 152, .5f, .4f),
        TREE_B(true, 152, 8, 112, 152, .5f, .4f),
        TREE_C(true, 288, 24, 96, 136, .5f, .4f),
        BUSH(true, 208, 176, 64, 56, .8f, .5f),
        SMALL_BUSH(false, 32, 192, 32, 32, .4f, .25f);

        final boolean solid;
        final int sourceX;
        final int sourceY;
        final int imageWidth;
        final int imageHeight;
        final float collisionWidth;
        final float collisionHeight;

        // O recorte da imagem usa pixels. A colisão usa unidades do mundo.
        Kind(boolean solid, int sourceX, int sourceY, int imageWidth, int imageHeight,
             float collisionWidth, float collisionHeight) {
            this.solid = solid;
            this.sourceX = sourceX;
            this.sourceY = sourceY;
            this.imageWidth = imageWidth;
            this.imageHeight = imageHeight;
            this.collisionWidth = collisionWidth;
            this.collisionHeight = collisionHeight;
        }
    }

    private final Kind kind;
    private TextureRegion sprite;
    private TextureRegion shadow;

    public Obstacle(float x, float y, Kind kind) {
        super(x, y, kind.collisionWidth, kind.collisionHeight);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }

    public boolean isSolid() {
        return kind.solid;
    }

    public void setSprite(TextureRegion sprite) {
        this.sprite = sprite;
    }

    public void setShadow(TextureRegion shadow) {
        this.shadow = shadow;
    }

    @Override
    public void update(float deltaTime) {
        // A vegetação não se movimenta.
    }

    public void drawShadow(Batch batch) {
        if (shadow == null) {
            return;
        }

        float previousColor = batch.getPackedColor();
        batch.setColor(0f, 0f, 0f, .3f);
        drawImage(batch, shadow);
        batch.setPackedColor(previousColor);
    }

    @Override
    public void draw(Batch batch) {
        if (sprite != null) {
            drawImage(batch, sprite);
        }
    }

    private void drawImage(Batch batch, TextureRegion image) {
        float width = image.getRegionWidth() / PIXELS_PER_UNIT;
        float height = image.getRegionHeight() / PIXELS_PER_UNIT;
        float x = rect.x + (rect.width - width) / 2f;
        float y = rect.y - FOOT_OFFSET;
        batch.draw(image, x, y, width, height);
    }
}
