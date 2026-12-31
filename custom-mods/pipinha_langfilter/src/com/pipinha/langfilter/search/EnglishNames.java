package com.pipinha.langfilter.search;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

// English names used only by the search boxes when the game runs in another language.
// A searched name becomes "current\nEnglish", so a plain contains() finds either of them.
// Nothing here changes what is drawn on screen.
public final class EnglishNames {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Names are short. Longer texts (descriptions, books) are not worth keeping in memory.
    private static final int MAX_LENGTH = 80;
    private static final Pattern ARGUMENT = Pattern.compile("%(?:(\\d+)\\$)?([%sd])");

    private static volatile Map<String, String> english = Map.of();

    private EnglishNames() {
    }

    public static void clear() {
        english = Map.of();
    }

    // Keeps only the short texts whose English differs from the current language. The current
    // table already has every English key, so its key objects are reused instead of duplicated.
    public static void load(Map<String, String> englishTexts, Map<String, String> currentTexts) {
        Map<String, String> names = new HashMap<>();
        currentTexts.forEach((key, current) -> {
            String text = englishTexts.get(key);
            if (text != null && text.length() <= MAX_LENGTH && !text.equals(current)) {
                names.put(key, text);
            }
        });
        english = names;
        LOGGER.info("[enSearch] {} English names ready for the search boxes", names.size());
    }

    // The English text of a component, or null when it is the same as the one on screen.
    public static String of(Component component) {
        if (component == null || english.isEmpty()) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        append(component, out);
        String text = out.toString();
        return text.isBlank() || text.equals(component.getString()) ? null : text;
    }

    // For the lookups that read a Component and turn it into text themselves.
    public static Component both(Component component) {
        String text = of(component);
        return text == null ? component : Component.literal(component.getString() + "\n" + text);
    }

    // For the lookups that go through every tooltip line. The list is always a mutable copy.
    public static List<Component> withName(List<Component> lines, ItemStack stack) {
        List<Component> result = new ArrayList<>(lines);
        String text = of(stack.getHoverName());
        if (text != null) {
            result.add(Component.literal(text));
        }
        return result;
    }

    public static String lowercase(Component component) {
        String text = of(component);
        String plain = text == null ? null : ChatFormatting.stripFormatting(text);
        return plain == null ? null : plain.trim().toLowerCase(Locale.ROOT);
    }

    private static void append(Component component, StringBuilder out) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            appendTranslated(translatable, out);
        } else {
            component.getContents().visit(text -> {
                out.append(text);
                return Optional.empty();
            });
        }
        for (Component sibling : component.getSiblings()) {
            append(sibling, out);
        }
    }

    private static void appendTranslated(TranslatableContents contents, StringBuilder out) {
        String key = contents.getKey();
        String format = english.get(key);
        if (format == null) {
            String fallback = contents.getFallback();
            format = Language.getInstance().getOrDefault(key, fallback == null ? key : fallback);
        }
        Object[] args = contents.getArgs();
        Matcher matcher = ARGUMENT.matcher(format);
        int next = 0;
        int end = 0;
        while (matcher.find()) {
            out.append(format, end, matcher.start());
            end = matcher.end();
            if (matcher.group(2).equals("%")) {
                out.append('%');
                continue;
            }
            int index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
            if (index >= 0 && index < args.length) {
                if (args[index] instanceof Component argument) {
                    append(argument, out);
                } else {
                    out.append(args[index]);
                }
            }
        }
        out.append(format, end, format.length());
    }
}
