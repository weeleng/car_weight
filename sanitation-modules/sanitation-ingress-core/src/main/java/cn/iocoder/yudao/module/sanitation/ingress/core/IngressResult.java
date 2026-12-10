package cn.iocoder.yudao.module.sanitation.ingress.core;

public sealed interface IngressResult permits IsolatedEvaluation, IngressRejected, IngressUnavailable {
}
