package kr.jrpg.unit;

import kr.jrpg.type.StatType;

import java.util.EnumMap;
import java.util.Map;

/** 플레이어 파티원. 행동은 플레이어가 고른다. */
public class Hero extends Unit {
    public static final int SKIN_A = 0;
    public static final int SKIN_B = 1;

    private final HeroClass heroClass;
    private final int skin;
    /** 강화 아이템으로 오른 스탯 누적 (게임 오버 화면 표시용) */
    private final Map<StatType, Integer> upgrades = new EnumMap<>(StatType.class);

    public Hero(HeroClass heroClass, int skin) {
        super(heroClass.getLabel(), heroClass.newStats(), heroClass.getElement());
        this.heroClass = heroClass;
        this.skin = skin;
        learn(heroClass.newSignatureSkill());
    }

    @Override
    public boolean isHero() {
        return true;
    }

    /** 강화: 스탯 상승. HP/MP 는 늘어난 만큼 현재 값도 채워 준다. */
    public void upgrade(StatType type, int amount) {
        stats.add(type, amount);
        upgrades.merge(type, amount, Integer::sum);
        if (type == StatType.HP && !isFainted()) heal(amount);
        if (type == StatType.MP) restoreMp(amount);
    }

    /** 예) "물공 +6" — 강화가 없으면 빈 문자열 */
    public String getUpgradeSummary() {
        StringBuilder sb = new StringBuilder();
        upgrades.forEach((type, amount) -> {
            if (sb.length() > 0) sb.append(", ");
            sb.append(type.getLabel()).append(" +").append(amount);
        });
        return sb.toString();
    }

    public HeroClass getHeroClass() { return heroClass; }
    public int getSkin() { return skin; }
    public String getSkinName() { return heroClass.getSkinName(skin); }
    /** 예) "warrior_a" */
    public String getSpriteKey() { return heroClass.getSpriteKey() + (skin == SKIN_A ? "_a" : "_b"); }
}
