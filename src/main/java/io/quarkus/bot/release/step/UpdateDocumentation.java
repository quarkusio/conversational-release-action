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
import io.quarkus.bot.release.util.ScriptOptions;
import io.quarkus.bot.release.util.UpdatedIssueBody;

@Singleton
@Unremovable
public class UpdateDocumentation implements StepHandler {

    @Inject
    Processes processes;

    @Inject
    Maintenance maintenance;

    @Override
    public StepResult run(Context context, Commands commands, GitHub quarkusBotGitHub, ReleaseInformation releaseInformation,
            ReleaseStatus releaseStatus, GHIssue issue, UpdatedIssueBody updatedIssueBody)
            throws IOException, InterruptedException {
        // for maintenance releases, the documentation is synced to the version branch, otherwise it is synced to main
        boolean isMaintenance = maintenance.isMaintenance(quarkusBotGitHub, releaseInformation);

        int exitCode = processes.execute(List.of("./update-docs.sh", ScriptOptions.maintenance(isMaintenance)));

        // we record the maintenance status we used as UpdateDocumentationAdditionalSyncLts has to be consistent with it
        return new StepResult(exitCode, Maintenance.recordedAs(Maintenance.DOCUMENTATION_MAINTENANCE_PROPERTY, isMaintenance));
    }
}
