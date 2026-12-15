package io.quarkus.bot.release;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import io.quarkus.bot.release.step.Step;
import io.quarkus.bot.release.step.StepStatus;
import io.quarkus.bot.release.util.Branches;
import io.quarkus.bot.release.util.Issues;
import io.quarkus.bot.release.util.UpdatedIssueBody;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
public class IssuesTest {

    @Inject
    Issues issues;

    @Test
    void testExtractReleaseInformationFromForm() {
        String description = """
                ### Branch

                3.6

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(
                        new ReleaseInformation(null, "3.6", Branches.BRANCH_3_X, null, false, null, null, false));

        description = """
                ### Branch

                4.0

                ### Origin branch

                _No response_

                ### Qualifier

                CR1
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(new ReleaseInformation(null, "4.0", Branches.MAIN, "CR1", false, null, null, false));

        description = """
                ### Branch

                main

                ### Origin branch

                3.14

                ### Qualifier

                CR1
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(new ReleaseInformation(null, "main", "3.14", "CR1", false, null, null, false));

        description = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [x] This release is an emergency release.

                ### Emergency release Core branch

                3.20.1-emergency-1
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(new ReleaseInformation(null, "3.20", Branches.BRANCH_3_X, null, true, "3.20.1-emergency-1", null,
                        false));

        description = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [x] This release is an emergency release.

                ### Emergency release Core branch

                _No response_
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(new ReleaseInformation(null, "3.20", Branches.BRANCH_3_X, null, true, null, null, false));

        description = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [x] This release is an emergency release.

                ### Emergency release Core branch

                3.20.1-emergency-1

                ### Emergency release Platform branch

                3.20.1-platform-emergency-1
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(new ReleaseInformation(null, "3.20", Branches.BRANCH_3_X, null, true, "3.20.1-emergency-1",
                        "3.20.1-platform-emergency-1", false));

        description = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [x] This release is an emergency release.

                ### Emergency release Core branch

                _No response_

                ### Emergency release Platform branch

                _No response_
                """;

        assertThat(issues.extractReleaseInformationFromForm(description))
                .isEqualTo(new ReleaseInformation(null, "3.20", Branches.BRANCH_3_X, null, true, null, null, false));

        assertThrows(IllegalStateException.class, () -> issues.extractReleaseInformationFromForm("foobar"));

        final String emergencyVersionNonLts = """
                ### Branch

                3.17

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [x] This release is an emergency release.
                """;

        assertThat(issues.extractReleaseInformationFromForm(emergencyVersionNonLts))
                .isEqualTo(new ReleaseInformation(null, "3.17", Branches.BRANCH_3_X, null, true, null, null, false));

        final String invalidEmergencyVersionMain = """
                ### Branch

                main

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [x] This release is an emergency release.
                """;

        assertThatThrownBy(() -> issues.extractReleaseInformationFromForm(invalidEmergencyVersionMain))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Emergency releases are not supported for the main branch.");

        final String invalidEmergencyVersionQualifier = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                CR1

                ### Emergency release

                - [x] This release is an emergency release.
                """;

        assertThatThrownBy(() -> issues.extractReleaseInformationFromForm(invalidEmergencyVersionQualifier))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("An emergency release may not have a qualifier");

        String invalidEmergencyReleaseCoreBranch = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [ ] This release is an emergency release.

                ### Emergency release Core branch

                3.20.1-emergency-1
                """;

        assertThatThrownBy(() -> issues.extractReleaseInformationFromForm(invalidEmergencyReleaseCoreBranch))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("An emergency release Core branch may only be defined for emergency releases");

        String invalidEmergencyReleasePlatformBranch = """
                ### Branch

                3.20

                ### Origin branch

                _No response_

                ### Qualifier

                _No response_

                ### Emergency release

                - [ ] This release is an emergency release.

                ### Emergency release Platform branch

                3.20.1-platform-emergency-1
                """;

        assertThatThrownBy(() -> issues.extractReleaseInformationFromForm(invalidEmergencyReleasePlatformBranch))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("An emergency release Platform branch may only be defined for emergency releases");
    }

    @Test
    void testExtractPartialReleaseInformation() {
        assertThat(issues.extractReleaseInformation(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                branch: "4.0"
                qualifier: CR1
                -->

                <!-- quarkus-release/release-status:
                ---
                status: "STARTED"
                currentStep: "CORE_RELEASE_APPROVE"
                currentStepStatus: "STARTED"
                workflowRunId: 123
                -->"""))).isEqualTo(new ReleaseInformation(null, "4.0", null, "CR1", false, null, null, false));
    }

    @Test
    void testAppendReleaseInformation() {
        assertThat(issues.appendReleaseInformation(new UpdatedIssueBody(""),
                new ReleaseInformation(null, "3.6", Branches.MAIN, null, false, null, null, false))).isEqualTo("""


                        <!-- quarkus-release/release-information:
                        ---
                        version: null
                        branch: "3.6"
                        originBranch: "main"
                        qualifier: null
                        emergency: false
                        emergencyReleaseCoreBranch: null
                        emergencyReleasePlatformBranch: null
                        firstFinal: false
                        -->""");

        assertThat(issues.appendReleaseInformation(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                branch: "3.6"
                originBranch: "main"
                qualifier: null
                emergency: false
                emergencyReleaseCoreBranch: null
                firstFinal: false
                -->"""), new ReleaseInformation("3.7.1", "3.7", Branches.MAIN, "CR1", false, null, null, false)))
                .isEqualTo("""
                        This is a comment.

                        <!-- quarkus-release/release-information:
                        ---
                        version: "3.7.1"
                        branch: "3.7"
                        originBranch: "main"
                        qualifier: "CR1"
                        emergency: false
                        emergencyReleaseCoreBranch: null
                        emergencyReleasePlatformBranch: null
                        firstFinal: false
                        -->""");
    }

    @Test
    void testAppendReleaseInformationEmergencyRelease() {
        assertThat(issues.appendReleaseInformation(new UpdatedIssueBody(""),
                new ReleaseInformation(null, "3.20", Branches.MAIN, null, true, "3.20.1-emergency-1", null, false)))
                .isEqualTo("""


                        <!-- quarkus-release/release-information:
                        ---
                        version: null
                        branch: "3.20"
                        originBranch: "main"
                        qualifier: null
                        emergency: true
                        emergencyReleaseCoreBranch: "3.20.1-emergency-1"
                        emergencyReleasePlatformBranch: null
                        firstFinal: false
                        -->""");

        assertThat(issues.appendReleaseInformation(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                branch: "3.20"
                originBranch: "main"
                qualifier: null
                emergency: true
                emergencyReleaseCoreBranch: "3.20.1-emergency-1"
                firstFinal: false
                -->"""), new ReleaseInformation("3.21.1", "3.21", Branches.MAIN, "CR1", false, null, null, false)))
                .isEqualTo("""
                        This is a comment.

                        <!-- quarkus-release/release-information:
                        ---
                        version: "3.21.1"
                        branch: "3.21"
                        originBranch: "main"
                        qualifier: "CR1"
                        emergency: false
                        emergencyReleaseCoreBranch: null
                        emergencyReleasePlatformBranch: null
                        firstFinal: false
                        -->""");
    }

    @Test
    void testExtractReleaseInformation() {
        // the maintenance status used to be stored in the release information:
        // we make sure the issues created at that time can still be parsed
        assertThat(issues.extractReleaseInformation(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                version: null
                branch: "4.0"
                originBranch: "main"
                qualifier: CR1
                emergency: false
                firstFinal: true
                maintenance: true
                -->

                <!-- quarkus-release/release-status:
                ---
                currentStep: "CORE_RELEASE_APPROVE"
                currentStepStatus: "STARTED"
                workflowRunId: 123
                -->""")))
                .isEqualTo(new ReleaseInformation(null, "4.0", Branches.MAIN, "CR1", false, null, null, true));

        assertThat(issues.extractReleaseInformation(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                version: "4.0.0.CR1"
                branch: "4.0"
                originBranch: "3.99"
                qualifier: CR1
                emergency: false
                firstFinal: false
                -->

                <!-- quarkus-release/release-status:
                ---
                currentStep: "CORE_RELEASE_APPROVE"
                currentStepStatus: "STARTED"
                workflowRunId: 123
                -->""")))
                .isEqualTo(new ReleaseInformation("4.0.0.CR1", "4.0", "3.99", "CR1", false, null, null, false));
    }

    @Test
    void testAppendReleaseStatus() {
        assertThat(issues.appendReleaseStatus(new UpdatedIssueBody(""),
                new ReleaseStatus(Status.STARTED, Step.CORE_RELEASE_APPROVE, StepStatus.STARTED, 123L))).matches("""


                        <!-- quarkus-release/release-status:
                        ---
                        status: "STARTED"
                        currentStep: "CORE_RELEASE_APPROVE"
                        currentStepStatus: "STARTED"
                        workflowRunId: 123
                        properties: \\{\\}
                        date: ".*"
                        -->""");

        assertThat(issues.appendReleaseStatus(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                branch: "3.6"
                qualifier: null
                -->

                <!-- quarkus-release/release-status:
                ---
                status: "STARTED"
                currentStep: "CORE_RELEASE_APPROVE"
                currentStepStatus: "STARTED"
                workflowRunId: 123
                -->"""), new ReleaseStatus(Status.COMPLETED, Step.CORE_RELEASE_PREPARE, StepStatus.COMPLETED, 145L)))
                .matches("""
                        This is a comment.

                        <!-- quarkus-release/release-information:
                        ---
                        branch: "3.6"
                        qualifier: null
                        -->

                        <!-- quarkus-release/release-status:
                        ---
                        status: "COMPLETED"
                        currentStep: "CORE_RELEASE_PREPARE"
                        currentStepStatus: "COMPLETED"
                        workflowRunId: 145
                        properties: \\{\\}
                        date: ".*"
                        -->""");
    }

    @Test
    void testExtractReleaseStatus() {
        assertThat(issues.extractReleaseStatus(new UpdatedIssueBody("""
                This is a comment.

                <!-- quarkus-release/release-information:
                ---
                branch: "4.0"
                qualifier: CR1
                -->

                <!-- quarkus-release/release-status:
                ---
                status: "STARTED"
                currentStep: "CORE_RELEASE_APPROVE"
                currentStepStatus: "STARTED"
                workflowRunId: 123
                -->"""))).isEqualTo(new ReleaseStatus(Status.STARTED, Step.CORE_RELEASE_APPROVE, StepStatus.STARTED, 123L));
    }

    @Test
    void testAppendProgress() {
        ReleaseInformation incomplete = new ReleaseInformation(null, "3.6", Branches.MAIN, null, false, null, null, false);
        assertThat(issues.appendProgress(new UpdatedIssueBody("Body"), incomplete,
                new ReleaseStatus(Status.STARTED, Step.PREREQUISITES, StepStatus.STARTED, 123L))).isEqualTo("Body");

        ReleaseInformation releaseInformation = new ReleaseInformation("3.6.0.CR1", "3.6", Branches.MAIN, "CR1", false, null,
                null, false);

        UpdatedIssueBody updatedIssueBody = new UpdatedIssueBody("Body");
        String body = issues.appendProgress(updatedIssueBody, releaseInformation,
                new ReleaseStatus(Status.STARTED, Step.CORE_RELEASE_PREPARE, StepStatus.STARTED, 123L));
        assertThat(body)
                .startsWith("Body\n\n<!-- quarkus-release/progress:start -->\n### Release progress\n\n- [X] ")
                .contains("] " + Step.CORE_RELEASE_PREPARE.getDescription() + " :gear: ☚ You are here")
                .contains("<sub>")
                .endsWith("</sub>\n<!-- quarkus-release/progress:end -->")
                .doesNotContain("<details>");

        // the section is replaced in place, not appended again
        body = issues.appendProgress(updatedIssueBody, releaseInformation,
                new ReleaseStatus(Status.STARTED, Step.CORE_RELEASE_PREPARE, StepStatus.FAILED, 124L));
        assertThat(body.split("quarkus-release/progress:start", -1)).hasSize(2);
        assertThat(body).contains("] " + Step.CORE_RELEASE_PREPARE.getDescription() + " :rotating_light: ☚ You are here")
                .doesNotContain(":gear:");
    }
}
