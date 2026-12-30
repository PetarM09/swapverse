package rs.swapverse.core.web;

import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** An error the person or the web app can do something about. The title is shown, the code is for the program. */
public class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final ProblemDetail problem;
    private final HttpHeaders headers = new HttpHeaders();

    public ApiException(HttpStatus status, String code, String title) {
        super(code);
        problem = ProblemDetail.forStatus(status);
        problem.setTitle(title);
        problem.setProperty("code", code);
    }

    public static ApiException invalid(List<FieldProblem> errors) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID", "Proveri unete podatke").with("errors", errors);
    }

    public static ApiException invalid(String field, String message) {
        return invalid(List.of(new FieldProblem(field, message)));
    }

    public ApiException with(String property, Object value) {
        problem.setProperty(property, value);
        return this;
    }

    public ApiException withHeader(String name, String value) {
        headers.set(name, value);
        return this;
    }

    public ProblemDetail problem() {
        return problem;
    }

    HttpHeaders headers() {
        return headers;
    }
}
