package com.pbuchman.duduhome;

import com.pbuchman.duduhome.automation.HomeAction;
import com.pbuchman.duduhome.automation.HomeActions;

/** Synthetic reservation holder for existing emulator fixtures, never used by the app. */
public final class SyntheticActionLock {
    private static HomeActions.ActionLease simulation;
    private SyntheticActionLock() { }
    public static boolean begin() { return begin(0, null); }
    public static synchronized boolean begin(long attempt, HomeAction action) {
        if (simulation != null) return false;
        simulation = HomeActions.tryAcquire(attempt, action);
        return simulation != null;
    }
    public static synchronized void end() {
        if (simulation == null) return;
        var own = simulation;
        simulation = null;
        own.close();
    }
}
