package io.github.projeto;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.Disposable;

/** Escurece o cenário e apresenta os resultados depois da morte do jogador. */
public final class GameOverPanel implements Disposable {
    private final Texture backgroundPixel;
    private final GlyphLayout textLayout = new GlyphLayout();
    private final Color savedFontColor = new Color();

    public GameOverPanel() {
        // Um pixel branco pode ser esticado e tingido para formar o fundo escuro.
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        backgroundPixel = new Texture(pixel);
        pixel.dispose();
    }

    public void drawDimBackground(Batch batch, float width, float height) {
        float previousColor = batch.getPackedColor();
        batch.setColor(0f, 0f, 0f, .5f);
        batch.draw(backgroundPixel, 0f, 0f, width, height);
        batch.setPackedColor(previousColor);
    }

    public void draw(Batch batch, BitmapFont font, float width, float height,
                     int score, String time, RunRecords records, boolean newScoreRecord) {
        float previousBatchColor = batch.getPackedColor();
        float previousScaleX = font.getData().scaleX;
        float previousScaleY = font.getData().scaleY;
        savedFontColor.set(font.getColor());
        batch.setColor(Color.WHITE);

        float scale = calculateScale(width, height);
        float centerX = width / 2f;
        float centerY = height / 2f;
        drawResults(batch, font, centerX, centerY, scale, score, time, records, newScoreRecord);

        // A fonte é compartilhada: restaura suas propriedades para os próximos desenhos.
        font.getData().setScale(previousScaleX, previousScaleY);
        font.setColor(savedFontColor);
        batch.setPackedColor(previousBatchColor);
    }

    private float calculateScale(float width, float height) {
        float horizontalScale = (width - 32f) / 600f;
        float verticalScale = (height - 32f) / 380f;
        return Math.max(.1f, Math.min(1f, Math.min(horizontalScale, verticalScale)));
    }

    private void drawResults(Batch batch, BitmapFont font, float centerX, float centerY,
                             float scale, int score, String time, RunRecords records,
                             boolean newScoreRecord) {
        drawCenteredText(batch, font, "FIM DE JOGO", centerX,
            centerY + 150f * scale, 1.35f * scale, Color.WHITE);
        if (newScoreRecord) {
            drawCenteredText(batch, font, "NOVO RECORDE!", centerX,
                centerY + 108f * scale, .65f * scale, Color.LIGHT_GRAY);
        }
        drawCenteredText(batch, font, "Score final: " + score, centerX,
            centerY + 62f * scale, .9f * scale, Color.WHITE);
        drawCenteredText(batch, font, "Tempo sobrevivido: " + time, centerX,
            centerY + 22f * scale, .9f * scale, Color.WHITE);
        drawCenteredText(batch, font, "Recorde de score: " + records.getBestScore(), centerX,
            centerY - 38f * scale, .75f * scale, Color.LIGHT_GRAY);
        drawCenteredText(batch, font, "Melhor tempo: " + records.getBestTimeDisplay(), centerX,
            centerY - 72f * scale, .75f * scale, Color.LIGHT_GRAY);
        drawCenteredText(batch, font, "Aperte R para jogar novamente", centerX,
            centerY - 132f * scale, .75f * scale, Color.WHITE);
    }

    private void drawCenteredText(Batch batch, BitmapFont font, String text,
                                   float centerX, float y, float scale, Color color) {
        font.getData().setScale(scale);
        // A primeira cópia é a sombra das letras; a segunda é o texto visível.
        font.setColor(0f, 0f, 0f, .9f);
        textLayout.setText(font, text);
        float x = centerX - textLayout.width / 2f;
        font.draw(batch, textLayout, x + 2f * scale, y - 2f * scale);
        font.setColor(color);
        textLayout.setText(font, text);
        font.draw(batch, textLayout, x, y);
    }

    @Override
    public void dispose() {
        backgroundPixel.dispose();
    }
}
