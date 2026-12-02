package io.quarkus.bot.release.util;

/**
 * Options passed to the scripts of https://github.com/quarkusio/main-release-scripts.
 */
public final class ScriptOptions {

    private ScriptOptions() {
    }

    /**
     * The maintenance status is always passed explicitly to the scripts: they must not guess it.
     *
     * @see Maintenance
     */
    public static String maintenance(boolean maintenance) {
        return "--maintenance=" + maintenance;
    }
}
