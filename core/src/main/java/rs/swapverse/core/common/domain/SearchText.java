package rs.swapverse.core.common.domain;

import java.util.List;
import java.util.stream.Stream;

/** Words a person typed, ready for LIKE. The database removes accents on both sides. */
public final class SearchText {
    private SearchText() {}

    public static List<String> words(String query) {
        return Stream.of(query.strip().split("\\s+")).filter(word -> !word.isEmpty()).map(SearchText::literal).toList();
    }

    /** % and _ are only characters. */
    public static String literal(String text) {
        return text.replaceAll("([\\\\%_])", "\\\\$1");
    }
}
