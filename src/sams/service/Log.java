package sams.service;

/**
 * Small logging helper. It never receives passwords or other secrets.
 */
public final class Log {

    private Log() {
    }

    public static void warn(String message) {
        System.err.println("[SAMS] " + message);
    }
}
