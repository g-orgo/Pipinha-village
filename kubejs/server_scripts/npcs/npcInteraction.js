console.info("[SOCIETY] npcInteraction.js loaded");
const NPC_INTERACTION_DEBUG = true;
const npcInteractionDebug = (message) => {
    if (NPC_INTERACTION_DEBUG) console.info(`[npcInteraction] ${message}`);
};
// These lengths are formed from generateNpcDialog.js
const dialogLengths = {
    banker: { chatterLengths: [15.0, 20.0, 13.0, 9.0, 11.0, 18.0], giftResponseLengths: { loved: 9.0, liked: 8.0, neutral: 8.0, disliked: 12.0, hated: 16.0 } },
    blacksmith: { chatterLengths: [16.0, 10.0, 13.0, 12.0, 11.0, 14.0], giftResponseLengths: { loved: 8.0, liked: 9.0, neutral: 8.0, disliked: 8.0, hated: 10.0 } },
    carpenter: { chatterLengths: [11.0, 10.0, 13.0, 9.0, 9.0, 15.0], giftResponseLengths: { loved: 6.0, liked: 7.0, neutral: 8.0, disliked: 10.0, hated: 10.0 } },
    fisher: { chatterLengths: [11.0, 9.0, 10.0, 10.0, 10.0, 11.0], giftResponseLengths: { loved: 7.0, liked: 6.0, neutral: 9.0, disliked: 7.0, hated: 7.0 } },
    librarian: { chatterLengths: [5.0, 5.0, 5.0, 5.0, 5.0, 6.0], giftResponseLengths: { loved: 5.0, liked: 5.0, neutral: 5.0, disliked: 5.0, hated: 5.0 } },
    market: { chatterLengths: [18.0, 14.0, 9.0, 16.0, 14.0, 14.0], giftResponseLengths: { loved: 10.0, liked: 8.0, neutral: 17.0, disliked: 12.0, hated: 13.0 } },
    shepherd: { chatterLengths: [15.0, 14.0, 13.0, 12.0, 14.0, 17.0], giftResponseLengths: { loved: 9.0, liked: 10.0, neutral: 8.0, disliked: 8.0, hated: 11.0 } },
    trader: { chatterLengths: [7.0, 5.0, 5.0, 7.0, 7.0, 6.0], giftResponseLengths: { loved: 5.0, liked: 5.0, neutral: 5.0, disliked: 5.0, hated: 5.0 } },
    wise_oak: { chatterLengths: [7.0, 5.0, 5.0, 5.0, 5.0, 8.0], giftResponseLengths: { loved: 0.0, liked: 0.0, neutral: 0.0, disliked: 0.0, hated: 0.0 } },
    witch: { chatterLengths: [7.0, 5.0, 6.0, 8.0, 6.0, 5.0], giftResponseLengths: { loved: 5.0, liked: 5.0, neutral: 5.0, disliked: 5.0, hated: 6.0 } },
}
// Answers to a gift that only make sense for some sorts of item (global.villagerItemSort) or for a #tag. The
// others suit anything. Numbers follow giftResponse in datagen/npcs/<id>.js.
const giftResponseSorts = {
    banker: {
        loved: { 3: "thing", 6: "food,drink" },
        neutral: { 7: "thing,clothes" },
        disliked: { 11: "thing" },
    },
    blacksmith: {
        loved: { 0: "thing,clothes" },
        liked: { 2: "thing" },
        neutral: { 0: "thing", 5: "thing" },
        disliked: { 1: "thing,clothes", 6: "thing" },
    },
    carpenter: { liked: { 2: "food,drink,thing", 3: "thing,clothes" } },
    fisher: {
        neutral: { 5: "thing", 7: "thing,clothes", 8: "thing" },
        disliked: { 0: "thing", 5: "food,thing" },
    },
    librarian: {
        loved: { 1: "clothes", 2: "clothes", 3: "#society:sheep_products", 4: "thing,clothes" },
        neutral: { 0: "thing,clothes", 1: "thing,clothes", 4: "thing,clothes" },
    },
    market: {
        loved: { 2: "thing,clothes", 8: "thing,clothes" },
        neutral: { 5: "thing,clothes", 8: "thing" },
    },
    shepherd: {
        liked: { 1: "thing,clothes", 4: "food" },
        neutral: { 4: "food,thing" },
    },
    trader: {
        loved: { 0: "food", 1: "food", 3: "food,drink" },
        neutral: { 0: "food,drink" },
        disliked: { 4: "thing" },
    },
    witch: {
        loved: { 2: "food,drink", 3: "thing" },
        liked: { 2: "thing,clothes" },
        neutral: { 1: "thing,clothes", 2: "thing", 3: "thing,clothes" },
        disliked: { 1: "thing" },
        hated: { 1: "thing,clothes" },
    },
};

const pickGiftResponse = (npcId, giftValue, item) => {
    const rules = (giftResponseSorts[npcId] || {})[giftValue] || {};
    const sort = townCall("gift sort", () => global.villagerItemSort(item)) || "thing";
    const fit = [];
    let i, rule;
    for (i = 0; i < dialogLengths[npcId].giftResponseLengths[giftValue]; i++) {
        rule = rules[i];
        if (!rule || (rule.startsWith("#") ? item.hasTag(rule.slice(1)) : rule.split(",").indexOf(sort) >= 0)) fit.push(i);
    }
    return fit[Math.floor(Math.random() * fit.length)];
};

// 1.21.1: enchantments need the server registries, so the table is built on first use, not at script load.
let maxGiftsCache = null;
const getMaxGifts = () => {
  if (maxGiftsCache) return maxGiftsCache;
  maxGiftsCache = {
    banker: "society:slouching_towards_artistry",
    blacksmith: Item.of(`justhammers:iron_hammer[minecraft:repair_cost=0, minecraft:custom_name='{"translate":"item.justhammers.aidens_hammer"}']`).enchant('minecraft:efficiency', 5).enchant('minecraft:fortune', 3),
    // 1.21.1: the blueprint keys go to minecraft:custom_data, the display text to the text components.
    carpenter: Item.of(`portable_blueprints:worn_blueprint[minecraft:damage=1, minecraft:custom_name='{"italic":false,"color":"#FFFF00","translate":"portable_blueprints.worn_blueprint.blockapedia"}', minecraft:lore=['{"italic":false,"color":"#FFFF00","translate":"portable_blueprints.worn_blueprint.blockapedia.author"}'], minecraft:custom_data={allow_nbt:1,altezza:0,blueprint_name:"blockapedia",buildAnyway:0b,free_build:1,inventari_blocco_selezionati:"",lunghezzaX:0,lunghezzaZ:0,mirrowX:0b,mirrowY:0b,mirrowZ:0b,nome:"blockapedia",owner:"worn",owner_name:"Ace",remaining_uses:1,rotateValue:0s,skipObstructionBlock:0b,visualizeBuild:1b,wasHolding:1b,worn_set:1b}]`),
    fisher: "society:heart_of_neptunium",
    market: "society:universal_methods_of_farming",
    shepherd: Item.of('2x wildernature:penguin_spawn_egg'),
    librarian: 'society:debt_caverns',
    trader: "",
    witch: "society:auto_petter",
}
  return maxGiftsCache;
};

const getNpcKey = (customName) => {
    const startIndex = customName.indexOf("dialog.npc.");
    const endIndex = customName.indexOf(".name");

    if (startIndex === -1 || endIndex === -1 || endIndex <= startIndex) {
        console.log("[SOCIETY] WARNING: NPC has no custom name!")
        return;
    }

    return customName.substring(startIndex + "dialog.npc.".length, endIndex);
}
const npcIds = ["easy_npc:humanoid", "easy_npc:humanoid_slim"];

// runCommandSilent returns nothing, so the menu the server has open tells whether the shop really opened.
const openNpcShop = (server, player, shopId) => {
    server.runCommandSilent(`openshop ${player.username} ${shopId}`);
    const opened = player.containerMenu != null && player.containerMenu !== player.inventoryMenu;
    npcInteractionDebug(`openshop player=${player.username} shop=${shopId} opened=${opened}`);
    if (!opened) console.error(`[npcInteraction] shop ${shopId} did not open, see "shops" errors in logs/latest.log`);
};

// Profession hooks never break the click: an error is logged and counts as "nothing to do".
const townCall = (label, fn) => {
    try {
        return fn();
    } catch (err) {
        console.error(`[professions] ${label} failed: ${err}`);
        return null;
    }
};

// BEGIN SUPPLIES TALK (tested by tools/pack_tools/js_harness/run_supplies_talk.sh)
const $NpcDialogManager = Java.loadClass("top.yourzi.dialog.DialogManager");
const $NpcDialogNetwork = Java.loadClass("top.yourzi.dialog.network.NetworkHandler");
// Talks already use "start", 1, 2... and "end" as ids of entries with text.
const SUPPLIES_END = "supplies_end";

// The talk of the day ends in the options of the supplies menu, instead of opening the NPC's own shop.
// Works on the JSON because the server sends each dialog whole to the player ("dialog show" does the same).
const withSuppliesOptions = (talkJson, menuJson) => {
    let talk = JSON.parse(talkJson);
    let last = talk.entries.filter((entry) => entry.text).pop();
    let options = JSON.parse(menuJson).entries[0].options;
    options.forEach((option) => { option.target = SUPPLIES_END; });
    delete last.commands;
    last.options = options;
    talk.entries = talk.entries.filter((entry) => entry.text);
    talk.entries.push({ id: SUPPLIES_END });
    return JSON.stringify(talk);
};

const showSuppliesTalk = (server, player, talkId, menuId) => {
    let manager = $NpcDialogManager.getInstance();
    let toJson = (id) => {
        let sequence = manager.createPlayerSpecificSequence(manager.getDialogSequence(id), player, server);
        return String($NpcDialogManager.GSON["toJson(java.lang.Object)"](sequence));
    };
    $NpcDialogNetwork.sendShowDialogToPlayer(player, talkId, withSuppliesOptions(toJson(talkId), toJson(menuId)));
    return true;
};
// END SUPPLIES TALK

const handleNpc = (e, npcId, level, server, target, player, item) => {
    if (!dialogLengths[npcId]) {
        console.warn(`[npcInteraction] click ignored: ${npcId} is not a known NPC`);
        return;
    }
    let day = global.getDay(level);
    let interactionCommandResult = -1;
    let professionDialog;
    let talkId;
    let suppliesDialog;
    let chatGain;
    if (!player.persistentData.npcData) player.persistentData.npcData = {}
    let npcData = player.persistentData.npcData[npcId];
    npcInteractionDebug(`handle player=${player.username} npc=${npcId} day=${day} data=${!!npcData} friendship=${npcData ? global.nbtNum(npcData.friendship) : "new"} item=${item.id}`);
    // Personal orders (startup_scripts/professions/townOrders.js): delivering or giving up ends the click.
    if (npcData && npcId !== "wise_oak" && townCall("order click", () => global.townOrderClick(player, server, npcId, npcData, item, day))) {
        e.cancel();
        return;
    }
    if (!npcData) {
        if (!player.stages.has(`invited_${npcId}`)) {
            player.stages.add(`invited_${npcId}`)
        }
        // Someone else placed this NPC: introduce it now instead of wasting the first click.
        player.persistentData.npcData[npcId] = {
            friendship: 5,
            dayLastChatted: -1,
            dayLastGifted: -4,
            maxGifted: false
        }
        global.showDialog(server, player, `${npcId}_intro`);
    } else if (global.nbtNum(npcData.friendship) == -1) {
        npcData.friendship = 5
        global.showDialog(server, player, `${npcId}_intro`);
    } else if (!global.nbtBool(npcData.maxGifted) && global.nbtNum(npcData.friendship) >= 500) {
        if (npcId.equals("banker") && player.stages.has("slouching_towards_artistry")) {
            player.give(Item.of("2x waystones:waystone"))
            global.showDialog(server, player, `banker_unique_five_gift_read`);
        } else if (npcId.equals("market") && player.stages.has("universal_methods_of_farming")) {
            player.give(Item.of("16x society:sparkpod_seed"))
            global.showDialog(server, player, `market_unique_five_gift_read`);
        } else if (npcId.equals("librarian") && player.stages.has("debt_caverns")) {
            player.give(Item.of('botania:diva_charm'))
            player.give(Item.of('botania:mana_ring[minecraft:custom_data={mana:500000}]'))
            global.showDialog(server, player, `librarian_unique_five_gift_read`);
        } else if (npcId.equals("trader")) {
            player.stages.add("trader_clothing")
            global.showDialog(server, player, `${npcId}_unique_five_gift`);
        } else {
            player.give(getMaxGifts()[npcId])
            global.showDialog(server, player, `${npcId}_unique_five_gift`);
        }
        npcData.maxGifted = true
    } else {
        // Carpenter has two shops so it always needs dialog to choose between the two.
        let dialogNumber;
        if (player.isCrouching() && item.hasTag("society:villager_gift")) {
            if (npcId === "wise_oak") {
                global.showDialog(server, player, `wise_oak_unique_no_gifting`);
                server.runCommandSilent(`playsound stardew_fishing:fish_escape block @a ${target.x} ${target.y} ${target.z}`);
                server.runCommandSilent(`playsound species:item.wicked_swapper.teleport block @a ${target.x} ${target.y} ${target.z}`);
                level.spawnParticles(
                    "mysticaloaktree:wind",
                    true,
                    target.x,
                    target.y + 1.5,
                    target.z,
                    0.2 * rnd(1, 2),
                    0.2 * rnd(1, 2),
                    0.2 * rnd(1, 2),
                    25,
                    0.001
                );
                return;
            }
            if (day > global.nbtNum(npcData.dayLastGifted) + 3 || global.nbtNum(npcData.dayLastGifted) - day > 1) {
                let giftValue = global.getVillagerGiftResult(npcId, item.id);
                dialogNumber = pickGiftResponse(npcId, giftValue, item);
                let friendshipModification = 0;
                switch (giftValue) {
                    case "hated":
                        friendshipModification = -30;
                        break;
                    case "disliked":
                        friendshipModification = -15;
                        break;
                    case "loved":
                        friendshipModification = 40;
                        break;
                    case "liked":
                        friendshipModification = 25;
                        break;
                    case "neutral":
                    default:
                        friendshipModification = 10;
                        break;
                }

                friendshipModification = global.townFriendship(player, npcId, friendshipModification);
                npcData.friendship = global.nbtNum(npcData.friendship) + friendshipModification;
                npcData.dayLastGifted = day
                townCall("gift contract", () => global.advanceGiftBounties(player, npcId));
                global.grantMercantilNpcXp(server, player, global.MERCANTIL_GIFT_XP[giftValue]);
                server.runCommandSilent(`playsound stardew_fishing:complete block @a ${target.x} ${target.y} ${target.z}`);
                server.runCommandSilent(`playsound species:item.wicked_swapper.teleport block @a ${target.x} ${target.y} ${target.z}`);
                level.spawnParticles(
                    "supplementaries:confetti",
                    true,
                    target.x,
                    target.y + 1.5,
                    target.z,
                    0.2 * rnd(1, 2),
                    0.2 * rnd(1, 2),
                    0.2 * rnd(1, 2),
                    25,
                    0.001
                );
                global.rememberVillager(player, npcId, giftValue, item);
                let delay = 0;
                // 1.21.1 has no edible check on ItemStack; food is the minecraft:food data component.
                if (item.get(Java.loadClass("net.minecraft.core.component.DataComponents").FOOD) != null) delay = 20
                if (!player.isCreative()) item.shrink(1);
                server.scheduleInTicks(delay, () => {
                    global.showDialog(server, player, `${npcId}_gift_${giftValue}_${dialogNumber}`);
                });
                if (Math.random() < 0.01) {
                    let newGolem = level.createEntity(Math.random() < 0.5 ? "golemoverhaul:barrel_golem" : "golemoverhaul:hay_golem");
                    newGolem.setX(target.getX() + 8);
                    newGolem.setY(target.getY() + 2);
                    newGolem.setZ(target.getZ() + -8);
                    newGolem.spawn();
                }
            } else {
                player.tell(Text.translatable("society.npc.gifted_too_soon").gold())
            }
        } else {
            if (global.compareDay(day, global.nbtNum(npcData.dayLastChatted), 1)) {
                // Gifts can push friendship below 0 or past 599, and there are only dialogs for 0 to 5 hearts.
                let hearts = Math.max(0, Math.min(5, Math.floor(global.nbtNum(npcData.friendship) / 100)));
                dialogNumber = Math.floor(Math.random() * (dialogLengths[npcId].chatterLengths[hearts]));
                dialogNumber = townCall("crush talk", () => global.townChatterNumber(player, npcId, hearts, dialogNumber, dialogLengths[npcId].chatterLengths[hearts])) ?? dialogNumber;

                professionDialog = townCall("profession line", () => global.townProfessionDialog(player, npcId, hearts, dialogNumber));
                talkId = professionDialog || `${npcId}_chatter_friendship${hearts}_${dialogNumber}`;
                suppliesDialog = townCall("supplies shop", () => global.professionShopDialog(player, npcId));
                interactionCommandResult = suppliesDialog && townCall("supplies talk", () => showSuppliesTalk(server, player, talkId, suppliesDialog));
                if (!interactionCommandResult) interactionCommandResult = global.showDialog(server, player, talkId);
                npcInteractionDebug(`chatter command player=${player.username} npc=${npcId} talk=${talkId} supplies=${suppliesDialog} result=${interactionCommandResult}`);
                npcData.dayLastChatted = day
                global.rememberVillager(player, npcId, "visit");
                chatGain = global.townFriendship(player, npcId, 5);
                if (global.nbtNum(npcData.friendship) + chatGain > 500) {
                    npcData.friendship = 500
                } else {
                    if (npcId === "wise_oak") npcData.friendship = global.nbtNum(npcData.friendship) + 15
                    npcData.friendship = global.nbtNum(npcData.friendship) + chatGain

                }
                townCall("order offer", () => global.townOrderOffer(player, npcId, day));
            } else {
                // The partner of a profession also runs its supplies shop, so the click asks which one to open.
                suppliesDialog = townCall("supplies shop", () => global.professionShopDialog(player, npcId));
                if (suppliesDialog) {
                    global.showDialog(server, player, suppliesDialog);
                } else if (npcId === "carpenter") {
                    global.showDialog(server, player, `carpenter_choice_dialog_need_to_buy`);
                } else if (npcId === "librarian" && global.isLateSeason(level)) {
                    npcInteractionDebug(`book fair branch player=${player.username} day=${day}`);
                    interactionCommandResult = global.showDialog(server, player, `librarian_choice_dialog_book_fair`);
                    npcInteractionDebug(`book fair dialog result=${interactionCommandResult}`);
                } else if (npcId === "wise_oak") {
                    if (global.nbtNum(npcData.friendship) >= 500) {
                        openNpcShop(server, player, "wise_oak")
                    }
                } else {
                    openNpcShop(server, player, npcId)
                }
            }
        }
    }
    // Mercantil XP for the first interaction with this NPC each day.
    let mercantilData = player.persistentData.npcData[npcId];
    let lastMercantilDay = global.nbtNum(mercantilData.dayLastMercantil);
    if (isNaN(lastMercantilDay) || global.compareDay(day, lastMercantilDay, 1)) {
        mercantilData.dayLastMercantil = day
        global.grantMercantilNpcXp(server, player, global.MERCANTIL_GREETING_XP);
    }
    if (npcId === "wise_oak") {
        if (['society:tapper', 'society:auto_tapper'].includes(item.id)) {
            npcData.friendship = 0;
        }
    } else {
        e.cancel()

    }
}

ItemEvents.entityInteracted((e) => {
    const { hand, player, item, level, target, server } = e;
    if (player.isFake()) return;
    if (hand == "OFF_HAND") return;
    if (item.id == 'easy_npc_config_ui:easy_npc_wand') return;
    if (!npcIds.includes(target.type)) return;
    if (hand == "MAIN_HAND") {
        let customName = global.nbtStr(target.nbt.CustomName);
        let npcId = getNpcKey(customName);
        npcInteractionDebug(`click player=${player.username} type=${target.type} name=${customName} parsed=${npcId} hand=${hand}`);
        handleNpc(e, npcId, level, server, target, player, item)
        npcInteractionDebug(`handled player=${player.username} npc=${npcId} cancelled=${e.canceled}`);
    }
});


BlockEvents.rightClicked("mysticaloaktree:wise_oak", (e) => {
    const { hand, player, block, level, server, item } = e;
    if (player.isFake()) return;
    if (hand == "OFF_HAND") return;
    if (hand == "MAIN_HAND") {
        handleNpc(e, "wise_oak", level, server, block, player, item)
    }
});
