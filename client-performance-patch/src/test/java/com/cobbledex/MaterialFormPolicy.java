package com.cobbledex;

/** Stands in for CobbleDex's class of this name, with a method that keeps Java busy. */
public final class MaterialFormPolicy {
    private MaterialFormPolicy() {}

    public static long decisionFor(long number) {
        for (int i = 0; i < 1000; i++) number = number * 31 + i;
        return number;
    }
}
