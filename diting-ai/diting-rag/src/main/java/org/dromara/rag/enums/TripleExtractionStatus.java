package org.dromara.rag.enums;

/**
 * 三元组抽取任务状态。
 */
public enum TripleExtractionStatus {
    /** 等待抽取 */
    PENDING,
    /** 正在抽取 */
    EXTRACTING,
    /** 抽取成功 */
    SUCCESS,
    /** 抽取失败 */
    FAILED
}
