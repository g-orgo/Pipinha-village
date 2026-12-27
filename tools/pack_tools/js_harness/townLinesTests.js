// Cases for global.townProfessionDialog (townLines.js is loaded before this file).
var dialog = global.townProfessionDialog;
var farmer = makePlayer(["farmer"], false);

check("null player returns null", dialog(null, "banker", 3) === null);
check("fake player returns null", dialog(makePlayer(["farmer"], true), "banker", 3) === null);
check("player without profession returns null", dialog(makePlayer([], false), "banker", 3) === null);
check("unknown npc returns null", dialog(farmer, "nobody", 3) === null);
check("wise_oak returns null", dialog(farmer, "wise_oak", 3) === null);
check("profession not in table returns null", dialog(makePlayer(["unknown"], false), "banker", 3) === null);

__rolls = [0.5];
check("65% branch (roll 0.5) returns null", dialog(farmer, "banker", 3) === null);
__rolls = [0.349, 0.0, 0.0];
check("roll just under 0.35 returns a line", dialog(farmer, "banker", 3) === "banker_profession_farmer_0");
__rolls = [0.1, 0.0, 0.1];
check("single profession picks farmer, n 0", dialog(farmer, "banker", 0) === "banker_profession_farmer_0");
__rolls = [0.1, 0.9, 0.6];
var two = makePlayer(["farmer", "cook"], false);
check("two professions pick cook with n 1", dialog(two, "banker", 5) === "banker_profession_cook_1");
__rolls = [0.1, 0.0, 0.1];
check("n is 0 for low roll", dialog(two, "banker", 5) === "banker_profession_farmer_0");
__rolls = [0.1, 0.0, 0.1];
var wrong = dialog(makePlayer(["farmer"], false), "librarian", 2);
check("npc id is used in the returned id", wrong === "librarian_profession_farmer_0");

var before = LOGS.length;
var broken = { profs: ["farmer"], isFake: function () { throw new Error("boom"); } };
check("error path returns null", dialog(broken, "banker", 3) === null);
check("error path logs an error", LOGS.length > before && LOGS[LOGS.length - 1].indexOf("town line failed") >= 0);
__rolls = [];

// The partner that comes with the profession.
var maria = makePlayer(["rancher"], false);
check("partner of the rancher is Maria", global.professionPartner(maria) === "shepherd");
check("no profession, no partner", global.professionPartner(makePlayer([], false)) === null);
check("first talk says the start line", dialog(maria, "shepherd", 0, 0) === "shepherd_romance_rancher_start_0");
__rolls = [0.69, 0.0];
check("0 and 1 heart are low", dialog(maria, "shepherd", 1, 0) === "shepherd_romance_rancher_low_0");
__rolls = [0.0, 0.0];
check("the same line is not said twice in a row", dialog(maria, "shepherd", 1, 0) === "shepherd_romance_rancher_low_1");
__rolls = [0.0, 0.0];
check("2 and 3 hearts are mid", dialog(maria, "shepherd", 3, 0) === "shepherd_romance_rancher_mid_0");
__rolls = [0.0, 0.99];
check("4 and 5 hearts are high", dialog(maria, "shepherd", 5, 0) === "shepherd_romance_rancher_high_3");
__rolls = [0.7, 0.9];
check("above the chance the usual talk stays", dialog(maria, "shepherd", 5, 0) === null);
__rolls = [0.0];
check("talk that denies the bond is replaced", dialog(maria, "shepherd", 4, 4) === "shepherd_romance_rancher_high_0");
__rolls = [0.0, 0.0, 0.0];
check("other villagers never speak as partners", dialog(maria, "fisher", 5, 0) === "fisher_profession_rancher_0");
maria.profs = ["farmer", "rancher", "cook"];
check("more professions keep the first partner", global.professionBackground(maria) === "rancher");
maria.profs = [];
check("without professions the past is blank", global.professionBackground(maria) === null);
maria.profs = ["cook"];
check("a new contract brings a new partner", global.professionPartner(maria) === "trader");
check("and their own start line", dialog(maria, "trader", 2, 0) === "trader_romance_cook_start_0");
__rolls = [];

// The supplies shop each partner runs, chosen in a menu.
var shopMenu = global.professionShopDialog;
check("no profession, no supplies menu", shopMenu(makePlayer([], false), "shepherd") === null);
check("Maria offers the ranch supplies", shopMenu(makePlayer(["rancher"], false), "shepherd") === "shepherd_profession_shop_rancher");
check("Maria offers both to who holds both", shopMenu(makePlayer(["rancher", "farmer"], false), "shepherd") === "shepherd_profession_shop_farmer_rancher");
check("Haruna offers the fishing supplies", shopMenu(makePlayer(["fisher"], false), "fisher") === "fisher_profession_shop_fisher");
check("Ace offers the winery supplies", shopMenu(makePlayer(["winemaker"], false), "carpenter") === "carpenter_profession_shop_winemaker");
check("a second profession counts too", shopMenu(makePlayer(["farmer", "cook"], false), "trader") === "trader_profession_shop_cook");
check("other villagers have no supplies menu", shopMenu(makePlayer(["rancher"], false), "fisher") === null);
check("Aiden offers the forge supplies", shopMenu(makePlayer(["blacksmith"], false), "blacksmith") === "blacksmith_profession_shop_blacksmith");
check("Haruna offers both to who holds both", shopMenu(makePlayer(["fisher", "scavenger"], false), "fisher") === "fisher_profession_shop_fisher_scavenger");
var chatter = global.townChatterNumber;
check("the crush talk stays for the others", chatter(makePlayer(["cook"], false), "blacksmith", 5, 9, 14) === 9);
check("a blacksmith hears the next talk", chatter(makePlayer(["blacksmith"], false), "blacksmith", 5, 9, 14) === 10 && chatter(makePlayer(["blacksmith"], false), "blacksmith", 5, 13, 14) === 0 && chatter(makePlayer(["blacksmith"], false), "market", 1, 10, 11) === 0);
check("other talks do not change", chatter(makePlayer(["blacksmith"], false), "blacksmith", 5, 3, 14) === 3 && chatter(makePlayer(["blacksmith"], false), "fisher", 5, 9, 14) === 9);
check("a trade without a shop has no menu", shopMenu(makePlayer(["cook"], false), "blacksmith") === null);
