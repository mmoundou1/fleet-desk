package com.moundou.fleetdesk.identity;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Where Spring Security hands a completed Google sign-in to this application. Spring has
 * already checked the token's signature, audience and expiry; {@link SignInService} decides
 * whether the person may enter.
 */
@Component
public class EmployeeSignIn implements OAuth2UserService<OidcUserRequest, OidcUser> {

    /** Prefix of the error codes raised here, which the sign-in page explains. */
    public static final String REFUSAL_PREFIX = "fleetdesk_refused_";

    private final SignInService signIn;
    private final OAuth2UserService<OidcUserRequest, OidcUser> provider;

    @Autowired
    EmployeeSignIn(SignInService signIn) {
        this(signIn, new OidcUserService());
    }

    EmployeeSignIn(SignInService signIn, OAuth2UserService<OidcUserRequest, OidcUser> provider) {
        this.signIn = signIn;
        this.provider = provider;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        OidcUser user = provider.loadUser(request);
        SignInResult result = signIn.signIn(
                user.getSubject(), user.getEmail(), Boolean.TRUE.equals(user.getEmailVerified()));
        return switch (result) {
            case SignInResult.Admitted admitted -> new SignedInEmployee(admitted.employee(), user);
            case SignInResult.Refused refused -> throw new OAuth2AuthenticationException(
                    new OAuth2Error(REFUSAL_PREFIX + refused.reason().name().toLowerCase(Locale.ROOT)));
        };
    }
}
