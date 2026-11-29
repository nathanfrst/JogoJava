package io.github.projeto;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Base dos objetos que possuem posição e podem ser desenhados no mundo. */
public abstract class GameObject {
    // A posição e o tamanho deste retângulo são usados nas colisões.
    protected final Rectangle rect;
    protected Texture texture;

    public GameObject(float x, float y, float width, float height, Texture texture) {
        rect = new Rectangle(x, y, width, height);
        this.texture = texture;
    }

    public GameObject(float x, float y, float width, float height) {
        this(x, y, width, height, null);
    }

    public boolean overlaps(GameObject other) {
        return rect.overlaps(other.rect);
    }

    public Vector2 getCenter(Vector2 result) {
        float centerX = rect.x + rect.width / 2f;
        float centerY = rect.y + rect.height / 2f;
        result.set(centerX, centerY);
        return result;
    }

    public void draw(Batch batch) {
        if (texture == null) {
            return;
        }

        batch.draw(texture, rect.x, rect.y, rect.width, rect.height);
    }

    // Cada tipo de objeto define o que deve mudar durante um frame.
    public abstract void update(float deltaTime);
}
