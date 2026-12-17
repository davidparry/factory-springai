# Questions

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/Questions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/Questions.java).

## The type

The question in an answer written as `Q: ... A: ...`, and the subject an answer is filed under, so that answers to the same question share it: a session projection shows the newest of them, and long-term memory lets the newest supersede the rest.

Public surface:

- `String SUBJECT_PREFIX = "qa:"`
- `static String in(String text)`: What comes before `A:`, without a leading `Q:`; the whole text when there is no `A:`.
- `static String subjectOf(String text)`: `qa:` and the question, so wordings that differ only in case, spacing or end punctuation share it.
- `static boolean unanswered(String text)`: Whether `text` asks a question and gives no answer: it opens with `Q:` and nothing follows any `A:`.
- `static String of(String subject, String text)`: The question `subject` names when it is a `qa:` subject, otherwise the question in `text`.
- `static Set<String> wordsOf(String question)`: The question's words longer than two characters, lower-cased; the whole question when it has none.

## Training

1. What is `Questions` responsible for?
2. Which methods does `Questions` expose?
3. What does the test `theQuestionIsWhatComesBeforeTheAnswer` cover?

### Answers

1. The question in an answer written as `Q: ... A: ...`, and the subject an answer is filed under, so that answers to the same question share it: a session projection shows the newest of them, and long-term memory lets the newest supersede the rest.
2. `in`, `subjectOf`, `unanswered`, `of`, `wordsOf`.
3. `theQuestionIsWhatComesBeforeTheAnswer` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/QuestionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/QuestionsTest.java) is the first test of `Questions`. It exercises the behavior named by that method: the question is what comes before the answer. Other tests in that file: `wordingsThatDifferOnlyInCaseSpacingOrEndPunctuationShareASubject`, `aQuestionWithNothingAfterItsAnswerMarkIsUnanswered`, `theQuestionComesFromTheSubjectWhenThatIsOne`, `shortWordsAreLeftOutUnlessNothingElseIsLeft`.
