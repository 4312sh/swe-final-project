package kr.jrpg.unit;

import kr.jrpg.skill.AttackSkill;
import kr.jrpg.skill.Skill;
import kr.jrpg.type.DamageType;
import kr.jrpg.type.Element;

import java.util.function.Supplier;

/** 적 종류. 스탯은 스테이지 1 기준이며 Enemy 생성 시 스테이지 보정이 곱해진다. */
public enum EnemyType {
    GOBLIN("고블린", Element.METAL, false, 1,
            () -> new Stats(85, 20, 12, 4, 10, 6, 13),
            () -> new AttackSkill("녹슨 칼질", DamageType.PHYSICAL, Element.METAL, 14, 6, 0.0, "")),
    SLIME("슬라임", Element.WATER, false, 1,
            () -> new Stats(70, 30, 6, 11, 8, 12, 8),
            () -> new AttackSkill("물대포", DamageType.MAGIC, Element.WATER, 14, 8, 0.0, "")),
    FIRE_SLIME("불꽃 슬라임", Element.FIRE, false, 3,
            () -> new Stats(72, 30, 6, 11, 8, 11, 9),
            () -> new AttackSkill("불꽃 방울", DamageType.MAGIC, Element.FIRE, 14, 8, 0.0, "")),
    FOREST_GOBLIN("숲 고블린", Element.WOOD, false, 3,
            () -> new Stats(80, 20, 13, 4, 9, 6, 15),
            () -> new AttackSkill("덩굴 채찍", DamageType.PHYSICAL, Element.WOOD, 14, 6, 0.0, "")),
    MUD_SLIME("진흙 슬라임", Element.EARTH, false, 4,
            () -> new Stats(90, 20, 10, 8, 12, 10, 6),
            () -> new AttackSkill("진흙 덩이", DamageType.PHYSICAL, Element.EARTH, 14, 6, 0.0, "")),
    GOBLIN_CHIEF("고블린 대장", Element.METAL, true, 5,
            () -> new Stats(150, 40, 14, 8, 13, 10, 11),
            () -> new AttackSkill("대장의 일격", DamageType.PHYSICAL, Element.METAL, 20, 10, 0.0, ""));

    private final String label;
    private final Element element;
    private final boolean boss;
    private final int firstStage;
    private final Supplier<Stats> baseStats;
    private final Supplier<Skill> skill;

    EnemyType(String label, Element element, boolean boss, int firstStage,
              Supplier<Stats> baseStats, Supplier<Skill> skill) {
        this.label = label;
        this.element = element;
        this.boss = boss;
        this.firstStage = firstStage;
        this.baseStats = baseStats;
        this.skill = skill;
    }

    public String getLabel() { return label; }
    public Element getElement() { return element; }
    public boolean isBoss() { return boss; }
    /** 이 스테이지부터 등장 */
    public int getFirstStage() { return firstStage; }
    public Stats newStats() { return baseStats.get(); }
    public Skill newSkill() { return skill.get(); }
}
