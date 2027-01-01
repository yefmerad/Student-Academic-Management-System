package sams.ui;

/**
 * The five visual themes available in SAMS.
 * Each theme is defined by its own CSS variable file in /sams/ui/css/themes/.
 */
public enum Theme {

    MIDNIGHT_DARK(
            "Midnight Dark",
            "Elegant dark navy",
            "midnight-dark.css",
            "#0B1220", "#14223A", "#2563EB", "#6EA8FE"
    ),
    OCEAN_BLUE(
            "Ocean Blue",
            "Professional blue",
            "ocean-blue.css",
            "#EEF4FB", "#FFFFFF", "#1D6FD8", "#0D355F"
    ),
    EMERALD(
            "Emerald",
            "Modern green",
            "emerald.css",
            "#F0F7F3", "#FFFFFF", "#059669", "#0B3B2E"
    ),
    LIGHT_MINIMAL(
            "Light Minimal",
            "Clean white and grey",
            "light-minimal.css",
            "#F5F6F8", "#FFFFFF", "#2563EB", "#111827"
    ),
    PURPLE_MODERN(
            "Purple Modern",
            "Elegant purple",
            "purple-modern.css",
            "#140F26", "#221A40", "#7C3AED", "#B39DFF"
    );

    private final String displayName;
    private final String description;
    private final String cssFile;
    private final String backgroundSwatch;
    private final String surfaceSwatch;
    private final String accentSwatch;
    private final String sidebarSwatch;

    Theme(
            String displayName,
            String description,
            String cssFile,
            String backgroundSwatch,
            String surfaceSwatch,
            String accentSwatch,
            String sidebarSwatch) {

        this.displayName = displayName;
        this.description = description;
        this.cssFile = cssFile;
        this.backgroundSwatch = backgroundSwatch;
        this.surfaceSwatch = surfaceSwatch;
        this.accentSwatch = accentSwatch;
        this.sidebarSwatch = sidebarSwatch;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getCssFile() {
        return cssFile;
    }

    public String getBackgroundSwatch() {
        return backgroundSwatch;
    }

    public String getSurfaceSwatch() {
        return surfaceSwatch;
    }

    public String getAccentSwatch() {
        return accentSwatch;
    }

    public String getSidebarSwatch() {
        return sidebarSwatch;
    }
}
