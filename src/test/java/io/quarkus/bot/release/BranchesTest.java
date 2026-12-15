package io.quarkus.bot.release;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import io.quarkus.bot.release.util.Branches;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
public class BranchesTest {

    @Test
    void testPreviewRelease() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.6.0.CR1", "3.6", Branches.BRANCH_3_X, "CR1", false,
                null, null, false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo(Branches.MAIN);
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo(Branches.MAIN);
    }

    @Test
    void testPreviewReleaseMain() {
        ReleaseInformation releaseInformation = new ReleaseInformation("4.0.0.CR1", "4.0", Branches.MAIN, "CR1", false,
                null, null, false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo(Branches.MAIN);
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo(Branches.MAIN);
    }

    @Test
    void testPreviewReleasePreCR1() {
        ReleaseInformation releaseInformation = new ReleaseInformation("4.0.0.Beta1", "4.0", Branches.MAIN, "Beta1", false,
                null, null, false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo(Branches.MAIN);
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo(Branches.MAIN);
    }

    @Test
    void testFirstFinalRelease() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.6.0", "3.6", Branches.BRANCH_3_X, null, false, null,
                null, true);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo(Branches.MAIN);
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.6");
    }

    @Test
    void testFirstFinalReleaseMain() {
        ReleaseInformation releaseInformation = new ReleaseInformation("4.0.0", "4.0", Branches.MAIN, null, false, null,
                null, true);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo(Branches.MAIN);
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("4.0");
    }

    @Test
    void testPreviewLtsRelease() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.40.0.CR1", "3.40", "3.39", "CR1", false,
                null, null, false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo("3.40");
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.40");
    }

    @Test
    void testFirstFinalLtsRelease() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.20.0", "3.20", Branches.BRANCH_3_X, null, false, null,
                null, true);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo("3.20");
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.20");
    }

    @Test
    void testBugfixFinalRelease() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.6.1", "3.6", Branches.BRANCH_3_X, null, false, null,
                null, false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo("3.6");
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.6");
    }

    @Test
    void testEmergencyReleaseWithPlatformBranch() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.20.1", "3.20", Branches.BRANCH_3_X, null, true, null,
                "3.20.1-platform-emergency-1", false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo("3.20.1-platform-emergency-1");
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.20.1-platform-emergency-1");
    }

    @Test
    void testEmergencyReleaseWithoutPlatformBranch() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.20.1", "3.20", Branches.BRANCH_3_X, null, true, null,
                null, false);

        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo("3.20");
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.20");
    }

    @Test
    void testEmergencyReleaseNonLts() {
        ReleaseInformation releaseInformation = new ReleaseInformation("3.36.1.1", "3.36", Branches.BRANCH_3_X, null, true,
                null, null, false);

        assertThat(Branches.getCoreReleaseBranch(releaseInformation)).isEqualTo("3.36");
        assertThat(Branches.getPlatformPreparationBranch(releaseInformation)).isEqualTo("3.36");
        assertThat(Branches.getPlatformReleaseBranch(releaseInformation)).isEqualTo("3.36");
        assertThat(releaseInformation.requiresPlatformMemberWaitingPeriod()).isFalse();
    }

    @Test
    void testGetDefaultOriginBranch() {
        assertThat(Branches.getDefaultOriginBranch("3.6")).isEqualTo(Branches.BRANCH_3_X);
        assertThat(Branches.getDefaultOriginBranch("3.20")).isEqualTo(Branches.BRANCH_3_X);
        assertThat(Branches.getDefaultOriginBranch("3.38")).isEqualTo(Branches.BRANCH_3_X);
        assertThat(Branches.getDefaultOriginBranch("4.0")).isEqualTo(Branches.MAIN);
        assertThat(Branches.getDefaultOriginBranch("main")).isEqualTo(Branches.MAIN);
    }

    @Test
    void testGetCoreReleaseBranch() {
        // Pre-CR1: release from origin branch (main)
        assertThat(Branches.getCoreReleaseBranch(
                new ReleaseInformation("4.0.0.Beta1", "4.0", Branches.MAIN, "Beta1", false, null, null, false)))
                .isEqualTo(Branches.MAIN);
        assertThat(Branches.getCoreReleaseBranch(
                new ReleaseInformation("4.0.0.Alpha1", "4.0", Branches.MAIN, "Alpha1", false, null, null, false)))
                .isEqualTo(Branches.MAIN);

        // CR1: release from version branch
        assertThat(Branches.getCoreReleaseBranch(
                new ReleaseInformation("4.0.0.CR1", "4.0", Branches.MAIN, "CR1", false, null, null, false)))
                .isEqualTo("4.0");

        // Final: release from version branch
        assertThat(Branches.getCoreReleaseBranch(
                new ReleaseInformation("4.0.0", "4.0", Branches.MAIN, null, false, null, null, true)))
                .isEqualTo("4.0");

        // Emergency with custom core branch
        assertThat(Branches.getCoreReleaseBranch(
                new ReleaseInformation("3.20.1.1", "3.20", Branches.BRANCH_3_X, null, true, "3.20.1-emergency-1", null, false)))
                .isEqualTo("3.20.1-emergency-1");

        // Emergency without custom core branch
        assertThat(Branches.getCoreReleaseBranch(
                new ReleaseInformation("3.20.2", "3.20", Branches.BRANCH_3_X, null, true, null, null, false)))
                .isEqualTo("3.20");
    }

    @Test
    void testLts() {
        assertThat(Branches.isLts("3.2")).isFalse();
        assertThat(Branches.isLts("3.4")).isFalse();
        assertThat(Branches.isLts("3.8")).isFalse();
        assertThat(Branches.isLts("3.9")).isFalse();
        assertThat(Branches.isLts("3.15")).isFalse();
        assertThat(Branches.isLts("3.20")).isTrue();
        assertThat(Branches.isLts("3.27")).isTrue();
        assertThat(Branches.isLts("3.33")).isTrue();
        assertThat(Branches.isLts("3.38")).isFalse();
        assertThat(Branches.isLts("3.40")).isTrue();
    }

    @Test
    void testGetLtsVersionsReleasedBefore() {
        assertThat(Branches.getLtsVersionsReleasedBefore("3.20")).isEmpty();
        assertThat(Branches.getLtsVersionsReleasedBefore("3.21")).containsExactly("3.20");
        assertThat(Branches.getLtsVersionsReleasedBefore("3.28")).containsExactly("3.20", "3.27");
        assertThat(Branches.getLtsVersionsReleasedBefore("3.34")).containsExactly("3.20", "3.27", "3.33");
        assertThat(Branches.getLtsVersionsReleasedBefore("3.41")).containsExactly("3.20", "3.27", "3.33", "3.40");
    }

    @Test
    void testGetNextMinor() {
        assertThat(Branches.getNextMinor("1.0")).isEqualTo("1.1");
        assertThat(Branches.getNextMinor("2.15")).isEqualTo("2.16");
        assertThat(Branches.getNextMinor("10.99")).isEqualTo("10.100");
    }

    @Test
    void testIsMain() {
        assertThat(Branches.isMain("main")).isTrue();
        assertThat(Branches.isMain("3.6")).isFalse();
        assertThat(Branches.isMain("4.0")).isFalse();
        assertThat(Branches.isMain("")).isFalse();
    }

    @Test
    void testGetPreviousMinor() {
        assertThat(Branches.getPreviousMinor("1.1")).isEqualTo("1.0");
        assertThat(Branches.getPreviousMinor("2.15")).isEqualTo("2.14");
        assertThat(Branches.getPreviousMinor("10.99")).isEqualTo("10.98");

        assertThatThrownBy(() -> Branches.getPreviousMinor("1.0"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unable to generate previous minor for .0 releases: 1.0");
    }
}
