package org.dromara.rag.ingestion.service.pipeline.parser;

import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.dromara.common.core.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;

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
        try (TikaInputStream tikaStream = TikaInputStream.get(inputStream)) {
            BodyContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            // 设置文件名到元数据，Tika 会用扩展名辅助类型检测（避免 .xml 被误判为 ZIP）
            if (fileName != null) {
                metadata.set("resourceName", fileName);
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
            throw new ServiceException("Tika 文档解析失败", e);
        }
    }
}
