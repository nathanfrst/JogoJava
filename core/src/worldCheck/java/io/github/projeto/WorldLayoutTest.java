package io.github.projeto;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Verifica movimento, perseguição, ataques e vida sem abrir uma janela. */
public final class WorldLayoutTest {
    public static void main(String[] args) {
        testFreeMovement();
        testDirectPursuit();
        testAutomaticTargetSelection();
        testWalking();
        testLife();
        System.out.println("WORLD_LAYOUT_PASS: movimento livre, perseguição direta, ataques e vida");
    }

    private static void testFreeMovement() {
        Player player = new Player(0f, 0f, null, null, null);
        float[][] positions = {{0f, 0f}, {8f, 4.5f}, {-32f, -32f}, {10000f, -10000f}};
        for (float[] position : positions) {
            player.reset(position[0], position[1]);
            player.changeDirection(new Vector2(1f, 0f));
            player.update(5f);
            near(player.rect.x, position[0] + 10f, "Cenário bloqueou o movimento horizontal");
            near(player.rect.y, position[1], "Movimento horizontal alterou a posição vertical");
            player.changeDirection(new Vector2(0f, -1f));
            player.update(5f);
            near(player.rect.y, position[1] - 10f, "Cenário bloqueou o movimento vertical");
        }
    }

    private static void testDirectPursuit() {
        Player player = new Player(1f, 1f, null, null, null);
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
    }

    private static void testAutomaticTargetSelection() {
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
        Player player = new Player(0f, 0f, null, animation, sound);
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
        Player player = new Player(0f, 0f, null, null, null);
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
    }

    private static void near(float actual, float expected, String message) {
        require(Math.abs(actual - expected) < .0001f, message);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
