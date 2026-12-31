package com.pipinha.skybound.npc.client;

import java.util.Arrays;
import net.minecraft.util.Mth;

/** A value that goes from key to key along a cycle. Each key says how the way into it moves. */
public final class Curve {
    /** The same four as the emotes in tools/pack_tools/gen_chat_emotes.py. */
    public enum Ease {
        /** Starts and ends gently. */
        SOFT,
        /** Accelerates into a hit. */
        IN,
        /** Leaves fast and settles. */
        OUT,
        /** Goes a little past the key and comes back. */
        BACK;

        float at(float t) {
            float rest = t - 1.0F;
            return switch (this) {
                case SOFT -> t * t * (3.0F - 2.0F * t);
                case IN -> t * t * t;
                case OUT -> 1.0F + rest * rest * rest;
                case BACK -> 1.0F + 2.7F * rest * rest * rest + 1.7F * rest * rest;
            };
        }
    }

    private final float length;
    private float[] times = {0.0F};
    private float[] values;
    private Ease[] eases = {Ease.SOFT};

    /** A cycle of this many ticks. End it with a key of the first value, or it jumps. */
    public Curve(float length, float first) {
        this.length = length;
        this.values = new float[] {first};
    }

    public Curve to(float time, float value, Ease ease) {
        int size = this.times.length;
        this.times = Arrays.copyOf(this.times, size + 1);
        this.values = Arrays.copyOf(this.values, size + 1);
        this.eases = Arrays.copyOf(this.eases, size + 1);
        this.times[size] = time;
        this.values[size] = value;
        this.eases[size] = ease;
        return this;
    }

    public Curve to(float time, float value) {
        return this.to(time, value, Ease.SOFT);
    }

    public float at(float time) {
        float now = Mth.positiveModulo(time, this.length);
        for (int i = 1; i < this.times.length; i++) {
            if (now < this.times[i]) {
                float t = (now - this.times[i - 1]) / (this.times[i] - this.times[i - 1]);
                return Mth.lerp(this.eases[i].at(t), this.values[i - 1], this.values[i]);
            }
        }
        return this.values[this.values.length - 1];
    }
}
