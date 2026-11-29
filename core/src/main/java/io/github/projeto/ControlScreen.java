package io.github.projeto;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

/** Tela inicial com os controles e os melhores resultados do jogador. */
public class ControlScreen extends ScreenAdapter {
    private final GdxGame game;
    private final Batch batch;
    private final BitmapFont font;
    private final Viewport viewport = new ScreenViewport();
    private final GlyphLayout textLayout = new GlyphLayout();

    public ControlScreen(GdxGame game) {
        this.game = game;
        batch = game.getBatch();
        font = game.getFont();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float deltaTime) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            game.setScreen(new GameScreen(game));
            dispose();
            return;
        }

        drawControls();
    }

    private void drawControls() {
        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        float y = viewport.getWorldHeight() / 2f + 180f;
        y = drawLine("CONTROLES", y, 50f);
        y = drawLine("W / A / S / D - Mover", y, 40f);
        y = drawLine("Ataque automático - Slimes próximos", y, 40f);
        y = drawLine("R - Reiniciar (quando morto)", y, 70f);
        y = drawLine("Aperte ESPAÇO para iniciar. ", y, 60f);
        y = drawLine("Recorde de score: " + game.getRecords().getBestScore(), y, 36f);
        drawLine("Melhor tempo: " + game.getRecords().getBestTimeDisplay(), y, 0f);

        batch.end();
    }

    // Desenha uma linha centralizada e devolve a altura da próxima.
    private float drawLine(String text, float y, float spacing) {
        textLayout.setText(font, text);
        float x = viewport.getWorldWidth() / 2f - textLayout.width / 2f;
        font.draw(batch, textLayout, x, y);
        return y - spacing;
    }
}
