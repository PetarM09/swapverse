package rs.swapverse.core.web;

import java.util.List;

/** One page of a list; pages start from 0. */
public record PageOf<T>(List<T> items, int page, int size, long total) {}
