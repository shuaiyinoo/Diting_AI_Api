package org.dromara.rag.neo4j.extraction;

/**
 * 知识图谱三元组（Subject-Predicate-Object）。
 * <p>
 * 表示两个实体之间的关系，是知识图谱的基本单位。
 * </p>
 *
 * @param head       主体实体名称（Subject）
 * @param headType   主体实体类型（Person/Organization/Technology/Product/Concept/...）
 * @param relation   关系谓词（Predicate，如 developed_by, created, based_on）
 * @param tail       客体实体名称（Object）
 * @param tailType   客体实体类型
 * @param confidence 置信度（0-1，LLM 自评）
 *
 * @author Diting-RAG Team
 */
public record Triple(
        String head,
        String headType,
        String relation,
        String tail,
        String tailType,
        double confidence
) {
    /**
     * 创建标准化的关系类型（大写下划线格式）。
     */
    public static String normalizeRelationType(String relation) {
        if (relation == null || relation.isBlank()) {
            return "RELATED_TO";
        }
        return relation.toUpperCase()
                .replaceAll("[^A-Z0-9_]", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }

    /**
     * 校验三元组是否有效。
     */
    public boolean isValid() {
        return head != null && !head.isBlank()
                && tail != null && !tail.isBlank()
                && relation != null && !relation.isBlank()
                && confidence >= 0.5;
    }
}
