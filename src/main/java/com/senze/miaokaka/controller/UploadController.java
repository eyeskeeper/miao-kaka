package com.senze.miaokaka.controller;

import com.senze.miaokaka.common.BaseResponse;
import com.senze.miaokaka.common.ResultUtils;
import com.senze.miaokaka.manager.OosManager;
import com.senze.miaokaka.manager.StoreScene;
import com.senze.miaokaka.service.EvidenceAiPreCheckService;
import com.senze.miaokaka.service.ImageUploadService;
import com.senze.miaokaka.service.StoredImage;
import com.senze.miaokaka.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Map;

/**
 * 通用图片上传接口
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@RestController
@RequestMapping("/upload")
@Tag(name = "文件上传")
@Slf4j
public class UploadController {

    /**
     * 即时展示用签名 URL 的有效期：只覆盖一次查看周期（本页回显），
     * 历史凭证展示走各业务接口按权限重新签发
     */
    private static final Duration DISPLAY_URL_TTL = Duration.ofMinutes(10);

    @Resource
    private ImageUploadService imageUploadService;

    @Resource
    private EvidenceAiPreCheckService evidenceAiPreCheckService;

    @Resource
    private OosManager oosManager;

    @Resource
    private UserService userService;

    @PostMapping("/image")
    @Operation(summary = "上传图片", description = "≤5MB，jpg/jpeg/png/webp；服务端压缩生成预览图；"
            + "返回 key/previewKey（提交凭证时入库，长期有效）与 url/previewUrl（10 分钟签名 URL，仅供本页即时回显）；"
            + "AI 凭证预审扩展点在此触发（开关开启时）")
    public BaseResponse<Map<String, String>> image(@RequestParam("file") MultipartFile file,
                                                   HttpServletRequest servletRequest) {
        userService.getLoginUser(servletRequest);
        StoredImage stored = imageUploadService.storeImage(StoreScene.CHECK_IN, file);
        // 预留的 AI 审核扩展点：上传成功此刻预审（开关关闭时为空操作）
        evidenceAiPreCheckService.preCheck(stored.key());
        return ResultUtils.success(Map.of(
                "key", stored.key(),
                "previewKey", stored.previewKey(),
                "url", oosManager.presignGetObjectUrl(stored.key(), DISPLAY_URL_TTL),
                "previewUrl", oosManager.presignGetObjectUrl(stored.previewKey(), DISPLAY_URL_TTL)));
    }
}
