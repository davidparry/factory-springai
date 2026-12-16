package com.davidparry.factory.specmcp.catalog;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecJsonTest {

    private static final String ASK = """
            {
              "project": "shop",
              "description": "The checkout",
              "includes": [
                "payments.json"
              ],
              "requirements": [
                {
                  "id": "ASK-001",
                  "title": "Pay",
                  "status": "pending",
                  "story": "As a shopper, I want to pay, so that I get my order.",
                  "acceptanceCriteria": [],
                  "featureFile": "features/pay.feature",
                  "productionFiles": [
                    "src/Pay.java"
                  ],
                  "type": "ask_requirement",
                  "request": "Shoppers pay.",
                  "derived": [
                    "REQ-001"
                  ],
                  "decomposition": {
                    "mode": "interactive",
                    "state": "complete",
                    "confirmed": true,
                    "fingerprint": "abc",
                    "ready": false
                  },
                  "proposals": [
                    {
                      "number": 1,
                      "title": "Pay by card",
                      "story": "",
                      "acceptanceCriteria": [],
                      "fingerprint": "def",
                      "status": "accepted",
                      "requirement": "REQ-001",
                      "reason": "fits",
                      "findings": [
                        "none"
                      ]
                    }
                  ],
                  "questions": [
                    {
                      "number": 1,
                      "text": "Which cards?",
                      "blocking": true,
                      "answer": "Visa"
                    },
                    {
                      "number": 2,
                      "text": "Refunds?",
                      "blocking": false
                    }
                  ]
                },
                {
                  "id": "REQ-001",
                  "title": "Pay by card",
                  "status": "pending",
                  "story": "",
                  "acceptanceCriteria": [],
                  "parent": "ASK-001",
                  "acceptance": {
                    "by": "user",
                    "wording": "def"
                  }
                }
              ]
            }
            """;

    @Test
    void aDocumentReadsBackAsItWasWritten() {
        Spec spec = SpecJson.read(ASK, "requirements.json");
        assertThat(SpecJson.render(spec)).isEqualTo(ASK);
        SpecCatalog catalog = new SpecCatalog(List.of(new SpecFile("requirements.json", spec)));
        assertThat(SpecJson.render(catalog.copy().root().spec())).isEqualTo(ASK);
        assertThat(catalog.merged().requirements.getFirst().questions.get(1).answer).isNull();
    }

    @Test
    void absentOptionalsAndFlagsReadAsEmpty() {
        Spec spec = SpecJson.read("""
                {"requirements": [{"id": "ASK-001", "featureFile": null,
                  "decomposition": {"mode": "automatic", "state": "open", "fingerprint": ""}}]}""", "a.json");
        Requirement ask = spec.requirements.getFirst();
        assertThat(spec.project).isEmpty();
        assertThat(ask.featureFile).isNull();
        assertThat(ask.decomposition.confirmed).isFalse();
        assertThat(ask.decomposition.ready).isFalse();
    }

    @Test
    void textThatIsNotJsonIsRefusedWithTheParsersReason() {
        assertThatThrownBy(() -> SpecJson.read("{", "requirements.json")).isInstanceOf(SpecException.class)
            .hasMessageStartingWith("spec: requirements.json is not readable JSON - ");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            []                                                           | invalid type: sequence, expected struct Spec
            {"project": 5}                                               | invalid type: integer `5`, expected a string
            {"project": null}                                            | invalid type: null, expected a string
            {"project": true}                                            | invalid type: boolean `true`, expected a string
            {"project": {}}                                              | invalid type: map, expected a string
            {"project": "x\\ty"}                                         | ''
            {"requirements": "x"}                                        | invalid type: string "x", expected a sequence
            {"requirements": [1.5]}                                      | invalid type: floating point `1.5`, expected struct Requirement
            {"requirements": [{"title": "t"}]}                           | missing field `id`
            {"requirements": [{"id": "A", "questions": [{"number": 1, "text": "q", "blocking": "yes"}]}]} | invalid type: string "yes", expected a boolean
            {"requirements": [{"id": "A", "questions": [{"number": 1.5, "text": "q"}]}]}  | invalid type: floating point `1.5`, expected u32
            {"requirements": [{"id": "A", "questions": [{"number": -1, "text": "q"}]}]}   | invalid value: integer `-1`, expected u32
            {"requirements": [{"id": "A", "questions": [{"number": 4294967296, "text": "q"}]}]} | invalid value: integer `4294967296`, expected u32
            {"requirements": [{"id": "A", "questions": [{"number": 99999999999999999999, "text": "q"}]}]} | invalid value: integer `99999999999999999999`, expected u32
            {"requirements": [{"id": "A", "proposals": [{"number": 1, "fingerprint": "f", "status": "maybe"}]}]} | unknown variant `maybe`, expected one of `pending`, `accepted`, `rejected`, `excluded`
            {"requirements": [{"id": "A", "decomposition": {"mode": "x", "state": "open", "fingerprint": ""}}]} | unknown variant `x`, expected `automatic` or `interactive`
            """)
    void aDocumentThatIsNotASpecIsRefusedWithWhatWasFound(String json, String reason) {
        if (reason.isEmpty()) {
            assertThat(SpecJson.read(json, "a.json").project).isEqualTo("x\ty");
            return;
        }
        assertThatThrownBy(() -> SpecJson.read(json, "a.json")).isInstanceOf(SpecException.class)
            .hasMessage("spec: a.json is not readable JSON - " + reason);
    }
}
