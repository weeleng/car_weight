package cn.iocoder.yudao.module.sanitation.common.http;

/** Logical relation between source event originals. */
public enum SourceEventRelation {
    SAME_EVENT_SAME_ORIGINAL,
    SAME_ID_DIFFERENT_ORIGINAL,
    DIFFERENT_EVENT_ID
}
