import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public class Reflect {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        List<String> names;
        try (Stream<Path> files = Files.walk(root)) {
            names = files.map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .filter(n -> n.endsWith(".class") && n.contains("/"))
                    .map(n -> n.substring(0, n.length() - 6).replace('/', '.')).sorted().toList();
        }
        for (String name : names) {
            Class<?> c = Class.forName(name, false, Reflect.class.getClassLoader());
            if (c.isSynthetic() || c.isAnonymousClass() || c.isLocalClass()) continue;
            String kind = c.isInterface() ? "interface" : c.isEnum() ? "enum" : c.isRecord() ? "record" : "class";
            print("C", id(c), c.getPackageName(), kind, c.getEnclosingClass() == null ? "" : id(c.getEnclosingClass()),
                    c.getSuperclass() == null ? "" : id(c.getSuperclass()),
                    Arrays.stream(c.getInterfaces()).map(Reflect::id).collect(Collectors.joining(",")));
            for (Field f : c.getDeclaredFields()) {
                if (f.isSynthetic()) continue;
                if (f.isEnumConstant()) print("F", id(c), "", f.getName(), "");
                else print("F", id(c), visibility(f.getModifiers()), f.getName(), type(f.getGenericType()));
            }
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                if (k.isSynthetic() || c.isEnum()) continue;
                print("M", id(c), visibility(k.getModifiers()) + c.getSimpleName() + "(" + parameters(k) + ")");
            }
            for (Method m : c.getDeclaredMethods()) {
                if (m.isSynthetic() || m.isBridge()) continue;
                if (c.isEnum() && (m.getName().equals("values") || m.getName().equals("valueOf"))) continue;
                if (c.isRecord() && List.of("equals", "hashCode", "toString").contains(m.getName())) continue;
                print("M", id(c), visibility(m.getModifiers()) + m.getName() + "(" + parameters(m) + "): "
                        + type(m.getGenericReturnType()) + (Modifier.isStatic(m.getModifiers()) ? " {static}" : ""));
            }
        }
    }

    static void print(String... parts) { System.out.println(String.join("\t", parts)); }
    static String id(Class<?> c) { return c.getName().substring(c.getPackageName().length() + 1).replace('$', '.'); }
    static String visibility(int m) { return Modifier.isPublic(m) ? "+" : Modifier.isPrivate(m) ? "-" : "~"; }
    static String type(Type t) {
        return t.getTypeName().replaceAll("\\b[a-z]+\\.", "").replace('$', '.');
    }
    static String parameters(Executable e) {
        return Arrays.stream(e.getParameters()).map(p -> p.getName() + ": " + type(p.getParameterizedType()))
                .collect(Collectors.joining(", "));
    }
}
