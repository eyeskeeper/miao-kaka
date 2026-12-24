package com.senze.miaokaka.service;

import com.senze.miaokaka.common.ErrorCode;
import com.senze.miaokaka.exception.BusinessException;
import com.senze.miaokaka.manager.OosManager;
import com.senze.miaokaka.manager.StoreScene;
import com.senze.miaokaka.utils.ImageUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 图片上传编排：MultipartFile → 服务端压缩预览图 → OosManager 入桶。
 * OosManager 只负责字节进桶（防腐层）；"压缩成预览图"是业务概念，编排留在这层。
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImageUploadService {

    private static final String PREVIEW_MIME = "image/jpeg";

    private final OosManager oosManager;

    /**
     * 存储图片：原图 + 服务端压缩的预览图，返回两个对象的 key。
     * URL 不在此层产生——入库存 key，展示时由各业务接口按权限签发短时效 URL。
     */
    public StoredImage storeImage(StoreScene scene, MultipartFile file) {
        byte[] original;
        try {
            original = file.getBytes();
        } catch (IOException e) {
            log.error("读取上传图片失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片上传失败，请重试");
        }
        byte[] preview;
        try {
            // 先压缩再上传：预览图生成失败时不产生"有原图无预览"的残缺对象；
            // 解析失败也顺带拦截了伪装成图片的无效内容
            preview = ImageUtils.generatePreview(original);
        } catch (IOException e) {
            log.warn("图片内容无法解析: {}", e.getMessage());
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片内容无效或不是支持的图片");
        }
        String key = oosManager.putObject(scene, original, file.getContentType());
        String previewKey = oosManager.putObject(scene, preview, PREVIEW_MIME);
        return new StoredImage(key, previewKey);
    }
}
