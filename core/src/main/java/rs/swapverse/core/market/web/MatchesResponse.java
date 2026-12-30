package rs.swapverse.core.market.web;

import java.util.List;

/** How many listings fit, by level, and the best of them. At most 1000 are counted. */
public record MatchesResponse(int total, int excellent, int good, int weak, int byCourier, List<MatchResponse> best) {}
