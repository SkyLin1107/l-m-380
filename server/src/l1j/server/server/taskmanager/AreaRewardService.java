package l1j.server.server.taskmanager;

import java.util.Random;

import l1j.server.server.GeneralThreadPool;
import l1j.server.server.datatables.ItemTable;
import l1j.server.server.model.L1World;
import l1j.server.server.model.Instance.L1ItemInstance;
import l1j.server.server.model.Instance.L1PcInstance;
import l1j.server.server.serverpackets.S_ServerMessage;

public class AreaRewardService implements Runnable {

    private static final AreaRewardService _instance = new AreaRewardService();
    private static final Random _rnd = new Random();

    // === 你的條件寫死在這裡（不需要 AreaRewardConfig） ===
    private static final short MAP_ID = 4;
    private static final int CENTER_X = 33080;
    private static final int CENTER_Y = 33392;
    private static final int RADIUS = 100;

    // 60等以上才能領
    private static final int MIN_LEVEL = 52;

    // 每30分鐘
    private static final int PERIOD_MINUTES = 30;

    public static AreaRewardService getInstance() {
        return _instance;
    }

    private AreaRewardService() {}

    public void start() {
        long periodMs = PERIOD_MINUTES * 60L * 1000L;
        // 1秒後開始，之後固定每30分鐘跑一次
        GeneralThreadPool.getInstance().scheduleAtFixedRate(this, 1000L, periodMs);
    }

    @Override
    public void run() {
        try {
            for (L1PcInstance pc : L1World.getInstance().getAllPlayers()) {
                if (pc == null) continue;
                if (pc.getNetConnection() == null) continue;
                if (pc.isDead()) continue;

                // 52等以上才發
                if (pc.getLevel() < MIN_LEVEL) continue;

                // 必須在指定範圍
                if (!isInTargetArea(pc)) continue;

                // 一次只中一個
                Reward reward = rollOneReward();
                if (reward != null) {
                    giveItem(pc, reward.itemId, reward.count);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean isInTargetArea(L1PcInstance pc) {
        if (pc.getMapId() != MAP_ID) return false;

        int dx = pc.getX() - CENTER_X;
        int dy = pc.getY() - CENTER_Y;

        // 方形範圍：|dx|<=R 且 |dy|<=R（效能最好）
        return Math.abs(dx) <= RADIUS && Math.abs(dy) <= RADIUS;

        // 如果你要圓形半徑，用這個取代上面那行：
        // return (dx * dx + dy * dy) <= (RADIUS * RADIUS);
    }

    /**
     * 分段抽（十萬分比），機率完全照你給的：
     * 0.1% 龍之心
     * 0.2% 四屬龍鱗(等分)
     * 2%   3項(等分)
     * 10%  4項(等分)
     * 20%  6項(等分)
     * 剩下 67.7% => 高機率金幣3種(等分)
     */
    private Reward rollOneReward() {
        int roll = _rnd.nextInt(100000); // 0~99999

        // 0.1% = 100 / 100000
        if (roll < 100) {
            return new Reward(40466, 1); // 龍之心
        }

        // 0.2% = 200 / 100000
        if (roll < 100 + 200) {
            int[] items = {40393, 40394, 40395, 40396}; // 火/風/水/地 龍鱗
            return new Reward(items[_rnd.nextInt(items.length)], 1);
        }

        // 2% = 2000 / 100000
        if (roll < 100 + 200 + 2000) {
            int pick = _rnd.nextInt(3);
            if (pick == 0) return new Reward(47004, 1);
            if (pick == 1) return new Reward(140087, 1);
            return new Reward(140074, 1);
        }

        // 10% = 10000 / 100000
        if (roll < 100 + 200 + 2000 + 10000) {
            int pick = _rnd.nextInt(4);
            if (pick == 0) return new Reward(47002, 1);
            if (pick == 1) return new Reward(40043, 1);
            if (pick == 2) return new Reward(240074, 1);
            return new Reward(240087, 1);
        }

        // 20% = 20000 / 100000
        if (roll < 100 + 200 + 2000 + 10000 + 20000) {
            int pick = _rnd.nextInt(6);
            if (pick == 0) return new Reward(40087, 1);
            if (pick == 1) return new Reward(40074, 1);
            if (pick == 2) return new Reward(47000, 1);
            if (pick == 3) return new Reward(40441, 1);
            if (pick == 4) return new Reward(40468, 1);
            return new Reward(40489, 1);
        }

        // 剩下 67.7%：高機率金幣 3 種等分
        int pick = _rnd.nextInt(3);
        if (pick == 0) return new Reward(40308, 5000);
        if (pick == 1) return new Reward(40308, 10000);
        return new Reward(40308, 15000);
    }

    private void giveItem(L1PcInstance pc, int itemId, int count) {
        if (count <= 0) return;

        L1ItemInstance item = ItemTable.getInstance().createItem(itemId);
        if (item == null) return;

        item.setCount(count);
        pc.getInventory().storeItem(item);

        // 403 通常是「你獲得 %0。」
        pc.sendPackets(new S_ServerMessage(403, item.getName() + " (" + count + ")"));
    }

    private static class Reward {
        final int itemId;
        final int count;
        Reward(int itemId, int count) {
            this.itemId = itemId;
            this.count = count;
        }
    }
}