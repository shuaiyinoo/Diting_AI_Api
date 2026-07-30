package org.dromara.rag.neo4j.extraction;

import lombok.Data;

/**
 * 三元组抽取进度 VO。
 * <p>
 * 用于前端展示文档的三元组抽取状态，包含总块数、成功/失败/处理中数量等。
 * </p>
 */
@Data
public class TripleExtractionProgressVO {

    /** 文档 ID */
    private Long documentId;

    /** 总块数 */
    private Integer totalChunks;

    /** 抽取成功数 */
    private Integer successCount;

    /** 抽取失败数 */
    private Integer failedCount;

    /** 正在抽取数 */
    private Integer extractingCount;

    /** 等待抽取数 */
    private Integer pendingCount;

    /**
     * 整体状态摘要：
     * NONE — 无抽取记录（文档尚未触发三元抽取）
     * PENDING — 有待抽取的块
     * EXTRACTING — 正在抽取中
     * SUCCESS — 全部抽取成功
     * PARTIAL — 部分成功部分失败
     * FAILED — 全部失败
     */
    private String overallStatus;

    /**
     * 根据 totalChunks 和各计数计算 overallStatus。
     */
    public void computeOverallStatus() {
        if (totalChunks == null || totalChunks == 0) {
            overallStatus = "NONE";
            return;
        }
        if (extractingCount != null && extractingCount > 0) {
            overallStatus = "EXTRACTING";
            return;
        }
        if (pendingCount != null && pendingCount > 0) {
            overallStatus = "PENDING";
            return;
        }
        if (failedCount != null && failedCount > 0) {
            if (successCount != null && successCount > 0) {
                overallStatus = "PARTIAL";
            } else {
                overallStatus = "FAILED";
            }
            return;
        }
        if (successCount != null && successCount.equals(totalChunks)) {
            overallStatus = "SUCCESS";
            return;
        }
        overallStatus = "NONE";
    }
}
