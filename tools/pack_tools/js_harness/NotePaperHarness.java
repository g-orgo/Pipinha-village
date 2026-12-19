import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;
import java.awt.image.BufferedImage;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.SharedConstants;
import net.minecraft.client.StringSplitter;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.FormattedCharSequence;

/**
 * Checks the written note papers outside the game: runs the real scripts in the Rhino of the
 * pack, parses the item strings with the real Minecraft parser, and reads each paper the way
 * SignedPaperGui of Candlelight does (custom_data.text, component JSON, Font.split at 114 px,
 * 14 lines), in every language given. Used by run_note_papers.sh.
 * Args: work dir, then the languages.
 */
public class NotePaperHarness {
    static final int PAGE_WIDTH = 114;
    static final int PAGE_LINES = 14;
    static final Map<Integer, Integer> ADVANCE = new HashMap<>();
    static int failures = 0;

    static void check(String name, boolean ok) {
        if (!ok) failures++;
        System.out.println((ok ? "OK   " : "FAIL ") + name);
    }

    static JsonObject json(String resource) throws Exception {
        try (Reader r = new InputStreamReader(NotePaperHarness.class.getResourceAsStream(resource), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    /** Widths of the bitmap font, read from the same files the game reads. */
    static void loadFont() throws Exception {
        for (var element : json("/assets/minecraft/font/include/default.json").getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            if (!provider.get("type").getAsString().equals("bitmap")) continue;
            String file = provider.get("file").getAsString().replace("minecraft:", "/assets/minecraft/textures/");
            BufferedImage image = ImageIO.read(NotePaperHarness.class.getResourceAsStream(file));
            int height = provider.has("height") ? provider.get("height").getAsInt() : 8;
            var rows = provider.getAsJsonArray("chars");
            int cellH = image.getHeight() / rows.size();
            for (int row = 0; row < rows.size(); row++) {
                int[] points = rows.get(row).getAsString().codePoints().toArray();
                int cellW = image.getWidth() / points.length;
                for (int col = 0; col < points.length; col++) {
                    if (points[col] == 0) continue;
                    int used = 0;
                    for (int x = cellW - 1; x >= 0 && used == 0; x--)
                        for (int y = 0; y < cellH; y++)
                            if ((image.getRGB(col * cellW + x, row * cellH + y) >>> 24) != 0) { used = x + 1; break; }
                    ADVANCE.putIfAbsent(points[col], (int) (0.5 + used * (float) height / cellH) + 1);
                }
            }
        }
        ADVANCE.put((int) ' ', 4);
    }

    /** Anything outside the bitmap font comes from Unifont: 9 px for CJK. */
    static float width(int codePoint, Style style) {
        return ADVANCE.getOrDefault(codePoint, 9) + (style.isBold() ? 1 : 0);
    }

    static void useLanguage(String work, String lang) throws Exception {
        Map<String, String> texts = new HashMap<>();
        for (String code : new String[] {"en_us", lang}) {
            for (String part : new String[] {"mc", "society", "pipinha"}) {
                Path file = Path.of(work, "lang", part + "_" + code + ".json");
                if (!Files.exists(file)) continue;
                JsonParser.parseString(Files.readString(file)).getAsJsonObject().entrySet()
                    .forEach(e -> texts.put(e.getKey(), e.getValue().getAsString()));
            }
        }
        Language.inject(new Language() {
            public String getOrDefault(String key, String fallback) { return texts.getOrDefault(key, fallback); }
            public boolean has(String key) { return texts.containsKey(key); }
            public boolean isDefaultRightToLeft() { return false; }
            public FormattedCharSequence getVisualOrder(FormattedText text) { return FormattedCharSequence.EMPTY; }
            public Map<String, String> getLanguageData() { return texts; }
        });
    }

    static void read(String lang, String name, DataComponentMap map) {
        String where = lang + " " + name;
        CompoundTag tag = map.get(DataComponents.CUSTOM_DATA).copyTag();
        check(where + ": custom_data.text is a list of one page", tag.getList("text", 8).size() == 1);
        Component page = Component.Serializer.fromJson(tag.getList("text", 8).getString(0), RegistryAccess.EMPTY);
        StringSplitter splitter = new StringSplitter(NotePaperHarness::width);
        List<String> lines = new ArrayList<>();
        for (FormattedText line : splitter.splitLines(page, PAGE_WIDTH, Style.EMPTY)) lines.add(line.getString());
        String title = map.get(DataComponents.CUSTOM_NAME).getString();
        String author = map.has(DataComponents.LORE) && !map.get(DataComponents.LORE).lines().isEmpty()
            ? map.get(DataComponents.LORE).lines().get(0).getString() : "(no author)";
        System.out.println("--- " + where + " | " + title + " | " + author);
        lines.forEach(l -> System.out.println("    |" + l));
        String all = title + author + page.getString();
        check(where + ": translated, no raw key", !all.matches("(?s).*(society|pipinha)\\.[a-z_]+\\..*") && !all.contains("%s"));
        check(where + ": fits, " + lines.size() + "/" + PAGE_LINES + " lines", lines.size() <= PAGE_LINES);
    }

    public static void main(String[] args) throws Exception {
        String work = args[0];
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        loadFont();

        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        for (String file : new String[] {"stubs.js", "utils.js", "fee.js", "bin.js", "debt.js", "questbook.js", "skull.js", "startkit.js", "tests.js"}) {
            try (Reader r = new FileReader(work + "/" + file, StandardCharsets.UTF_8)) {
                cx.evaluateReader(scope, r, file, 1, null);
            }
        }
        System.out.println(cx.toString(cx.evaluateString(scope, "OUT.join('\\n')", "<out>", 1, null)));
        failures += Integer.parseInt(cx.toString(cx.evaluateString(scope, "'' + RESULT", "<result>", 1, null)));
        int count = Integer.parseInt(cx.toString(cx.evaluateString(scope, "'' + PAPERS.length", "<n>", 1, null)));

        HolderLookup.Provider registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for (int l = 1; l < args.length; l++) {
            useLanguage(work, args[l]);
            for (int i = 0; i < count; i++) {
                String name = cx.toString(cx.evaluateString(scope, "PAPERS[" + i + "].name", "<p>", 1, null));
                String item = cx.toString(cx.evaluateString(scope, "PAPERS[" + i + "].item", "<p>", 1, null));
                // Candlelight is not loaded here: same components on a vanilla item.
                String vanilla = item.replace("candlelight:note_paper_written", "minecraft:paper");
                var parsed = new ItemParser(registries).parse(new StringReader(vanilla));
                DataComponentMap.Builder map = DataComponentMap.builder();
                parsed.components().entrySet().forEach(e -> set(map, e));
                read(args[l], name, map.build());
            }
        }
        System.out.println("papers=" + count + " failures=" + failures);
        System.exit(failures == 0 ? 0 : 1);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void set(DataComponentMap.Builder map, Map.Entry entry) {
        map.set((net.minecraft.core.component.DataComponentType) entry.getKey(), ((Optional) entry.getValue()).orElse(null));
    }
}
