package com.startwise.security;

import com.startwise.entity.User;
import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.util.Collections;

@Getter
public class AuthenticatedUser extends AbstractAuthenticationToken {

    private final User user;

    public AuthenticatedUser(User user) {
        super(Collections.emptyList());
        this.user = user;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return user.getSessionToken();
    }

    @Override
    public Object getPrincipal() {
        return user;
    }
}
