console.info("[SOCIETY] animalPet.js loaded");

// One-time gift of a pet at 10 hearts. Called by global.handleHusbandryBase right after the petting:
// petFirstInteraction.js cancels the owner's empty-hand clicks, so ItemEvents never sees them.
(function () {
  const GIFT_AFFECTION = 1000;

  // Ids of missing items are skipped, so they never cost the animal its gift.
  const giftsOf = (type) => {
    let entry = global.petGifts.find((element) => element.animal === type);
    return entry ? entry.gifts.filter((id) => Item.exists(id)) : [];
  };

  const giveGift = (player, target) => {
    let data = target.persistentData;
    let type = String(target.type);
    let level = target.level;
    let gifts;
    let giftId;
    let gift;
    let name;
    if (player.isFake()) return;
    if (!global.checkEntityTag(target, "society:pet_animal")) return;
    if (data.getBoolean("gifted") || data.getInt("affection") < GIFT_AFFECTION) return;
    gifts = giftsOf(type);
    if (gifts.length === 0) {
      console.warn(`[SOCIETY] petGift: no gift available for ${type}`);
      return;
    }
    giftId = gifts[Math.floor(Math.random() * gifts.length)];
    gift = level.createEntity("minecraft:item");
    gift.x = player.x;
    gift.y = player.y;
    gift.z = player.z;
    gift.item = Item.of(giftId);
    gift.spawn();
    // Only marked once the item is in the world: a failure above leaves the gift for the next click.
    data.putBoolean("gifted", true);
    console.info(`[SOCIETY] petGift: player=${player.username} animal=${type} gift=${giftId}`);

    name = target.customName ? target.customName : global.getTranslatedEntityName(type);
    player.server.runCommandSilent(
      global.getEmbersTextAPICommand(
        player.username,
        `{anchor:"BOTTOM_CENTER",background:1,wrap:220,align:"BOTTOM_CENTER",color:"#FFAA00",offsetY:20}`,
        40,
        Text.translatable("society.husbandry.pet.max_affection", name).toJson()
      )
    );
    level.spawnParticles(
      "minecraft:heart",
      true,
      target.x,
      target.y + 1.5,
      target.z,
      0.2 * Math.floor(Math.random() * 4),
      0.2 * Math.floor(Math.random() * 4),
      0.2 * Math.floor(Math.random() * 4),
      20,
      0.01
    );
  };

  // Never throws: a failure here must not block the petting itself.
  global.runtime.petGift = (player, target) => {
    try {
      giveGift(player, target);
    } catch (err) {
      console.error(`[SOCIETY] petGift ${target.type}: ${err}`);
    }
  };
})();
