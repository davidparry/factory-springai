# Ids

Package `com.davidparry.factory.specmcp.rules`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Ids.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/rules/Ids.java).

## The type

The shape of a requirement id and where the next one comes from. Every id carries a prefix, a dash and a number: `REQ-003`, `CLI-009`. Nothing configures the prefix; it is read off the catalog the id is drafted into, so a spec keeps the convention it already has. Asks are numbered under `ASK` whatever the actionable requirements carry.

Public surface:

- `String ASK_PREFIX = "ASK"`: The prefix asks are numbered under.
- `String DEFAULT_PREFIX = "REQ"`: The prefix used when a catalog holds nothing to read one from.
- `static boolean isIdShape(String text)`: Whether `text` reads as an id.
- `static Optional<String[]> split(String id)`: `id` as its prefix and its digits, when it reads as an id.
- `static String prefixFor(SpecCatalog catalog, String targetFile)`: The prefix new requirements in `targetFile` carry: the first one among the file's own requirements, then its ancestors' up the include tree, then anything in the catalog, then `DEFAULT_PREFIX`.
- `static String nextId(SpecCatalog catalog, String targetFile)`: The next free id for `targetFile`: its prefix, one past the highest number the whole catalog already gives that prefix, at the widest width already in use.
- `static String nextAskId(List<Requirement> requirements)`: The next free ask id among `requirements`.

## Training

1. What is `Ids` responsible for?
2. Which methods does `Ids` expose?
3. What does the test `anIdIsAnUppercasePrefixADashAndANumber` cover?

### Answers

1. The shape of a requirement id and where the next one comes from.
2. `isIdShape`, `split`, `prefixFor`, `nextId`, `nextAskId`.
3. `anIdIsAnUppercasePrefixADashAndANumber` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/IdsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/rules/IdsTest.java) is the first test of `Ids`. It exercises the behavior named by that method: an id is an uppercase prefix a dash and a number. Other tests in that file: `theNextIdKeepsThePrefixAndWidthTheCatalogAlreadyUses`, `aFileWithNoPrefixOfItsOwnTakesItsAncestorsThenAnyFilesThenTheDefault`, `asksAreNumberedApart`, `onlyAsciiDigitsThatFitThirtyTwoBitsAreANumber`.
