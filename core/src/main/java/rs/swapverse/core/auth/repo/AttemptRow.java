package rs.swapverse.core.auth.repo;

public interface AttemptRow {
    int getNumber();

    long getSecondsToWait();
}
