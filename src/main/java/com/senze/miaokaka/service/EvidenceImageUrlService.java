package com.senze.miaokaka.service;

import com.senze.miaokaka.manager.OosManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 凭证图片 URL 签发：库里存 OSS key，展示时校验过业务权限后在此签发短时效 URL。
 * 空值/历史脏数据（老 URL 直链）原样透传，不签发。
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Service
@RequiredArgsConstructor
public class EvidenceImageUrlService {

    /**
     * 凭证展示 URL 的有效期：覆盖一次查看周期（列表页刷新/详情页停留）
     */
    private static final Duration VIEW_URL_TTL = Duration.ofMinutes(10);

    private final OosManager oosManager;

    /**
     * key → 短时效签名 URL；空/历史直链原样返回
     */
    public String sign(String keyOrUrl) {
        if (keyOrUrl == null || keyOrUrl.isBlank() || keyOrUrl.startsWith("http")) {
            return keyOrUrl;
        }
        return oosManager.presignGetObjectUrl(keyOrUrl, VIEW_URL_TTL);
    }
}
