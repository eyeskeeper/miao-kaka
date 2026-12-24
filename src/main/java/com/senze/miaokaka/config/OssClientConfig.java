package com.senze.miaokaka.config;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.credentials.StaticCredentialsProvider;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云 OSS 配置与客户端（app.storage.oss.*）
 *
 * 桶为私有读写：AK/SK 只存在服务端，用于上传/下载与 presign 签名；
 * 前端访问统一走后端签发的短时效签名 URL，不暴露明文地址。
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Configuration
@ConfigurationProperties(prefix = "app.storage.oss")
@Data
public class OssClientConfig {

    /**
     * 外网 endpoint，如 oss-cn-beijing.aliyuncs.com
     */
    private String endpoint;

    /**
     * RAM AccessKey（建议子账号且仅授权本桶；生产用环境变量覆盖）
     */
    private String accessKeyId;

    /**
     * RAM AccessKey Secret
     */
    private String accessKeySecret;

    /**
     * 私有桶名
     */
    private String bucket;


    /**
     * 公有桶名
     */
    private String publicBucket;


    /**
     * 同步 OSS 客户端单例：线程安全，容器关闭时释放底层连接
     */
    @Bean(destroyMethod = "close")
    public OSSClient ossClient() {
        return OSSClient.newBuilder()
                .region(regionFromEndpoint(endpoint))
                .endpoint(endpoint)
                .credentialsProvider(new StaticCredentialsProvider(accessKeyId, accessKeySecret))
                .build();
    }

    /**
     * 从 endpoint 解析 region 供 V4 签名使用：oss-cn-beijing.aliyuncs.com -> cn-beijing
     */
    private static String regionFromEndpoint(String endpoint) {
        String host = endpoint.startsWith("http")
                ? endpoint.substring(endpoint.indexOf("://") + 3) : endpoint;
        host = host.split("/")[0];
        String region = host.replaceFirst("^oss-", "").replaceAll("\\.aliyuncs\\.com.*$", "");
        if (region.isBlank() || region.equals(host)) {
            throw new IllegalStateException("无法从 endpoint 解析 region: " + endpoint);
        }
        return region;
    }
}
