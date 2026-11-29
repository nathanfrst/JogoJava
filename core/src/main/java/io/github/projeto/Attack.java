package io.github.projeto;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;

/** Um golpe temporário: possui uma área de acerto e uma animação. */
public class Attack extends GameObject {
    private static final float DURATION = 0.4f;
    private static final float SIZE = 1f;
    private static final float DISTANCE_FROM_PLAYER = SIZE * 0.75f;

    private final Animation<Texture> animation;
    private float remainingTime = DURATION;

    public Attack(Vector2 position, Vector2 direction, Animation<Texture> animation) {
        // O golpe aparece um pouco à frente do centro do jogador.
        super(position.x - SIZE / 2f + direction.x * DISTANCE_FROM_PLAYER,
            position.y - SIZE / 2f + direction.y * DISTANCE_FROM_PLAYER,
            SIZE, SIZE);
        this.animation = animation;
    }

    @Override
    public void update(float deltaTime) {
        remainingTime -= deltaTime;
    }

    public boolean canHit(GameObject target) {
        return !isDone() && overlaps(target);
    }

    public boolean isDone() {
        return remainingTime <= 0f;
    }

    @Override
    public void draw(Batch batch) {
        // Ajusta a animação para que todos os quadros caibam na duração do golpe.
        float progress = 1f - Math.max(0f, remainingTime / DURATION);
        float animationTime = animation.getAnimationDuration() * progress;
        texture = animation.getKeyFrame(animationTime, false);
        super.draw(batch);
    }
}
