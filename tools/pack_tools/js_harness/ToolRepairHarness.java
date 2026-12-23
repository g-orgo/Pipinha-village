import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.NativeJavaClass;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Runs toolRepairMaterial.js in the Rhino of the pack with real items and the real vanilla recipes.
 * Args: client extra jar (vanilla data), then the files to evaluate. Used by run_tool_repair.sh.
 */
public class ToolRepairHarness {
    public static class Manager {
        public List<RecipeHolder<?>> recipes = new ArrayList<>();
        public List<RecipeHolder<?>> getRecipes() { return recipes; }
    }

    public static class Level {
        public Manager manager = new Manager();
        public Manager getRecipeManager() { return manager; }
        public boolean isClientSide() { return false; }
        public RegistryAccess registryAccess() { return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY); }
    }

    /** Same members as AnvilUpdateEvent. */
    public static class Anvil {
        ItemStack left, right, output = ItemStack.EMPTY;
        String name;
        public Object player;
        public long cost;
        public int material;
        public Anvil(ItemStack l, ItemStack r, String n) { left = l; right = r; name = n; }
        public ItemStack getLeft() { return left; }
        public ItemStack getRight() { return right; }
        public String getName() { return name; }
        public ItemStack getOutput() { return output; }
        public void setOutput(ItemStack s) { output = s; }
        public void setCost(long c) { cost = c; }
        public void setMaterialCost(int c) { material = c; }
        public Object getPlayer() { return player; }
    }

    public static class Tools {
        public Level level = new Level();
        Context cx;
        Scriptable scope;
        public Object load(String n) throws Exception { return new NativeJavaClass(cx, scope, Class.forName(n)); }
        public ItemStack stack(String id, int count, int damage) {
            ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), count);
            if (damage > 0) s.setDamageValue(damage);
            return s;
        }
        public Anvil anvil(ItemStack l, ItemStack r, String n) { return new Anvil(l, r, n); }
        public void recipe(String id, String json) {
            RegistryOps<com.google.gson.JsonElement> ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            Recipe<?> r = Recipe.CODEC.parse(ops, JsonParser.parseString(json)).getOrThrow();
            level.manager.recipes.add(new RecipeHolder<>(ResourceLocation.parse(id), r));
        }
    }

    static void tag(Map<TagKey<Item>, List<Holder<Item>>> tags, String name, String... ids) {
        List<Holder<Item>> l = new ArrayList<>();
        for (String id : ids) l.add(BuiltInRegistries.ITEM.getHolder(ResourceLocation.parse(id)).orElseThrow());
        tags.put(TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse(name)), l);
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<TagKey<Item>, List<Holder<Item>>> tags = new HashMap<>();
        tag(tags, "c:rods/wooden", "minecraft:stick");
        tag(tags, "c:strings", "minecraft:string");
        tag(tags, "c:feathers", "minecraft:feather");
        tag(tags, "c:ingots", "minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:copper_ingot", "minecraft:netherite_ingot");
        tag(tags, "c:gems", "minecraft:diamond");
        tag(tags, "minecraft:planks", "minecraft:oak_planks", "minecraft:birch_planks");
        tag(tags, "minecraft:trim_materials", "minecraft:redstone", "minecraft:iron_ingot");
        tag(tags, "minecraft:trimmable_armor", "minecraft:iron_chestplate");
        BuiltInRegistries.ITEM.bindTags(tags);
        Tools tools = new Tools();
        int skipped = 0;
        try (ZipFile z = new ZipFile(args[0])) {
            for (var e : java.util.Collections.list(z.entries())) {
                if (!e.getName().startsWith("data/minecraft/recipe/") || !e.getName().endsWith(".json")) continue;
                try (Reader r = new InputStreamReader(z.getInputStream(e))) {
                    tools.recipe("minecraft:" + e.getName().substring(22, e.getName().length() - 5), JsonParser.parseReader(r).toString());
                } catch (Exception ex) { skipped++; }
            }
        }
        System.out.println("recipes=" + tools.level.manager.recipes.size() + " unparsed=" + skipped);
        Context cx = new ContextFactory().enter();
        Scriptable scope = cx.initStandardObjects();
        tools.cx = cx;
        tools.scope = scope;
        ScriptableObject.putProperty(scope, "Tools", cx.javaToJS(tools, scope), cx);
        for (int i = 1; i < args.length; i++) {
            try (Reader r = new FileReader(args[i])) { cx.evaluateReader(scope, r, args[i], 1, null); }
        }
        System.out.println(cx.toString(cx.evaluateString(scope, "OUT.join('\\n')", "<out>", 1, null)));
        String failures = cx.toString(cx.evaluateString(scope, "RESULT", "<result>", 1, null));
        System.out.println("failures=" + failures);
        System.exit(failures.equals("0") ? 0 : 1);
    }
}
