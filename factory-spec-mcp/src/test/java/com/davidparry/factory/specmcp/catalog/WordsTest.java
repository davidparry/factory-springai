package com.davidparry.factory.specmcp.catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class WordsTest {

    @ParameterizedTest
    @ValueSource(ints = { ' ', 0x09, 0x0D, 0x85, 0xA0, 0x1680, 0x2000, 0x200A, 0x2028, 0x2029, 0x202F, 0x205F, 0x3000 })
    void unicodeWhiteSpaceIsWhitespace(int codePoint) {
        assertThat(Words.isWhitespace(codePoint)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = { 0x08, 0x0E, 'a', 0x84, 0xA1, 0x167F, 0x1FFF, 0x200B, 0x202A, 0x205E, 0x2FFF })
    void everythingElseIsNot(int codePoint) {
        assertThat(Words.isWhitespace(codePoint)).isFalse();
    }

    @Test
    void trimmingTakesNoBreakSpacesWithIt() {
        assertThat(Words.trim("\u00A0 card \u3000")).isEqualTo("card");
        assertThat(Words.isBlank("\u2028\t")).isTrue();
    }

    @Test
    void linesDropACarriageReturnOnlyBeforeALineFeed() {
        assertThat(Words.lines("a\r\nb\rc\n\nd\n")).containsExactly("a", "b\rc", "", "d");
        assertThat(Words.lines("tail")).containsExactly("tail");
        assertThat(Words.lines("")).isEmpty();
    }

    @Test
    void splittingSkipsEveryRunOfWhitespace() {
        assertThat(Words.split("  pay\u00A0 by  card ")).containsExactly("pay", "by", "card");
        assertThat(Words.collapse(" pay \n by card")).isEqualTo("pay by card");
    }

    @Test
    void trimEndStopsAtTheFirstCharacterNotListed() {
        assertThat(Words.trimEnd("Pay. .", ". ")).isEqualTo("Pay");
        assertThat(Words.trimEnd("...", ".")).isEmpty();
    }

    @Test
    void aLengthIsCountedInUtf8Bytes() {
        assertThat(Words.bytes("é")).isEqualTo(2);
    }

    @Test
    void caseIsIgnoredForAsciiLettersAlone() {
        assertThat(Words.equalsIgnoreAsciiCase("Pay By Card", "pay by card")).isTrue();
        assertThat(Words.equalsIgnoreAsciiCase("É", "é")).isFalse();
        assertThat(Words.equalsIgnoreAsciiCase("pay", "paid")).isFalse();
    }

    @Test
    void debugQuotingEscapesQuotesBackslashesAndControlCharacters() {
        assertThat(Words.debug("\0\t\r\n\\\"\u0001\u007Fé")).isEqualTo("\"\\0\\t\\r\\n\\\\\\\"\\u{1}\\u{7f}é\"");
    }
}
