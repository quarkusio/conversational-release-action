package io.quarkus.bot.release.util;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import jakarta.inject.Singleton;

import org.apache.maven.artifact.versioning.ComparableVersion;
import org.jboss.logging.Logger;
import org.kohsuke.github.GHTag;
import org.kohsuke.github.GitHub;

import io.quarkus.bot.release.ReleaseInformation;
import io.quarkus.bot.release.ReleaseStatus;

/**
 * Resolves whether a release is a maintenance release, meaning a release for a branch that is older than the latest branch
 * for which a final Platform has been released.
 * <p>
 * For instance, if the latest branch for which we have a final Platform release is 3.17, 3.16 is considered a maintenance
 * branch, together with all the previous branches.
 * <p>
 * The status is not stored: releases are executed concurrently and a newer branch may be released while an older one is
 * in progress, so each step needing the status resolves it when it is executed.
 * This is safe as the status can only switch from non-maintenance to maintenance, and as whatever a release did while it
 * was not yet a maintenance release is overridden by the later steps of the release of the newer branch.
 * <p>
 * The detection is based on the tags of the Platform repository: the tag is pushed when the Platform is published, which is
 * before the release of the newer branch executes any of the steps that depend on the maintenance status.
 * We can't rely on the tags of the Core repository (the Core release might be published days before the Platform release)
 * nor on the GitHub releases (they stay drafts until late in the process).
 */
@Singleton
public class Maintenance {

    private static final Logger LOG = Logger.getLogger(Maintenance.class);

    /**
     * Some operations are split in two steps, the second one being skipped for maintenance releases because the first one
     * already took care of everything:
     * <ul>
     * <li>Update quickstarts / Update quickstarts - Additional sync to version branch</li>
     * <li>Update documentation / Update documentation - Additional sync for LTS</li>
     * </ul>
     * The two steps of a pair have to act on the same maintenance status: if the first step was executed as non-maintenance
     * (so it updated {@code main}) and the second one resolved the status again after a newer branch got released (so it
     * would be skipped), the version branch would never get updated.
     * <p>
     * Thus the first step resolves the status and records it in the release status properties (see
     * {@link #recordedAs(String, boolean)}) and the second step relies on the recorded status instead of resolving it again
     * (see {@link #isRecordedAsMaintenance(ReleaseStatus, String)}).
     */
    public static final String QUICKSTARTS_MAINTENANCE_PROPERTY = "quickstartsUpdatedAsMaintenance";
    public static final String DOCUMENTATION_MAINTENANCE_PROPERTY = "documentationUpdatedAsMaintenance";

    private static final Pattern FINAL_VERSION_PATTERN = Pattern.compile("^[0-9]+(\\.[0-9]+)+$");

    public boolean isMaintenance(GitHub quarkusBotGitHub, ReleaseInformation releaseInformation) throws IOException {
        String branch = releaseInformation.getBranch();

        if (Branches.isMain(branch)) {
            return false;
        }

        Collection<String> platformTags = Repositories.getQuarkusPlatformRepository(quarkusBotGitHub).listTags()
                .withPageSize(100).toList().stream()
                .map(GHTag::getName)
                .toList();

        boolean maintenance = isMaintenance(branch, platformTags);
        LOG.infof("Maintenance status for branch %s: %s", branch, maintenance);

        return maintenance;
    }

    /**
     * @return the release status properties recording the maintenance status a step has been executed with, for the
     *         follow-up step that has to be consistent with it
     */
    public static Map<String, String> recordedAs(String property, boolean maintenance) {
        return Map.of(property, String.valueOf(maintenance));
    }

    /**
     * @return whether the step recording its maintenance status in this property has been executed as a maintenance release.
     *         If the status has not been recorded (release started with an older version of the action), we consider it was
     *         not a maintenance release, as executing the follow-up step is harmless when it is not needed.
     */
    public static boolean isRecordedAsMaintenance(ReleaseStatus releaseStatus, String property) {
        return Boolean.parseBoolean(releaseStatus.getProperty(property));
    }

    static boolean isMaintenance(String branch, Collection<String> platformTags) {
        if (Branches.isMain(branch)) {
            return false;
        }

        Optional<ComparableVersion> currentStableBranch = getCurrentStableBranch(platformTags);
        if (currentStableBranch.isEmpty()) {
            throw new IllegalStateException("Unable to find a final release in the tags of the Platform repository");
        }

        return currentStableBranch.get().compareTo(new ComparableVersion(branch)) > 0;
    }

    /**
     * @return the most recent branch for which a final Platform has been released
     */
    static Optional<ComparableVersion> getCurrentStableBranch(Collection<String> platformTags) {
        return platformTags.stream()
                .filter(t -> FINAL_VERSION_PATTERN.matcher(t).matches())
                .map(Versions::getMinorVersion)
                .map(ComparableVersion::new)
                .max(ComparableVersion::compareTo);
    }
}
