import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.io.FileReader;
import java.io.Reader;

/**
 * Runs scripts outside the game in the Rhino 2101 of the 1.21.1 pack. Evaluates every file
 * given as argument in order (stubs, scripts, tests), then prints OUT and the failure count
 */
public class townLinesHarness {
    public static void main(String[] args) throws Exception {
        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        for (String path : args) {
            try (Reader r = new FileReader(path)) {
                cx.evaluateReader(scope, r, path, 1, null);
            }
        }
        System.out.println(cx.toString(cx.evaluateString(scope, "OUT.join('\\n')", "<out>", 1, null)));
        System.out.println("failures=" + cx.toString(cx.evaluateString(scope, "RESULT", "<result>", 1, null)));
    }
}
