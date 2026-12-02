package io.quarkus.bot.release.step;

import java.io.IOException;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.kohsuke.github.GHIssue;
import org.kohsuke.github.GitHub;

import io.quarkiverse.githubaction.Commands;
import io.quarkiverse.githubaction.Context;
import io.quarkus.arc.Unremovable;
import io.quarkus.bot.release.ReleaseInformation;
import io.quarkus.bot.release.ReleaseStatus;
import io.quarkus.bot.release.util.Maintenance;
import io.quarkus.bot.release.util.Processes;
import io.quarkus.bot.release.util.UpdatedIssueBody;

@Singleton
@Unremovable
public class UpdateQuickstartsAdditionalSyncVersionBranch implements StepHandler {

    @Inject
    Processes processes;

    @Override
    public StepResult run(Context context, Commands commands, GitHub quarkusBotGitHub, ReleaseInformation releaseInformation,
            ReleaseStatus releaseStatus, GHIssue issue, UpdatedIssueBody updatedIssueBody)
            throws IOException, InterruptedException {
        return StepResult
                .of(processes.execute(List.of("./update-quickstarts-version-branch.sh", releaseInformation.getBranch())));
    }

    @Override
    public boolean shouldSkip(ReleaseInformation releaseInformation, ReleaseStatus releaseStatus) {
        // we don't push to the version branch when not final as it is updated in place
        // we don't push to the version branch for maintenance branches as UpdateQuickstarts takes care of it already.
        // We don't resolve the maintenance status again here: we rely on the status UpdateQuickstarts has been executed
        // with, as a newer branch might have been released in between (see Maintenance for more details).
        return !releaseInformation.isFinal()
                || Maintenance.isRecordedAsMaintenance(releaseStatus, Maintenance.QUICKSTARTS_MAINTENANCE_PROPERTY);
    }
}
