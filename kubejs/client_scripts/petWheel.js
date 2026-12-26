// Client side of the pet command wheel: forwards the server packets to the Java wheel and mark HUD.
// The Java classes are loaded lazily, on the first packet, and a failed load is logged once.

const PET_WHEEL_CLASS = "com.pipinha.curiosfix.client.wheel.PetWheel";
const PET_MARKS_CLASS = "com.pipinha.curiosfix.client.wheel.PetMarks";

let petWheelJava = null;
let petMarksJava = null;
let petWheelLoadFailed = false;

const loadPetWheelClass = (name) => {
  try {
    return Java.loadClass(name);
  } catch (err) {
    if (!petWheelLoadFailed) {
      petWheelLoadFailed = true;
      console.error(`[petWheel] could not load ${name}: ${err}`);
    }
    return null;
  }
};

NetworkEvents.dataReceived("society.pet_wheel", (e) => {
  if (!petWheelJava) petWheelJava = loadPetWheelClass(PET_WHEEL_CLASS);
  if (!petWheelJava) return;
  petWheelJava.receiveState(
    String(e.data.getString("uuid")),
    Number(e.data.getInt("hearts")),
    Number(e.data.getInt("mode"))
  );
});

NetworkEvents.dataReceived("society.pet_mark", (e) => {
  if (!petMarksJava) petMarksJava = loadPetWheelClass(PET_MARKS_CLASS);
  if (!petMarksJava) return;
  petMarksJava.set(Number(e.data.getInt("id")), Boolean(e.data.getBoolean("on")));
});
