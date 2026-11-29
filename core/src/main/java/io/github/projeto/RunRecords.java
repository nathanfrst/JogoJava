package io.github.projeto;

import com.badlogic.gdx.Preferences;
import java.util.Locale;

/** Salva os melhores resultados para que continuem disponíveis ao fechar o jogo. */
public final class RunRecords {
    public static final String PREFERENCES_NAME = "JogoJava-records";
    private static final String SCORE_KEY = "bestScore";
    private static final String TIME_KEY = "bestSurvivalSeconds";

    private final Preferences preferences;
    private int bestScore;
    private long bestSurvivalSeconds;

    public RunRecords(Preferences preferences) {
        this.preferences = preferences;
        bestScore = Math.max(0, preferences.getInteger(SCORE_KEY, 0));
        bestSurvivalSeconds = Math.max(0L, preferences.getLong(TIME_KEY, 0L));
    }

    public boolean submit(int score, double survivalSeconds) {
        long wholeSeconds = 0L;
        if (Double.isFinite(survivalSeconds)) {
            wholeSeconds = (long) Math.max(0d, survivalSeconds);
        }

        boolean improvedScore = score > bestScore;
        boolean improvedTime = wholeSeconds > bestSurvivalSeconds;
        if (!improvedScore && !improvedTime) {
            return false;
        }

        if (improvedScore) {
            bestScore = score;
        }
        if (improvedTime) {
            bestSurvivalSeconds = wholeSeconds;
        }
        preferences.putInteger(SCORE_KEY, bestScore);
        preferences.putLong(TIME_KEY, bestSurvivalSeconds);
        preferences.flush();

        // A mensagem de novo recorde na tela se refere à pontuação.
        return improvedScore;
    }

    public int getBestScore() {
        return bestScore;
    }

    public String getBestTimeDisplay() {
        long minutes = bestSurvivalSeconds / 60;
        long seconds = bestSurvivalSeconds % 60;
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }
}
