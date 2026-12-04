package kr.jrpg.item;

import kr.jrpg.type.StatType;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.HeroClass;
import kr.jrpg.unit.Party;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 승리 보상 후보 뽑기: 지금 쓸 수 있는 아이템 중 서로 다른 3개 */
public final class ItemPool {
    private ItemPool() {}

    public static List<Item> roll(Party party, Random random, int count) {
        List<Item> candidates = new ArrayList<>();

        // 영입: 파티에 없는 직업을 우선 1명
        List<HeroClass> missing = new ArrayList<>();
        for (HeroClass c : HeroClass.values()) {
            boolean has = false;
            for (Hero h : party.getMembers()) if (h.getHeroClass() == c) has = true;
            if (!has) missing.add(c);
        }
        HeroClass[] all = HeroClass.values();
        HeroClass recruit = missing.isEmpty() ? all[random.nextInt(all.length)] : missing.get(random.nextInt(missing.size()));
        candidates.add(new RecruitItem(recruit, random.nextInt(2)));

        // 강화 4종 중 2개
        List<Item> upgrades = new ArrayList<>(List.of(
                new UpgradeItem("힘의 숫돌", StatType.ATK, 3),
                new UpgradeItem("마력의 수정", StatType.MATK, 3),
                new UpgradeItem("생명의 열매", StatType.HP, 15),
                new UpgradeItem("바람의 깃털", StatType.SPEED, 2),
                new UpgradeItem("수호의 비늘", StatType.DEF, 3)));
        Collections.shuffle(upgrades, random);
        candidates.addAll(upgrades.subList(0, 2));

        candidates.add(new ReviveItem());
        candidates.add(new HealItem());

        candidates.removeIf(item -> !item.isAvailable(party));
        Collections.shuffle(candidates, random);
        List<Item> picked = new ArrayList<>(candidates.subList(0, Math.min(count, candidates.size())));
        // 보기 좋게 영입 → 강화 → 부활 → 회복 순으로 정렬
        picked.sort((a, b) -> a.getCategory().compareTo(b.getCategory()));
        return picked;
    }
}
