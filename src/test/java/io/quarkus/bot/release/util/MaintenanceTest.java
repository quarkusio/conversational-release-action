package io.quarkus.bot.release.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkus.bot.release.ReleaseStatus;
import io.quarkus.bot.release.Status;
import io.quarkus.bot.release.step.Step;
import io.quarkus.bot.release.step.StepStatus;

public class MaintenanceTest {

    @ParameterizedTest
    // branch, Platform tags (separated by spaces), expectedMaintenance
    @CsvSource({
            // a final Platform has been released for 4.0: 3.40 is a maintenance branch
            "3.40, 4.0.1 4.0.0.CR1 3.40.2 3.40.1.2 3.40.1 3.40.0.CR1 3.33.5, true",
            // only preview versions of the Platform have been released for 4.0: 3.40 is still the current stable branch
            "3.40, 4.0.0.CR1 4.0.0.Beta3 3.40.2 3.40.1.2 3.40.1 3.33.5, false",
            // the tags are not sorted
            "3.40, 3.33.5 3.40.1 4.0.1 3.40.2, true",
            // releasing a micro of the current stable branch
            "4.0, 4.0.1 4.0.0.CR1 3.40.2 3.40.1, false",
            // Platform versions may have 4 segments
            "3.40, 3.40.1.2 3.40.1.1 3.40.1 3.33.5, false",
            "3.33, 3.40.1.2 3.40.1.1 3.40.1 3.33.5, true",
            // minor versions are compared as numbers
            "3.9, 3.10.0 3.9.5, true",
            "3.10, 3.10.0 3.9.5, false",
            // releasing the first final of a new branch
            "4.1, 4.1.0.CR1 4.0.1 3.40.2, false",
            // releasing from main is never a maintenance release
            "main, 4.0.1 3.40.2, false",
    })
    public void testIsMaintenance(String branch, String platformTags, boolean expectedMaintenance) {
        List<String> tags = Arrays.asList(platformTags.split(" "));

        assertThat(Maintenance.isMaintenance(branch, tags))
                .as("branch=%s, platformTags=%s", branch, platformTags)
                .isEqualTo(expectedMaintenance);
    }

    @Test
    public void testRecordedMaintenanceStatus() {
        ReleaseStatus releaseStatus = new ReleaseStatus(Status.STARTED,
                Step.UPDATE_QUICKSTARTS, StepStatus.COMPLETED, 123L, Map.of());

        // not recorded: we consider it was not a maintenance release
        assertThat(Maintenance.isRecordedAsMaintenance(releaseStatus, Maintenance.QUICKSTARTS_MAINTENANCE_PROPERTY)).isFalse();

        for (boolean maintenance : List.of(true, false)) {
            ReleaseStatus updatedReleaseStatus = releaseStatus;
            for (var entry : Maintenance.recordedAs(Maintenance.QUICKSTARTS_MAINTENANCE_PROPERTY, maintenance).entrySet()) {
                updatedReleaseStatus = updatedReleaseStatus.withProperty(entry.getKey(), entry.getValue());
            }

            assertThat(Maintenance.isRecordedAsMaintenance(updatedReleaseStatus, Maintenance.QUICKSTARTS_MAINTENANCE_PROPERTY))
                    .isEqualTo(maintenance);
            // the properties are independent
            assertThat(Maintenance.isRecordedAsMaintenance(updatedReleaseStatus,
                    Maintenance.DOCUMENTATION_MAINTENANCE_PROPERTY)).isFalse();
        }
    }
}
