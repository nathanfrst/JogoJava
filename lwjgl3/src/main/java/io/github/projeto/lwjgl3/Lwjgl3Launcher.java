package io.github.projeto.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import io.github.projeto.GdxGame;

/** Ponto de entrada: configura a janela e entrega a execução ao libGDX. */
public class Lwjgl3Launcher {
    public static void main(String[] args) {
        // O auxiliar gerado pelo libGDX cuida da compatibilidade entre sistemas.
        if (StartupHelper.startNewJvmIfRequired()) {
            return;
        }

        Lwjgl3ApplicationConfiguration configuration = createConfiguration();
        new Lwjgl3Application(new GdxGame(), configuration);
    }

    private static Lwjgl3ApplicationConfiguration createConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Projeto");
        configuration.useVsync(true);
        configuration.setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1);
        configuration.setWindowedMode(1200, 720);
        configuration.setWindowIcon("libgdx128.png", "libgdx64.png", "libgdx32.png", "libgdx16.png");
        return configuration;
    }
}
