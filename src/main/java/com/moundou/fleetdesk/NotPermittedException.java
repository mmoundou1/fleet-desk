package com.moundou.fleetdesk;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The employee's roles don't allow what they asked for. Becomes a 403. */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class NotPermittedException extends RuntimeException {

    public NotPermittedException(String action) {
        super("Not permitted: " + action);
    }
}
