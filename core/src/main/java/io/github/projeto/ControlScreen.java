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

        float centerX = viewport.getWorldWidth() / 2f;
        float y = viewport.getWorldHeight() / 2f + 180f;
        drawCenteredText("CONTROLES", centerX, y);
        y -= 50f;
        drawCenteredText("W / A / S / D - Mover", centerX, y);
        y -= 40f;
        drawCenteredText("Ataque automático - Slimes próximos", centerX, y);
        y -= 40f;
        drawCenteredText("R - Reiniciar (quando morto)", centerX, y);
        y -= 70f;
        drawCenteredText("Aperte ESPAÇO para iniciar. ", centerX, y);
        y -= 60f;
        drawCenteredText("Recorde de score: " + game.getRecords().getBestScore(), centerX, y);
        y -= 36f;
        drawCenteredText("Melhor tempo: " + game.getRecords().getBestTimeDisplay(), centerX, y);

        batch.end();
    }

    private void drawCenteredText(String text, float centerX, float y) {
        textLayout.setText(font, text);
        float x = centerX - textLayout.width / 2f;
        font.draw(batch, textLayout, x, y);
    }
}
