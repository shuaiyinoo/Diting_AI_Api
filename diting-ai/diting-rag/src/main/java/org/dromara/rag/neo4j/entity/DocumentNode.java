package org.dromara.rag.neo4j.entity;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.ArrayList;
import java.util.List;

/**
 * 文档节点 —— 原始文档在图谱中的表示。
 * <p>
 * 一个 Document 包含多个 Chunk，通过 HAS_CHUNK 关系关联。
 * </p>
 *
 * @author Diting-RAG Team
 */
@Node("Document")
public class DocumentNode {

    /** 文档业务 ID（来自 PostgreSQL 的 documentId） */
    @Id
    @Property("id")
    private String id;

    /** 文档标题/文件名 */
    @Property("title")
    private String title;

    /** 来源标识 */
    @Property("source")
    private String source;

    /** 文件类型 */
    @Property("fileType")
    private String fileType;

    /** 群组 ID */
    @Property("groupId")
    private String groupId;

    /** 包含的切片列表 */
    @Relationship(type = "HAS_CHUNK", direction = Relationship.Direction.OUTGOING)
    private List<ChunkNode> chunks = new ArrayList<>();

    public DocumentNode() {
    }

    public DocumentNode(String id, String title, String source, String fileType, String groupId) {
        this.id = id;
        this.title = title;
        this.source = source;
        this.fileType = fileType;
        this.groupId = groupId;
    }

    // ==================== Getter / Setter ====================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public List<ChunkNode> getChunks() {
        return chunks;
    }

    public void setChunks(List<ChunkNode> chunks) {
        this.chunks = chunks;
    }
}
