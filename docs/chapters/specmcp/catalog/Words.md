# Words

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Words.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/Words.java).

## The type

Text read the way the catalog's rules have always read it: whitespace is Unicode's White_Space set, so a no-break space separates words and is trimmed, and a length is a count of UTF-8 bytes. Java's own `String.strip()` and `String.length()` disagree on both, and an id, a fingerprint or a title cut at a different place would no longer match what an earlier write recorded.

Public surface:

- `static boolean isWhitespace(int codePoint)`: Whether `codePoint` is in Unicode's White_Space set.
- `static String trim(String text)`: `text` without whitespace at either end.
- `static String trimLeading(String text)`: `text` without whitespace at its start.
- `static String trimTrailing(String text)`: `text` without whitespace at its end.
- `static List<String> lines(String text)`: The lines of `text`: split at each line feed, a carriage return before it dropped, and no empty line after a final line feed.
- `static boolean isBlank(String text)`: Whether `text` holds nothing but whitespace.
- `static List<String> split(String text)`: The words of `text`, split at every run of whitespace.
- `static String collapse(String text)`: `text` with each run of whitespace made one space and none at either end.
- `static String trimEnd(String text, String chars)`: `text` without any of `chars` at its end.
- `static String lower(String text)`: `text` in lower case.
- `static int bytes(String text)`: How many bytes `text` takes in UTF-8.
- `static boolean equalsIgnoreAsciiCase(String a, String b)`: Whether `a` and `b` differ in nothing but the case of ASCII letters.
- `static String debug(String text)`: `text` quoted, with a quote, a backslash and control characters escaped, as a refusal quotes the value it refused.

## Training

1. What is `Words` responsible for?
2. Which methods does `Words` expose?
3. What does the test `unicodeWhiteSpaceIsWhitespace` cover?

### Answers

1. Text read the way the catalog's rules have always read it: whitespace is Unicode's White_Space set, so a no-break space separates words and is trimmed, and a length is a count of UTF-8 bytes.
2. `isWhitespace`, `trim`, `trimLeading`, `trimTrailing`, `lines`, `isBlank`, `split`, `collapse`, `trimEnd`, `lower`, `bytes`, `equalsIgnoreAsciiCase`, `debug`.
3. `unicodeWhiteSpaceIsWhitespace` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/WordsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/WordsTest.java) is the first test of `Words`. It exercises the behavior named by that method: unicode white space is whitespace. Other tests in that file: `everythingElseIsNot`, `trimmingTakesNoBreakSpacesWithIt`, `linesDropACarriageReturnOnlyBeforeALineFeed`, `splittingSkipsEveryRunOfWhitespace`, `trimEndStopsAtTheFirstCharacterNotListed`, `aLengthIsCountedInUtf8Bytes`, `caseIsIgnoredForAsciiLettersAlone`, `debugQuotingEscapesQuotesBackslashesAndControlCharacters`.
