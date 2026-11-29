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
    // O mesmo índice identifica a posição, o tamanho e a cor de cada texto.
    private static final float[] LINE_OFFSETS = {150f, 108f, 62f, 22f, -38f, -72f, -132f};
    private static final float[] LINE_SCALES = {1.35f, .65f, .9f, .9f, .75f, .75f, .75f};
    private static final Color[] LINE_COLORS = {
        Color.WHITE, Color.LIGHT_GRAY, Color.WHITE, Color.WHITE,
        Color.LIGHT_GRAY, Color.LIGHT_GRAY, Color.WHITE
    };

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

        float horizontalScale = (width - 32f) / 600f;
        float verticalScale = (height - 32f) / 380f;
        float scale = Math.max(.1f, Math.min(1f, Math.min(horizontalScale, verticalScale)));
        float centerX = width / 2f;
        float centerY = height / 2f;
        String[] lines = {
            "FIM DE JOGO",
            newScoreRecord ? "NOVO RECORDE!" : null,
            "Score final: " + score,
            "Tempo sobrevivido: " + time,
            "Recorde de score: " + records.getBestScore(),
            "Melhor tempo: " + records.getBestTimeDisplay(),
            "Aperte R para jogar novamente"
        };
        for (int index = 0; index < lines.length; index++) {
            if (lines[index] != null) {
                drawCenteredText(batch, font, lines[index], centerX,
                    centerY + LINE_OFFSETS[index] * scale,
                    LINE_SCALES[index] * scale, LINE_COLORS[index]);
            }
        }

        // A fonte é compartilhada: restaura suas propriedades para os próximos desenhos.
        font.getData().setScale(previousScaleX, previousScaleY);
        font.setColor(savedFontColor);
        batch.setPackedColor(previousBatchColor);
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
