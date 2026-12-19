package com.pbuchman.duduhome.roborock;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.pbuchman.duduhome.automation.DailyCleaning;
import com.pbuchman.duduhome.automation.HomeAction;
import com.pbuchman.duduhome.automation.ProgressBus;
import com.pbuchman.duduhome.diagnostics.Diagnostics;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import static com.pbuchman.duduhome.automation.DetectionProgress.*;

/** One worker, one transport admission and one terminal outcome. The screen only observes. */
public final class RoutineExecution {
    public enum Mode {
        AUTO_DEPARTURE(HomeAction.CLEANING), MANUAL_CLEANING(HomeAction.CLEANING), MANUAL_MOP(HomeAction.MOP);
        final HomeAction action;
        Mode(HomeAction action) { this.action = action; }
        public boolean automatic() { return this == AUTO_DEPARTURE; }
    }
    public interface Presentation {
        void result(RoutineOutcome outcome);
        void cancelling();
        void cancelled();
    }

    private final Context app;
    private final Mode mode;
    private final long attempt;
    private final RoborockClient client;
    private final RoborockCredentials selected;
    private final BooleanSupplier claimSend;
    private final Runnable rejectCredentials;
    private final Runnable releaseTransport;
    private final Executor worker;
    private final ScheduledExecutorService timer;
    private final LongSupplier day;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Presentation presentation;
    private boolean started, decided, cancelRequested, admitted, cleaned;

    public RoutineExecution(Context context, Mode mode, long attempt, RoborockCredentials selected,
            BooleanSupplier claimSend, Runnable rejectCredentials, Runnable releaseTransport) {
        this(context, mode, attempt, selected, new RoborockClient(), claimSend, rejectCredentials, releaseTransport,
                task -> new Thread(task, "RoborockRoutine").start(), Executors.newSingleThreadScheduledExecutor(), DailyCleaning::day);
    }
    RoutineExecution(Context context, Mode mode, long attempt, RoborockCredentials selected, RoborockClient client,
            BooleanSupplier claimSend, Runnable rejectCredentials, Runnable releaseTransport, Executor worker,
            ScheduledExecutorService timer, LongSupplier day) {
        this.app = context.getApplicationContext(); this.mode = mode; this.attempt = attempt;
        this.selected = selected; this.client = client; this.claimSend = claimSend;
        this.rejectCredentials = rejectCredentials; this.releaseTransport = releaseTransport;
        this.worker = worker; this.timer = timer; this.day = day;
    }
    public void start(Presentation listener) {
        synchronized (this) {
            if (started) throw new IllegalStateException("Routine already started");
            started = true;
            presentation = listener;
        }
        ProgressBus.onCancel(attempt, this::cancel);
        timer.schedule(this::timeout, 20, TimeUnit.SECONDS);
        worker.execute(this::run);
    }
    /** A disappearing Activity cannot finish or release the transport. */
    public void detachPresentation() { presentation = null; }

    private void run() {
        try {
            if (ProgressBus.cancelled(attempt)) return;
            ProgressBus.update(app, attempt, Phase.STARTED, Reason.NONE);
            RoborockClient.Result result = client.execute(selected, this::admit);
            if (result == RoborockClient.Result.AUTH_REJECTED) rejectCredentials.run();
            complete(result);
        } finally { finishTransport(); }
    }
    private synchronized boolean admit() {
        if (decided || cancelRequested || admitted || !claimSend.getAsBoolean()) return false;
        admitted = true;
        return true;
    }
    void timeout() {
        complete(RoborockClient.Result.NETWORK_UNKNOWN);
        client.cancelTransport();
    }
    private void complete(RoborockClient.Result result) {
        RoutineOutcome outcome;
        synchronized (this) {
            if (decided || cancelRequested || ProgressBus.cancelled(attempt)) return;
            decided = true;
            boolean unsentAutomatic = mode.automatic() && !admitted;
            Reason reason = !unsentAutomatic ? Reason.NONE : !ProgressBus.admissionOpen(attempt) ? Reason.EXPIRED
                    : !DailyCleaning.available(app, day.getAsLong()) ? Reason.DAILY_LIMIT : Reason.DAILY_LIMIT_OR_STORAGE;
            Phase phase = unsentAutomatic ? Phase.SKIPPED : result == RoborockClient.Result.ACCEPTED ? Phase.SUCCEEDED
                    : result == RoborockClient.Result.NETWORK_UNKNOWN ? Phase.UNKNOWN : Phase.ERROR;
            outcome = new RoutineOutcome(attempt, mode, result, phase, reason, admitted);
        }
        onMain(() -> {
            // Cancel and terminal publication share the model's main-thread order.
            if (ProgressBus.cancelled(attempt)) return;
            ProgressBus.update(app, attempt, outcome.phase(), outcome.reason());
            Diagnostics.recordAttempt(app, attempt, mode.action.name() + "_RESULT_" + result.name());
            Presentation current = presentation;
            if (current != null) current.result(outcome);
        });
    }
    private boolean cancel() {
        boolean alreadyCleaned;
        synchronized (this) {
            cancelRequested = true;
            decided = true;
            alreadyCleaned = cleaned;
        }
        present(Presentation::cancelling);
        timer.shutdownNow();
        client.cancelTransport();
        if (alreadyCleaned) present(Presentation::cancelled);
        return !alreadyCleaned;
    }
    private void finishTransport() {
        // RoborockClient's finally has already run, or its worker failed before opening a connection.
        timer.shutdownNow();
        releaseTransport.run();
        boolean cancelled;
        synchronized (this) {
            cleaned = true;
            cancelled = cancelRequested;
        }
        if (cancelled) {
            ProgressBus.finishCancellation(attempt);
            present(Presentation::cancelled);
        }
    }
    private void present(Consumer<Presentation> render) {
        onMain(() -> {
            Presentation current = presentation;
            if (current != null) render.accept(current);
        });
    }
    private void onMain(Runnable delivery) {
        if (Looper.myLooper() == main.getLooper()) delivery.run();
        else main.post(delivery);
    }
}
