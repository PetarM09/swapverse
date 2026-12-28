package rs.swapverse.core.probe;

import java.util.Map;

/** Which services answered and after how many milliseconds; complete if all of them did. */
public record ProbeResult(boolean complete, Map<String, Long> answeredAfterMillis) {}
