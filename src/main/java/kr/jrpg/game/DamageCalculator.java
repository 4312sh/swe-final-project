package kr.jrpg.game;

import kr.jrpg.skill.AttackSkill;
import kr.jrpg.type.DamageType;
import kr.jrpg.unit.Unit;

import java.util.Random;

/**
 * 데미지 공식 (기획서 4장)
 *
 *   공격스탯 = 물리 ? 사용자.atk : 사용자.matk
 *   방어스탯 = 물리 ? 대상.def  : 대상.mdef   (관통 스킬은 일부 무시)
 *   기본데미지 = 위력 × 공격스탯 / max(1, 방어스탯)
 *   최종데미지 = max(1, round(기본데미지 × 상성배율 × 방어보정 × 난수보정))
 */
public final class DamageCalculator {
    private DamageCalculator() {}

    /** 계산 결과: 데미지와 적용된 상성 배율 */
    public record Result(int amount, double multiplier) {}

    /** random 이 null 이면 난수보정 없이 계산 (테스트용) */
    public static Result calculate(Unit user, Unit target, AttackSkill skill, Random random) {
        boolean physical = skill.getDamageType() == DamageType.PHYSICAL;
        int attack = physical ? user.getStats().getAtk() : user.getStats().getMatk();
        int defense = physical ? target.getStats().getDef() : target.getStats().getMdef();
        double effectiveDefense = Math.max(1, defense * (1.0 - skill.getPierce()));

        double base = skill.getPower() * attack / effectiveDefense;
        double multiplier = skill.getElement().against(target.getDefElement());
        double variance = (random == null) ? 1.0 : 0.9 + random.nextDouble() * 0.2;

        int amount = (int) Math.max(1, Math.round(base * multiplier * target.getGuardRate() * variance));
        return new Result(amount, multiplier);
    }
}
