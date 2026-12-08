package cn.iocoder.yudao.module.sanitation.common.http;

/**
 * Unwired boundary for projecting an original. Implementations may be provided
 * by a separately authorized adapter; the caller retains the original bytes.
 */
@FunctionalInterface
public interface PlatformProtocolAdapter<P> {

    Projection<P> project(OriginalBytes original, String deviceEventVersion);

    /** A derived value and a descriptive reference to the transformation. */
    record Projection<P>(P value, String transformationReference) {
    }
}
