package kr.jrpg.game;

import kr.jrpg.item.Item;
import kr.jrpg.item.ItemCategory;
import kr.jrpg.item.ItemPool;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 런(한 판) 전체 관리: 파티, 스테이지, 기록.
 * 전투 승리 → 회복 → 보상 3택1 → 다음 스테이지 … 전멸하면 끝.
 */
public class Game {
    public static final int STARTING_PICKS = 3;
    public static final int REWARD_CHOICES = 3;

    private final Random random;
    private final Party party = new Party();
    private int stage = 1;
    private Battle battle;

    // 게임 오버 화면에 보여줄 기록
    private int enemiesDefeated;
    private int finishedRounds;
    private int recruited;

    public Game(Random random) {
        this.random = random;
    }

    /** 시작 캐릭터 3명으로 파티 구성 (앞 2명 출전, 1명 대기) */
    public void start(List<Hero> picks) {
        if (picks.size() != STARTING_PICKS) throw new IllegalArgumentException("시작 캐릭터는 3명이어야 합니다");
        for (Hero h : picks) party.add(h);
    }

    /** 현재 스테이지의 전투 생성 */
    public Battle startStage() {
        battle = new Battle(party, EnemyFactory.forStage(stage, random), random);
        return battle;
    }

    /** 전투가 끝났을 때 한 번 호출 (승패 무관): 기록 누적 */
    public void recordBattleEnd() {
        for (Enemy e : battle.getEnemies()) if (e.isFainted()) enemiesDefeated++;
        finishedRounds += battle.getRound() - 1;
    }

    /**
     * 승리 후 생존한 동료 HP 20% 회복.
     * @return 영웅별 {회복 전 HP, 회복 후 HP} (화면 요약용)
     */
    public Map<Hero, int[]> healAfterVictory() {
        Map<Hero, int[]> result = new LinkedHashMap<>();
        for (Hero h : party.getMembers()) {
            int before = h.getHp();
            h.heal((int) Math.round(h.getMaxHp() * 0.2));
            result.put(h, new int[]{before, h.getHp()});
        }
        return result;
    }

    public List<Item> rollRewards() {
        return ItemPool.roll(party, random, REWARD_CHOICES);
    }

    /** 보상 적용 후 다음 스테이지로 */
    public void claimReward(Item item, Hero target) {
        if (item != null) {
            if (item.needsTarget() && (target == null || !item.canTarget(target))) {
                throw new IllegalArgumentException("대상을 골라야 하는 아이템입니다");
            }
            item.apply(party, target);
            if (item.getCategory() == ItemCategory.RECRUIT) recruited++;
        }
        stage++;
    }

    public boolean isOver() {
        return party.isAllFainted();
    }

    public Party getParty() { return party; }
    public Battle getBattle() { return battle; }
    public int getStage() { return stage; }
    public int getEnemiesDefeated() { return enemiesDefeated; }
    public int getRoundsPlayed() { return finishedRounds; }
    public int getRecruited() { return recruited; }
}
