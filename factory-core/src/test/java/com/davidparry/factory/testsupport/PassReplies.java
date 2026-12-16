package com.davidparry.factory.testsupport;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.davidparry.factory.adapter.pass.ApplicationSources;
import com.davidparry.factory.domain.design.ApplicationSurvey;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Model replies that take a scripted run through each step of the factory pass, for tests in every
 * module: the readiness verdicts on the decision role, then the component draft, risks and task
 * plan on the design role, and the traceability report on the decision role again.
 */
public final class PassReplies {

    /** Requirements with one acceptance criterion, which every reply here cites. */
    public static final String REQUIREMENTS = "Charge the card. AC-1: the charge is in EUR.";

    public static final String READY = """
            {"status":"READY","confidence":0.9,"missing":[],"criteriaChecklist":["AC-1"],"rationale":"cited"}""";

    public static final String NEEDS = """
            {"status":"NEEDS_CLARIFICATION","confidence":0.4,"missing":["Which cards are accepted?"],\
            "criteriaChecklist":[],"rationale":"the cards are not named"}""";

    public static final String DRAFT = """
            {"components":[{"id":"billing","name":"Billing","responsibility":"charges cards",\
            "requirementIds":["AC-1"]}],"rationale":"one component"}""";

    public static final String RISKS = """
            {"risks":["a charge in the wrong currency"]}""";

    public static final String PLAN = """
            {"tasks":[{"id":"t1","requirementId":"AC-1","summary":"charge in EUR"}]}""";

    /** A plan whose task cites a criterion no component does. */
    public static final String UNTRACED = """
            {"tasks":[{"id":"t1","requirementId":"AC-9","summary":"charge"}]}""";

    public static final String REPORT = """
            {"coveredRequirementIds":["AC-1"]}""";

    private static String technicalReply;

    private static String applicationDirectory;

    private PassReplies() {
    }

    /**
     * A technical design that copies the ledger fixture's survey and cites AC-1, with no choice left
     * open. The fixture is a small Maven tree, materialized from the classpath so a test jar can
     * point a run at it.
     */
    public static String technical() {
        if (technicalReply == null) {
            ApplicationSurvey survey = ((ApplicationSources.SurveyResult.Ready) new ApplicationSources()
                    .survey(application())).survey();
            technicalReply = "{\"applicationName\":\"" + survey.name() + "\",\"language\":\"" + survey.language()
                    + "\",\"build\":\"" + survey.build() + "\",\"present\":\"" + survey.present()
                    + "\",\"changes\":[{\"id\":\"c1\",\"requirementId\":\"AC-1\",\"summary\":"
                    + "\"record the charge in the currency the build already uses\",\"addition\":false}],"
                    + "\"openDecisions\":[],\"scenarios\":[{\"id\":\"s1\",\"requirementId\":\"AC-1\","
                    + "\"given\":\"the application the survey names records a charge\","
                    + "\"when\":\"a charge is recorded\","
                    + "\"then\":\"the charge uses the currency the build already uses\"}]}";
        }
        return technicalReply;
    }

    /** The directory of the ledger fixture. */
    public static String application() {
        if (applicationDirectory == null) {
            applicationDirectory = materialize();
        }
        return applicationDirectory;
    }

    private static String materialize() {
        try {
            Path root = Files.createTempDirectory("factory-ledger-");
            copy("/applications/ledger/pom.xml", root.resolve("pom.xml"));
            copy("/applications/ledger/src/main/java/com/example/ledger/LedgerApplication.java",
                    root.resolve("src/main/java/com/example/ledger/LedgerApplication.java"));
            return root.toString();
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void copy(String resource, Path dest) throws IOException {
        Files.createDirectories(dest.getParent());
        try (InputStream input = PassReplies.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing fixture " + resource);
            }
            Files.copy(input, dest);
        }
    }

    /** A work no other test's run has: runs outlive the test that started them, in a shared context. */
    public static WorkId work() {
        return new WorkId("REQ-" + UUID.randomUUID());
    }
}
