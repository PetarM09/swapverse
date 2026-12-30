package rs.swapverse.messages;

import java.util.List;
import java.util.Map;

/**
 * The answer to {@link MatchQuery}.
 *
 * @param byCourier how many of them are too far to go for, but can be sent
 * @param best      the best ones, as many as were asked for
 */
public record MatchResult(int total, Map<MatchLevel, Integer> levels, int byCourier, List<Match> best) {}
