package com.davidparry.factory.adapter.aws;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;


/**
 * Fields as DynamoDB items and back, such as a process snapshot's head, and the size DynamoDB
 * counts for an item. Strings, numbers, booleans, lists and maps keep their types and null fields
 * are left out. A number comes back as its digits, so none is lost.
 */
final class DynamoItems {

    private DynamoItems() {
    }

    static Map<String, AttributeValue> item(Map<String, ?> fields) {
        Map<String, AttributeValue> item = new LinkedHashMap<>();
        fields.forEach((name, value) -> {
            if (value != null) {
                item.put(name, value(value));
            }
        });
        return item;
    }

    static Map<String, Object> fields(Map<String, AttributeValue> item) {
        Map<String, Object> fields = new LinkedHashMap<>();
        item.forEach((name, value) -> fields.put(name, plain(value)));
        return fields;
    }

    static AttributeValue value(Object value) {
        return switch (value) {
            case String text -> AttributeValue.fromS(text);
            case Boolean flag -> AttributeValue.fromBool(flag);
            case Double number -> AttributeValue.fromN(BigDecimal.valueOf(number).toPlainString());
            case BigDecimal number -> AttributeValue.fromN(number.toPlainString());
            case Long number -> AttributeValue.fromN(number.toString());
            case Integer number -> AttributeValue.fromN(number.toString());
            case List<?> list -> AttributeValue.fromL(list.stream().map(DynamoItems::value).toList());
            case Map<?, ?> map -> {
                Map<String, AttributeValue> values = new LinkedHashMap<>();
                map.forEach((name, element) -> {
                    if (element != null) {
                        values.put(name.toString(), value(element));
                    }
                });
                yield AttributeValue.fromM(values);
            }
            default -> throw new IllegalArgumentException(
                    "A memory document holds a " + value.getClass().getSimpleName() + ", which has no DynamoDB type");
        };
    }

    static Object plain(AttributeValue value) {
        return switch (value.type()) {
            case S -> value.s();
            case N -> value.n();
            case BOOL -> value.bool();
            case NUL -> null;
            case L -> value.l().stream().map(DynamoItems::plain).toList();
            case M -> {
                Map<String, Object> values = new LinkedHashMap<>();
                value.m().forEach((name, element) -> values.put(name, plain(element)));
                yield values;
            }
            default -> throw new IllegalStateException("A stored memory item holds a " + value.type()
                    + " value, which memory never writes");
        };
    }

    /**
     * At least the size DynamoDB counts against its item limit: names and strings in UTF-8, a
     * number as its digits, and the overhead of lists and maps.
     */
    static int size(Map<String, AttributeValue> item) {
        int bytes = 0;
        for (Map.Entry<String, AttributeValue> attribute : item.entrySet()) {
            bytes += utf8(attribute.getKey()) + size(attribute.getValue());
        }
        return bytes;
    }

    private static int size(AttributeValue value) {
        return switch (value.type()) {
            case S -> utf8(value.s());
            case N -> value.n().length();
            case B -> value.b().asByteArray().length;
            case BOOL, NUL -> 1;
            case L -> 3 + value.l().stream().mapToInt(element -> 1 + size(element)).sum();
            case M -> 3 + value.m().entrySet().stream()
                    .mapToInt(element -> 1 + utf8(element.getKey()) + size(element.getValue()))
                    .sum();
            default -> throw new IllegalStateException("A memory item holds a " + value.type()
                    + " value, which memory never writes");
        };
    }

    private static int utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }
}
