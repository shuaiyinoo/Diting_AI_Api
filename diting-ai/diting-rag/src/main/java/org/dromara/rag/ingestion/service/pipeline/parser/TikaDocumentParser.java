package org.dromara.rag.ingestion.service.pipeline.parser;

import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.dromara.common.core.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 基于 Apache Tika 的统一文档解析器。
 *
 * <p>使用 Tika 的 {@link AutoDetectParser} 自动识别文档格式并提取文本内容，
 * 支持 1000+ 种文件格式（PDF、Word、Excel、PPT、HTML、RTF、EPUB 等），
 * 无需为每种格式编写独立的解析器。</p>
 *
 * <p>声明支持所有扩展名（{@link #supports(String)} 始终返回 {@code true}），
 * 具体哪些扩展名路由到此解析器由 {@link DocumentParserFactory} 的注册逻辑控制。</p>
 *
 * @author Diting-RAG Team
 * @since 6.0.0
 */
public class TikaDocumentParser implements DocumentParser {

    private static final Logger log = LoggerFactory.getLogger(TikaDocumentParser.class);

    private final AutoDetectParser parser = new AutoDetectParser();

    /**
     * 已知"纯文本类"扩展名集合。这些格式本质是文本，不应参与 Tika 的 ZIP 归档探测，
     * 否则 {@code DefaultZipContainerDetector} 会误判为压缩包并抛出 {@code ArchiveException}。
     */
    private static final Set<String> TEXTUAL_EXTENSIONS = Set.of(
            "md", "markdown", "txt", "text", "log", "csv", "tsv",
            "json", "xml", "html", "htm", "xhtml", "yml", "yaml",
            "properties", "ini", "cfg", "conf", "sh", "bash", "zsh",
            "sql", "java", "py", "js", "ts", "tsx", "jsx", "go", "rs",
            "c", "cpp", "h", "hpp", "cs", "php", "rb", "kt",
            "rst", "adoc", "org", "tex", "bat", "ps1", "toml", "vue"
    );

    /**
     * 声明支持所有扩展名。
     * <p>实际的格式白名单由 {@link DocumentParserFactory} 控制，
     * 此处始终返回 {@code true} 以便工厂将多个扩展名注册到同一个解析器实例。</p>
     *
     * @param extension 文件扩展名（未规范化）
     * @return 始终返回 {@code true}
     */
    @Override
    public boolean supports(String extension) {
        return true;
    }

    /**
     * 解析文档输入流，提取纯文本内容。
     *
     * <p>使用 Tika 的 {@link AutoDetectParser} 自动识别文档类型，
     * 通过 {@link BodyContentHandler} 收集解析后的文本。</p>
     *
     * Tika 会用扩展名辅助类型检测，避免 .xml/.html 等被误判为 ZIP 压缩包。</p>
     *
     * @param inputStream 文档输入流（由调用方负责关闭）
     * @param fileName    原始文件名（含扩展名），用于 Tika 类型辅助检测
     * @return 提取的纯文本内容
     * @throws ServiceException 当解析失败时抛出
     */
    @Override
    public String parse(InputStream inputStream, String fileName) {
        // 先完整读取字节到内存：既避免 Tika 内部探测消耗原始流，也便于解析失败后降级为纯文本重读
        byte[] bytes;
        try {
            bytes = inputStream.readAllBytes();
        } catch (IOException e) {
            throw new ServiceException("读取文档流失败", e);
        }

        String presetType = guessTextualContentType(fileName);
        try (TikaInputStream tikaStream = TikaInputStream.get(new ByteArrayInputStream(bytes))) {
            BodyContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            // 设置文件名到元数据，Tika 会用扩展名辅助类型检测（避免 .xml 被误判为 ZIP）
            if (fileName != null) {
                metadata.set("resourceName", fileName);
            }
            // 预设已知文本类型的 MIME：Tika 检测到 metadata 中已存在 CONTENT_TYPE 时会直接采用，
            // 跳过 DefaultZipContainerDetector 的归档探测，从而根治纯文本/Markdown 被误判为
            // 压缩包抛 ArchiveException 的问题。
            if (presetType != null) {
                metadata.set(Metadata.CONTENT_TYPE, presetType);
            }
            parser.parse(tikaStream, handler, metadata, new ParseContext());
            String content = handler.toString();
            if (log.isDebugEnabled()) {
                log.debug("Tika 文档解析完成, contentType={}, contentLength={}",
                        metadata.get(Metadata.CONTENT_TYPE),
                        content != null ? content.length() : 0);
            }
            return content;
        } catch (Exception e) {
            // 兜底降级：即便预设 MIME 仍失败（极少见），直接按 UTF-8 纯文本读取。
            // 保证文档至少能完成摄入，切片/向量/图谱抽取仍可基于原始文本进行。
            log.warn("Tika 解析失败，降级为纯文本读取: fileName={}, reason={}", fileName, e.getMessage());
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    /**
     * 根据文件名扩展名推断纯文本类的 MIME 类型。
     * <p>仅对已知文本类扩展名返回具体 MIME（跳过 ZIP 探测）；其余返回 {@code null} 交由 Tika 自动检测。</p>
     *
     * @param fileName 原始文件名（含扩展名）
     * @return 文本类 MIME 类型，或 {@code null}
     */
    private String guessTextualContentType(String fileName) {
        if (fileName == null) {
            return null;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return null;
        }
        String ext = fileName.substring(dot + 1).toLowerCase();
        if (!TEXTUAL_EXTENSIONS.contains(ext)) {
            return null;
        }
        return switch (ext) {
            case "html", "htm", "xhtml" -> "text/html";
            case "xml" -> "application/xml";
            case "json" -> "application/json";
            case "csv" -> "text/csv";
            case "tsv" -> "text/tab-separated-values";
            default -> "text/plain";
        };
    }
}
