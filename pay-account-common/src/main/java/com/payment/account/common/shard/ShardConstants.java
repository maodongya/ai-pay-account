package com.payment.account.common.shard; // 分片相关类所在包

/**
 * 分片常量。
 */
public final class ShardConstants {

    public static final int SHARD_COUNT = 16; // 分片总数

    private ShardConstants() { // 私有构造，禁止实例化
    }

    /**
     * 根据主体 ID 计算所属分片
     *
     * @param ownerId 账户主体 ID
     * @return 分片编号，范围 [0, SHARD_COUNT)
     */
    public static int shardOf(long ownerId) {
        return (int) (Math.floorMod(ownerId, SHARD_COUNT)); // 取模运算得到分片号
    }
}
