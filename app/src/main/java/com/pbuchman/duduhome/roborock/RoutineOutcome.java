package com.pbuchman.duduhome.roborock;

import com.pbuchman.duduhome.automation.DetectionProgress.Phase;
import com.pbuchman.duduhome.automation.DetectionProgress.Reason;

/** Immutable transport/admission evidence for one attempt. No configuration or location. */
public record RoutineOutcome(long attempt, RoutineExecution.Mode mode, RoborockClient.Result result,
        Phase phase, Reason reason, boolean admitted) { }
