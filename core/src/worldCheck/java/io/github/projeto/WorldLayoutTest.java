package io.github.projeto;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Verifica o mapa e os slimes sem abrir uma janela ou carregar imagens. */
public final class WorldLayoutTest {
    public static void main(String[] args) {
        testWorld();
        testDirectPursuit();
        testSlimeCollision();
        testAutomaticTargetSelection();
        testWalking();
        testLife();
        System.out.println("WORLD_LAYOUT_PASS: grama, árvores, arbustos, vida e perseguição direta");
    }

    private static void testWorld() {
        ObstacleWorld world = new ObstacleWorld(8f, 4.5f);
        Viewport view = new Viewport() {};
        view.setCamera(new OrthographicCamera());
        view.setWorldSize(20f, 14f);
        require(world.canStand(new Rectangle(8f, 4.5f, .625f, .8125f)), "Início bloqueado");
        java.util.Set<Obstacle.Kind> foundKinds = new java.util.HashSet<>();
        for (int i = -8; i <= 8; i++) {
            view.getCamera().position.set(i * 8f, i * 4f, 0f);
            world.refresh(view);
            for (Obstacle obstacle : world.getObstacles()) {
                foundKinds.add(obstacle.getKind());
                require(obstacle.getKind() == Obstacle.Kind.TREE_A
                    || obstacle.getKind() == Obstacle.Kind.TREE_B
                    || obstacle.getKind() == Obstacle.Kind.TREE_C
                    || obstacle.getKind() == Obstacle.Kind.BUSH
                    || obstacle.getKind() == Obstacle.Kind.SMALL_BUSH,
                    "O mapa gerou um objeto diferente de árvore ou arbusto");
                if (obstacle.isSolid()) {
                    require(!world.canStand(obstacle.rect), "Colisão de objeto ausente");
                }
            }
        }
        require(foundKinds.size() == 5, "Vegetação ausente no mapa");
        view.getCamera().position.set(8f, 4.5f, 0f);
        world.refresh(view);
        List<String> before = snapshot(world);
        view.getCamera().position.set(-500f, 500f, 0f);
        world.refresh(view);
        view.getCamera().position.set(8f, 4.5f, 0f);
        world.refresh(view);
        require(before.equals(snapshot(world)), "O mapa mudou ao voltar à mesma região");

        world.reset();
        world.refresh(view);
        require(before.equals(snapshot(world)), "Reinício alterou a distribuição do mapa");

        world.dispose();
    }

    private static void testDirectPursuit() {
        ObstacleWorld world = new ObstacleWorld(0f, 0f);
        Player player = new Player(1f, 1f, null, null, null, world);
        Enemy slime = new Enemy(0f, 0f, null, player);
        Vector2 start = slime.getCenter(new Vector2());
        Vector2 expected = player.getCenter(new Vector2()).sub(start).nor();
        slime.update(.1f);
        Vector2 movement = slime.getCenter(new Vector2()).sub(start);
        near(movement.len(), .15f, "Velocidade do slime mudou");
        near(movement.x, expected.x * .15f, "Direção horizontal incorreta");
        near(movement.y, expected.y * .15f, "Direção vertical incorreta");

        player.rect.setPosition(-1f, 0f);
        float previousX = slime.rect.x;
        slime.update(.1f);
        require(slime.rect.x < previousX, "Slime não acompanha a posição atual do jogador");
        Vector2 playerCenter = player.getCenter(new Vector2());
        slime.rect.setPosition(playerCenter.x - slime.rect.width / 2f,
            playerCenter.y - slime.rect.height / 2f);
        slime.update(1f);
        near(slime.getCenter(new Vector2()).dst(playerCenter), 0f, "Slime oscila sobre o jogador");

        slime.rect.x -= .01f;
        slime.update(1f);
        near(slime.getCenter(new Vector2()).dst(playerCenter), 0f, "Slime ultrapassa o jogador");
        world.dispose();
    }

    private static void testSlimeCollision() {
        ObstacleWorld world = new ObstacleWorld(8f, 4.5f);
        Viewport view = new Viewport() {};
        view.setCamera(new OrthographicCamera());
        view.setWorldSize(20f, 14f);
        view.getCamera().position.set(8f, 4.5f, 0f);
        world.refresh(view);
        for (Obstacle obstacle : world.getObstacles()) {
            if (!obstacle.isSolid()) continue;
            float centerY = obstacle.rect.y + obstacle.rect.height / 2f;
            Player player = new Player(obstacle.rect.x + obstacle.rect.width + .2f,
                centerY - .8125f / 2f, null, null, null, world);
            Enemy slime = new Enemy(obstacle.rect.x - Enemy.HITBOX_WIDTH - .1f,
                centerY - Enemy.HITBOX_HEIGHT / 2f, null, player);
            if (!world.canStand(player.rect) || !world.canStand(slime.rect)) continue;
            float initialY = slime.rect.y;
            slime.update(1f);
            require(slime.rect.x + slime.rect.width <= obstacle.rect.x + .0001f,
                "Slime atravessou um objeto sólido");
            near(slime.rect.y, initialY, "Slime calculou um desvio");
            world.dispose();
            return;
        }
        throw new AssertionError("Não encontrou objeto para testar a colisão do slime");
    }

    private static void testAutomaticTargetSelection() {
        ObstacleWorld world = new ObstacleWorld(0f, 0f);
        int[] playedSounds = {0};
        com.badlogic.gdx.audio.Sound sound = (com.badlogic.gdx.audio.Sound)
            java.lang.reflect.Proxy.newProxyInstance(com.badlogic.gdx.audio.Sound.class.getClassLoader(),
                new Class<?>[]{com.badlogic.gdx.audio.Sound.class}, (proxy, method, args) -> {
                    if (method.getName().equals("play")) {
                        playedSounds[0]++;
                        return 1L;
                    }
                    return null;
                });
        com.badlogic.gdx.utils.Array<com.badlogic.gdx.graphics.Texture> frames = new com.badlogic.gdx.utils.Array<>();
        frames.add((com.badlogic.gdx.graphics.Texture) null);
        com.badlogic.gdx.graphics.g2d.Animation<com.badlogic.gdx.graphics.Texture> animation =
            new com.badlogic.gdx.graphics.g2d.Animation<>(.1f, frames);
        Player player = new Player(0f, 0f, null, animation, sound, world);
        player.reset(0f, 0f);
        player.update(1.6f);
        com.badlogic.gdx.utils.Array<Enemy> enemies = new com.badlogic.gdx.utils.Array<>();
        Enemy near = new Enemy(.5f, 0f, null, player);
        Enemy far = new Enemy(5f, 0f, null, player);
        Enemy outsideView = new Enemy(-.2f, 0f, null, player);
        enemies.addAll(far, near, outsideView);
        Rectangle view = new Rectangle(.4f, -1f, 10f, 10f);
        player.aimAtEnemies(enemies, view);
        player.update(0f);
        require(player.getAttacks().size == 1 && player.getAttacks().first().canHit(near),
            "Ataque escolheu um slime distante ou fora da tela");
        enemies.removeValue(near, true);
        player.getAttacks().clear();
        player.update(1.6f);
        require(playedSounds[0] == 1 && player.getAttacks().isEmpty(),
            "Ataque ignora alcance ou área visível");
        enemies.clear();
        player.aimAtEnemies(enemies, view);
        player.update(2f);
        require(player.getAttacks().isEmpty(), "Ataque disparou sem um slime próximo");
        world.dispose();
    }

    private static void testWalking() {
        PlayerMotion motion = new PlayerMotion();
        motion.reset();
        require(motion.getState() == PlayerMotion.State.IDLE, "Jogador não começou parado");
        motion.setDirection(1f, 0f);
        motion.step(.5f);
        near(motion.getDisplacementX(), 1f, "Velocidade da caminhada mudou");
        near(motion.getDisplacementY(), 0f, "Caminhada horizontal desloca no eixo vertical");

        motion.setDirection(1f, 1f);
        motion.step(.5f);
        float distance = (float) Math.hypot(motion.getDisplacementX(), motion.getDisplacementY());
        near(distance, 1f, "Movimento diagonal está mais rápido");

        motion.reset();
        motion.setDirection(1f, 0f);
        motion.step(.08f);
        int frame = motion.getWalkFrame();
        motion.setDirection(1f, 1f);
        require(motion.getWalkFrame() == frame, "Trocar direção reiniciou a caminhada");
        motion.step(.08f);
        require(motion.getWalkFrame() == (frame + 1) % 8, "Animação parou ao trocar direção");
        motion.setDirection(0f, 0f);
        motion.step(.1f);
        require(motion.getState() == PlayerMotion.State.IDLE, "Soltar as teclas não para o jogador");
        near(motion.getDisplacementX(), 0f, "Jogador continua andando sem entrada");
        near(motion.getDisplacementY(), 0f, "Jogador continua andando sem entrada");

        motion.setDirection(-1f, -1f);
        motion.die();
        motion.setDirection(1f, 0f);
        motion.step(1f);
        require(motion.getState() == PlayerMotion.State.DEAD && motion.isDeathFinished(),
            "Estado ou animação de morte falhou");
        near(motion.getDisplacementX(), 0f, "Jogador morto ainda se move");
        near(motion.getDisplacementY(), 0f, "Jogador morto ainda se move");
        require(PlayerAnimations.frameIndex(PlayerMotion.State.DEAD, 10f) == 7,
            "Animação de morte não mantém o quadro final");
        motion.reset();
        require(motion.getState() == PlayerMotion.State.IDLE && motion.getWalkFrame() == 0,
            "Reinício não restaurou o movimento");
    }

    private static void testLife() {
        ObstacleWorld world = new ObstacleWorld(0f, 0f);
        Player player = new Player(0f, 0f, null, null, null, world);
        near(player.getLife(), 5f, "Vida inicial incorreta");
        player.subLife(.25f);
        near(player.getLife(), 4.75f, "Vida perdeu a precisão de float");
        player.update(1f);
        near(player.getLife(), 4.75f, "Vida mudou sem dano");
        player.subLife(100f);
        near(player.getLife(), 0f, "Vida ficou negativa");
        require(player.isDead(), "Jogador não morreu com vida zero");
        player.reset(0f, 0f);
        near(player.getLife(), 5f, "Reinício não restaurou a vida");
        require(player.isAlive(), "Jogador não voltou à vida");
        world.dispose();
    }

    private static List<String> snapshot(ObstacleWorld world) {
        List<String> objects = new ArrayList<>();
        for (Obstacle obstacle : world.getObstacles()) {
            objects.add(obstacle.getKind() + ":" + obstacle.rect.x + ":" + obstacle.rect.y);
        }
        Collections.sort(objects);
        return objects;
    }

    private static void near(float actual, float expected, String message) {
        require(Math.abs(actual - expected) < .0001f, message);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
