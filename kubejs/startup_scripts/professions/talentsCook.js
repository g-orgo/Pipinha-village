console.info("[SOCIETY] talentsCook.js loaded");

// Cook talent: the good effects of a dish signed by a cook (signature.js) last
// longer, for whoever eats it. With winemaker + cook, the eater's signed wines
// count too. Index = tier stored in the signature - 1.
// The effects before eating are noted at Start; at Finish, only those that are
// new or got longer are extended, so eating again refreshes and never piles up.
global.COOK_TALENT = { effectBonus: [0.25, 0.5, 0.75] };

const $CookEffect = Java.loadClass("net.minecraft.world.effect.MobEffectInstance");
const cookMeals = {};

const cookEffectId = (effect) => String(effect.getDescriptionId());

const cookMealBonus = (entity, stack) => {
  let info = global.signatureInfo(stack);
  if (!info || info.tier < 1 || info.tier > 3) return 0;
  if (String(info.id) === "cook" || (String(info.id) === "winemaker" && global.hasProfessionCombo(entity, "winemaker", "cook"))) {
    return global.COOK_TALENT.effectBonus[info.tier - 1];
  }
  return 0;
};

global.cookMealStart = (entity, stack) => {
  let key = String(entity.getUUID());
  let bonus = cookMealBonus(entity, stack);
  let before = {};
  delete cookMeals[key];
  if (bonus === 0) return;
  entity.getActiveEffects().forEach((effect) => {
    before[cookEffectId(effect)] = { duration: effect.getDuration(), amplifier: effect.getAmplifier() };
  });
  cookMeals[key] = { bonus: bonus, before: before };
};

global.cookMealFinish = (entity) => {
  let key = String(entity.getUUID());
  let meal = cookMeals[key];
  let longer = [];
  delete cookMeals[key];
  if (!meal) return;
  entity.getActiveEffects().forEach((effect) => {
    let old = meal.before[cookEffectId(effect)];
    if (!effect.getEffect().value().isBeneficial() || effect.isInfiniteDuration()) return;
    if (old && effect.getAmplifier() <= old.amplifier && effect.getDuration() <= old.duration) return;
    longer.push(new $CookEffect(
      effect.getEffect(), Math.round(effect.getDuration() * (1 + meal.bonus)), effect.getAmplifier(),
      effect.isAmbient(), effect.isVisible(), effect.showIcon()
    ));
  });
  longer.forEach((effect) => entity["addEffect(net.minecraft.world.effect.MobEffectInstance)"](effect));
  if (longer.length > 0) console.info(`[professions] cook meal: ${longer.length} effects +${meal.bonus * 100}%`);
};

const cookPart = (e, fn) => {
  let entity = e.getEntity();
  if (!entity || !entity.isPlayer() || entity.level.isClientSide()) return;
  try {
    fn(entity);
  } catch (err) {
    console.error(`[professions] cook meal failed: ${err}`);
  }
};

NativeEvents.onEvent("net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent$Start", (e) =>
  cookPart(e, (entity) => global.cookMealStart(entity, e.getItem())));
NativeEvents.onEvent("net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent$Finish", (e) =>
  cookPart(e, (entity) => global.cookMealFinish(entity)));
