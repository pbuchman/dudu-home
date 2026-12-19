package com.pbuchman.duduhome;

import com.pbuchman.duduhome.automation.HomeAction;
import com.pbuchman.duduhome.automation.HomeActions;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Exercises ownership only; no phone, Bluetooth, cloud transport or GPS configuration. */
final class ActionLeaseChecks {
    static void run() throws Exception {
        var previous = HomeActions.tryAcquire(11, HomeAction.CLEANING);
        check(previous != null && HomeActions.busyAttempt() == 11, "first routine owns the shared resource");
        previous.close(); previous.close();
        check(!HomeActions.busy() && HomeActions.busyAttempt() == 0, "double cleanup is inert");
        var current = HomeActions.tryAcquire(12, HomeAction.GATE);
        try {
            check(current != null && HomeActions.busyAction().equals("GATE"), "next action owns the resource");
            previous.close();
            check(HomeActions.busyAttempt() == 12 && HomeActions.tryAcquire(13, HomeAction.CLEANING) == null,
                    "late routine callback cannot release a newer gate lease");
        } finally { if (current != null) current.close(); }
        var winner = new AtomicReference<HomeActions.ActionLease>(); var starts = new AtomicInteger();
        var ready = new CountDownLatch(2); var race = new CountDownLatch(1); var bothDone = new CountDownLatch(2);
        Thread manual = new Thread(() -> contest(ready, race, bothDone, 21, HomeAction.MOP, starts, winner), "synthetic-manual-lease");
        Thread automatic = new Thread(() -> contest(ready, race, bothDone, 22, HomeAction.CLEANING, starts, winner), "synthetic-auto-lease");
        manual.start(); automatic.start();
        try {
            check(ready.await(3, TimeUnit.SECONDS), "both synthetic contenders ready"); race.countDown();
            check(bothDone.await(3, TimeUnit.SECONDS) && starts.get() == 1 && HomeActions.busy(),
                    "concurrent manual and automatic admission give exactly one owner");
        } finally { race.countDown(); if (winner.get() != null) winner.get().close(); }
        check(!HomeActions.busy() && HomeActions.busyAction().equals("NONE"), "only winning owner released");
    }
    private static void contest(CountDownLatch ready, CountDownLatch race, CountDownLatch bothDone, long id,
            HomeAction action, AtomicInteger starts, AtomicReference<HomeActions.ActionLease> winner) {
        ready.countDown();
        try {
            if (!race.await(3, TimeUnit.SECONDS)) return;
            var lease = HomeActions.tryAcquire(id, action);
            if (lease != null) { starts.incrementAndGet(); winner.set(lease); }
        } catch (InterruptedException stopped) { Thread.currentThread().interrupt(); }
        finally { bothDone.countDown(); }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
