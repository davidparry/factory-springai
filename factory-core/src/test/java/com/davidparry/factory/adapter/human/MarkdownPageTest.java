package com.davidparry.factory.adapter.human;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.PageValues;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MarkdownPageTest {

    @Test
    void theBoardsValuesAreEscapedWhereTheyLand() {
        MarkdownPage page = MarkdownPage.compile("""
                # Review {{work}}

                {{output}}

                Reason: {{reason}}, after {{ tries }} tries on `{{step}}`.
                """);

        String html = page.render(values("REQ-<1>", "", 3, "{\"note\":\"<script>alert(1)</script>\"}"));

        assertThat(html).startsWith("<h1>Review REQ-&lt;1&gt;</h1>\n")
                .contains("<pre><code class=\"language-json\">{\n  &quot;note&quot; : "
                        + "&quot;&lt;script&gt;alert(1)&lt;/script&gt;&quot;\n}</code></pre>")
                .contains("<p>Reason: (none), after 3 tries on <code>design.components#1</code>.</p>")
                .doesNotContain("<script>");
    }

    @Test
    void aListOfPlainValuesStandingAloneBecomesAList() {
        MarkdownPage page = MarkdownPage.compile("Parts: {{output/components}}\n\n{{output/components}}\n");

        String html = page.render(values("REQ-1", "", 0, "{\"components\":[\"ledger\",\"<b>\",7,null]}"));

        assertThat(html).isEqualTo("<p>Parts: ledger, &lt;b&gt;, 7, (none)</p>\n"
                + "<ul>\n<li>ledger</li>\n<li>&lt;b&gt;</li>\n<li>7</li>\n<li>(none)</li>\n</ul>\n");
    }

    @Test
    void nestedValuesBecomeJsonAndMissingOnesSayNone() {
        MarkdownPage page = MarkdownPage.compile("""
                {{output/parts}}

                Inline {{output/parts}} and {{output/missing}} and {{output/empty}}.

                {{output/empty}}

                {{output/count}}

                {{output/blank}}
                """);

        String html = page.render(values("REQ-1", "", 0,
                "{\"parts\":[{\"name\":\"a\",\"tags\":[\"x\"]}],\"empty\":[],\"count\":42,\"blank\":[{}]}"));

        assertThat(html).startsWith("<pre><code class=\"language-json\">[ {\n  &quot;name&quot; : &quot;a&quot;,\n"
                + "  &quot;tags&quot; : [ &quot;x&quot; ]\n} ]</code></pre>\n")
                .contains("<p>Inline [{&quot;name&quot;:&quot;a&quot;,&quot;tags&quot;:[&quot;x&quot;]}] and (none) and "
                        + "(none).</p>\n")
                .contains("<p>(none)</p>\n<p>42</p>\n")
                .as("records that name nothing are no table")
                .endsWith("<pre><code class=\"language-json\">[ { } ]</code></pre>\n");
    }

    @Test
    void aListOfRecordsOfPlainValuesStandingAloneBecomesATable() {
        MarkdownPage page = MarkdownPage.compile("{{output/overlaps}}\n\nInline {{output/overlaps}}\n");

        String html = page.render(values("REQ-1", "", 0, """
                {"overlaps":[{"requirement":"REQ-4","kind":"CONFLICT","request":"Cards <never>\\nexpire."},
                {"requirement":"REQ-5","file":null,"<title>":"Refunds"}]}"""));

        assertThat(html).isEqualTo("<table>\n<thead>\n<tr><th>requirement</th><th>kind</th><th>request</th>"
                + "<th>file</th><th>&lt;title&gt;</th></tr>\n</thead>\n<tbody>\n"
                + "<tr><td>REQ-4</td><td>CONFLICT</td><td>Cards &lt;never&gt;<br />\nexpire.</td><td>(none)</td>"
                + "<td>(none)</td></tr>\n"
                + "<tr><td>REQ-5</td><td>(none)</td><td>(none)</td><td>(none)</td><td>Refunds</td></tr>\n"
                + "</tbody>\n</table>\n"
                + "<p>Inline [{&quot;requirement&quot;:&quot;REQ-4&quot;,&quot;kind&quot;:&quot;CONFLICT&quot;,"
                + "&quot;request&quot;:&quot;Cards &lt;never&gt;\\nexpire.&quot;},{&quot;requirement&quot;:"
                + "&quot;REQ-5&quot;,&quot;file&quot;:null,&quot;&lt;title&gt;&quot;:&quot;Refunds&quot;}]</p>\n");
    }

    @Test
    void aListThatMixesRecordsWithOtherValuesBecomesJson() {
        MarkdownPage page = MarkdownPage.compile("{{output/overlaps}}\n");

        String html = page.render(values("REQ-1", "", 0, "{\"overlaps\":[{\"requirement\":\"REQ-4\"},\"REQ-5\"]}"));

        assertThat(html).isEqualTo("<pre><code class=\"language-json\">[ {\n  &quot;requirement&quot; : "
                + "&quot;REQ-4&quot;\n}, &quot;REQ-5&quot; ]</code></pre>\n");
    }

    @Test
    void anOutputThatIsNotJsonIsShownAsText() {
        MarkdownPage page = MarkdownPage.compile("{{output}}\n\nField: {{output/a}}");

        assertThat(page.render(values("REQ-1", "", 0, "line one\nline <two>")))
                .isEqualTo("<p>line one<br />\nline &lt;two&gt;</p>\n<p>Field: (none)</p>\n");
        assertThat(page.render(values("REQ-1", "", 0, "  "))).isEqualTo("<p>(none)</p>\n<p>Field: (none)</p>\n");
    }

    @Test
    void thePagesOwnHtmlIsEscapedAndUnsafeAddressesAreDropped() {
        MarkdownPage page = MarkdownPage.compile("""
                <img src=x onerror=alert(1)>

                [open](javascript:alert(1)) and [{{work}}](https://example.com/runs)
                """);

        String html = page.render(values("REQ-1", "", 0, ""));

        assertThat(html).contains("&lt;img src=x onerror=alert(1)&gt;").doesNotContain("javascript:")
                .contains("<a rel=\"nofollow\" href=\"\">open</a>")
                .contains("<a rel=\"nofollow\" href=\"https://example.com/runs\">REQ-1</a>");
    }

    @Test
    void placeholdersThePageDoesNotKnowOrThatStandInAnAddressAreRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("Hi {{name}}"))
                .withMessage("{{name}} is not a placeholder; use one of [{{agent}}, {{output}}, {{reason}}, {{step}},"
                        + " {{tries}}, {{work}}] or {{output/<path>}}");
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("{{output/}}"))
                .withMessageStartingWith("{{output/}} is not a placeholder");
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("[a](https://x.test/{{work}})"))
                .withMessage("{{work}} can stand only in the page's text, not in a link or image address");
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("![a]({{output/image}})"))
                .withMessageContaining("{{output/image}} can stand only in the page's text");
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("odd \uE0000\uE001 marker"))
                .withMessage("A page cannot contain the characters U+E000 or U+E001");
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("odd \uE001 marker"))
                .withMessage("A page cannot contain the characters U+E000 or U+E001");
        assertThatIllegalArgumentException().isThrownBy(() -> MarkdownPage.compile("[a](javascript:{{work}})"))
                .withMessage("{{work}} can stand only in the page's text, not in a link or image address");
    }

    @Test
    void aValueThatOpensAParagraphStaysInItsTextAndANullSaysNone() {
        MarkdownPage page = MarkdownPage.compile("{{work}} is ready; its owner is {{output/owner}}");

        assertThat(page.render(values("REQ-<1>", "", 0, "{\"owner\":null}")))
                .isEqualTo("<p>REQ-&lt;1&gt; is ready; its owner is (none)</p>\n");
    }

    @Test
    void aValueIsCutAtSixtyFourKilobytes() {
        String escaped = MarkdownPage.escape("a".repeat(70_000));

        assertThat(escaped).hasSize(64 * 1024 + 2).endsWith("a …");
        assertThat(MarkdownPage.escape("\"it's\" & <ok>")).isEqualTo("&quot;it&#39;s&quot; &amp; &lt;ok&gt;");
    }

    private static PageValues values(String work, String reason, int tries, String output) {
        return new PageValues(work, "design.components", "design.components#1", reason, tries, output);
    }
}
