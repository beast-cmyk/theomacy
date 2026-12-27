package com.theomachy.god;

/** One power: the clip the player's body plays, the tick of it at which the power goes off, what it costs, and how long before it can be used again. */
public record Power(String clip, int strike, int cost, int again, Use begin, Use use) {
    public interface Use {
        void go(Cast c);
    }

    static Power of(String clip, int strike, int cost, int again, Use use) {
        return new Power(clip, strike, cost, again, null, use);
    }

    static Power of(String clip, int strike, int cost, int again, Use begin, Use use) {
        return new Power(clip, strike, cost, again, begin, use);
    }
}
