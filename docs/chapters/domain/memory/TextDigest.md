# TextDigest

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/TextDigest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/TextDigest.java).

## The type

The SHA-256 of a text or of bytes, in lowercase hex: how the factory keys what it has seen, such as a screened prompt, a request's token, a context entry's content or an intake delivery, without keeping the text itself.

Public surface:

- `static String sha256(String text)`: The SHA-256 of `text`'s UTF-8 bytes.
- `static String sha256(byte[] bytes)`

## Training

1. What is `TextDigest` responsible for?
2. Which methods does `TextDigest` expose?
3. What does the test `aTextAndItsUtf8BytesHaveTheSameSha256InLowercaseHex` cover?

### Answers

1. The SHA-256 of a text or of bytes, in lowercase hex: how the factory keys what it has seen, such as a screened prompt, a request's token, a context entry's content or an intake delivery, without keeping the text itself.
2. `sha256`.
3. `aTextAndItsUtf8BytesHaveTheSameSha256InLowercaseHex` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/TextDigestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/TextDigestTest.java) is the first test of `TextDigest`. It exercises the behavior named by that method: a text and its utf 8 bytes have the same sha 256 in lowercase hex. Other tests in that file: `aDigestThisJvmLacksIsAnIllegalState`.
