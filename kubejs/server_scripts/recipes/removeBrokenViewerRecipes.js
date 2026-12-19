console.info("[SOCIETY] removeBrokenViewerRecipes.js loaded");

// The Create Factory Logistics chemical qualification page needs Mekanism chemicals,
// which this pack does not ship, so its JEI/EMI page throws. Remove that one recipe.
ServerEvents.recipes((e) => {
  e.remove({ id: "create_factory_logistics:network_link_qualification_create_factory_logistics_chemical" });
});
