package io.github.projeto;

/** Calcula o movimento e controla o estado atual do jogador. Não carrega imagens. */
public final class PlayerMotion {
    public enum State { IDLE, WALK, DEAD }

    // A ordem corresponde às linhas das imagens do personagem.
    public enum Facing { DOWN, LEFT_DOWN, LEFT_UP, UP, RIGHT_UP, RIGHT_DOWN }

    public static final float SPEED = 2f;
    public static final float DEATH_DURATION = .88f;
    private static final float WALK_FRAME_DURATION = .08f;
    private static final int WALK_FRAME_COUNT = 8;
    private static final double TIME_TOLERANCE = 1e-9;

    private State state = State.IDLE;
    private Facing facing = Facing.DOWN;
    private float inputX;
    private float inputY;
    private float lastDirectionX;
    private float lastDirectionY = -1f;
    private float stateTime;
    private float displacementX;
    private float displacementY;
    private int walkFrame;
    private double walkFrameTime;

    public void reset() {
        state = State.IDLE;
        facing = Facing.DOWN;
        inputX = 0f;
        inputY = 0f;
        lastDirectionX = 0f;
        lastDirectionY = -1f;
        stateTime = 0f;
        displacementX = 0f;
        displacementY = 0f;
        walkFrame = 0;
        walkFrameTime = 0;
    }

    public void setDirection(float x, float y) {
        if (state == State.DEAD) {
            return;
        }

        float length = (float) Math.sqrt(x * x + y * y);
        if (length > 0f) {
            // Divide pelo comprimento para manter a mesma velocidade na diagonal.
            inputX = x / length;
            inputY = y / length;
            lastDirectionX = inputX;
            lastDirectionY = inputY;
            facing = directionFacing(inputX, inputY);
            changeState(State.WALK);
        } else {
            inputX = 0f;
            inputY = 0f;
            changeState(State.IDLE);
        }
    }

    public static Facing directionFacing(float x, float y) {
        if (x < 0f && y < 0f) {
            return Facing.LEFT_DOWN;
        }
        if (x > 0f && y < 0f) {
            return Facing.RIGHT_DOWN;
        }

        // A imagem possui seis direções. Movimentos quase verticais usam cima/baixo.
        if (Math.abs(x) < Math.abs(y) * .58f) {
            if (y > 0f) {
                return Facing.UP;
            }
            return Facing.DOWN;
        }
        if (x < 0f) {
            if (y > 0f) {
                return Facing.LEFT_UP;
            }
            return Facing.LEFT_DOWN;
        }
        if (y > 0f) {
            return Facing.RIGHT_UP;
        }
        return Facing.RIGHT_DOWN;
    }

    public void step(float deltaTime) {
        float delta = Math.max(0f, deltaTime);
        displacementX = 0f;
        displacementY = 0f;
        stateTime += delta;
        if (state == State.DEAD) {
            return;
        }

        if (state == State.WALK) {
            updateWalkAnimation(delta);
        }

        // Distância = direção normalizada * velocidade * tempo.
        displacementX = inputX * SPEED * delta;
        displacementY = inputY * SPEED * delta;
    }

    private void updateWalkAnimation(float deltaTime) {
        // Trocar a direção não reinicia este relógio, evitando saltos na animação.
        walkFrameTime += deltaTime;
        int framesToAdvance = (int) ((walkFrameTime + TIME_TOLERANCE) / WALK_FRAME_DURATION);
        if (framesToAdvance > 0) {
            walkFrame = (walkFrame + framesToAdvance) % WALK_FRAME_COUNT;
            walkFrameTime -= framesToAdvance * WALK_FRAME_DURATION;
        }
    }

    private void changeState(State nextState) {
        if (state != nextState) {
            state = nextState;
            stateTime = 0f;
        }
    }

    public void die() {
        if (state == State.DEAD) {
            return;
        }

        changeState(State.DEAD);
        inputX = 0f;
        inputY = 0f;
        displacementX = 0f;
        displacementY = 0f;
    }

    public int getWalkFrame() {
        return walkFrame;
    }

    public State getState() {
        return state;
    }

    public Facing getFacing() {
        return facing;
    }

    public float getStateTime() {
        return stateTime;
    }

    public float getDisplacementX() {
        return displacementX;
    }

    public float getDisplacementY() {
        return displacementY;
    }

    public float getLastX() {
        return lastDirectionX;
    }

    public float getLastY() {
        return lastDirectionY;
    }

    public boolean isDeathFinished() {
        return state == State.DEAD && stateTime >= DEATH_DURATION;
    }
}
