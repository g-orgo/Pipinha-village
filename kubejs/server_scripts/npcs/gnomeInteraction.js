console.info("[SOCIETY] gnomeInteraction.js loaded");
// society_trading opens a shop on the same EntityInteract event (shop field villager_profession) with the same
// priority, and the order between the two mods is not declared. Canceling every villager click here could
// swallow the shop, so a villager whose profession has a shop is left for society_trading.
const $GnomeShopRegistry = Java.loadClass("io.github.chakyl.societytrading.data.ShopRegistry");
const $GnomeShopData = Java.loadClass("io.github.chakyl.societytrading.util.ShopData");

const gnomeShopOf = (villager) => {
    const profession = String(villager.getVillagerData().getProfession().name());
    const shop = $GnomeShopData.getShopFromVillagerProfession($GnomeShopRegistry.INSTANCE.getValues(), profession);
    console.info(`[villagerShop] profession=${profession} shop=${shop ? shop.shopID() : "none"}`);
    return shop;
};

ItemEvents.entityInteracted((e) => {
    const { hand, player, item, level, target, server } = e;
    if (player.isFake() || player.isCrouching()) return;
    if (hand == "OFF_HAND") return;
    if (target.type !== "minecraft:villager") return;
    if (hand == "MAIN_HAND") {
        if (item.id === "oreganized:silver_ingot") {
            const { x, y, z } = target;
            server.runCommandSilent(`playsound minecraft:entity.breeze.idle_ground block @a ${x} ${y} ${z} 0.2 1`);
            let reward = player.level.createEntity("minecraft:item");
            reward.x = player.x;
            reward.y = player.y;
            reward.z = player.z;
            reward.item = Item.of(`2x society:fairy_dust`);
            reward.spawn();
            if (!player.isCreative()) item.shrink(1);
        } else if (gnomeShopOf(target)) {
            return;
        } else {
            global.showDialog(server, player, `gnome_unique_chatter_${Math.floor(Math.random() * 3)}`);
        }
        e.cancel()
    }
});
