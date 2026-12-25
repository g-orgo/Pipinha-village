let $BlockEntity = Java.loadClass(
  "net.minecraft.world.level.block.entity.BlockEntity"
);

const registerKey = (blockEntity, tag, key) => {
  if (blockEntity.data != null) {
    if (blockEntity.data[key] != null && !Number.isNaN(blockEntity.data[key])) {
      // Fields are NBT tags: a number kept as DoubleTag would reach the client as the text "3.0d".
      if (blockEntity.data[key].getAsDouble) {
        tag.putInt(key, global.nbtNum(blockEntity.data[key]));
      } else {
        tag.putString(key, global.nbtStr(blockEntity.data[key]));
      }
    }
  }
};
const $Mob = Java.loadClass("net.minecraft.world.entity.Mob");
const $PetTameableUtils = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
let petOwnerErrorLogged = false;

JadeEvents.onCommonRegistration((e) => {
  // Loaded here because Jade may not be constructed yet when the startup scripts run.
  const $JadeAnimalOwner = Java.loadClass("snownee.jade.addon.vanilla.AnimalOwnerProvider");
  const $JadeCommonProxy = Java.loadClass("snownee.jade.util.CommonProxy");
  const artisanMachineNbtKeys = ["stage", "recipe", "vintnerTier"];
  e.blockDataProvider("society:artisan_machine_jade", $BlockEntity).setCallback(
    (tag, accessor) => {
      const { blockEntity } = accessor;
      artisanMachineNbtKeys.forEach((key) => {
        registerKey(blockEntity, tag, key);
      });
    }
  );

  const plushieNbtKeys = ["type", "quality", "affection"];
  e.blockDataProvider("society:plushie_jade", $BlockEntity).setCallback(
    (tag, accessor) => {
      const { blockEntity } = accessor;

      plushieNbtKeys.forEach((key) => {
        registerKey(blockEntity, tag, key);
      });
      if (blockEntity.data != null && blockEntity.data.animal != null) {
        tag.putString("animal", global.nbtStr(blockEntity.data.animal.type));
      }
    }
  );

  const fishPondNbtKeys = ["type", "population", "max_population"];
  e.blockDataProvider("society:fish_pond_jade", $BlockEntity).setCallback(
    (tag, accessor) => {
      const { blockEntity } = accessor;

      fishPondNbtKeys.forEach((key) => {
        registerKey(blockEntity, tag, key);
      });
    }
  );

  e.blockDataProvider("kubejs:shipping_bin_jade", $BlockEntity).setCallback(
    (tag, accessor) => {
      const { blockEntity } = accessor;
      if (blockEntity.data != null && blockEntity.data.customName != null) {
        tag.putString("customName", global.nbtStr(blockEntity.data.customName));
      }
    }
  );

  // Farm animals and small critters keep their owner in Redomesticate, which Jade does not read.
  // Mobs with a vanilla owner (wolf, cat, horse) are left to Jade's own "animal_owner" line.
  e.entityDataProvider("society:pet_owner_jade", $Mob).setCallback((tag, accessor) => {
    // Declared outside the try: Rhino fails with "redeclaration of var" otherwise.
    let entity;
    let ownerId;
    let ownerName;
    try {
      entity = accessor.getEntity();
      if ($JadeAnimalOwner.getOwnerUUID(entity) != null) return;
      ownerId = $PetTameableUtils.getOwnerUUIDOf(entity);
      if (ownerId == null) return;
      ownerName = $JadeCommonProxy.getLastKnownUsername(ownerId);
      tag.putString("petOwner", ownerName == null ? "???" : String(ownerName));
    } catch (err) {
      if (!petOwnerErrorLogged) console.error(`[petOwnerJade] owner lookup failed: ${err}`);
      petOwnerErrorLogged = true;
    }
  });

  e.blockDataProvider("society:villager_home_jade", $BlockEntity).setCallback(
    (tag, accessor) => {
      if (accessor.getBlock().id !== "society:villager_home") return;
      registerKey(accessor.blockEntity, tag, "type");
    }
  );
});
