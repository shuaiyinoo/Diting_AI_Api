package org.dromara.rag.neo4j.entity;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.ArrayList;
import java.util.List;

/**
 * Chunk 节点 —— 文档切片在图谱中的表示。
 * <p>
 * 与 Document 节点通过 HAS_CHUNK 关系关联，
 * 与 Entity 节点通过 MENTIONS 关系关联。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Node("Chunk")
public class ChunkNode {

    /** Chunk 业务 ID（来自 PostgreSQL 的 chunkId） */
    @Id
    @Property("id")
    private String id;

    /** 切片文本内容 */
    @Property("text")
    private String text;

    /** 切片在文档中的序号 */
    @Property("chunkIndex")
    private int chunkIndex;

    /** 群组 ID（用于多租户隔离，与写入侧的 String 类型保持一致） */
    @Property("groupId")
    private String groupId;

    /** 文档 ID（与写入侧的 String 类型保持一致） */
    @Property("documentId")
    private String documentId;

    /** 提及的实体列表 */
    @Relationship(type = "MENTIONS", direction = Relationship.Direction.OUTGOING)
    private List<EntityNode> mentionedEntities = new ArrayList<>();

    /** 所属文档 */
    @Relationship(type = "HAS_CHUNK", direction = Relationship.Direction.INCOMING)
    private DocumentNode parentDocument;

    public ChunkNode() {
    }

    public ChunkNode(String id, String text, int chunkIndex, String groupId, String documentId) {
        this.id = id;
        this.text = text;
        this.chunkIndex = chunkIndex;
        this.groupId = groupId;
        this.documentId = documentId;
    }

    // ==================== Getter / Setter ====================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public List<EntityNode> getMentionedEntities() {
        return mentionedEntities;
    }

    public void setMentionedEntities(List<EntityNode> mentionedEntities) {
        this.mentionedEntities = mentionedEntities;
    }

    public DocumentNode getParentDocument() {
        return parentDocument;
    }

    public void setParentDocument(DocumentNode parentDocument) {
        this.parentDocument = parentDocument;
    }
}
