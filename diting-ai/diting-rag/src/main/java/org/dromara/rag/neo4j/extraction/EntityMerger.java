package org.dromara.rag.neo4j.extraction;

import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 实体合并与消歧服务。
 * <p>
 * 将不同 chunk 中抽取到的指向同一实体的不同写法进行合并。
 * 策略：精确匹配（忽略大小写/连字符/空格）+ 模糊匹配（包含关系）。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Component
public class EntityMerger {

    /**
     * 构建实体别名映射表。
     * <p>
     * key: 规范化名称, value: 规范名称（canonical name）
     * </p>
     *
     * @param results 抽取结果列表
     * @return 别名到规范名称的映射
     */
    public Map<String, String> buildEntityAliasMap(List<ExtractionResult> results) {
        // canonicalName -> 所有别名
        Map<String, Set<String>> aliasGroups = new LinkedHashMap<>();
        // 规范化名称 -> 规范名称
        Map<String, String> aliasToCanonical = new LinkedHashMap<>();

        for (ExtractionResult result : results) {
            if (result.triples() == null) {
                continue;
            }
            for (Triple triple : result.triples()) {
                processEntity(triple.head(), aliasGroups, aliasToCanonical);
                processEntity(triple.tail(), aliasGroups, aliasToCanonical);
            }
        }

        return aliasToCanonical;
    }

    /**
     * 使用别名映射规范化所有三元组。
     *
     * @param results 原始抽取结果
     * @return 规范化后的三元组列表
     */
    public List<Triple> normalizeTriples(List<ExtractionResult> results) {
        Map<String, String> aliasMap = buildEntityAliasMap(results);
        List<Triple> normalized = new ArrayList<>();

        for (ExtractionResult result : results) {
            if (result.triples() == null) {
                continue;
            }
            for (Triple triple : result.triples()) {
                String canonicalHead = aliasMap.getOrDefault(
                        normalizeEntityName(triple.head()), triple.head());
                String canonicalTail = aliasMap.getOrDefault(
                        normalizeEntityName(triple.tail()), triple.tail());

                normalized.add(new Triple(
                        canonicalHead, triple.headType(),
                        triple.relation(),
                        canonicalTail, triple.tailType(),
                        triple.confidence()
                ));
            }
        }

        return normalized;
    }

    /**
     * 使用别名映射规范化单个抽取结果（三元组 + 实体提及）。
     *
     * @param result   原始抽取结果
     * @param aliasMap 别名到规范名称的映射（由 {@link #buildEntityAliasMap} 构建）
     * @return 规范化后的抽取结果
     */
    public ExtractionResult normalizeResult(ExtractionResult result, Map<String, String> aliasMap) {
        List<Triple> normalizedTriples = result.triples() == null ? List.of() :
                result.triples().stream()
                        .map(t -> new Triple(
                                aliasMap.getOrDefault(normalizeEntityName(t.head()), t.head()),
                                t.headType(),
                                t.relation(),
                                aliasMap.getOrDefault(normalizeEntityName(t.tail()), t.tail()),
                                t.tailType(),
                                t.confidence()))
                        .toList();
        List<String> normalizedEntities = result.entities() == null ? List.of() :
                result.entities().stream()
                        .map(e -> aliasMap.getOrDefault(normalizeEntityName(e), e))
                        .distinct()
                        .toList();
        return new ExtractionResult(result.chunkId(), result.sourceDoc(), result.chunkText(),
                normalizedTriples, normalizedEntities);
    }

    /**
     * 处理单个实体，将其归入对应的别名组。
     */
    private void processEntity(String name, Map<String, Set<String>> aliasGroups,
                                Map<String, String> aliasToCanonical) {
        if (name == null || name.isBlank()) {
            return;
        }

        String normalized = normalizeEntityName(name);

        // 检查是否已有规范名
        if (aliasToCanonical.containsKey(normalized)) {
            // 已存在，添加别名
            String canonical = aliasToCanonical.get(normalized);
            aliasGroups.computeIfAbsent(canonical, k -> new LinkedHashSet<>()).add(name);
            return;
        }

        // 查找相似的已有实体
        String existingCanonical = findSimilarEntity(normalized, aliasGroups.keySet());
        if (existingCanonical != null) {
            // 合并到已有组
            aliasGroups.get(existingCanonical).add(name);
            aliasToCanonical.put(normalized, existingCanonical);
        } else {
            // 创建新组
            aliasGroups.put(name, new LinkedHashSet<>(Set.of(name)));
            aliasToCanonical.put(normalized, name);
        }
    }

    /**
     * 规范化实体名称：小写、去空格/连字符/下划线。
     */
    public String normalizeEntityName(String name) {
        if (name == null) {
            return "";
        }
        return name.toLowerCase()
                .replaceAll("[\\s\\-_()（）]", "")
                .trim();
    }

    /**
     * 查找相似实体（简单编辑距离/包含关系）。
     *
     * @param normalized 规范化后的名称
     * @param existing   已有的规范名集合
     * @return 相似的规范名，无则返回 null
     */
    private String findSimilarEntity(String normalized, Set<String> existing) {
        for (String canon : existing) {
            String canonNorm = normalizeEntityName(canon);
            // 完全匹配
            if (canonNorm.equals(normalized)) {
                return canon;
            }
            // 包含关系（一个是另一个的前缀）
            if (canonNorm.contains(normalized) || normalized.contains(canonNorm)) {
                // 确保长度差异不大（避免误合并）
                if (Math.abs(canonNorm.length() - normalized.length()) <= 3) {
                    return canon;
                }
            }
        }
        return null;
    }
}
