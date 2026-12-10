package cn.iocoder.yudao.module.sanitation.auth.core;

public sealed interface AuthorizationResult
        permits AuthorizationGranted, AuthorizationDenied, AuthorizationUnavailable {
}
