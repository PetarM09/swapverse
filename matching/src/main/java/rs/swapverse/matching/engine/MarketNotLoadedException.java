package rs.swapverse.matching.engine;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The service has just started and does not have the listings yet. */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
class MarketNotLoadedException extends RuntimeException {
    private static final long serialVersionUID = 1L;
}
