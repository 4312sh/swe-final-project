package kr.jrpg.unit;

import kr.jrpg.skill.AttackSkill;
import kr.jrpg.skill.GuardSkill;
import kr.jrpg.skill.HealSkill;
import kr.jrpg.skill.Skill;
import kr.jrpg.type.DamageType;
import kr.jrpg.type.Element;

import java.util.function.Supplier;

/**
 * 기본 캐릭터 6종 (기획서 3-3, 3-4).
 * 스킨 A/B 는 외형만 다르고 능력치·스킬은 같다.
 */
public enum HeroClass {
    WARRIOR("전사", "물리 딜러", Element.FIRE, true, "warrior",
            new String[]{"불꽃 검사", "도끼 전사"},
            () -> new Stats(120, 30, 18, 6, 14, 8, 10),
            () -> new AttackSkill("불꽃 베기", DamageType.PHYSICAL, Element.FIRE, 18, 10, 0.0,
                    "불꽃을 두른 검으로 적 1명을 벤다")),

    KNIGHT("기사", "탱커", Element.METAL, true, "knight",
            new String[]{"방패 기사", "창기사"},
            () -> new Stats(140, 30, 12, 6, 18, 12, 6),
            () -> new GuardSkill("철벽", 10, 0.5, true,
                    "이번 라운드 출전한 아군 전원의 받는 피해 50% 감소")),

    MAGE("마법사", "마법 딜러", Element.WATER, false, "mage",
            new String[]{"물방울 마녀", "소년 마도사"},
            () -> new Stats(80, 80, 5, 20, 7, 14, 12),
            () -> new AttackSkill("물의 창", DamageType.MAGIC, Element.WATER, 22, 15, 0.0,
                    "물을 창처럼 쏘아 적 1명에게 마법 피해")),

    CLERIC("성직자", "회복", Element.EARTH, false, "cleric",
            new String[]{"대지의 사제", "종의 수녀"},
            () -> new Stats(95, 70, 6, 14, 10, 16, 9),
            () -> new HealSkill("치유의 빛", 20, 15, "아군 1명의 HP 를 회복")),

    ROGUE("도적", "속공", Element.WOOD, true, "rogue",
            new String[]{"숲의 닌자", "고양이 도둑"},
            () -> new Stats(85, 40, 16, 8, 9, 8, 18),
            () -> new AttackSkill("독침", DamageType.PHYSICAL, Element.WOOD, 15, 8, 0.0,
                    "빠르게 파고들어 독침을 꽂는다")),

    ARCHER("궁수", "원거리", Element.METAL, false, "archer",
            new String[]{"엘프 궁수", "석궁 사냥꾼"},
            () -> new Stats(90, 40, 15, 10, 9, 10, 15),
            () -> new AttackSkill("관통 화살", DamageType.PHYSICAL, Element.METAL, 17, 10, 0.3,
                    "방어를 30% 무시하는 화살"));

    private final String label;
    private final String role;
    private final Element element;
    private final boolean melee;
    private final String spriteKey;
    private final String[] skinNames;
    private final Supplier<Stats> baseStats;
    private final Supplier<Skill> signature;

    HeroClass(String label, String role, Element element, boolean melee, String spriteKey,
              String[] skinNames, Supplier<Stats> baseStats, Supplier<Skill> signature) {
        this.label = label;
        this.role = role;
        this.element = element;
        this.melee = melee;
        this.spriteKey = spriteKey;
        this.skinNames = skinNames;
        this.baseStats = baseStats;
        this.signature = signature;
    }

    public String getLabel() { return label; }
    public String getRole() { return role; }
    public Element getElement() { return element; }
    /** 근접 직업이면 대상에게 뛰어들어 공격한다 (연출용) */
    public boolean isMelee() { return melee; }
    public String getSpriteKey() { return spriteKey; }
    public String getSkinName(int skin) { return skinNames[skin]; }
    public Stats newStats() { return baseStats.get(); }
    public Skill newSignatureSkill() { return signature.get(); }
}
