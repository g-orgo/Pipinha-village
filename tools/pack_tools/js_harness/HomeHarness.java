import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.NativeJavaClass;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.io.FileReader;
import java.io.Reader;
import java.lang.reflect.Method;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/**
 * Runs homeCommand.js, treeLeftovers.js and ultimineNoPlants.js in the Rhino of the pack with the
 * real Minecraft, JOML and Sable classes (constructors, poses, block registry). REAL.load(name)
 * gives a real class to the stubs. Args: the files to evaluate, in order. Used by run_home.sh.
 */
public class HomeHarness {
    public static class Loader {
        private final Context cx;
        private final Scriptable scope;
        Loader(Context cx, Scriptable scope) { this.cx = cx; this.scope = scope; }
        public Object load(String name) throws Exception { return new NativeJavaClass(cx, scope, Class.forName(name)); }
        /** True when the real class (or a parent) has a public method with this name and parameters. */
        public boolean has(String type, String method, String params) throws Exception {
            for (Method m : Class.forName(type, false, HomeHarness.class.getClassLoader()).getMethods()) {
                StringBuilder sb = new StringBuilder();
                for (Class<?> p : m.getParameterTypes()) sb.append(sb.length() > 0 ? "," : "").append(p.getName());
                if (m.getName().equals(method) && sb.toString().equals(params)) return true;
            }
            return false;
        }
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        ScriptableObject.putProperty(scope, "REAL", cx.javaToJS(new Loader(cx, scope), scope), cx);
        for (String path : args) {
            try (Reader r = new FileReader(path)) { cx.evaluateReader(scope, r, path, 1, null); }
        }
        // Bootstrap takes over System.out.
        Bootstrap.realStdoutPrintln(cx.toString(cx.evaluateString(scope, "OUT.join('\\n')", "<out>", 1, null)));
        Bootstrap.realStdoutPrintln("failures=" + cx.toString(cx.evaluateString(scope, "RESULT", "<result>", 1, null)));
    }
}
