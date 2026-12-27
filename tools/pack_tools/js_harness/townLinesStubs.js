// Stubs for kubejs/startup_scripts/professions/townLines.js run outside the game.
var OUT = [];
var RESULT = 0;
function check(name, ok) {
	if (!ok) RESULT++;
	OUT.push((ok ? 'OK   ' : 'FAIL ') + name);
}
var LOGS = [];
var console = {
	info: function (msg) { LOGS.push('info: ' + msg); },
	error: function (msg) { LOGS.push('error: ' + msg); }
};
var global = {};
global.professionIds = ["farmer", "rancher", "fisher", "winemaker", "cook", "blacksmith", "scavenger"];
// Player profession ownership is read from player.profs in the tests.
global.hasProfession = function (player, id) { return player.profs.indexOf(id) >= 0; };
// Scripted Math.random: tests set __rolls to a list of values, default 0.5.
var __rolls = [];
Math.random = function () { return __rolls.length ? __rolls.shift() : 0.5; };
function makePlayer(profs, fake) {
	var data = {};
	return {
		profs: profs, username: "Tester", isFake: function () { return !!fake; },
		persistentData: {
			getString: function (k) { return data[k] || ""; },
			putString: function (k, v) { data[k] = v; },
			remove: function (k) { delete data[k]; }
		}
	};
}
