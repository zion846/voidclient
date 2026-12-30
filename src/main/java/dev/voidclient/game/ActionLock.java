package dev.voidclient.game;

/** Stops two modules rotating or interacting in the same tick. */
public final class ActionLock {
    private static boolean taken;

    private ActionLock() {
    }

    public static void reset() {
        taken = false;
    }

    public static boolean isFree() {
        return !taken;
    }

    public static void claim() {
        taken = true;
    }
}
