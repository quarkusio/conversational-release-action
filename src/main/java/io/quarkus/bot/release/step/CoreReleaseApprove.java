package io.quarkus.bot.release.step;

import java.io.IOException;
import java.io.UncheckedIOException;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.kohsuke.github.GHIssue;
import org.kohsuke.github.GHIssueComment;
import org.kohsuke.github.GitHub;

import io.quarkiverse.githubaction.Commands;
import io.quarkiverse.githubaction.Context;
import io.quarkus.arc.Unremovable;
import io.quarkus.bot.release.ReleaseInformation;
import io.quarkus.bot.release.ReleaseStatus;
import io.quarkus.bot.release.util.Admonitions;
import io.quarkus.bot.release.util.Branches;
import io.quarkus.bot.release.util.Command;
import io.quarkus.bot.release.util.Jdks;
import io.quarkus.bot.release.util.Maintenance;
import io.quarkus.bot.release.util.Outputs;
import io.quarkus.bot.release.util.Progress;
import io.quarkus.bot.release.util.Repositories;
import io.quarkus.bot.release.util.UpdatedIssueBody;
import io.quarkus.bot.release.util.Versions;

@Singleton
@Unremovable
public class CoreReleaseApprove implements StepHandler {

    @Inject
    Jdks jdks;

    @Inject
    Maintenance maintenance;

    @Override
    public boolean shouldPause(Context context, Commands commands, GitHub quarkusBotGitHub,
            ReleaseInformation releaseInformation, ReleaseStatus releaseStatus, GHIssue issue, GHIssueComment issueComment) {
        StringBuilder comment = new StringBuilder();
        comment.append(":raised_hands: We are going to release the following release:\n\n");
        comment.append("- Quarkus `").append(releaseInformation.getVersion()).append("`\n");
        comment.append("- On branch ")
                .append(Repositories.getCoreBranchLink(Branches.getCoreReleaseBranch(releaseInformation)));
        if (releaseInformation.isFirstCR()) {
            comment.append(" (it will get created a bit further in the process)");
        }
        comment.append("\n");
        comment.append("- With Java `").append(jdks.getJdkVersion(releaseInformation.getBranch())).append("`\n");
        if (releaseInformation.isFirstFinal() && !releaseInformation.isDot0()) {
            comment.append("- :bulb: We detected that this `" + releaseInformation.getVersion()
                    + "` release will be the first final as `"
                    + Versions.getDot0(releaseInformation.getVersion()) + "` has not been fully released\n");
        }
        if (Branches.isLts(releaseInformation.getBranch())) {
            comment.append("- This is a `LTS` release.\n");
        }
        appendMaintenanceStatus(comment, quarkusBotGitHub, releaseInformation);
        if (releaseInformation.isEmergency()) {
            comment.append("- This is an `emergency` release:\n");

            String coreBranch = releaseInformation.getEmergencyReleaseCoreBranch();
            if (coreBranch != null) {
                comment.append("  - Core branch: ").append(Repositories.getCoreBranchLink(coreBranch)).append("\n");
            } else {
                comment.append("  - Core branch: ").append(Repositories.getCoreBranchLink(releaseInformation.getBranch()))
                        .append(" (default)\n");
            }

            String platformBranch = releaseInformation.getEmergencyReleasePlatformBranch();
            if (platformBranch != null) {
                comment.append("  - Platform branch: ").append(Repositories.getPlatformBranchLink(platformBranch)).append("\n");
            } else {
                comment.append("  - Platform branch: ")
                        .append(Repositories.getPlatformBranchLink(Branches.getPlatformReleaseBranch(releaseInformation)))
                        .append(" (default)\n");
            }
        }
        if (!releaseInformation.isFinal()) {
            comment.append("- This is a `preview` release (e.g. `Alpha`, `Beta`, `CR`).\n");
        }

        if (Branches.isLts(releaseInformation.getBranch()) && releaseInformation.isFirstFinal()) {
            String previousMinor = Branches.getPreviousMinor(releaseInformation.getBranch());
            String snapshotVersion = releaseInformation.getBranch() + ".999-SNAPSHOT";

            comment.append("\n");
            String branchLink = Repositories.getCoreBranchLink(releaseInformation.getBranch());
            String previousMinorLink = Repositories.getCoreBranchLink(previousMinor);
            comment.append(
                    Admonitions.warning("This release will be built from " + branchLink + ".\n\n" +
                            "You need to push the required changes to this branch e.g. if " + branchLink
                            + " is the direct continuation of " + previousMinorLink
                            + " (which is usually the case for an LTS), you need to sync "
                            + branchLink + " with the new changes made to " + previousMinorLink + ".\n\n"
                            + "Make sure the version in the branch is `" + snapshotVersion + "` (use `./update-version.sh "
                            + snapshotVersion + "` at the root of the Core repository if needed).") + "\n");
        }

        if (!releaseInformation.isOriginBranchDefault()) {
            comment.append("\n");
            comment.append(
                    Admonitions.warning("This release will be branched from "
                            + Repositories.getCoreBranchLink(releaseInformation.getOriginBranch()) + ".\n" +
                            "You may release from an existing branch only when preparing a new LTS release.") + "\n");
        }

        String mergeInfo;
        String coreReleaseBranch = Branches.getCoreReleaseBranch(releaseInformation);
        if (releaseInformation.isFirstCR() || releaseInformation.isPreCR1()) {
            mergeInfo = "**Make sure you have merged all the required [pull requests](https://github.com/quarkusio/quarkus/pulls) in the ["
                    + coreReleaseBranch + "](https://github.com/quarkusio/quarkus/commits/"
                    + coreReleaseBranch + "/) branch.**";
        } else {
            mergeInfo = "**Make sure you have merged all the [backport pull requests](https://github.com/quarkusio/quarkus/pulls?q=is%3Apr+base%3A"
                    + coreReleaseBranch + "+is%3Aopen) in the ["
                    + coreReleaseBranch + "](https://github.com/quarkusio/quarkus/commits/"
                    + coreReleaseBranch + "/) branch.**";
        }

        comment.append("\n");
        comment.append(Admonitions.important(mergeInfo + "\n\n"
                + "Please approve with a `" + Command.YES.getFullCommand()
                + "` comment if you want to continue with the release.\n" +
                "\n" +
                "If not, simply close this issue.") + "\n\n");

        if (releaseInformation.isFirstCR()) {
            comment.append(Admonitions.tip("Don't go too far, we will need further input from you very soon.") + "\n\n");
        }

        comment.append("---\n\n<details><summary>Legend for the admonitions</summary>\n\n");
        comment.append(Admonitions.important("A manual confirmation/intervention is needed.") + "\n\n");
        comment.append(Admonitions.tip("Some useful information about the release process.") + "\n\n");
        comment.append(Admonitions.note("Some additional information.") + "\n\n");
        comment.append(Admonitions.warning("Something important to consider.") + "\n\n");
        comment.append(Admonitions.caution("An error occurred.") + "\n\n");
        comment.append("</details>\n\n");

        comment.append(Progress.youAreHere(releaseInformation, releaseStatus));
        commands.setOutput(Outputs.INTERACTION_COMMENT, comment.toString());
        return true;
    }

    @Override
    public boolean shouldContinueAfterPause(Context context, Commands commands,
            GitHub quarkusBotGitHub, ReleaseInformation releaseInformation, ReleaseStatus releaseStatus, GHIssue issue,
            GHIssueComment issueComment) {
        return Command.YES.matches(issueComment.getBody());
    }

    @Override
    public StepResult run(Context context, Commands commands, GitHub quarkusBotGitHub, ReleaseInformation releaseInformation,
            ReleaseStatus releaseStatus, GHIssue issue, UpdatedIssueBody updatedIssueBody)
            throws IOException, InterruptedException {
        StringBuilder comment = new StringBuilder(":white_check_mark: Core release is approved, proceeding...\n\n");

        if (releaseInformation.isFirstCR()) {
            // we will need input soon so let's make it clear
            comment.append(Admonitions.tip("Don't go too far, we will need some input from you very soon."));
        } else {
            comment.append(Admonitions
                    .tip("The Core release steps take approximately " + CoreReleasePrepare.DURATION
                            + " so don't panic if it takes time.\n" +
                            "You will receive feedback in this very issue when progress is made, further input is needed, or if an error occurs."));
        }

        comment.append("\n\n").append(Progress.youAreHere(releaseInformation, releaseStatus));

        issue.comment(comment.toString());

        return StepResult.success();
    }

    @Override
    public String getErrorHelp(ReleaseInformation releaseInformation) {
        return "Failure at this stage usually means that something is wrong with this version.\n"
                + "It might be a code issue or a javadoc issue.\n\n"
                + "If so, you don't have much choice as close this release, adjust the code and start a whole new release.";
    }

    /**
     * The maintenance status is not defined once and for all: it is resolved by each step depending on it when the step is
     * executed (see {@link Maintenance}). We present the current status here, for information.
     */
    private void appendMaintenanceStatus(StringBuilder comment, GitHub quarkusBotGitHub,
            ReleaseInformation releaseInformation) {
        if (!releaseInformation.isFinal()) {
            // the steps depending on the maintenance status don't do anything specific for preview releases
            return;
        }

        boolean isMaintenance;
        try {
            isMaintenance = maintenance.isMaintenance(quarkusBotGitHub, releaseInformation);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to resolve the maintenance status", e);
        }

        if (isMaintenance) {
            comment.append("- As of now, this is a `maintenance` release: a newer branch has already been released, "
                    + "so this release won't be marked as the latest release and won't update the default versions "
                    + "(quickstarts and documentation `main` branches, JBang catalog, CLI packages).\n");
        } else {
            comment.append("- As of now, this is **not** a `maintenance` release: this release will be marked as the latest "
                    + "release and will update the default versions "
                    + "(quickstarts and documentation `main` branches, JBang catalog, CLI packages).\n");
            comment.append("  - This will be checked again by each step that depends on it: if a newer branch gets released "
                    + "before this release is completed, the remaining steps will handle it as a `maintenance` release.\n");
        }
    }
}
