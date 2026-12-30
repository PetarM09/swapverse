package rs.swapverse.core.probe.web;

import java.util.Map;

/** Which services answered and after how many milliseconds; complete if all of them did. */
public record ProbeResponse(boolean complete, Map<String, Long> answeredAfterMillis) {}
