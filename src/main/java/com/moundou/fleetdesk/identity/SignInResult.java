package com.moundou.fleetdesk.identity;

/** The answer to "may this person come in?" */
sealed interface SignInResult {

    record Admitted(Employee employee) implements SignInResult { }

    record Refused(Reason reason) implements SignInResult { }

    enum Reason { EMAIL_NOT_VERIFIED, NOT_REGISTERED, DEACTIVATED }
}
