package com.pipinha.skybound.stamina;

import com.alrex.parcool.api.stamina.AbstractLocalStamina;
import com.alrex.parcool.api.stamina.IReadableStamina;
import com.alrex.parcool.common.Parkourability;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import tictim.paraglider.api.stamina.Stamina;

/**
 * Paraglider stamina that has no value of its own: it reads and spends the ParCool bar.
 * ParCool keeps the real value on the owner's client and sends it to the server, so only the
 * local client instance changes it. The server and the other clients just read the synced copy.
 */
final class ParCoolBackedStamina implements Stamina {
    /** A full bar is 2000 in ParCool and 1000 in Paraglider. Keeps the gliding time of a full bar. */
    static final double PARCOOL_PER_PARAGLIDER = 2.0;

    private static final Logger LOGGER = LogUtils.getLogger();

    private final Player player;
    /** Enduring Elixir reserve, in Paraglider units. Gliding spends it before the shared bar. */
    private double reserve;
    private boolean dirty;
    private boolean logged;

    ParCoolBackedStamina(Player player) {
        this.player = player;
    }

    private IReadableStamina shared() {
        Parkourability parkourability = Parkourability.get(player);
        return parkourability == null ? null : parkourability.getStamina();
    }

    private AbstractLocalStamina local() {
        return shared() instanceof AbstractLocalStamina local ? local : null;
    }

    @Override
    public double stamina() {
        IReadableStamina shared = shared();
        return shared == null ? 0.0 : shared.value() / PARCOOL_PER_PARAGLIDER;
    }

    @Override
    public double maxStamina() {
        IReadableStamina shared = shared();
        return shared == null ? 0.0 : shared.max() / PARCOOL_PER_PARAGLIDER;
    }

    @Override
    public boolean isDepleted() {
        IReadableStamina shared = shared();
        return shared != null && shared.isExhausted();
    }

    /** ParCool decides when the bar is exhausted and when it has recovered. */
    @Override
    public void setDepleted(boolean depleted, boolean silent) {
    }

    /** Paraglider only sets the value to fill or clamp its own bar, which ParCool already does. */
    @Override
    public void setStamina(double stamina, boolean silent) {
    }

    @Override
    public double extraStamina() {
        return reserve;
    }

    @Override
    public void setExtraStamina(double extraStamina, boolean silent) {
        if (local() != null) {
            reserve = Math.max(0.0, extraStamina);
        }
    }

    @Override
    public boolean isDirty() {
        return dirty;
    }

    @Override
    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    /** Silent gains are Paraglider's passive recovery; ParCool has its own. Elixirs are not silent. */
    @Override
    public double giveStamina(double amount, boolean simulate, boolean silent) {
        if (silent || !Double.isFinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        double given = Math.min(amount, Math.max(0.0, maxStamina() - stamina()));
        AbstractLocalStamina local = local();
        if (!simulate && local != null && given > 0.0) {
            local.recover(given * PARCOOL_PER_PARAGLIDER);
        }
        return given;
    }

    @Override
    public double takeStamina(double amount, boolean simulate, boolean ignoreDepletion, boolean takeBaseStamina,
            boolean takeExtraStamina, boolean silent) {
        if (!Double.isFinite(amount) || amount <= 0.0 || isDepleted() && !ignoreDepletion) {
            return 0.0;
        }
        double fromReserve = takeExtraStamina ? Math.min(reserve, amount) : 0.0;
        double fromBar = takeBaseStamina ? Math.min(stamina(), amount - fromReserve) : 0.0;
        AbstractLocalStamina local = local();
        if (!simulate && local != null) {
            reserve -= fromReserve;
            if (fromBar > 0.0) {
                local.consume(fromBar * PARCOOL_PER_PARAGLIDER);
                if (!logged) {
                    logged = true;
                    LOGGER.info("[sharedStamina] paraglider is spending the ParCool bar: {} / {}",
                            local.value(), local.max());
                }
            }
        }
        return fromReserve + fromBar;
    }

    @Override
    public boolean renderStaminaWheel() {
        return false;
    }

    /** Gliding is paid for once, on the owner's client. */
    @Override
    public boolean updateWithDefaultLogic(boolean client) {
        return local() != null;
    }

    /** The server only has the copy ParCool sent it, so its values never overwrite the client. */
    @Override
    public void syncProperties(double stamina, double extraStamina, boolean depleted) {
    }
}
