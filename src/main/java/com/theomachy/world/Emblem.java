package com.theomachy.world;

import com.theomachy.god.God;

/** Each god's sign, small enough to be laid in blocks. */
final class Emblem {
    interface Dot {
        void at(int x, int y);
    }

    private static final String[][] ALL = {
        { "...#.", "..##.", ".###.", "..##.", "..#..", ".#..." }, // a thunderbolt
        { "#.#.#", "#.#.#", "#####", "..#..", "..#..", "..#.." }, // a trident
        { "#...#", "#...#", "#####", "..#..", "..#..", "..#.." }, // a bident
        { "#.#.#", "#####", "#.#.#", "#####" }, // a crown
        { "..#..", "#.#.#", ".###.", "#.#.#", ".###.", "..#.." }, // an ear of wheat
        { "#...#", "#####", "#.#.#", "#####", ".###.", "..#.." }, // an owl
        { "#.#.#", ".###.", "#####", ".###.", "#.#.#" }, // the sun
        { ".###.", "##...", "#....", "##...", ".###." }, // the moon
        { "..#..", "..#..", "..#..", "..#..", "#####", "..#.." }, // a sword
        { ".#.#.", "#####", "#####", ".###.", "..#.." }, // a heart
        { "#####", "#####", "..#..", "..#..", "..#.." }, // a hammer
        { "#.#.#", ".###.", "..#..", ".###.", "..#..", "..#.." }, // the staff
        { "#####", "#####", ".###.", "..#..", "..#..", ".###." }, // a cup
        { "..#..", ".##..", ".###.", "#####", ".###." } }; // a flame

    static void draw(God g, int scale, Dot o) {
        String[] s = ALL[g.ordinal()];
        for (int r = 0; r < s.length; r++) {
            for (int c = 0; c < 5; c++) {
                if (s[r].charAt(c) == '#') {
                    for (int i = 0; i < scale; i++) {
                        for (int j = 0; j < scale; j++) {
                            o.at((c - 2) * scale + i, (s.length - 1 - r) * scale + j - (scale == 1 ? 1 : 2));
                        }
                    }
                }
            }
        }
    }

    private Emblem() {
    }
}
