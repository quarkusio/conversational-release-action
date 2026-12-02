package io.quarkus.bot.release.util;

import io.quarkus.bot.release.ReleaseInformation;

/**
 * Options passed to the scripts of https://github.com/quarkusio/main-release-scripts.
 */
public final class ScriptOptions {

    private ScriptOptions() {
    }

    /**
     * The maintenance status is always passed explicitly to the scripts: they must not guess it.
     */
    public static String maintenance(ReleaseInformation releaseInformation) {
        return "--maintenance=" + releaseInformation.isMaintenance();
    }
}
