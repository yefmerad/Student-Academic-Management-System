package sams.ui;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

/**
 * Applies the shared stylesheet and the selected theme stylesheet to every
 * SAMS scene and dialog. The choice is remembered between sessions.
 */
public final class ThemeManager {

    private static final String BASE_CSS = "/sams/ui/css/base.css";
    private static final String THEME_DIRECTORY = "/sams/ui/css/themes/";
    private static final String PREFERENCE_KEY = "sams.ui.theme";

    private static final WeakHashMap<Scene, Boolean> SCENES =
            new WeakHashMap<>();
    private static final List<Consumer<Theme>> LISTENERS =
            new ArrayList<>();

    private static Theme currentTheme = loadTheme();

    private ThemeManager() {
    }

    public static Theme getTheme() {
        return currentTheme;
    }

    public static void setTheme(Theme theme) {

        if (theme == null || theme == currentTheme) {
            return;
        }

        currentTheme = theme;
        saveTheme(theme);

        for (Scene scene : new ArrayList<>(SCENES.keySet())) {
            if (scene != null) {
                applyStylesheets(scene);
            }
        }

        for (Consumer<Theme> listener : new ArrayList<>(LISTENERS)) {
            if (listener != null) {
                listener.accept(theme);
            }
        }
    }

    /**
     * Applies the current theme to a scene and keeps it updated when the
     * theme changes.
     */
    public static void apply(Scene scene) {

        if (scene == null) {
            return;
        }

        SCENES.put(scene, Boolean.TRUE);
        applyStylesheets(scene);
    }

    private static void applyStylesheets(Scene scene) {

        List<String> sheets = new ArrayList<>();

        addIfPresent(sheets, BASE_CSS);
        addIfPresent(sheets, THEME_DIRECTORY + currentTheme.getCssFile());

        if (!sheets.isEmpty()) {
            scene.getStylesheets().setAll(sheets);
        }
    }

    /**
     * Applies the current theme to a dialog such as an Alert or confirmation.
     */
    public static void styleDialog(DialogPane dialogPane) {

        if (dialogPane == null) {
            return;
        }

        List<String> sheets = new ArrayList<>();

        addIfPresent(sheets, BASE_CSS);
        addIfPresent(sheets, THEME_DIRECTORY + currentTheme.getCssFile());

        if (!sheets.isEmpty()) {
            dialogPane.getStylesheets().setAll(sheets);
        }
    }

    public static void addListener(Consumer<Theme> listener) {

        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    private static void addIfPresent(List<String> sheets, String resourcePath) {

        URL url = ThemeManager.class.getResource(resourcePath);

        if (url != null) {
            sheets.add(url.toExternalForm());
        }
    }

    private static Theme loadTheme() {

        try {
            String name = Preferences.userNodeForPackage(ThemeManager.class)
                    .get(PREFERENCE_KEY, Theme.MIDNIGHT_DARK.name());

            return Theme.valueOf(name);
        } catch (Exception exception) {
            return Theme.MIDNIGHT_DARK;
        }
    }

    private static void saveTheme(Theme theme) {

        try {
            Preferences.userNodeForPackage(ThemeManager.class)
                    .put(PREFERENCE_KEY, theme.name());
        } catch (Exception ignored) {
            // The theme still applies for this session.
        }
    }
}
