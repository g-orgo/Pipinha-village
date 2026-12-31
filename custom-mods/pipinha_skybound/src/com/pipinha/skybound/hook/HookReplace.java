package com.pipinha.skybound.hook;

/** Implemented by the ReHooked hook entity: a shot fired without Shift takes over once it lands. */
public interface HookReplace {
    void pipinha$setReplaceOnCatch(boolean replace);

    boolean pipinha$replacesOnCatch();
}
