package cn.iocoder.yudao.module.sanitation.auth.core;

public sealed interface AuthenticationResult
        permits AuthenticationSuccess, AuthenticationRejected, AuthenticationUnavailable {
}
