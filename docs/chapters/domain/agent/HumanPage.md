# HumanPage

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanPage.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanPage.java).

## The type

What a request shows and accepts: the page, the outcomes it offers, the JSON Schema an answer must match, and the form hints for the page's fields.

Public surface:

- `HumanPage(String markdown, PageTemplate template, List<HumanOutcome> outcomes, String schema, String ui)`

Nested interface `HumanPage.PageTemplate`: Renders a page as HTML.

- `String render(PageValues values)`

## Training

1. What is `HumanPage` responsible for?
2. How is a `HumanPage` constructed?
3. What does the test `aPageOffersAtLeastOneOutcome` cover?

### Answers

1. What a request shows and accepts: the page, the outcomes it offers, the JSON Schema an answer must match, and the form hints for the page's fields.
2. `HumanPage(String markdown, PageTemplate template, List<HumanOutcome> outcomes, String schema, String ui)`
3. `aPageOffersAtLeastOneOutcome` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/HumanPageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/HumanPageTest.java) is the first test of `HumanPage`. It exercises the behavior named by that method: a page offers at least one outcome.
