# Questions

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Questions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Questions.java).

## The type

The question in an answer written as `Q: ... A: ...`, and the subject a person's answer is filed under.

Package-private and protected members:

- `String SUBJECT_PREFIX = "qa:"`
- `static String in(String text)`: What comes before `A:`, without a leading `Q:`; the whole text when there is no `A:`.
- `static String subjectOf(String text)`: `qa:` and the question, so wordings that differ only in case, spacing or end punctuation share it.
- `static String of(Proposition proposition)`: The question `proposition` answers: its subject when that is a question, otherwise from its text.
- `static Set<String> wordsOf(Proposition proposition)`: The question's words longer than two characters, lower-cased; the whole question when it has none.

## Training

1. What is `Questions` responsible for?
2. Which package-private or protected methods does `Questions` declare?
3. What does the test `theQuestionIsWhatComesBeforeTheAnswer` cover?

### Answers

1. The question in an answer written as `Q: ... A: ...`, and the subject a person's answer is filed under.
2. `in`, `subjectOf`, `of`, `wordsOf`.
3. `theQuestionIsWhatComesBeforeTheAnswer` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/QuestionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/QuestionsTest.java) is the first test of `Questions`. It exercises the behavior named by that method: the question is what comes before the answer. Other tests in that file: `wordingsThatDifferOnlyInCaseSpacingOrEndPunctuationShareASubject`, `aPropositionsQuestionComesFromItsSubjectWhenThatIsOne`, `shortWordsAreLeftOutUnlessNothingElseIsLeft`.
