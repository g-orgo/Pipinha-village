// priority: 9999
console.info("[SOCIETY] 000_perf_timer.js loaded");

// Times the scripts that run all the time. pipinha_society adds the time up and only writes it to the log, as
// [perfWatch], when the game is slow or a script passes its limit.
// Usage: ServerEvents.tick(global.timed("name", (e) => { ... })). Without the mod the function comes back untouched.
let $PerfWatch = null;
try {
  $PerfWatch = Java.loadClass("com.pipinha.society.ram.PerfWatch");
} catch (err) {
  console.warn(`[perfWatch] scripts are not timed: ${err}`);
}

global.timed = (name, fn) => {
  if (!$PerfWatch) return fn;
  return (a, b, c, d, e, f) => {
    let start = $PerfWatch.now();
    try {
      return fn(a, b, c, d, e, f);
    } finally {
      $PerfWatch.script(name, $PerfWatch.now() - start);
    }
  };
};
