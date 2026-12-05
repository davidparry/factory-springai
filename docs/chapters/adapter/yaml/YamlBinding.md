# YamlBinding

Package `com.davidparry.factory.adapter.yaml`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/yaml/YamlBinding.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/yaml/YamlBinding.java).

## The type

Binds parsed YAML onto records with Boot's `Binder`, the way `application.yml` is bound: relaxed names, so `read-all`, `read_all` and `readAll` are one key; Boot's conversions, so an enum is read regardless of case or dashes; and no key left unbound, so a misspelt key fails instead of being ignored. Scalars are bound from their text, so `1.5` is not a whole number.

Public surface:

- `static <T> Optional<T> bind(Map<?, ?> yaml, String root, Class<T> type, Function<Problem, ? extends RuntimeException> refused)`
- `static <T> Optional<T> bind(Map<?, ?> yaml, String root, Class<T> type, ConversionService conversions, Function<Problem, ? extends RuntimeException> refused)`: Binds what `yaml` holds under `root` (`""` for all of it) onto `type`; empty when nothing is set there.
- `static String either(Collection<String> words)`: "a, b or c".

Nested interface `YamlBinding.Problem`: What did not bind, for the caller to say in its own words.

Nested record `YamlBinding.Unknown`: `keys` under `block` that nothing reads; `block` is empty at the top.

- `Unknown(String block, List<String> keys, List<String> allowed)`

Nested record `YamlBinding.NotAMapping`: `key` holds a value where a mapping of keys belongs.

- `NotAMapping(String key)`

Nested record `YamlBinding.Invalid`: `value` under `key` is not `expected`, such as "a whole number".

- `Invalid(String key, Object value, String expected)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. YamlBinding uses `BindException` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `YamlBinding.bind` uses `ConversionService`.

## Training

1. What is `YamlBinding` responsible for?
2. Which methods does `YamlBinding` expose?
3. What does the test `relaxedNamesBindLikeApplicationYml` cover?

### Answers

1. Binds parsed YAML onto records with Boot's `Binder`, the way `application.yml` is bound: relaxed names, so `read-all`, `read_all` and `readAll` are one key; Boot's conversions, so an enum is read regardless of case or dashes; and no key left unbound, so a misspelt key fails instead of being ignored.
2. `bind`, `either`.
3. `relaxedNamesBindLikeApplicationYml` in [factory-core/src/test/java/com/davidparry/factory/adapter/yaml/YamlBindingTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/yaml/YamlBindingTest.java) is the first test of `YamlBinding`. It exercises the behavior named by that method: relaxed names bind like application yml. Other tests in that file: `nothingUnderTheRootIsEmpty`, `aFractionIsNotAWholeNumber`, `anUnknownEnumValueNamesTheValues`, `anUnknownKeyIsReportedWithTheKeysItsBlockReads`, `anEmptyRootBindsTheWholeMappingAndNamesNoBlock`, `aValueWhereAMappingBelongsIsNamed`, `aListMayMixNamesWithMappingsWhenANameConverts`, `eachKindOfValueSaysWhatItExpects`, `aMappingItsRecordRefusesIsNamedWithoutAValue`, `aKeyWithNoValueIsLeftUnset`, `keysUnderAValueThatHoldsNoneAreReportedAtThatValue`, `eitherJoinsWithOr`.
