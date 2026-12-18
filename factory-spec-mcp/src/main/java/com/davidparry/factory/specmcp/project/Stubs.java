package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.davidparry.factory.specmcp.catalog.ProjectFiles;
import com.davidparry.factory.specmcp.catalog.SpecException;

/**
 * New production types the tests are written against before the code exists: a Java class whose every
 * constructor and method throws {@link UnsupportedOperationException}, or an interface. Every name and type
 * in the signature is checked against Java's grammar before anything is written, so the file holds nothing
 * but the declarations asked for, and a type that already exists is never touched.
 */
public final class Stubs {

    /** A class stub. */
    public static final String CLASS = "class";

    /** An interface stub. */
    public static final String INTERFACE = "interface";

    private static final Pattern NAME = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");

    private static final Set<String> KEYWORDS = Set.of("abstract", "assert", "boolean", "break", "byte", "case",
            "catch", "char", "class", "const", "continue", "default", "do", "double", "else", "enum", "extends", "false",
            "final", "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int", "interface",
            "long", "native", "new", "null", "package", "private", "protected", "public", "return", "short", "static",
            "strictfp", "super", "switch", "synchronized", "this", "throw", "throws", "transient", "true", "try", "void",
            "volatile", "while", "_");

    private static final Set<String> PRIMITIVES = Set.of("boolean", "byte", "char", "short", "int", "long", "float",
            "double");

    /** One parameter: its type as written and its name. */
    public record Parameter(String type, String name) {
    }

    /** One method: its name, its return type as written, its parameters, and whether it is static. */
    public record Method(String name, String returns, List<Parameter> parameters, boolean isStatic) {
    }

    private final ProjectFiles files;

    /** The stubs of the project at {@code root}, a real path. */
    public Stubs(Path root) {
        this.files = new ProjectFiles(root);
    }

    /**
     * Write the {@code kind} stub {@code type}, a fully qualified name, into {@code unit}'s Java production
     * root, with {@code imports}, one constructor per parameter list in {@code constructors}, and {@code methods}.
     */
    public Map<String, Object> write(Unit unit, String type, String kind, List<String> imports,
            List<List<Parameter>> constructors, List<Method> methods) {
        String production = production(unit);
        int cut = cut(type);
        if (!CLASS.equals(kind) && !INTERFACE.equals(kind)) {
            throw new SpecException("kind \"" + kind + "\" is neither class nor interface.");
        }
        if (INTERFACE.equals(kind) && !constructors.isEmpty()) {
            throw new SpecException("An interface has no constructors; leave constructors out of " + type + ".");
        }
        imports(imports);
        String simple = type.substring(cut + 1);
        Set<String> signatures = new HashSet<>();
        constructors.forEach(parameters -> signature(signatures, simple, parameters));
        methods.forEach(method -> method(signatures, method));
        String path = production + "/" + type.replace('.', '/') + ".java";
        if (this.files.exists(path) || unit.code().productionTypes().contains(type)) {
            throw new SpecException(path + ": " + type + " already exists, and a stub is only ever a new type. Write the "
                    + "test against the type that is there.");
        }
        this.files.write(path, render(type.substring(0, cut), simple, kind, imports, constructors, methods));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("type", type);
        body.put("kind", kind);
        body.put("path", path);
        body.put("members", constructors.size() + methods.size());
        body.put("nextStep", "Write the tests that call it with test_source_write, then call run_tests: each test that "
                + "reaches it fails with UnsupportedOperationException until the production code is written.");
        return body;
    }

    /** The Java production root of {@code unit}, refused when it is not a unit the factory writes stubs in. */
    static String production(Unit unit) {
        if (!unit.testable()) {
            throw new SpecException("Unit " + unit.id() + " is not one the factory writes stubs for.");
        }
        return unit.paths().production().stream().filter(path -> path.endsWith("java")).findFirst()
            .orElseThrow(() -> new SpecException("Stubs are written in Java, and unit " + unit.id()
                    + " keeps its production code in " + unit.paths().production() + "."));
    }

    /** Where the simple name in {@code type} starts, after its last dot; refused when it is not fully qualified. */
    static int cut(String type) {
        int cut = type.lastIndexOf('.');
        if (cut < 0 || !qualified(type)) {
            throw new SpecException("type \"" + type + "\" is not a fully qualified Java type name such as "
                    + "com.shop.cart.PriceCalculator.");
        }
        return cut;
    }

    /** Refuses an import that is not a qualified name, or a package's name followed by {@code .*}. */
    static void imports(List<String> imports) {
        imports.stream().filter(name -> !qualified(name.endsWith(".*") ? name.substring(0, name.length() - 2) : name)
                || !name.contains(".")).findFirst().ifPresent(name -> {
                    throw new SpecException("import \"" + name + "\" is not a qualified name.");
                });
    }

    /** Checks {@code method} against Java's grammar and adds its signature to {@code signatures}, where it may not be yet. */
    static void method(Set<String> signatures, Method method) {
        if (!identifier(method.name())) {
            throw new SpecException("method name \"" + method.name() + "\" is not a Java identifier.");
        }
        if (!"void".equals(method.returns()) && !TypeText.valid(method.returns())) {
            throw new SpecException(method.name() + ": the return type \"" + method.returns() + "\" is not a Java "
                    + "type.");
        }
        signature(signatures, method.name(), method.parameters());
    }

    private static void signature(Set<String> signatures, String name, List<Parameter> parameters) {
        Set<String> names = new HashSet<>();
        for (Parameter parameter : parameters) {
            if (!identifier(parameter.name()) || !names.add(parameter.name())) {
                throw new SpecException(name + ": the parameter name \"" + parameter.name()
                        + "\" is not a Java identifier, or is used twice.");
            }
            if (!TypeText.valid(parameter.type())) {
                throw new SpecException(name + ": the parameter type \"" + parameter.type() + "\" is not a Java type.");
            }
        }
        String signature = name + parameters.stream().map(parameter -> parameter.type().replace(" ", ""))
            .collect(Collectors.joining(",", "(", ")"));
        if (!signatures.add(signature)) {
            throw new SpecException(signature + " is listed twice.");
        }
    }

    private static String render(String pkg, String simple, String kind, List<String> imports,
            List<List<Parameter>> constructors, List<Method> methods) {
        boolean type = CLASS.equals(kind);
        StringBuilder java = new StringBuilder("package ").append(pkg).append(";\n\n");
        imports.stream().distinct().forEach(name -> java.append("import ").append(name).append(";\n"));
        java.append(imports.isEmpty() ? "" : "\n");
        java.append("/** Not implemented yet: the tests are written against it before the production code. */\n");
        java.append("public ").append(kind).append(' ').append(simple).append(" {\n");
        for (List<Parameter> parameters : constructors) {
            java.append("\n    public ").append(simple).append(parameters(parameters)).append(throwing(simple));
        }
        for (Method method : methods) {
            java.append("\n    ").append(type ? "public " : "").append(method.isStatic() ? "static " : "")
                .append(method.returns().strip()).append(' ').append(method.name())
                .append(parameters(method.parameters()))
                .append(type || method.isStatic() ? throwing(simple + "." + method.name()) : ";\n");
        }
        return java.append("}\n").toString();
    }

    static String parameters(List<Parameter> parameters) {
        return parameters.stream().map(parameter -> parameter.type().strip() + " " + parameter.name())
            .collect(Collectors.joining(", ", "(", ")"));
    }

    /** The body of a member that throws until the production code is written, {@code member} naming it. */
    static String throwing(String member) {
        return " {\n        throw new UnsupportedOperationException(\"not implemented: " + member + "\");\n    }\n";
    }

    private static boolean qualified(String name) {
        return List.of(name.split("\\.", -1)).stream().allMatch(Stubs::identifier);
    }

    private static boolean identifier(String name) {
        return NAME.matcher(name).matches() && !KEYWORDS.contains(name);
    }

    /** A type as written in a declaration: a name, type arguments, wildcards and array brackets, nothing else. */
    static final class TypeText {

        private final String text;

        private int at;

        private TypeText(String text) {
            this.text = text;
        }

        static boolean valid(String text) {
            TypeText parser = new TypeText(text);
            return parser.type() && parser.skip() == text.length();
        }

        private boolean type() {
            if (!name()) {
                return false;
            }
            while (take('.')) {
                if (!name()) {
                    return false;
                }
            }
            if (take('<')) {
                do {
                    if (!argument()) {
                        return false;
                    }
                }
                while (take(','));
                if (!take('>')) {
                    return false;
                }
            }
            while (take('[')) {
                if (!take(']')) {
                    return false;
                }
            }
            return true;
        }

        private boolean argument() {
            if (take('?')) {
                return !word("extends") && !word("super") || type();
            }
            return type();
        }

        private boolean name() {
            int start = skip();
            while (this.at < this.text.length() && (Character.isLetterOrDigit(this.text.charAt(this.at))
                    || this.text.charAt(this.at) == '_' || this.text.charAt(this.at) == '$')) {
                this.at++;
            }
            String name = this.text.substring(start, this.at);
            return identifier(name) || PRIMITIVES.contains(name);
        }

        private boolean word(String keyword) {
            int start = skip();
            if (this.text.startsWith(keyword + " ", start)) {
                this.at = start + keyword.length();
                return true;
            }
            return false;
        }

        private boolean take(char c) {
            if (skip() < this.text.length() && this.text.charAt(this.at) == c) {
                this.at++;
                return true;
            }
            return false;
        }

        private int skip() {
            while (this.at < this.text.length() && this.text.charAt(this.at) == ' ') {
                this.at++;
            }
            return this.at;
        }
    }
}
