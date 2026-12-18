package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.davidparry.factory.specmcp.catalog.ProjectFiles;
import com.davidparry.factory.specmcp.catalog.SpecException;

/**
 * Methods added to a production type that exists already, for tests written before the code: in a class or
 * a record each throws {@link UnsupportedOperationException}, as a stub's members do, and in an interface each
 * is a default method that throws, or a static one. The type is a top-level class, interface or record in the
 * unit's Java production root, in the file its name gives, read by {@link JavaOutline}. An enum or an
 * annotation type, a type that is not there or not top-level, a source whose closing brace the scanner cannot
 * find, and a method with the name and parameter types of one the type declares already, a record's
 * accessors included, are refused, and nothing is written then. Parameter types are compared without their
 * type arguments, spaces and package names, a varargs parameter as an array. Each import given that the file
 * lacks is added after its own.
 */
public final class MemberStubs {

    private static final Set<String> KINDS = Set.of("class", "interface", "record");

    private final ProjectFiles files;

    private final ProjectTree tree;

    /** The member stubs of the project at {@code root}, a real path. */
    public MemberStubs(Path root) {
        this.files = new ProjectFiles(root);
        this.tree = new ProjectTree(root, ProjectTree.Limits.DEFAULT);
    }

    /** Add {@code methods} to {@code type}, a fully qualified name in {@code unit}, with {@code imports}. */
    public Map<String, Object> add(Unit unit, String type, List<String> imports, List<Stubs.Method> methods) {
        String production = Stubs.production(unit);
        int cut = Stubs.cut(type);
        Stubs.imports(imports);
        if (methods.isEmpty()) {
            throw new SpecException("Name at least one method to add to " + type + ".");
        }
        Set<String> listed = new HashSet<>();
        methods.forEach(method -> Stubs.method(listed, method));
        String simple = type.substring(cut + 1);
        String path = production + "/" + type.replace('.', '/') + ".java";
        String text = this.tree.read(path).orElse("");
        JavaOutline outline = JavaOutline.of(text);
        JavaOutline.Type found = (type.substring(0, cut).equals(outline.pkg()) ? outline.type(simple)
                : Optional.<JavaOutline.Type>empty())
            .orElseThrow(() -> new SpecException(path + ": no top-level type " + type + " is declared there. "
                    + "stub_methods_add adds methods to a class, an interface or a record that exists; stub_write "
                    + "writes a new type."));
        if (!KINDS.contains(found.kind())) {
            throw new SpecException(type + " is an " + found.kind() + "; methods are added only to a class, an "
                    + "interface or a record.");
        }
        int close = found.close();
        if (close == text.length()) {
            throw new SpecException(path + ": the end of " + type + " could not be found, so no method was added. "
                    + "Make the source compile first.");
        }
        Set<String> declared = new HashSet<>();
        found.methods().forEach(member -> declared.add(erased(member.name(), member.parameters())));
        found.components().forEach(component -> declared.add(component + "()"));
        StringBuilder added = new StringBuilder();
        boolean iface = "interface".equals(found.kind());
        for (Stubs.Method method : methods) {
            String signature = erased(method.name(), method.parameters().stream().map(Stubs.Parameter::type).toList());
            if (!declared.add(signature)) {
                throw new SpecException(simple + "." + signature + " is declared already or listed twice; add only a "
                        + "method " + simple + " does not have, or give it other parameter types.");
            }
            String modifiers = iface ? (method.isStatic() ? "static " : "default ")
                    : (method.isStatic() ? "public static " : "public ");
            added.append("\n    ").append(modifiers).append(method.returns().strip()).append(' ').append(method.name())
                .append(Stubs.parameters(method.parameters())).append(Stubs.throwing(simple + "." + method.name()));
        }
        String body = text.substring(0, close).stripTrailing() + "\n" + added + text.substring(close);
        Set<String> present = outline.imports().stream().map(JavaOutline.Import::name).collect(Collectors.toSet());
        List<String> missing = imports.stream().distinct().filter(name -> !present.contains(name)).toList();
        if (!missing.isEmpty()) {
            boolean none = outline.imports().isEmpty();
            int at = none ? outline.packageEnd() : outline.imports().getLast().end();
            body = body.substring(0, at) + (none ? "\n" : "")
                    + missing.stream().map(name -> "\nimport " + name + ";").collect(Collectors.joining())
                    + body.substring(at);
        }
        this.files.write(path, body);
        Map<String, Object> reply = new LinkedHashMap<>();
        reply.put("unit", unit.id());
        reply.put("type", type);
        reply.put("path", path);
        reply.put("added", methods.stream().map(method -> method.name() + Stubs.parameters(method.parameters())).toList());
        reply.put("imports", missing);
        reply.put("nextStep", "Write the tests that call them, then call run_tests: each test that reaches one fails "
                + "with UnsupportedOperationException until the production code is written.");
        return reply;
    }

    /** {@code name} with {@code types} in their {@link #erasure} form, the form methods are compared in. */
    static String erased(String name, List<String> types) {
        return name + types.stream().map(MemberStubs::erasure).collect(Collectors.joining(",", "(", ")"));
    }

    /** {@code type} without its type arguments, spaces and package name, a varargs parameter as an array. */
    static String erasure(String type) {
        StringBuilder plain = new StringBuilder();
        int depth = 0;
        for (char c : type.toCharArray()) {
            if (c == '<') {
                depth++;
            }
            else if (c == '>') {
                depth--;
            }
            else if (depth == 0 && !Character.isWhitespace(c)) {
                plain.append(c);
            }
        }
        String text = plain.toString().replace("...", "[]");
        return text.substring(text.lastIndexOf('.') + 1);
    }
}
