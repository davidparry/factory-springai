package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The declarations of one Java source, read without compiling it: its package and imports, and for each
 * top-level type its declaration, enum constants, fields, constructors and method signatures and the types
 * nested in it, each member with the line it starts on. Comments, string and character literals and text
 * blocks are skipped and brackets are counted, so a brace or a keyword inside any of them changes nothing. A
 * nested type is named in the outline of the type it sits in, not outlined itself. Source the scanner cannot
 * follow gives a partial outline, never an error.
 */
final class JavaOutline {

    private static final Set<String> MODIFIERS = Set.of("public", "protected", "private", "static", "final",
            "abstract", "native", "synchronized", "transient", "volatile", "strictfp", "default", "sealed",
            "non-sealed");

    private static final Set<String> KINDS = Set.of("class", "interface", "enum", "record");

    private static final Set<String> OPENING = Set.of("(", "[", "{");

    private static final Set<String> CLOSING = Set.of(")", "]", "}");

    /** The tokens a word after them is spaced from when a declaration is written out. */
    private static final Set<String> SPACED = Set.of(">", "]", "?", "...", ")");

    private static final Set<String> SEMICOLON = Set.of(";");

    private static final Set<String> SUPERTYPE = Set.of(",", "{", "extends", "implements", "permits");

    private static final Set<String> MEMBER = Set.of("(", "=", ";", "{", ",", "}");

    private static final Set<String> PARAMETER = Set.of(",", ")");

    private static final Set<String> TAIL = Set.of("{", ";");

    private static final Set<String> CONSTANT = Set.of(",", ";", "}");

    private static final Set<String> FIELD = Set.of(",", ";");

    /** The tokens that follow a field's name, telling it from a comma inside an initializer. */
    private static final Set<String> DECLARATOR = Set.of("=", ",", ";");

    /** The token after the last one, so a lookahead past the end reads something that matches nothing. */
    private static final String END = " ";

    /** One token: its text, a literal with its quotes, and the offset it starts at. */
    private record Token(String text, int start) {
    }

    /** The annotations and modifiers in front of a declaration, as written. */
    private record Head(List<String> annotations, List<String> modifiers) {
    }

    /** One parameter: its type, its name, and the parameter as written. */
    private record Parameter(String type, String name, String text) {
    }

    /** One import: the name imported, {@code static} first for a static import, and the offset just past it. */
    record Import(String name, int end) {
    }

    /** One member: the line it starts on, its name, the types of its parameters, and its declaration. */
    record Member(int line, String name, List<String> parameters, String text) {

        String shown() {
            return this.line + ": " + this.text;
        }
    }

    /**
     * One type: its simple name, its kind ({@code class}, {@code interface}, {@code enum}, {@code record} or
     * {@code @interface}), the line it starts on, the offset of its closing brace, its declaration, a record's
     * component names, and its members.
     */
    record Type(String name, String kind, int line, int close, String declaration, List<String> components,
            List<String> constants, List<Member> fields, List<Member> constructors, List<Member> methods,
            List<Member> nested) {

        /** The type as {@code source_outline} reports it, named in {@code pkg}, which is null for the default package. */
        Map<String, Object> tree(String pkg) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("type", pkg == null ? this.name : pkg + "." + this.name);
            body.put("kind", this.kind);
            body.put("line", this.line);
            body.put("declaration", this.declaration);
            put(body, "constants", this.constants);
            put(body, "fields", this.fields.stream().map(Member::shown).toList());
            put(body, "constructors", this.constructors.stream().map(Member::shown).toList());
            put(body, "methods", this.methods.stream().map(Member::shown).toList());
            put(body, "nested", this.nested.stream().map(Member::shown).toList());
            return body;
        }

        private static void put(Map<String, Object> body, String key, List<String> values) {
            if (!values.isEmpty()) {
                body.put(key, values);
            }
        }
    }

    /** The members of the type being read. */
    private static final class Body {

        final List<String> constants = new ArrayList<>();

        final List<Member> fields = new ArrayList<>();

        final List<Member> constructors = new ArrayList<>();

        final List<Member> methods = new ArrayList<>();

        final List<Member> nested = new ArrayList<>();
    }

    private final List<Token> tokens;

    private final Lines lines;

    private final List<Import> imports = new ArrayList<>();

    private final List<Type> types = new ArrayList<>();

    private String pkg;

    private int packageEnd;

    private int at;

    private JavaOutline(String text) {
        this.tokens = tokens(text);
        this.lines = Lines.of(text);
    }

    /** The outline of {@code text}. */
    static JavaOutline of(String text) {
        JavaOutline outline = new JavaOutline(text);
        outline.file();
        return outline;
    }

    /** The package declared, or null for the default package. */
    String pkg() {
        return this.pkg;
    }

    /** The offset just past the package declaration, or 0 when there is none. */
    int packageEnd() {
        return this.packageEnd;
    }

    List<Import> imports() {
        return List.copyOf(this.imports);
    }

    /** The top-level types, in the order they are declared. */
    List<Type> types() {
        return List.copyOf(this.types);
    }

    /** The top-level type named {@code name}. */
    Optional<Type> type(String name) {
        return this.types.stream().filter(type -> type.name().equals(name)).findFirst();
    }

    private void file() {
        while (!atEnd()) {
            int first = this.at;
            if (take("package")) {
                this.pkg = render(until(SEMICOLON, false));
                this.packageEnd = pastSemicolon();
            }
            else if (take("import")) {
                String name = render(until(SEMICOLON, false));
                this.imports.add(new Import(name, pastSemicolon()));
            }
            else {
                Head head = head();
                String kind = kind();
                if (kind != null) {
                    this.types.add(type(first, head, kind));
                }
                else if (this.at == first) {
                    this.at++;
                }
            }
        }
    }

    /** The offset just past the semicolon the cursor is at, which it steps over. */
    private int pastSemicolon() {
        int end = Math.min(token().start() + 1, this.tokens.getLast().start());
        this.at++;
        return end;
    }

    private Head head() {
        List<String> annotations = new ArrayList<>();
        List<String> modifiers = new ArrayList<>();
        while (true) {
            if (is("@") && !lookahead(1).equals("interface")) {
                annotations.add(annotation());
            }
            else if (MODIFIERS.contains(peek())) {
                modifiers.add(advance());
            }
            else {
                return new Head(annotations, modifiers);
            }
        }
    }

    private String annotation() {
        int from = this.at;
        this.at += 2;
        while (take(".")) {
            this.at++;
        }
        if (is("(")) {
            group(false);
        }
        return render(this.tokens.subList(from, Math.min(this.at, this.tokens.size())));
    }

    /** The kind of type declared at the cursor, which it steps over, or null when no type is declared there. */
    private String kind() {
        if (KINDS.contains(peek())) {
            return advance();
        }
        if (is("@")) {
            this.at += 2;
            return "@interface";
        }
        return null;
    }

    private Type type(int first, Head head, String kind) {
        int line = this.lines.at(this.tokens.get(first).start());
        String name = advance();
        String parameters = is("<") ? render(group(true)) : "";
        boolean record = is("(");
        List<Parameter> components = record ? parameters() : List.of();
        String header = record ? "(" + String.join(", ", components.stream().map(Parameter::text).toList()) + ")" : "";
        List<String> words = new ArrayList<>(List.of(kind, name + parameters + header));
        while (!atEnd() && !is("{")) {
            String clause = advance();
            List<String> supertypes = new ArrayList<>(List.of(render(until(SUPERTYPE, true))));
            while (take(",")) {
                supertypes.add(render(until(SUPERTYPE, true)));
            }
            words.add(clause + " " + String.join(", ", supertypes));
        }
        this.at++;
        Body body = new Body();
        if (kind.equals("enum")) {
            constants(body.constants);
        }
        while (!atEnd() && !is("}")) {
            member(name, body);
        }
        int close = token().start();
        this.at++;
        return new Type(name, kind, line, close, words(head, words.toArray(String[]::new)),
                components.stream().map(Parameter::name).toList(), body.constants, body.fields, body.constructors,
                body.methods, body.nested);
    }

    private void constants(List<String> constants) {
        while (!atEnd() && !is(";") && !is("}")) {
            head();
            constants.add(advance());
            until(CONSTANT, false);
            take(",");
        }
        take(";");
    }

    private void member(String owner, Body body) {
        int first = this.at;
        Head head = head();
        String kind = kind();
        if (kind != null) {
            Type nested = type(first, head, kind);
            body.nested.add(new Member(nested.line(), nested.name(), List.of(), words(head, kind, nested.name())));
            return;
        }
        if (take(";")) {
            return;
        }
        if (is("{")) {
            group(false);
            return;
        }
        int line = this.lines.at(this.tokens.get(first).start());
        List<Token> declaration = until(MEMBER, true);
        if (declaration.isEmpty()) {
            this.at++;
            return;
        }
        String name = declaration.getLast().text();
        String type = render(declaration.subList(0, declaration.size() - 1));
        if (is("(")) {
            List<Parameter> parameters = parameters();
            String tail = render(until(TAIL, false));
            if (is("{")) {
                group(false);
            }
            else {
                this.at++;
            }
            String signature = name + "(" + String.join(", ", parameters.stream().map(Parameter::text).toList()) + ")";
            Member member = new Member(line, name, parameters.stream().map(Parameter::type).toList(),
                    words(head, type, signature, tail));
            (name.equals(owner) ? body.constructors : body.methods).add(member);
        }
        else if (is("{")) {
            group(false);
            body.constructors.add(new Member(line, name, List.of(), words(head, type, name)));
        }
        else {
            body.fields.add(new Member(line, name, List.of(), words(head, type, name)));
            while (!atEnd() && !take(";")) {
                if (take(",") && DECLARATOR.contains(lookahead(1))) {
                    String more = advance();
                    body.fields.add(new Member(line, more, List.of(), words(head, type, more)));
                }
                else {
                    until(FIELD, false);
                }
            }
        }
    }

    private List<Parameter> parameters() {
        this.at++;
        List<Parameter> parameters = new ArrayList<>();
        while (!atEnd() && !is(")")) {
            Head head = head();
            List<Token> declaration = until(PARAMETER, true);
            if (!declaration.isEmpty()) {
                String type = render(declaration.subList(0, declaration.size() - 1));
                String name = declaration.getLast().text();
                parameters.add(new Parameter(type, name, words(head, type, name)));
            }
            take(",");
        }
        this.at++;
        return parameters;
    }

    /** The tokens up to the first of {@code stops} outside brackets, angle brackets too when {@code angles}. */
    private List<Token> until(Set<String> stops, boolean angles) {
        List<Token> taken = new ArrayList<>();
        int depth = 0;
        while (!atEnd() && (depth > 0 || !stops.contains(peek()))) {
            depth += depth(peek(), angles);
            taken.add(this.tokens.get(this.at++));
        }
        return taken;
    }

    /** The bracket at the cursor and every token up to the one that closes it, both included. */
    private List<Token> group(boolean angles) {
        List<Token> taken = new ArrayList<>();
        int depth = 0;
        do {
            depth += depth(peek(), angles);
            taken.add(token());
            this.at++;
        }
        while (depth > 0 && !atEnd());
        return taken;
    }

    private static int depth(String token, boolean angles) {
        if (OPENING.contains(token) || angles && token.equals("<")) {
            return 1;
        }
        return CLOSING.contains(token) || angles && token.equals(">") ? -1 : 0;
    }

    private boolean atEnd() {
        return this.at >= this.tokens.size() - 1;
    }

    private Token token() {
        return this.tokens.get(Math.min(this.at, this.tokens.size() - 1));
    }

    private String peek() {
        return token().text();
    }

    private String lookahead(int ahead) {
        return this.tokens.get(Math.min(this.at + ahead, this.tokens.size() - 1)).text();
    }

    private boolean is(String text) {
        return peek().equals(text);
    }

    private boolean take(String text) {
        if (is(text)) {
            this.at++;
            return true;
        }
        return false;
    }

    private String advance() {
        String text = peek();
        this.at++;
        return text;
    }

    /** The head's annotations and modifiers, then {@code rest}, the blank parts left out, one space apart. */
    private static String words(Head head, String... rest) {
        List<String> words = new ArrayList<>(head.annotations());
        words.addAll(head.modifiers());
        words.addAll(List.of(rest));
        words.removeIf(String::isEmpty);
        return String.join(" ", words);
    }

    /** {@code tokens} written out as Java is usually written, one space where one belongs. */
    private static String render(List<Token> tokens) {
        StringBuilder text = new StringBuilder();
        String previous = "(";
        for (Token token : tokens) {
            String current = token.text();
            if (previous.equals(",") || word(current) && (word(previous) || SPACED.contains(previous))) {
                text.append(' ');
            }
            text.append(current);
            previous = current;
        }
        return text.toString().replaceAll("\\s+", " ").strip();
    }

    private static boolean word(String token) {
        return Character.isJavaIdentifierPart(token.charAt(0)) || token.charAt(0) == '"';
    }

    private static List<Token> tokens(String text) {
        List<Token> tokens = new ArrayList<>();
        int at = 0;
        while (at < text.length()) {
            char c = text.charAt(at);
            int end = at + 1;
            boolean kept = true;
            if (text.startsWith("//", at)) {
                end = after(text, "\n", at + 2);
                kept = false;
            }
            else if (text.startsWith("/*", at)) {
                end = after(text, "*/", at + 2);
                kept = false;
            }
            else if (text.startsWith("\"\"\"", at)) {
                end = literalEnd(text, "\"\"\"", at + 3);
            }
            else if (c == '"' || c == '\'') {
                end = literalEnd(text, String.valueOf(c), at + 1);
            }
            else if (text.startsWith("non-sealed", at)) {
                end = at + "non-sealed".length();
            }
            else if (Character.isJavaIdentifierPart(c)) {
                end = wordEnd(text, at);
            }
            else if (text.startsWith("...", at)) {
                end = at + 3;
            }
            else if (Character.isWhitespace(c)) {
                kept = false;
            }
            if (kept) {
                tokens.add(new Token(text.substring(at, end), at));
            }
            at = end;
        }
        tokens.add(new Token(END, text.length()));
        return tokens;
    }

    /** The offset just past the first {@code close} at or after {@code from}, or the end of the text. */
    private static int after(String text, String close, int from) {
        int found = text.indexOf(close, from);
        return found < 0 ? text.length() : found + close.length();
    }

    /** The offset just past the {@code close} that ends a literal whose content starts at {@code from}. */
    private static int literalEnd(String text, String close, int from) {
        int at = from;
        while (at < text.length() && !text.startsWith(close, at)) {
            at += text.charAt(at) == '\\' ? 2 : 1;
        }
        return Math.min(at + close.length(), text.length());
    }

    private static int wordEnd(String text, int from) {
        int at = from;
        while (at < text.length() && Character.isJavaIdentifierPart(text.charAt(at))) {
            at++;
        }
        return at;
    }
}
