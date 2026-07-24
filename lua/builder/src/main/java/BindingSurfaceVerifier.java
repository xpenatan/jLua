import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BindingSurfaceVerifier {

    private static final String BEGIN_MARKER = "// #### BEGIN LOW LEVEL LUA METHODS";
    private static final String END_MARKER = "// #### END LOW LEVEL LUA METHODS";
    private static final Pattern IDL_METHOD = Pattern.compile(
            "\\b(x_luaL?_[A-Za-z0-9_]+)\\s*\\(([^)]*)\\)\\s*;"
    );
    private static final Pattern CPP_METHOD = Pattern.compile(
            "\\b(x_luaL?_[A-Za-z0-9_]+)\\s*\\(([^)]*)\\)\\s*\\{"
    );

    private BindingSurfaceVerifier() {
    }

    public static void main(String[] args) throws Exception {
        verify(
                new File("src/main/cpp/lua55.idl"),
                new File("src/main/cpp/custom/LuaCustom.h")
        );
    }

    public static void verify(File idlFile, File wrapperFile) throws IOException {
        String idlSection = lowLevelSection(read(idlFile), idlFile);
        String wrapperSection = lowLevelSection(read(wrapperFile), wrapperFile);

        Map<String, Integer> idlMethods = methods(idlSection, IDL_METHOD, idlFile);
        Map<String, Integer> wrapperMethods = methods(wrapperSection, CPP_METHOD, wrapperFile);

        StringBuilder errors = new StringBuilder();
        for(Map.Entry<String, Integer> method : idlMethods.entrySet()) {
            Integer wrapperArity = wrapperMethods.get(method.getKey());
            if(wrapperArity == null) {
                errors.append("\nMissing C++ wrapper method: ").append(method.getKey());
            }
            else if(!wrapperArity.equals(method.getValue())) {
                errors.append("\nArity mismatch for ")
                        .append(method.getKey())
                        .append(": IDL=")
                        .append(method.getValue())
                        .append(", C++=")
                        .append(wrapperArity);
            }
        }
        for(String method : wrapperMethods.keySet()) {
            if(!idlMethods.containsKey(method)) {
                errors.append("\nC++ wrapper method is not declared in IDL: ").append(method);
            }
        }

        if(errors.length() > 0) {
            throw new IllegalStateException(
                    "Lua binding surface does not match lua55.idl:" + errors
            );
        }

        System.out.println("Verified " + idlMethods.size() + " Lua methods against lua55.idl");
    }

    private static String read(File file) throws IOException {
        return Files.readString(file.toPath(), StandardCharsets.UTF_8);
    }

    private static String lowLevelSection(String source, File file) {
        int begin = source.indexOf(BEGIN_MARKER);
        int end = source.indexOf(END_MARKER);
        if(begin < 0 || end <= begin) {
            throw new IllegalStateException("Missing Lua method markers in " + file);
        }
        return source.substring(begin + BEGIN_MARKER.length(), end)
                .replaceAll("(?m)//.*$", "");
    }

    private static Map<String, Integer> methods(
            String source,
            Pattern methodPattern,
            File file
    ) {
        Map<String, Integer> methods = new LinkedHashMap<>();
        Matcher matcher = methodPattern.matcher(source);
        while(matcher.find()) {
            String name = matcher.group(1);
            String arguments = matcher.group(2).trim();
            int arity = arguments.isEmpty() ? 0 : arguments.split(",").length;
            if(methods.put(name, arity) != null) {
                throw new IllegalStateException("Duplicate Lua method " + name + " in " + file);
            }
        }
        if(methods.isEmpty()) {
            throw new IllegalStateException("No Lua methods found in " + file);
        }
        return methods;
    }
}
