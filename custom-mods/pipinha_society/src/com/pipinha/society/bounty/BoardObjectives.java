package com.pipinha.society.bounty;

import java.util.List;
import java.util.Set;

/** A bounty board that knows which pool entries it may ask for (kubejs updateBountyBoard.js writes them). */
public interface BoardObjectives {

    /** Pool entry ids; an id listed twice weighs double. Empty while nobody has opened the board. */
    List<String> society$objectives();

    /** Contents of the villager gifts asked by the papers already posted: one paper per villager. */
    Set<String> society$postedGifts();
}
