import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.io.FileReader;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import top.yourzi.dialog.model.DialogEntry;
import top.yourzi.dialog.model.DialogOption;
import top.yourzi.dialog.model.DialogSequence;

/**
 * Reads every dialog of the pack with the classes of SVDialog, the way the client does, and runs each
 * shop command they hold in the real dialogShopCommand.js (Rhino of the pack, real Brigadier) until the
 * fake server has the shop open. Args: dialogs folder, dialogShopCommand.js. Used by run_dialog_shop.sh.
 */
public class DialogShopHarness {
    public static class Player {
        public final String username = "Tester";
        public final Object inventoryMenu = new Object();
        public Object containerMenu = inventoryMenu;
        public final Server server;
        Player(Server server) { this.server = server; }
    }
    public static class PlayerList {
        private final Server server;
        PlayerList(Server server) { this.server = server; }
        public Player getPlayerByName(String name) { return name.equals(server.player.username) ? server.player : null; }
    }
    public static class Server {
        public final Player player = new Player(this);
        public final List<String> ran = new ArrayList<>();
        public final List<Runnable> queue = new ArrayList<>();
        /** How many openings the dialog fade still closes. */
        public int closes = 0;
        public PlayerList getPlayerList() { return new PlayerList(this); }
        public void scheduleInTicks(int ticks, Runnable task) { queue.add(task); }
        public void runCommandSilent(String command) {
            ran.add(command);
            if (closes-- <= 0) player.containerMenu = new Object();
        }
        void drain() { while (!queue.isEmpty()) queue.remove(0).run(); }
    }
    public static class Source {
        public final Player player;
        Source(Player player) { this.player = player; }
        public boolean hasPermission(int level) { return level <= 2; }
    }
    public static class Commands {
        public LiteralArgumentBuilder<Source> literal(String name) { return LiteralArgumentBuilder.literal(name); }
        public com.mojang.brigadier.builder.RequiredArgumentBuilder<Source, String> argument(String name, StringArgumentType type) {
            return com.mojang.brigadier.builder.RequiredArgumentBuilder.argument(name, type);
        }
    }
    public static class StringArg {
        public StringArgumentType create(Object event) { return StringArgumentType.string(); }
        public String getResult(CommandContext<?> c, String name) { return StringArgumentType.getString(c, name); }
    }
    public static class Arguments { public final StringArg STRING = new StringArg(); }
    public static class Event {
        public final Commands commands = new Commands();
        public final Arguments arguments = new Arguments();
        final CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();
        public void register(LiteralArgumentBuilder<Source> node) { dispatcher.register(node); }
    }

    static int failures = 0;
    static void check(boolean ok, String what) {
        if (!ok) { failures++; say("FAIL " + what); }
    }
    static void say(String text) { Bootstrap.realStdoutPrintln(text); }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        TreeMap<String, Integer> found = new TreeMap<>();
        TreeMap<String, Integer> options = new TreeMap<>();
        int dialogs = 0;
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of(args[0]))) { files = walk.filter(p -> p.toString().endsWith(".json")).sorted().toList(); }
        for (Path file : files) {
            // Same Gson setup as DialogManager.GSON.
            DialogSequence dialog = new com.google.gson.GsonBuilder().create().fromJson(Files.readString(file), DialogSequence.class);
            dialogs++;
            for (DialogEntry entry : dialog.getEntries()) {
                if (entry.getCommand() != null) for (String c : entry.getCommand()) found.merge(c, 1, Integer::sum);
                if (!entry.hasOptions()) continue;
                for (DialogOption option : entry.getOptions()) {
                    boolean has = option.getCommand() != null && !option.getCommand().isEmpty();
                    check(has, dialog.getId() + ": option without command, the click only closes the dialog");
                    if (has) for (String c : option.getCommand()) options.merge(c, 1, Integer::sum);
                }
            }
        }
        say(dialogs + " dialogs read by SVDialog");
        check(!found.isEmpty() && !options.isEmpty(), "SVDialog sees no command in entries or options");
        found.forEach((c, n) -> say("  end of talk  x" + n + "  " + c));
        options.forEach((c, n) -> say("  option       x" + n + "  " + c));

        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        Event event = new Event();
        ScriptableObject.putProperty(scope, "EVENT", cx.javaToJS(event, scope), cx);
        cx.evaluateString(scope, "var console = { info: function () {}, error: function () {} };"
            + "var ServerEvents = { commandRegistry: function (fn) { fn(EVENT); } };", "<stubs>", 1, null);
        try (Reader r = new FileReader(args[1])) { cx.evaluateReader(scope, r, args[1], 1, null); }
        for (String command : options.keySet()) {
            String[] words = command.split(" ");
            String wanted = (words[1].equals("selector") ? "openselector" : "openshop") + " Tester " + words[2];
            for (int closes = 0; closes < 2; closes++) {
                Server server = new Server();
                server.closes = closes;
                int result = event.dispatcher.execute(command, new Source(server.player));
                server.drain();
                check(result == 1, command + ": result " + result);
                check(server.ran.size() == closes + 1 && server.ran.stream().allMatch(wanted::equals), command + ": ran " + server.ran);
                check(server.player.containerMenu != server.player.inventoryMenu, command + ": shop is not open at the end");
            }
        }
        say("failures=" + failures);
        System.exit(failures == 0 ? 0 : 1);
    }
}
