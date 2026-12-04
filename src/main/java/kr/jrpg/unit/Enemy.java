package kr.jrpg.unit;

/** 적 유닛. 행동은 EnemyAI 가 고른다. */
public class Enemy extends Unit {
    private final EnemyType type;

    /** 적 스탯 = 기본 스탯 × (1 + 0.08 × (스테이지 - 1)) */
    public Enemy(EnemyType type, int stage) {
        super(type.getLabel(), type.newStats().scaled(1 + 0.08 * (stage - 1)), type.getElement());
        this.type = type;
        learn(type.newSkill());
    }

    @Override
    public boolean isHero() {
        return false;
    }

    public EnemyType getType() {
        return type;
    }
}
