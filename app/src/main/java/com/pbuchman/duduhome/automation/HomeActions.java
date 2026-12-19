package com.pbuchman.duduhome.automation;

import com.pbuchman.duduhome.config.PrivateImport;
import com.pbuchman.duduhome.gate.GateNumberStore;
import com.pbuchman.duduhome.ui.MainActivity;
import com.pbuchman.duduhome.diagnostics.Diagnostics;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import java.lang.ref.WeakReference;
import java.util.UUID;
import android.os.Handler;
import android.os.Looper;
import static com.pbuchman.duduhome.automation.DetectionProgress.*;

/** Explicit event mapping and one ephemeral, internal UI request. No persisted call queue. */
public final class HomeActions {
    public static final String ACTION = "com.pbuchman.duduhome.HOME_ACTION";
    private static String pendingToken;
    private static long pendingSince;
    private static HomeAction pendingAction;
    private static long pendingAttempt;
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Runnable schedulingListener;
    private static Runnable configurationListener;
    private static java.util.function.LongFunction<Runnable> gateSuccessListener;
    public static void setGateSuccessListener(java.util.function.LongFunction<Runnable> listener) { gateSuccessListener = listener; }
    public static void clearGateSuccessListener(java.util.function.LongFunction<Runnable> listener) {
        if (gateSuccessListener == listener) gateSuccessListener = null;
    }
    public static Runnable gateSuccessCallback(long attempt) {
        return gateSuccessListener == null ? () -> { } : gateSuccessListener.apply(attempt);
    }
    public static void setConfigurationListener(Runnable listener) { configurationListener = listener; }
    public static void clearConfigurationListener(Runnable listener) {
        if (configurationListener == listener) configurationListener = null;
    }
    public static void configurationChanged() { if (configurationListener != null) configurationListener.run(); }
    public static void setSchedulingListener(Runnable listener) { schedulingListener = listener; }
    public static void clearSchedulingListener(Runnable listener) { if (schedulingListener == listener) schedulingListener = null; }
    public static void schedulingChanged() {
        handler.post(() -> {
            if (schedulingListener != null) schedulingListener.run();
            MainActivity activity = visible.get();
            if (activity != null) activity.onActionAvailabilityChanged();
        });
    }
    public record Request(HomeAction action, long attempt) { }
    /** Process-local ownership of the shared action resource until its own executor cleans up. */
    public static final class ActionLease implements AutoCloseable {
        private final long attempt;
        private final HomeAction action;
        private ActionLease(long attempt, HomeAction action) { this.attempt = attempt; this.action = action; }
        @Override public void close() { release(this); }
    }
    private static ActionLease activeLease;
    public static synchronized ActionLease tryAcquire(long attempt, HomeAction action) {
        if (activeLease != null) return null;
        activeLease = new ActionLease(attempt, action);
        schedulingChanged();
        return activeLease;
    }
    private static synchronized void release(ActionLease requested) {
        if (activeLease != requested) return;
        activeLease = null;
        schedulingChanged();
    }
    public static synchronized long busyAttempt() { return activeLease == null ? 0 : activeLease.attempt; }
    public static synchronized String busyAction() {
        return activeLease == null || activeLease.action == null ? "NONE" : activeLease.action.name();
    }
    public static synchronized boolean busy() { return activeLease != null; }
    private static WeakReference<MainActivity> visible = new WeakReference<>(null);
    private static WeakReference<MainActivity> screen = new WeakReference<>(null);

    public static void visible(MainActivity activity) { visible = new WeakReference<>(activity); screen = new WeakReference<>(activity); schedulingChanged(); }
    public static void hidden(MainActivity activity) { if (visible.get() == activity) visible.clear(); schedulingChanged(); }
    public static MainActivity visibleActivity() { return visible.get(); }

    public static boolean allowsExternalLaunch() {
        MainActivity activity = screen.get();
        boolean pending = pendingToken != null && SystemClock.elapsedRealtime() - pendingSince < 5000;
        return !busy() && !pending && (activity == null || activity.allowsExternalLaunch());
    }

    /** Diagnostic observation only; never relaxes the existing launch predicates. */
    public static String launchBlocker(boolean media) {
        if (busy()) {
            long owner=busyAttempt();
            boolean active = ProgressBus.snapshot().stream().anyMatch(s -> (owner==0 || s.id()==owner) && !ProgressModel.terminal(s.phase())
                    && s.phase() != Phase.CANCELLING && (s.phase() == Phase.STARTED || s.phase() == Phase.ACCEPTED));
            return active ? "ACTIVE_OPERATION" : "RESOURCE_CLEANUP";
        }
        if (pendingToken != null && SystemClock.elapsedRealtime()-pendingSince<5000) return "UI_REQUEST_PENDING";
        MainActivity activity=screen.get();
        if (activity!=null && !activity.allowsExternalLaunch()) return "PRESENTATION_BUSY";
        activity=visible.get();
        if (media && activity!=null && !activity.isFinishing() && !activity.isDestroyed()) return "MENU_VISIBLE";
        return "NONE";
    }

    public static boolean callsGate(HomeEvent event) {
        return event == HomeEvent.DEPARTURE_STARTED || event == HomeEvent.RETURN_APPROACH;
    }
    public static boolean allowsMediaLaunch() {
        MainActivity activity = visible.get();
        return allowsExternalLaunch() && (activity == null || activity.isFinishing() || activity.isDestroyed());
    }

    public static void dispatch(Context context, HomeEvent event) {
        if (!callsGate(event)) return;
        long attempt = ProgressBus.request(context, ProgressBus.kind(event));
        dispatchReserved(context, event, attempt);
    }

    /** Pending work is in RAM; the executor commits immediately before its command. */
    public static void dispatchReserved(Context context, HomeEvent event, long attempt) {
        if (!callsGate(event)) return;
        dispatchReserved(context, HomeAction.GATE, attempt);
    }
    public static void dispatchReserved(Context context, HomeAction action, long attempt) {
        if (ProgressBus.cancelled(attempt) || action == HomeAction.MOP) return;
        if (busy() || PrivateImport.pending(context)) { skip(context, attempt, Reason.BUSY_OR_MAINTENANCE, "SKIP_" + action + "_BUSY_OR_MAINTENANCE"); return; }
        if (action == HomeAction.GATE) {
            GateNumberStore store = new GateNumberStore(context);
            if (store.read() == null) { skip(context, attempt, Reason.NO_NUMBER, "SKIP_GATE_NO_NUMBER"); return; }
            if (store.cooldownRemainingMillis() > 0) { skip(context, attempt, Reason.COOLDOWN, "SKIP_GATE_COOLDOWN"); return; }
        }
        Diagnostics.recordAttempt(context, attempt, "DISPATCH_" + action);
        MainActivity activity = visible.get();
        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            ProgressBus.update(context, attempt, Phase.ACCEPTED, Reason.NONE);
            activity.automaticAction(action, attempt);
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (pendingToken != null && now - pendingSince < 5000) { skip(context, attempt, Reason.UI_BUSY, "SKIP_ACTION_PENDING"); return; }
        expirePending(context);
        pendingToken = UUID.randomUUID().toString();
        pendingAction = action;
        pendingSince = now;
        pendingAttempt = attempt;
        String token = pendingToken;
        Context app = context.getApplicationContext();
        handler.postDelayed(() -> { if (token.equals(pendingToken)) { expirePending(app); schedulingChanged(); } }, 5000);
        try {
            context.startActivity(new Intent(context, MainActivity.class).setAction(ACTION)
                    .putExtra("request_token", pendingToken).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException ignored) { pendingToken = null; skip(context, attempt, Reason.UI_UNAVAILABLE, "ACTION_UI_START_DENIED"); }
    }

    private static void skip(Context context, long id, Reason reason, String category) {
        Diagnostics.recordAttempt(context, id, category); ProgressBus.update(context, id, Phase.SKIPPED, reason);
    }
    private static void expirePending(Context context) {
        if (pendingToken != null && SystemClock.elapsedRealtime() - pendingSince >= 5000) {
            pendingToken = null;
            skip(context, pendingAttempt, Reason.UI_UNAVAILABLE, "ACTION_UI_EXPIRED");
        }
    }

    public static boolean consume(Intent intent) {
        boolean valid = ACTION.equals(intent.getAction()) && pendingToken != null
                && pendingToken.equals(intent.getStringExtra("request_token"))
                && SystemClock.elapsedRealtime() - pendingSince < 5000 && !ProgressBus.cancelled(pendingAttempt);
        if (valid) pendingToken = null;
        return valid;
    }
    public static void cancelPending(Context context, Reason reason, long ownerAttempt) {
        if (pendingToken == null || pendingAttempt != ownerAttempt) return;
        pendingToken = null;
        ProgressBus.update(context, pendingAttempt, Phase.SKIPPED, reason);
    }
    public static HomeAction consumeAction(Intent intent) { return consume(intent) ? pendingAction : null; }
    public static Request consumeRequest(Context context, Intent intent) {
        expirePending(context);
        if (!consume(intent)) return null;
        ProgressBus.update(context, pendingAttempt, Phase.ACCEPTED, Reason.NONE);
        return new Request(pendingAction, pendingAttempt);
    }
}
