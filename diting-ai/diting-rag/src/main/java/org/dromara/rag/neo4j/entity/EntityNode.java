package org.dromara.rag.neo4j.entity;

import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.ArrayList;
import java.util.List;

/**
 * 实体节点 —— 知识图谱中的核心节点。
 * <p>
 * 代表从文档中抽取出的实体（人物、组织、技术、产品、概念等）。
 * 通过 MENTIONS 关系与 Chunk 节点关联，通过动态关系类型与其他 Entity 关联。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Node("Entity")
public class EntityNode {

    @Id
    @GeneratedValue
    private Long id;

    /** 实体名称（业务唯一键组成部分） */
    @Property("name")
    private String name;

    /** 实体类型（Person/Organization/Technology/Product/Concept/...） */
    @Property("type")
    private String type;

    /** 实体描述（可选，用于增强检索） */
    @Property("description")
    private String description;

    /** 群组 ID（用于多租户隔离） */
    @Property("groupId")
    private String groupId;

    /** 出现次数（用于排序和权重计算） */
    @Property("mentionCount")
    private int mentionCount;

    /** 关联的 Chunk 节点（通过 MENTIONS 关系反向查询） */
    @Relationship(type = "MENTIONS", direction = Relationship.Direction.INCOMING)
    private List<ChunkNode> mentionedInChunks = new ArrayList<>();

    public EntityNode() {
    }

    public EntityNode(String name, String type, String groupId) {
        this.name = name;
        this.type = type;
        this.groupId = groupId;
        this.mentionCount = 1;
    }

    public EntityNode(String name, String type, String description, String groupId, int mentionCount) {
        this.name = name;
        this.type = type;
        this.description = description;
        this.groupId = groupId;
        this.mentionCount = mentionCount;
    }

    // ==================== Getter / Setter ====================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public int getMentionCount() {
        return mentionCount;
    }

    public void setMentionCount(int mentionCount) {
        this.mentionCount = mentionCount;
    }

    public List<ChunkNode> getMentionedInChunks() {
        return mentionedInChunks;
    }

    public void setMentionedInChunks(List<ChunkNode> mentionedInChunks) {
        this.mentionedInChunks = mentionedInChunks;
    }
}
