package com.davidparry.factory.domain.readiness;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The picture records, and the values they refuse. */
class ArchitecturePictureTest {

    @Test
    void aBriefDropsABlankNarrativeAndASurveyRefusesBlankText() {
        assertThat(new ArchitectureBrief(null).narrative()).isEmpty();
        assertThat(new ArchitectureBrief("   ").empty()).isTrue();
        assertThat(new ArchitectureBrief("a modular monolith").empty()).isFalse();
        assertThat(ArchitectureSurvey.WHEN_THE_STEP_RUNS.text()).contains("checkout index");
        assertThatThrownBy(() -> new ArchitectureSurvey("  ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("An architecture survey needs text");
        assertThatThrownBy(() -> new ArchitectureSurvey(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anAreaAndASourceFileRefuseAPathThatCannotBeStored() {
        assertThatThrownBy(() -> new ArchitectureArea(" ", "line", "hash")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ArchitectureArea("bill#ing", "line", "hash")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ArchitectureArea("bill\ting", "line", "hash")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ArchitectureArea("billing", " ", "hash")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ArchitectureArea("billing", "has\ttab", "hash")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ArchitectureArea("billing", "line", " ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ArchitectureArea(null, "line", "hash")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new SourceFile(" ", "abc", "Bill")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SourceFile("/abs/Bill.java", "abc", "Bill")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SourceFile("src/../Bill.java", "abc", "Bill")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SourceFile("src/Bill.java", " ", "Bill")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SourceFile(null, "abc", "Bill")).isInstanceOf(NullPointerException.class);
        assertThat(new SourceFile("src/Bill.java", "abc", null).typeName()).isEmpty();
        assertThat(new SourceFile("src/Bill.java", "abc", "  Bill  ").typeName()).isEqualTo("Bill");
    }

    @Test
    void aRecordAndABriefRefuseAMissingFieldAndAPrefaceOmitsWhatWasNotStored() {
        ArchitectureRecord bare = new ArchitectureRecord("https://github.com/acme/widget", null, "abc", "fff", "uuu", null,
                null);
        assertThat(bare.clientId()).isEmpty();
        assertThat(bare.narrative()).isEmpty();
        assertThat(bare.areas()).isEmpty();
        assertThat(bare.preface()).doesNotContain("client:").doesNotContain("Areas:").contains("source-fingerprint: fff");
        assertThat(ArchitectureRecord.subject("https://github.com/acme/widget")).isEqualTo("architecture:https://github.com/acme/widget");
        assertThat(ArchitectureRecord.subject("https://github.com/acme/widget", "billing")).endsWith("#billing");
        assertThatThrownBy(() -> ArchitectureRecord.subject(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ArchitectureRecord.subject("https://github.com/acme/widget", null))
                .isInstanceOf(NullPointerException.class);

        assertThatThrownBy(() -> ArchitectureRecord.parse("url: x\n")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("---");
        assertThatThrownBy(() -> ArchitectureRecord.parse("commit: abc\nsource-fingerprint: fff\nunderstanding-hash: uuu\n---\nstory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("url");
        assertThatThrownBy(() -> ArchitectureRecord.parse("url: https://github.com/acme/widget\ncommit: \n"
                + "source-fingerprint: fff\nunderstanding-hash: uuu\n---\nstory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("commit");
        assertThatThrownBy(() -> ArchitectureRecord.parse("url: https://github.com/acme/widget\ncommit: abc\n"
                + "source-fingerprint: fff\nunderstanding-hash: uuu\narea: billing abc\n---\nstory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("area line");
        assertThatThrownBy(() -> ArchitectureRecord.parse("url: https://github.com/acme/widget\ncommit: abc\n"
                + "source-fingerprint: fff\nunderstanding-hash: uuu\narea: billing\thash\thas\ttab\n---\nstory"))
                .isInstanceOf(IllegalArgumentException.class);
        ArchitectureRecord parsed = ArchitectureRecord.parse("note without a colon\nurl: https://github.com/acme/widget\n"
                + "commit: abc\nsource-fingerprint: fff\nunderstanding-hash: uuu\n"
                + "area: billing\thash\tbilling (1 files)\n---\nstory");
        assertThat(parsed.narrative()).isEqualTo("story");
        assertThat(parsed.areas()).singleElement().satisfies(area -> assertThat(area.id()).isEqualTo("billing"));

        assertThat(new AreaBrief("https://github.com/acme/widget", "billing", "hash", null).text()).isEmpty();
        assertThatThrownBy(() -> AreaBrief.parse("url: x\n")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("---");
        assertThatThrownBy(() -> AreaBrief.parse("area: billing\nsource-hash: hash\n---\ntext"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("url");
        assertThatThrownBy(() -> AreaBrief.parse("url: https://github.com/acme/widget\narea: \nsource-hash: hash\n---\ntext"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("area");
        AreaBrief brief = AreaBrief.parse("note\nurl: https://github.com/acme/widget\narea: billing\nsource-hash: hash\n---\nbills");
        assertThat(brief.text()).isEqualTo("bills");
        assertThat(brief.id()).isEqualTo("billing");
    }
}
