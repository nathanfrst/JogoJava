package io.github.projeto;

import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

/** Reúne a vida, o movimento e os ataques do jogador. */
public class Player extends GameObject {
    private static final float MAX_LIFE = 5f;
    private static final float ATTACK_COOLDOWN = 1.6f;
    private static final float ATTACK_RANGE = 2f;
    private static final float BODY_WIDTH = 20f / 32f;
    private static final float BODY_HEIGHT = 26f / 32f;

    private final ObstacleWorld obstacleWorld;
    private final PlayerAnimations visuals;
    private final PlayerMotion motion = new PlayerMotion();
    private final Animation<Texture> attackAnimation;
    private final Sound attackSound;
    private final Array<Attack> attacks = new Array<>();
    private final Vector2 attackDirection = new Vector2(0f, -1f);
    private final Vector2 center = new Vector2();
    private final Rectangle targetView = new Rectangle();

    private Array<Enemy> targetEnemies;
    private boolean limitToView;
    private float life = MAX_LIFE;
    private float attackTimer;

    public Player(float x, float y, PlayerAnimations visuals,
                  Animation<Texture> attackAnimation, Sound attackSound,
                  ObstacleWorld obstacleWorld) {
        super(x, y, BODY_WIDTH, BODY_HEIGHT);
        this.visuals = visuals;
        this.attackAnimation = attackAnimation;
        this.attackSound = attackSound;
        this.obstacleWorld = obstacleWorld;
    }

    public void reset(float x, float y) {
        rect.setPosition(x, y);
        life = MAX_LIFE;
        attackTimer = ATTACK_COOLDOWN;
        attacks.clear();
        targetEnemies = null;
        limitToView = false;
        attackDirection.set(0f, -1f);
        motion.reset();
    }

    @Override
    public void update(float deltaTime) {
        // O relógio da animação continua avançando durante a morte.
        motion.step(deltaTime);
        if (isDead()) {
            return;
        }

        obstacleWorld.move(rect, motion.getDisplacementX(), motion.getDisplacementY());
        updateAutomaticAttack(deltaTime);
        updateAttacks(deltaTime);
    }

    private void updateAutomaticAttack(float deltaTime) {
        Enemy target = findClosestEnemy();
        attackTimer = Math.max(0f, attackTimer - deltaTime);
        if (target == null || attackTimer > 0f) {
            return;
        }

        float directionX = target.rect.x + target.rect.width / 2f - rect.x - rect.width / 2f;
        float directionY = target.rect.y + target.rect.height / 2f - rect.y - rect.height / 2f;
        attackDirection.set(directionX, directionY);

        // Se os centros coincidirem, usa a última direção do movimento.
        if (attackDirection.isZero()) {
            attackDirection.set(motion.getLastX(), motion.getLastY());
        }
        attackDirection.nor();
        attackTimer = ATTACK_COOLDOWN;
        attackSound.play();
        attacks.add(new Attack(getCenter(center), attackDirection, attackAnimation));
    }

    private Enemy findClosestEnemy() {
        if (targetEnemies == null) {
            return null;
        }

        float playerCenterX = rect.x + rect.width / 2f;
        float playerCenterY = rect.y + rect.height / 2f;
        float nearestDistanceSquared = Float.POSITIVE_INFINITY;
        Enemy closestEnemy = null;

        for (Enemy enemy : targetEnemies) {
            if (limitToView && !targetView.overlaps(enemy.rect)) {
                continue;
            }

            float directionX = enemy.rect.x + enemy.rect.width / 2f - playerCenterX;
            float directionY = enemy.rect.y + enemy.rect.height / 2f - playerCenterY;
            // Compara os quadrados das distâncias para dispensar a raiz quadrada.
            float distanceSquared = directionX * directionX + directionY * directionY;
            if (distanceSquared <= ATTACK_RANGE * ATTACK_RANGE
                && distanceSquared < nearestDistanceSquared) {
                closestEnemy = enemy;
                nearestDistanceSquared = distanceSquared;
            }
        }
        return closestEnemy;
    }

    private void updateAttacks(float deltaTime) {
        // Percorrer de trás para frente permite remover sem pular elementos.
        for (int index = attacks.size - 1; index >= 0; index--) {
            Attack attack = attacks.get(index);
            attack.update(deltaTime);
            if (attack.isDone()) {
                attacks.removeIndex(index);
            }
        }
    }

    public void aimAtEnemies(Array<Enemy> enemies, Rectangle visibleArea) {
        targetEnemies = enemies;
        limitToView = visibleArea != null;
        if (limitToView) {
            targetView.set(visibleArea);
        }
    }

    public void changeDirection(Vector2 direction) {
        motion.setDirection(direction.x, direction.y);
    }

    public void subLife(float amount) {
        if (isDead()) {
            return;
        }

        life = Math.max(0f, life - amount);
        if (isDead()) {
            motion.die();
            attacks.clear();
        }
    }

    public float getLife() {
        return life;
    }

    public boolean isAlive() {
        return life > 0f;
    }

    public boolean isDead() {
        return life <= 0f;
    }

    public boolean isDeathAnimationFinished() {
        return motion.isDeathFinished();
    }

    public Array<Attack> getAttacks() {
        return attacks;
    }

    ObstacleWorld getObstacleWorld() {
        return obstacleWorld;
    }

    public void drawShadow(Batch batch) {
        visuals.drawShadow(batch, rect, motion);
    }

    @Override
    public void draw(Batch batch) {
        visuals.draw(batch, rect, motion);
    }
}
