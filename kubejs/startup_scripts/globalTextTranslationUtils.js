const $TranslationComponent = Java.loadClass("net.minecraft.network.chat.Component");

// 1.21.1: Text.of(NBT.stringTag(json)) no longer parses JSON, it renders the raw
// string. Build the translatable component directly; the explicit signature
// avoids Rhino's ambiguity with the (String,String,Object...) overload.
global.translatableWithFallback = (key, fallback) => {
    if (!fallback) return Text.translatable(key);
    return $TranslationComponent["translatableWithFallback(java.lang.String,java.lang.String)"](String(key), String(fallback));
}

// Ids read from NBT are Java strings, and .path is empty on them in Rhino 2101: String() first.
global.getTranslatedEntityName = (entity_id, fallback) => {
    const id = String(entity_id);
    return global.translatableWithFallback(`entity.${id.namespace}.${id.path}`, fallback)
}

global.getTranslatedItemName = (item_id, fallback) => {
    const id = String(item_id);
    const prefix = Item.of(id).block ? "block" : "item";
    return global.translatableWithFallback(`${prefix}.${id.namespace}.${id.path}`, fallback)
}

global.getTranslatedTextWithColorCode = (colorCode, key) => {
    switch(colorCode) {
        case "0":
            return Text.translatable(key).black();
        case "1":
            return Text.translatable(key).darkBlue();
        case "2":
            return Text.translatable(key).darkGreen();
        case "3":
            return Text.translatable(key).darkAqua();
        case "4":
            return Text.translatable(key).darkRed();
        case "5":
            return Text.translatable(key).darkPurple();
        case "6":
            return Text.translatable(key).gold();
        case "7":
            return Text.translatable(key).gray();
        case "8":
            return Text.translatable(key).darkGray();
        case "9":
            return Text.translatable(key).blue();
        case "a":
            return Text.translatable(key).green();
        case "b":
            return Text.translatable(key).aqua();
        case "c":
            return Text.translatable(key).red();
        case "d":
            return Text.translatable(key).lightPurple();
        case "e":
            return Text.translatable(key).yellow();
        case "f":
            return Text.translatable(key).white();
        default:
            return Text.translatable(key);
    }
}

// Component JSON ready to go between single quotes in SNBT.
const noteJsonToSnbt = (json) => String(json).replace(/\\/g, "\\\\").replace(/'/g, "\\'");

// Written note paper of Candlelight. Takes 3 text components (not strings), so each player reads
// the paper in their own language. The screen of the mod reads only the first entry of
// custom_data.text, as component JSON, and draws 14 lines of 114 px: check new texts with
// tools/pack_tools/js_harness/run_note_papers.sh. custom_data.title and custom_data.author are
// plain strings to the mod, so the title goes in custom_name and the author in lore.
global.getNotePaperItem = (author, text, title) => {
    const name = noteJsonToSnbt(`{"text":"","italic":false,"extra":[${title.toJson()}]}`);
    const byAuthor = noteJsonToSnbt(`{"translate":"book.byAuthor","with":[${author.toJson()}],"color":"gray","italic":false}`);
    return Item.of(
        `candlelight:note_paper_written[minecraft:custom_name='${name}',minecraft:lore=['${byAuthor}'],minecraft:custom_data={text:['${noteJsonToSnbt(text.toJson())}']}]`
    );
}

global.getEmbersTextAPICommand = (target, design, duration, text) => {
    return `emberstextapi sendcustom ${target} ${design} ${duration} ${text}`
}
