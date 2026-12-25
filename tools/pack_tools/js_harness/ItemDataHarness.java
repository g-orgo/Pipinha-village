import com.mojang.brigadier.StringReader;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.NBTWrapper;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.NativeJavaClass;
import dev.latvian.mods.rhino.NativeJavaList;
import dev.latvian.mods.rhino.NativeJavaMap;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import dev.latvian.mods.rhino.type.TypeInfo;
import dev.latvian.mods.rhino.util.SpecialEquality;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Runs the scripts that keep data in items (fish pond, prize machine, plushies, longwing eggs...)
 * in the Rhino of the pack, with the real NBT tags, the real NBT converter of KubeJS, real item
 * stacks and the real item string parser. NbtMixinPatcher adds the interfaces of the KubeJS mixins.
 * Args: the files to evaluate, in order. Used by run_item_data.sh.
 */
public class ItemDataHarness {
    static HolderLookup.Provider registries;
    static final TypeInfo TAG = TypeInfo.of(Tag.class);

    // Same behavior as CompoundTagMixin and CollectionTagMixin.
    public static Scriptable convertJavaToJs(Object self, Context cx, Scriptable scope) {
        if (self instanceof CompoundTag tag) return new NativeJavaMap(cx, scope, tag, tag.tags, TypeInfo.RAW_MAP.withParams(TypeInfo.STRING, TAG));
        return new NativeJavaList(cx, scope, self, (CollectionTag<?>) self, TypeInfo.RAW_LIST.withParams(TAG));
    }

    // Same behavior as NumericTagMixin and StringTagMixin.
    public static boolean specialEquals(Object self, Context cx, Object other) {
        if (self instanceof StringTag tag) return other instanceof CharSequence ? tag.getAsString().equals(other.toString()) : self.equals(other);
        NumericTag tag = (NumericTag) self;
        if (other instanceof Boolean b) return b == (tag.getAsByte() != 0);
        if (other instanceof Number n) return tag.getAsDouble() == n.doubleValue();
        if (other instanceof NumericTag n) return tag.getAsDouble() == n.getAsDouble();
        return self.equals(other);
    }

    /** The members of ItemStackKJS used by the scripts, with the same behavior. */
    public interface StackKJS extends SpecialEquality {
        private ItemStack self() { return (ItemStack) (Object) this; }
        default String getId() { return BuiltInRegistries.ITEM.getKey(self().getItem()).toString(); }
        default CompoundTag getCustomData() {
            CustomData data = self().get(DataComponents.CUSTOM_DATA);
            return data == null ? new CompoundTag() : data.copyTag();
        }
        default void setCustomData(CompoundTag tag) {
            if (tag.isEmpty()) self().remove(DataComponents.CUSTOM_DATA);
            else self().set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        default boolean hasTag(String tag) { return tag.equals("society:plushies") && getId().contains(":adv_") || tag.equals("minecraft:fishes") && getId().contains("raw_"); }
        default int getEnchantmentLevel(Holder<Enchantment> enchantment) { return EnchantmentHelper.getItemEnchantmentLevel(enchantment, self()); }
        default boolean specialEquals(Context cx, Object other, boolean shallow) {
            return other instanceof CharSequence ? getId().equals(other.toString()) : this == other;
        }
    }

    /** Item.of with the overloads of KubeJS 2101: a string as second argument throws. */
    public static class ItemApi {
        public static ItemStack of(ItemStack stack) { return stack; }
        public static ItemStack of(ItemStack stack, int count) { return stack.copyWithCount(count); }
        public static ItemStack of(ItemStack stack, DataComponentMap map) { ItemStack copy = stack.copy(); copy.applyComponents(map); return copy; }
        public static boolean exists(String id) { return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)); }
    }

    /** KubeBlockEntity: `data` is the live compound; reload() is a save and a load of the world. */
    public static class BlockEntitySim {
        CompoundTag data = new CompoundTag();
        public void initialData(CompoundTag tag) { data = tag.copy(); }
        public CompoundTag getEntityData() { CompoundTag tag = new CompoundTag(); tag.put("data", data); return tag; }
        public void setEntityData(CompoundTag tag) { data = tag.getCompound("data"); }
        public void setChanged() { }
        public CompoundTag getData() { return data; }
        public void reload() throws Exception {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            NbtIo.write(getEntityData(), new DataOutputStream(out));
            setEntityData(NbtIo.read(new DataInputStream(new ByteArrayInputStream(out.toByteArray())), NbtAccounter.unlimitedHeap()));
        }
    }

    /** Stand-in for the quality component: a vanilla component with no other use here. */
    public static class Quality {
        public static int get(ItemStack stack) { return stack.getOrDefault(DataComponents.REPAIR_COST, 0); }
        public static void set(ItemStack stack, int level) { if (level == 0) stack.remove(DataComponents.REPAIR_COST); else stack.set(DataComponents.REPAIR_COST, level); }
    }

    /** Java side of the tests. */
    public static class Probe {
        public static String name(ItemStack stack) { return stack.has(DataComponents.CUSTOM_NAME) ? stack.get(DataComponents.CUSTOM_NAME).toString() : ""; }
        public static String tag(Object tag) { return String.valueOf(tag); }
        public static CompoundTag compound() { return new CompoundTag(); }
        public static CompoundTag snbt(String text) throws Exception { return net.minecraft.nbt.TagParser.parseTag(text); }
        public static boolean samePatch(ItemStack a, ItemStack b) { return a.getComponentsPatch().equals(b.getComponentsPatch()); }
        /** Tests the silk_touch condition of a Puffish Skills experience file, like ItemStackCondition does. */
        public static boolean silkTouch(String file, ItemStack stack) throws Exception {
            var condition = find(com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of(file))), "silk_touch");
            var predicates = find(condition, "predicates");
            if (predicates == null) return false;
            var ops = registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            return net.minecraft.advancements.critereon.ItemSubPredicate.CODEC.parse(ops, predicates).getOrThrow().values().stream().allMatch(p -> p.matches(stack));
        }
        static com.google.gson.JsonElement find(com.google.gson.JsonElement in, String key) {
            if (in.isJsonObject()) {
                if (in.getAsJsonObject().has(key)) return in.getAsJsonObject().get(key);
                for (var e : in.getAsJsonObject().entrySet()) { var hit = find(e.getValue(), key); if (hit != null) return hit; }
            }
            if (in.isJsonArray()) for (var e : in.getAsJsonArray()) { var hit = find(e, key); if (hit != null) return hit; }
            return null;
        }
        public static ItemStack enchanted(ItemStack stack, Holder<Enchantment> enchantment, int level) { stack.enchant(enchantment, level); stack.setDamageValue(7); return stack; }
    }

    static ItemStack parse(Object from) {
        if (from instanceof ItemStack stack) return stack;
        Matcher m = Pattern.compile("^(?:(\\d+)x )?(.*)$", Pattern.DOTALL).matcher(from.toString());
        m.matches();
        try {
            StringReader reader = new StringReader(m.group(2));
            ItemParser.ItemResult result = new ItemParser(registries).parse(reader);
            if (reader.canRead()) throw new IllegalArgumentException("Trailing text in item string: " + from);
            return new ItemStack(result.item(), m.group(1) == null ? 1 : Integer.parseInt(m.group(1)), result.components());
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalArgumentException("Bad item string '" + from + "': " + e.getMessage());
        }
    }

    /** Registers every pack item id found in the scripts, so stacks are real. */
    static void registerItems(String[] files) throws Exception {
        MappedRegistry<Item> registry = (MappedRegistry<Item>) (Object) BuiltInRegistries.ITEM;
        for (Field field : MappedRegistry.class.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.getName().equals("frozen")) field.setBoolean(registry, false);
            if (field.getName().equals("unregisteredIntrusiveHolders")) field.set(registry, new IdentityHashMap<>());
        }
        Set<String> ids = new TreeSet<>();
        Pattern id = Pattern.compile("\\b(?:society|aquaculture|unusualfishmod|perfectplushies|whimsy_deco|botania|splendid_slimes|longwings|numismatics|create|crittersandcompanions|netherdepthsupgrade):[a-z0-9_]+");
        for (String file : files) {
            Matcher m = id.matcher(java.nio.file.Files.readString(java.nio.file.Path.of(file)));
            while (m.find()) ids.add(m.group());
        }
        for (String name : ids) Registry.register(registry, ResourceLocation.parse(name), new Item(new Item.Properties()));
        registry.freeze();
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registerItems(args);
        registries = VanillaRegistries.createLookup();

        ContextFactory factory = new ContextFactory();
        var wrappers = factory.getTypeWrappers();
        wrappers.register(CompoundTag.class, (cx, from, type) -> NBTWrapper.wrapCompound(cx, from));
        wrappers.register(ListTag.class, (cx, from, type) -> NBTWrapper.wrapListTag(cx, from));
        wrappers.register(Tag.class, (cx, from, type) -> NBTWrapper.wrap(cx, from));
        wrappers.registerDirect(ItemStack.class, ItemDataHarness::parse);
        wrappers.registerDirect(Holder.class, from -> from instanceof Holder<?> holder ? holder
            : registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.parse(from.toString()))));
        Context cx = factory.enter();
        Scriptable scope = cx.initStandardObjects();
        Map<String, Class<?>> api = Map.of("Item", ItemApi.class, "BlockEntitySim", BlockEntitySim.class, "JavaQuality", Quality.class, "Probe", Probe.class, "JavaMap", java.util.LinkedHashMap.class, "DataComponents", DataComponents.class, "ComponentSerializer", net.minecraft.network.chat.Component.Serializer.class, "RegistryAccess", net.minecraft.core.RegistryAccess.class);
        for (var entry : api.entrySet()) ScriptableObject.putProperty(scope, entry.getKey(), new NativeJavaClass(cx, scope, entry.getValue()), cx);
        for (String path : List.of(args)) {
            if (!path.endsWith(".js")) continue;
            try (Reader r = new FileReader(path, StandardCharsets.UTF_8)) {
                cx.evaluateReader(scope, r, path, 1, null);
            }
        }
        System.out.println(cx.toString(cx.evaluateString(scope, "OUT.join('\\n')", "<out>", 1, null)));
        int failures = Integer.parseInt(cx.toString(cx.evaluateString(scope, "'' + RESULT", "<result>", 1, null)));
        System.out.println("failures=" + failures);
        System.exit(failures == 0 ? 0 : 1);
    }
}
