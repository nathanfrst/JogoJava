package io.github.projeto;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

/** Inicia o jogo e mantém os recursos compartilhados entre as telas. */
public class GdxGame extends Game {
    private SpriteBatch batch;
    private BitmapFont font;
    private RunRecords records;

    @Override
    public void create() {
        records = new RunRecords(Gdx.app.getPreferences(RunRecords.PREFERENCES_NAME));
        batch = new SpriteBatch();
        font = loadFont();
        setScreen(new ControlScreen(this));
    }

    private BitmapFont loadFont() {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
            Gdx.files.internal("CherryCreamSoda-Regular.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter parameters =
            new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameters.size = 24;
        parameters.color = Color.WHITE;

        BitmapFont loadedFont = generator.generateFont(parameters);
        generator.dispose();
        return loadedFont;
    }

    public Batch getBatch() {
        return batch;
    }

    public BitmapFont getFont() {
        return font;
    }

    public RunRecords getRecords() {
        return records;
    }

    @Override
    public void dispose() {
        super.dispose();
        if (screen != null) {
            screen.dispose();
        }

        // Estes recursos pertencem ao jogo, não a uma tela específica.
        batch.dispose();
        font.dispose();
    }
}
