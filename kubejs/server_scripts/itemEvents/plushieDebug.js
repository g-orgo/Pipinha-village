console.info("[SOCIETY] plushieDebug.js loaded");

ItemEvents.entityInteracted('etcetera:wrench', (e) => {
    global.plushieTraits.forEach((trait, index) => {
        e.player.give(global.makePlushieItem('perfectplushies:adv_duck_plushie', 3, `{affection:4,animal:{type:"${e.target.type}"},quest_id:1,type:${index}}`))
    })
});
