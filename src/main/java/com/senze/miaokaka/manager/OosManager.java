package com.senze.miaokaka.manager;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.PresignOptions;
import com.aliyun.sdk.service.oss2.models.GetObjectRequest;
import com.aliyun.sdk.service.oss2.models.GetObjectResult;
import com.aliyun.sdk.service.oss2.models.PutObjectRequest;
import com.aliyun.sdk.service.oss2.transport.BinaryData;
import com.senze.miaokaka.common.ErrorCode;
import com.senze.miaokaka.config.OssClientConfig;
import com.senze.miaokaka.exception.BusinessException;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 阿里云 OSS 对象存储操作
 *
 * 权限模型：上传/下载由服务端 SDK 持密钥完成；前端展示不落明文 URL，
 * 由后端校验业务权限后用 presignGetObjectUrl 签发短时效签名 URL，流量直连 OSS。
 * 业务表只存 key（如 duel/2026/12/uuid.jpg），不要存带签名的完整 URL（会过期）。
 *
 * 上传一律以 {@link StoreScene} 声明场景：key 前缀、公有/私有桶、大小配额
 * 全部由场景枚举决定，调用方不再传 module/isPrivate。
 * 注意 multipart 入口的场景配额不应超过 application.yml 的 max-file-size，
 * 否则请求会在到达这里之前就被 Spring 以更生硬的错误拒绝。
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Component
public class OosManager {

    @Resource
    private OssClientConfig ossClientConfig;

    @Resource
    private OSSClient ossClient;

    // mime → 规范扩展名：键集合即 mime 白名单，查不到就拒绝
    private static final Map<String, String> MIME_TO_EXT = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    // 反向映射：本地文件用它反查 mime，jpeg 归一到 jpg
    private static final Map<String, String> EXT_TO_MIME = Map.of(
            "jpg", "image/jpeg", "jpeg", "image/jpeg",
            "png", "image/png", "webp", "image/webp");

    /**
     * 上传字节（前端 multipart 上传的常规入口）
     *
     * todo: 图片嗅探，图片本身有可能被植入 xss 攻击
     */
    public String putObject(StoreScene scene, byte[] bytes, String contentType) {
        if (bytes == null || bytes.length == 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件内容为空");
        }
        checkSize(bytes.length, scene);

        String mime = normalizeMime(contentType);
        String ext = MIME_TO_EXT.get(mime);              // Map 键即白名单：查不到就拒绝
        if (ext == null) throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的文件类型");

        String key = buildKey(scene.prefix(), ext);
        PutObjectRequest request = PutObjectRequest.newBuilder()
                .bucket(scene.privateBucket() ? ossClientConfig.getBucket() : ossClientConfig.getPublicBucket())
                .key(key)
                .contentType(mime)
                .body(BinaryData.fromBytes(bytes))
                .build();
        ossClient.putObject(request);
        return key;
    }

    /**
     * 上传本地文件（服务端生成物：导出件、AI 产物等，不走 multipart）
     * File可以支持流式读盘
     */
    public String putObjectFromFile(StoreScene scene, File file) {
        if (file == null || !file.isFile()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "待上传的本地文件不存在或不可读");
        }
        if (file.length() == 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件内容为空");
        }
        checkSize(file.length(), scene);

        String rawExt = StringUtils.getFilenameExtension(file.getName());
        String mime = rawExt == null ? null : EXT_TO_MIME.get(rawExt.toLowerCase(Locale.ROOT));
        if (mime == null) throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的文件类型");
        String ext = MIME_TO_EXT.get(mime);

        String key = buildKey(scene.prefix(), ext);
        PutObjectRequest request = PutObjectRequest.newBuilder()
                .bucket(scene.privateBucket() ? ossClientConfig.getBucket() : ossClientConfig.getPublicBucket())
                .key(key)
                .contentType(mime)
                .build();
        ossClient.putObjectFromFile(request, file);
        return key;
    }

    /**
     * 读取私有桶对象的字节（AI 预审等服务端场景用；前端展示走 presignGetObjectUrl）
     */
    public byte[] getObject(String key) {
        try (GetObjectResult result = ossClient.getObject(GetObjectRequest.newBuilder()
                .bucket(ossClientConfig.getBucket())
                .key(key)
                .build());
             InputStream body = result.body()) {
            return body.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("读取 OSS 对象失败: " + key, e);
        }
    }

    /**
     * 对私有桶对象签发短时效 GET URL（前端 img 直连 OSS）
     * 公有桶对象的路径已经存到数据库中，可以直接拿，不需要走这个方法
     *
     * @param ttl 有效期，建议 5~10 分钟：只覆盖一次查看周期，过期后由前端重新走业务接口鉴权再签发
     */
    public String presignGetObjectUrl(String key, Duration ttl) {
        GetObjectRequest request = GetObjectRequest.newBuilder()
                .bucket(ossClientConfig.getBucket())
                .key(key)
                .build();
        PresignOptions options = PresignOptions.newBuilder().expiration(ttl).build();
        return ossClient.presign(request, options).url();
    }

    // 场景配额：在构造请求之前快速失败，不浪费上行流量
    private void checkSize(long size, StoreScene scene) {
        if (size > scene.maxBytes()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                    scene.label() + "不能超过 " + humanSize(scene.maxBytes()));
        }
    }

    private static String humanSize(long bytes) {
        long mb = 1024L * 1024;
        if (bytes % mb == 0) {
            return (bytes / mb) + "MB";
        }
        return (bytes / 1024) + "KB";
    }

    /**
     * 公有桶对象的直链 URL（海报等公开物）：{bucket}.{endpoint}/{key}，
     * key 为空返回 null（poster_url 落库为空 → 下次调用自动重渲染）
     */
    public String publicUrl(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        return "https://" + ossClientConfig.getPublicBucket() + "." + ossClientConfig.getEndpoint()
                + "/" + key;
    }

    /**
     * 生成图片key(path+name)：业务前缀 + 日期分区 + UUID，不用原始文件名
     */
    private String buildKey(String prefix, String ext) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        return prefix + "/" + date + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;
    }

    // 处理不同浏览器传输的contentType格式（剥参数、去空白、统一小写）
    private String normalizeMime(String contentType) {
        if (contentType == null) return "";
        return contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }
}
