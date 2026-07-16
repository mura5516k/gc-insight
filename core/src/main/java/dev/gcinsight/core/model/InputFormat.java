package dev.gcinsight.core.model;

/** 入力フォーマット種別。 */
public enum InputFormat {
    /** jstat -gc（容量・使用量ともKB絶対値） */
    JSTAT_GC,
    /** jstat -gcutil（使用率%ベース） */
    JSTAT_GCUTIL
}
