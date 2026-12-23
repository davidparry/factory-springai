package com.davidparry.factory.domain.delivery;

import java.util.List;

import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

final class DeliveryFixtures {

    static final String STORY = "Keep the tax amount on paid orders and their receipts.";
    static final String DESIGN = "Record tax on the order; copy it to the receipt.";
    static final String RED_SNAPSHOT = "reviewed-red";
    static final String CANDIDATE = "applied-candidate";
    static final String ORDER = "REQ-1";
    static final String RECEIPT = "REQ-2";
    static final String SOURCE = "core/src/main/java/Tax.java";
    static final String TEST_FILE = "core/src/test/java/TaxTest.java";
    static final String SCENARIO = "Tax is retained when an order is paid";
    static final String ORDER_TEST = "TaxTest > retainsTaxOnOrder";
    static final String RECEIPT_TEST = "TaxTest > copiesTaxToReceipt";
    static final String EXISTING_TEST = "TaxTest > roundsTax";
    static final String BEFORE = "class Tax { int orderTax() { return 0; } }";
    static final String AFTER = "record Tax(int orderTax) {}";
    static final String NEW_SOURCE = "record Tax(int receiptTax) {}";
    static final SpecRequirement SHOP_REQUIREMENT = new SpecRequirement("shop", ORDER, "Retain order tax",
            List.of("Then the paid order retains its tax"));
    static final SpecRequirement BILLING_REQUIREMENT = new SpecRequirement("billing", RECEIPT, "Copy receipt tax",
            List.of("Then the receipt shows the order tax"));

    private DeliveryFixtures() {
    }

    static DeliveryBrief brief() {
        ScenarioDraft scenarios = new ScenarioDraft(List.of(new ScenarioDraft.Feature("shop", "core",
                "core/src/test/resources/features/order-tax.feature", "Order tax", List.of(new ScenarioDraft.Scenario(
                        ORDER, 1, SCENARIO, List.of("Given a taxable order", "When it is paid",
                                "Then the paid order retains its tax"))))));
        TestRun shop = new TestRun("shop", "core", TestRun.RED, TestRun.FAILED, true, 1, 2, 1, 0, 0,
                List.of(outcome(ORDER_TEST, TestRun.FAILED), outcome(EXISTING_TEST, TestRun.PASSED)), "");
        TestRun billing = new TestRun("billing", "core", TestRun.RED, TestRun.FAILED, true, 1, 1, 0, 1, 0,
                List.of(outcome(RECEIPT_TEST, "errored")), "");
        RedTests tests = new RedTests(List.of(new RedTests.TestFile("shop", "core", TEST_FILE,
                "@Tag(\"REQ-1\") class TaxTest {}", List.of(ORDER))), List.of(), List.of(), shop,
                List.of(shop, billing), RED_SNAPSHOT);
        ProjectFacts project = new ProjectFacts(List.of(
                new ProjectFacts.Checkout("shop", "", "shop-red", List.of(unit("core"), unit("support")), ""),
                new ProjectFacts.Checkout("billing", "", "billing-red", List.of(unit("core")), "")));
        return new DeliveryBrief(STORY, new TechnicalDesign(List.of(), DESIGN), scenarios, tests,
                List.of(SHOP_REQUIREMENT, BILLING_REQUIREMENT), project, List.of("Preserve rounding.",
                        "Keep the public API unchanged."), RED_SNAPSHOT, null, null);
    }

    static DeliveryEvidence evidence() {
        return new DeliveryEvidence(CANDIDATE, List.of(
                new DeliveryEvidence.Change("shop", "core", SOURCE, BEFORE, AFTER, List.of(ORDER)),
                new DeliveryEvidence.Change("billing", "core", SOURCE, null, NEW_SOURCE, List.of(RECEIPT))));
    }

    private static ProjectFacts.Unit unit(String id) {
        return new ProjectFacts.Unit(id, "maven", List.of("java"),
                new ProjectFacts.Build(id + "/pom.xml", "mvn", true, List.of()), "shop",
                List.of(), List.of(), List.of(), null, List.of(), List.of(), true);
    }

    private static TestRun.Outcome outcome(String test, String status) {
        return new TestRun.Outcome(test, status, "", "", "");
    }
}
