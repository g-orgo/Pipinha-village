import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;

import java.nio.file.Files;
import java.nio.file.Paths;

// Evaluates the stubs, the real profession scripts and the tests in one Rhino scope,
// then prints the OUT log and the failure count. Used by run_profession_titles.sh.
public class titlesRunner {
    public static void main(String[] args) throws Exception {
        Context cx = new ContextFactory().enter();
        {
            Scriptable scope = cx.initStandardObjects();
            for (String path : args) {
                cx.evaluateString(scope, Files.readString(Paths.get(path)), path, 1, null);
            }
            System.out.println(cx.toString(cx.evaluateString(scope, "OUT.join('\\n')", "<out>", 1, null)));
            System.out.println("failures=" + cx.toString(cx.evaluateString(scope, "RESULT", "<result>", 1, null)));
        }
    }
}
