package cn.iocoder.yudao.module.sanitation.http.codec;

/** Boundary failure with a message safe to expose and no input-bearing cause. */
public final class JsonCodecException extends IllegalArgumentException {

    JsonCodecException(String message) {
        super(message);
    }
}
