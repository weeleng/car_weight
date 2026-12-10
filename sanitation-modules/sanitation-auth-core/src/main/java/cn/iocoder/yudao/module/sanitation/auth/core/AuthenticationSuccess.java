package cn.iocoder.yudao.module.sanitation.auth.core;

import java.util.Objects;

public final class AuthenticationSuccess implements AuthenticationResult {
    private final AuthenticatedTerminal terminal;

    AuthenticationSuccess(AuthenticatedTerminal terminal) {
        this.terminal = Objects.requireNonNull(terminal);
    }

    public AuthenticatedTerminal terminal() {
        return terminal;
    }
}
