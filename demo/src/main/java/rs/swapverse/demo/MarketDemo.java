package rs.swapverse.demo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import rs.swapverse.graph.adaptive.MatchingRounds;
import rs.swapverse.graph.adaptive.Proposal;
import rs.swapverse.graph.adaptive.Round;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.weight.CompatibilityIndex;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.MarketState;
import rs.swapverse.solver.ortools.CpSatSolver;

/**
 * Demo of the live market in one city: listings arrive, every ten minutes a round proposes the best
 * exchanges among what is fresh, people accept or decline, and the result of every round is written
 * to an HTML page with a map.
 *
 * <pre>
 *   ./mvnw -q install -DskipTests
 *   ./mvnw -q -pl demo exec:java [-Dexec.args="rounds seed output.html"]
 * </pre>
 *
 * The page is written to {@code target/swapverse-demo.html} unless another path is given.
 */
public final class MarketDemo {
    private static final int K = 5;
    private static final Map<Condition, String> CONDITION_NAMES = Map.of(Condition.NEW, "novo",
            Condition.LIKE_NEW, "kao novo", Condition.GOOD, "dobro", Condition.USED, "korišćeno",
            Condition.DAMAGED, "oštećeno");
    private static final int INITIAL_PEOPLE = 120;
    private static final int PEOPLE_PER_ROUND = 10;
    private static final double ACCEPT_PROBABILITY = 0.85;
    private static final LocalTime START = LocalTime.of(9, 0);

    private record Shown(int id, String owner, int ownerId, int category, long valueDinars, String condition,
                         String wants, double lat, double lon, int born) {}

    private record Proposed(int id, List<Integer> cycle, List<Integer> levels) {}

    private record Frame(int round, String time, List<Integer> arrivals, List<Proposed> proposals,
                         Map<Integer, Boolean> outcomes, int fresh, int freshEdges, int candidates, long millis,
                         int listings, int tradedSoFar) {}

    private MarketDemo() {}

    public static void main(String[] args) throws IOException {
        int rounds = args.length > 0 ? Integer.parseInt(args[0]) : 12;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 7;
        Path output = Path.of(args.length > 2 ? args[2] : "target/swapverse-demo.html").toAbsolutePath();

        DemoMarket people = new DemoMarket(seed);
        MarketState market = new MarketState(DemoMarket.parentOf(), CompatibilityIndex.DEFAULT_LIMIT);
        MatchingRounds matching = new MatchingRounds(market, new CpSatSolver(), K, 200, 20, 200_000);
        Map<Integer, Shown> shown = new LinkedHashMap<>();
        Map<Integer, Integer> gone = new HashMap<>();
        List<Frame> frames = new ArrayList<>();
        int traded = 0;

        System.out.printf("SWAPVERSE demo: %d rounds, K = %d, seed %d%n%n", rounds, K, seed);
        for (int round = 0; round < rounds; round++) {
            String time = START.plusMinutes(10L * round).toString();
            Map<Integer, Boolean> outcomes = new LinkedHashMap<>();
            for (Proposal p : new ArrayList<>(matching.openProposals().values())) {
                boolean everyone = p.cycle().vertices().stream().allMatch(v -> people.randomUnit() < ACCEPT_PROBABILITY);
                if (everyone) {
                    p.cycle().vertices().forEach(matching::accept);
                    p.cycle().vertices().forEach(v -> gone.put(v, frames.size()));
                    traded += p.cycle().length();
                } else {
                    matching.decline(p.cycle().vertices().getFirst());
                }
                outcomes.put(p.id(), everyone);
            }
            List<Integer> arrivals = new ArrayList<>();
            for (int i = 0; i < (round == 0 ? INITIAL_PEOPLE : PEOPLE_PER_ROUND); i++) {
                for (DemoMarket.Listing l : people.nextPerson()) {
                    market.add(l.offer(), l.wish());
                    arrivals.add(l.offer().listingId());
                    shown.put(l.offer().listingId(), show(l, round));
                }
            }
            long start = System.nanoTime();
            Round result = matching.run(Budget.of(Duration.ofSeconds(2)));
            long millis = (System.nanoTime() - start) / 1_000_000;
            List<Proposed> proposals = new ArrayList<>();
            for (Proposal p : result.proposals()) {
                List<Integer> c = p.cycle().vertices();
                List<Integer> levels = new ArrayList<>();
                for (int i = 0; i < c.size(); i++) {
                    levels.add(market.level(c.get(i), c.get((i + 1) % c.size())));
                }
                proposals.add(new Proposed(p.id(), c, levels));
            }
            frames.add(new Frame(round, time, arrivals, proposals, outcomes, result.freshListings(), result.freshEdges(),
                    result.candidates(), millis, market.listingCount(), traded));
            long done = outcomes.values().stream().filter(b -> b).count();
            System.out.printf("%s  krug %2d: novih oglasa %3d, svezih %3d + %3d ivica, ciklusa %5d, predloga %2d"
                            + " (duzine %s), obavljeno %d, odbijeno %d, vreme %d ms%n",
                    time, round, arrivals.size(), result.freshListings(), result.freshEdges(), result.candidates(),
                    proposals.size(), proposals.stream().map(p -> String.valueOf(p.cycle().size())).collect(Collectors.joining(",")),
                    done, outcomes.size() - done, millis);
        }

        String html = page(shown, gone, frames, rounds);
        Files.createDirectories(output.getParent());
        Files.writeString(output, html, StandardCharsets.UTF_8);
        System.out.printf("%nUkupno ljudi koji su razmenili predmet: %d%nPrikaz: %s%n", traded, output.toAbsolutePath());
        open(output);
    }

    private static Shown show(DemoMarket.Listing l, int round) {
        String wants = l.wish().categories().stream().sorted().map(c -> DemoMarket.category(c).name())
                .collect(Collectors.joining(", "))
                + " (stanje bar " + CONDITION_NAMES.get(l.wish().minCondition())
                + ", doplata do " + String.format(Locale.ROOT, "%,d", l.wish().maxCashMinor() / 100).replace(',', '.') + " din)";
        return new Shown(l.offer().listingId(), l.owner(), l.offer().ownerId(), l.offer().categoryId(),
                l.offer().valueMinor() / 100, CONDITION_NAMES.get(l.offer().condition()), wants, l.offer().latitude(),
                l.offer().longitude(), round);
    }

    private static String page(Map<Integer, Shown> shown, Map<Integer, Integer> gone, List<Frame> frames, int rounds)
            throws IOException {
        StringBuilder data = new StringBuilder("{\"k\":").append(K).append(",\"groups\":{");
        data.append(DemoMarket.GROUPS.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> "\"" + e.getKey() + "\":" + str(e.getValue())).collect(Collectors.joining(",")));
        data.append("},\"categories\":{");
        data.append(DemoMarket.CATEGORIES.stream()
                .map(c -> "\"" + c.id() + "\":{\"name\":" + str(c.name()) + ",\"group\":" + c.parent() + "}")
                .collect(Collectors.joining(",")));
        data.append("},\"listings\":[");
        data.append(shown.values().stream().map(s -> "{\"id\":" + s.id() + ",\"owner\":" + str(s.owner())
                + ",\"ownerId\":" + s.ownerId() + ",\"cat\":" + s.category() + ",\"value\":" + s.valueDinars()
                + ",\"condition\":" + str(s.condition()) + ",\"wants\":" + str(s.wants()) + ",\"lat\":" + s.lat()
                + ",\"lon\":" + s.lon() + ",\"born\":" + s.born() + ",\"gone\":" + gone.getOrDefault(s.id(), rounds + 1)
                + "}").collect(Collectors.joining(",")));
        data.append("],\"frames\":[");
        data.append(frames.stream().map(f -> "{\"round\":" + f.round() + ",\"time\":" + str(f.time())
                + ",\"arrivals\":" + f.arrivals() + ",\"fresh\":" + f.fresh() + ",\"freshEdges\":" + f.freshEdges()
                + ",\"candidates\":" + f.candidates() + ",\"millis\":" + f.millis() + ",\"listings\":" + f.listings()
                + ",\"tradedSoFar\":" + f.tradedSoFar() + ",\"outcomes\":{"
                + f.outcomes().entrySet().stream().map(e -> "\"" + e.getKey() + "\":" + e.getValue()).collect(Collectors.joining(","))
                + "},\"proposals\":["
                + f.proposals().stream().map(p -> "{\"id\":" + p.id() + ",\"cycle\":" + p.cycle() + ",\"levels\":" + p.levels() + "}")
                        .collect(Collectors.joining(","))
                + "]}").collect(Collectors.joining(",")));
        data.append("]}");
        try (InputStream template = MarketDemo.class.getResourceAsStream("market-demo.html")) {
            if (template == null) {
                throw new IOException("market-demo.html template is missing from the classpath");
            }
            return new String(template.readAllBytes(), StandardCharsets.UTF_8).replace("/*DATA*/null", data.toString());
        }
    }

    private static String str(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static void open(Path output) {
        try {
            if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(output.toAbsolutePath().toUri());
            }
        } catch (IOException | UnsupportedOperationException e) {
            System.out.println("Otvori fajl rucno u pregledacu.");
        }
    }
}
