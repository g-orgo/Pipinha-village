import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import top.yourzi.dialog.model.DialogEntry;
import top.yourzi.dialog.model.DialogOption;
import top.yourzi.dialog.model.DialogSequence;

/**
 * Runs showSuppliesTalk of npcInteraction.js (Rhino of the pack) on every daily talk of the NPCs who have a
 * supplies menu, and reads the result back with SVDialog's classes, like the client does.
 * Args: dialogs folder, npcInteraction.js. Used by run_supplies_talk.sh.
 */
public class SuppliesTalkHarness {
    static final Gson GSON_REAL = new GsonBuilder().create();
    static Path folder;

    /** Stands in for DialogManager, whose constructor needs the game client. */
    public static class Manager {
        public final Gson GSON = GSON_REAL;
        public Manager getInstance() { return this; }
        public DialogSequence getDialogSequence(String id) throws Exception {
            return GSON.fromJson(Files.readString(folder.resolve(id + ".json")), DialogSequence.class);
        }
        public DialogSequence createPlayerSpecificSequence(DialogSequence sequence, Object player, Object server) { return sequence; }
    }
    public static class Network {
        public String id, json;
        public void sendShowDialogToPlayer(Object player, String id, String json) { this.id = id; this.json = json; }
    }
    public static class Loader {
        public final Manager manager = new Manager();
        public final Network network = new Network();
        public Object loadClass(String name) { return name.endsWith("DialogManager") ? manager : network; }
    }

    static int failures = 0;
    static void check(boolean ok, String what) {
        if (!ok) { failures++; Bootstrap.realStdoutPrintln("FAIL " + what); }
    }
    static List<String> commands(DialogEntry entry) {
        List<String> out = new ArrayList<>();
        for (DialogOption option : entry.getOptions()) out.addAll(option.getCommand());
        return out;
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        folder = Path.of(args[0]);
        String source = Files.readString(Path.of(args[1]));
        source = source.substring(source.indexOf("// BEGIN SUPPLIES TALK"), source.indexOf("// END SUPPLIES TALK"));
        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        Loader loader = new Loader();
        ScriptableObject.putProperty(scope, "Java", cx.javaToJS(loader, scope), cx);
        cx.evaluateString(scope, source, "npcInteraction.js", 1, null);

        List<String> ids;
        try (Stream<Path> list = Files.list(folder)) {
            ids = list.map(p -> p.getFileName().toString().replace(".json", "")).sorted().toList();
        }
        int talks = 0;
        for (String menuId : ids) {
            if (!menuId.contains("_profession_shop_")) continue;
            String npc = menuId.substring(0, menuId.indexOf("_profession_shop_"));
            List<String> wanted = commands(loader.manager.getDialogSequence(menuId).getFirstEntry());
            check(wanted.size() >= 2 && wanted.get(0).equals("dialogshop shop " + npc), menuId + ": options " + wanted);
            int count = 0;
            for (String id : ids) {
                if (!id.matches(npc + "_(chatter_friendship|romance_|profession_(?!shop_)).*")) continue;
                loader.network.json = null;
                cx.evaluateString(scope, "showSuppliesTalk(null, null, '" + id + "', '" + menuId + "')", "<call>", 1, null);
                DialogSequence before = loader.manager.getDialogSequence(id);
                DialogSequence after = GSON_REAL.fromJson(loader.network.json, DialogSequence.class);
                List<DialogEntry> texts = Arrays.stream(before.getEntries()).filter(e -> e.getText() != null).toList();
                DialogEntry[] entries = after.getEntries();
                String what = id + " + " + menuId;
                check(id.equals(loader.network.id) && id.equals(after.getId()), what + ": id");
                check(entries.length == texts.size() + 1, what + ": number of entries");
                for (int i = 0; i < texts.size(); i++) {
                    check(texts.get(i).getText().equals(entries[i].getText()), what + ": text " + i);
                    check(GSON_REAL.toJson(texts.get(i).getPortraits()).equals(GSON_REAL.toJson(entries[i].getPortraits())), what + ": portrait " + i);
                }
                DialogEntry last = entries[texts.size() - 1];
                check(last.getCommand() == null, what + ": still opens a shop by itself");
                check(last.hasOptions() && commands(last).equals(wanted), what + ": options");
                for (DialogOption option : last.getOptions()) {
                    DialogEntry target = after.findEntryById(option.getTargetId());
                    check(target != null && target.getText() == null, what + ": an option leads back to a line");
                }
                count++;
            }
            check(count > 0, menuId + ": no talk found");
            talks += count;
            Bootstrap.realStdoutPrintln("  " + menuId + ": " + count + " talks, " + wanted);
        }
        check(talks > 0, "nothing tested");
        Bootstrap.realStdoutPrintln("failures=" + failures);
        System.exit(failures == 0 ? 0 : 1);
    }
}
