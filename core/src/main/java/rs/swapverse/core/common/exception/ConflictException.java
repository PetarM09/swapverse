package rs.swapverse.core.common.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {
    private static final long serialVersionUID = 1L;

    public ConflictException(String code, String title) {
        super(HttpStatus.CONFLICT, code, title);
    }
}
