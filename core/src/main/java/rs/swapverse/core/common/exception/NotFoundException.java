package rs.swapverse.core.common.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {
    private static final long serialVersionUID = 1L;

    public NotFoundException(String title) {
        super(HttpStatus.NOT_FOUND, "NOT_FOUND", title);
    }
}
