package edu.sustech.xiangqi.persist;

import java.time.Instant;

/**
 * 存档槽摘要，用于在读取界面中列出存档。
 *
 * @param slot       槽位（0 为自动存档）
 * @param time       最后修改时间
 * @param moves      已走步数
 * @param statusText 局面状态描述
 * @param valid      文件是否通过校验
 * @param error      校验失败时的原因
 */
public record SaveInfo(int slot, Instant time, int moves, String statusText, boolean valid, String error) {

    public String slotName() {
        return slot == SaveManager.AUTO_SLOT ? "自动存档" : "存档位 " + slot;
    }
}
