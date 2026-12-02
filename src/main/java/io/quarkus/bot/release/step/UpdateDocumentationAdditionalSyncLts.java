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
import io.quarkus.bot.release.util.Branches;
import io.quarkus.bot.release.util.Maintenance;
import io.quarkus.bot.release.util.Processes;
import io.quarkus.bot.release.util.ScriptOptions;
import io.quarkus.bot.release.util.UpdatedIssueBody;

@Singleton
@Unremovable
public class UpdateDocumentationAdditionalSyncLts implements StepHandler {

    @Inject
    Processes processes;

    @Override
    public StepResult run(Context context, Commands commands, GitHub quarkusBotGitHub, ReleaseInformation releaseInformation,
            ReleaseStatus releaseStatus, GHIssue issue, UpdatedIssueBody updatedIssueBody)
            throws IOException, InterruptedException {
        // the branch is passed explicitly so the maintenance status has no effect here,
        // we pass the status UpdateDocumentation has been executed with for consistency
        boolean isMaintenance = Maintenance.isRecordedAsMaintenance(releaseStatus,
                Maintenance.DOCUMENTATION_MAINTENANCE_PROPERTY);

        return StepResult.of(processes.execute(
                List.of("./update-docs.sh", ScriptOptions.maintenance(isMaintenance), releaseInformation.getBranch())));
    }

    @Override
    public boolean shouldSkip(ReleaseInformation releaseInformation, ReleaseStatus releaseStatus) {
        // for maintenance releases, UpdateDocumentation already synced the documentation to the version branch.
        // We don't resolve the maintenance status again here: we rely on the status UpdateDocumentation has been executed
        // with, as a newer branch might have been released in between (see Maintenance for more details).
        return !releaseInformation.isFinal() || !Branches.isLts(releaseInformation.getBranch())
                || Maintenance.isRecordedAsMaintenance(releaseStatus, Maintenance.DOCUMENTATION_MAINTENANCE_PROPERTY);
    }
}
