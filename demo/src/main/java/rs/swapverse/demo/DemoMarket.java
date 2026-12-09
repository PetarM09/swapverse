package rs.swapverse.demo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

/**
 * Generator of a small synthetic market in one city, for the demo: sixteen categories in four groups,
 * people with one or two listings, each listing with the wish of its owner.
 */
final class DemoMarket {
    record Category(int id, String name, int parent, long minValue, long maxValue) {}

    record Listing(Offer offer, Wish wish, String owner) {}

    static final List<Category> CATEGORIES = List.of(
            new Category(10, "Mobilni telefon", 1, 15_000, 60_000),
            new Category(11, "Laptop", 1, 30_000, 90_000),
            new Category(12, "Slušalice", 1, 3_000, 15_000),
            new Category(13, "Konzola", 1, 20_000, 50_000),
            new Category(20, "Bicikl", 2, 10_000, 50_000),
            new Category(21, "Trotinet", 2, 15_000, 40_000),
            new Category(22, "Skije", 2, 8_000, 30_000),
            new Category(23, "Bučice", 2, 3_000, 12_000),
            new Category(30, "Gitara", 3, 8_000, 40_000),
            new Category(31, "Komplet knjiga", 3, 1_500, 6_000),
            new Category(32, "Društvena igra", 3, 2_000, 8_000),
            new Category(33, "Fotoaparat", 3, 20_000, 70_000),
            new Category(40, "Patike", 4, 5_000, 18_000),
            new Category(41, "Jakna", 4, 6_000, 20_000),
            new Category(42, "Sat", 4, 5_000, 40_000),
            new Category(43, "Ranac", 4, 2_000, 9_000));

    static final Map<Integer, String> GROUPS = Map.of(1, "Elektronika", 2, "Sport", 3, "Hobi", 4, "Moda");

    private static final String[] FIRST = {"Ana", "Marko", "Jelena", "Nikola", "Milica", "Stefan", "Ivana", "Luka",
        "Teodora", "Nemanja", "Jovana", "Uroš", "Sara", "Lazar", "Katarina", "Vuk", "Mina", "Filip", "Tamara", "Aleksa"};
    private static final String SURNAME_INITIALS = "ABDĐGJKLMNPRSTVZ";
    private static final double CENTER_LAT = 45.2551;
    private static final double CENTER_LON = 19.8452;

    private final Random random;
    private int nextListing = 1;
    private int nextOwner = 1;

    DemoMarket(long seed) {
        this.random = new Random(seed);
    }

    static Map<Integer, Integer> parentOf() {
        Map<Integer, Integer> parent = new HashMap<>();
        CATEGORIES.forEach(c -> parent.put(c.id(), c.parent()));
        return parent;
    }

    static Category category(int id) {
        return CATEGORIES.stream().filter(c -> c.id() == id).findFirst().orElseThrow();
    }

    /** The listings of one new person: one, or sometimes two. */
    List<Listing> nextPerson() {
        int owner = nextOwner++;
        String name = FIRST[random.nextInt(FIRST.length)] + " "
                + SURNAME_INITIALS.charAt(random.nextInt(SURNAME_INITIALS.length())) + ".";
        double lat = CENTER_LAT + random.nextGaussian() * 0.02;
        double lon = CENTER_LON + random.nextGaussian() * 0.03;
        int count = random.nextDouble() < 0.25 ? 2 : 1;
        Listing[] listings = new Listing[count];
        for (int i = 0; i < count; i++) {
            listings[i] = listing(owner, name, lat, lon);
        }
        return List.of(listings);
    }

    private Listing listing(int owner, String name, double lat, double lon) {
        Category c = CATEGORIES.get(random.nextInt(CATEGORIES.size()));
        long value = (c.minValue() + (long) (random.nextDouble() * (c.maxValue() - c.minValue()))) / 100 * 100 * 100;
        Condition condition = Condition.values()[random.nextInt(4)];
        Offer offer = new Offer(nextListing++, owner, c.id(), condition, value, lat, lon);
        Set<Integer> wanted = new HashSet<>();
        wanted.add(otherCategory(c.id()));
        if (random.nextDouble() < 0.6) {
            wanted.add(otherCategory(c.id()));
        }
        if (random.nextDouble() < 0.3) {
            wanted.add(otherCategory(c.id()));
        }
        Wish wish = new Wish(wanted, Condition.values()[1 + random.nextInt(3)], value / 4, 30, Set.of());
        return new Listing(offer, wish, name);
    }

    private int otherCategory(int own) {
        int c;
        do {
            c = CATEGORIES.get(random.nextInt(CATEGORIES.size())).id();
        } while (c == own);
        return c;
    }

    double randomUnit() {
        return random.nextDouble();
    }
}
