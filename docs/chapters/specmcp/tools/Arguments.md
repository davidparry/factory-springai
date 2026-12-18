# Arguments

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/Arguments.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/Arguments.java).

## The type

The arguments of one tool call. The server checks them against the tool's input schema before a handler runs, so a value here already has the type the schema gives it; an absent value and a JSON null both read as not given.

Package-private and protected members:

- `String text(String name)`: The text `name` holds, or null.
- `String required(String name)`: The text `name` holds, refused when it is not given.
- `List<String> texts(String name)`: The texts `name` holds, empty when it is not given.
- `List<String> optionalTexts(String name)`: The texts `name` holds, or null when it is not given.
- `Arguments object(String name)`: The object `name` holds as arguments of its own, with nothing given when it is not given.
- `List<Long> numbers(String name)`: The numbers `name` holds, empty when it is not given.
- `List<Arguments> objects(String name)`: The objects `name` holds, each as arguments of its own.
- `long number(String name)`: The number `name` holds, refused when it is not given.
- `Long optionalNumber(String name)`: The number `name` holds, or null when it is not given.
- `boolean flag(String name)`: Whether `name` holds true.
- `Boolean optionalFlag(String name)`: The truth value `name` holds, or null.
- `Acceptance.By by()`: Who `by` names: null when it is not given or blank, refused when it is neither party.

## Training

1. What is `Arguments` responsible for?
2. Which package-private or protected methods does `Arguments` declare?
3. Which project types use `Arguments`?

### Answers

1. The arguments of one tool call.
2. `text`, `required`, `texts`, `optionalTexts`, `object`, `numbers`, `objects`, `number`, `optionalNumber`, `flag`, `optionalFlag`, `by`.
3. [ProjectReads](ProjectReads.md), [ProjectWrites](ProjectWrites.md), [SpecReads](SpecReads.md), [SpecTools](SpecTools.md) and [SpecWrites](SpecWrites.md).
