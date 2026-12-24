package com.senze.miaokaka.service;

/**
 * 一次图片存储的结果：原图 key + 服务端生成的预览图 key
 *
 * @param key        原图在 OSS 的 key（入库长期保存，展示时用 presignGetObjectUrl 签发短时效 URL）
 * @param previewKey 预览图在 OSS 的 key
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
public record StoredImage(String key, String previewKey) {
}
