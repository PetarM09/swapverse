package rs.swapverse.core.common.exception;

/** What is wrong with one field, as the person reads it. */
public record FieldProblem(String field, String message) {}
