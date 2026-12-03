# MarkdownPage

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/MarkdownPage.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/MarkdownPage.java).

## The type

A pack's Markdown page for a person's decision. It is rendered to HTML once, when the pack loads, with raw HTML escaped and unsafe link addresses dropped, and filled with the board's values for each request. Every value is escaped where it lands: standing alone in a paragraph, a list of plain values becomes a list and anything else nested becomes formatted JSON; inside text it stays text.

Public surface:

- `static MarkdownPage compile(String markdown)`: `markdown` rendered and checked; refused with the placeholder at fault.
- `String render(PageValues values)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **commonmark-java.** Renders a request's page from the Markdown a step's rule writes, with raw HTML escaped and unsafe URLs dropped. Values from the run go in as escaped text, so a model's output cannot add a link, an image or markup to the page a person reads. MarkdownPage uses `Parser` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. MarkdownPage uses `JacksonException` in this file.

## Training

1. What is `MarkdownPage` responsible for?
2. Which methods does `MarkdownPage` expose?
3. What does the test `theBoardsValuesAreEscapedWhereTheyLand` cover?

### Answers

1. A pack's Markdown page for a person's decision.
2. `compile`, `render`.
3. `theBoardsValuesAreEscapedWhereTheyLand` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/MarkdownPageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/MarkdownPageTest.java) is the first test of `MarkdownPage`. It exercises the behavior named by that method: the boards values are escaped where they land. Other tests in that file: `aListOfPlainValuesStandingAloneBecomesAList`, `nestedValuesBecomeJsonAndMissingOnesSayNone`, `anOutputThatIsNotJsonIsShownAsText`, `thePagesOwnHtmlIsEscapedAndUnsafeAddressesAreDropped`, `placeholdersThePageDoesNotKnowOrThatStandInAnAddressAreRefused`, `aValueIsCutAtSixtyFourKilobytes`.
