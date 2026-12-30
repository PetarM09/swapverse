package rs.swapverse.core.common.exception;

import java.util.List;
import org.springframework.http.HttpStatus;

/** Says what is wrong with each field. */
public final class ValidationException extends ApiException {
    private static final long serialVersionUID = 1L;

    public ValidationException(List<FieldProblem> errors) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID", "Proveri unete podatke");
        with("errors", errors);
    }

    public ValidationException(String field, String message) {
        this(List.of(new FieldProblem(field, message)));
    }
}
