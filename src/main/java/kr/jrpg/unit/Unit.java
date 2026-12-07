package kr.jrpg.unit;

import kr.jrpg.skill.AttackSkill;
import kr.jrpg.skill.GuardSkill;
import kr.jrpg.skill.Skill;
import kr.jrpg.type.Element;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 전투에 참여하는 모든 유닛의 공통 부모.
 * Comparable 로 속도 내림차순 정렬된다 (빠른 유닛이 먼저 행동).
 *
 * HP/MP 는 외부에서 직접 대입하지 않고 takeDamage / heal / spendMp / restoreMp 로만 바꾼다.
 */
public abstract class Unit implements Comparable<Unit> {
    protected final String name;
    protected final Stats stats;
    protected final Element defElement;
    protected int currentHp;
    protected int currentMp;

    private final Skill basicAttack;
    private final Skill guard = GuardSkill.basic();
    private final List<Skill> skills = new ArrayList<>();

    /** 이번 라운드 받는 데미지 배율. 평소 1.0, 방어 0.0(완전 방어), 철벽 0.5 */
    private double guardRate = 1.0;

    protected Unit(String name, Stats stats, Element defElement) {
        this.name = name;
        this.stats = stats;
        this.defElement = defElement;
        this.currentHp = stats.getMaxHp();
        this.currentMp = stats.getMaxMp();
        this.basicAttack = AttackSkill.basic(defElement);
    }

    // ── 행동 결정 방식만 다르다: Hero 는 플레이어 입력, Enemy 는 AI ──
    public abstract boolean isHero();

    // ── HP / MP ──
    public void takeDamage(int amount) {
        currentHp = Math.max(0, currentHp - Math.max(0, amount));
    }

    /** 회복. 기절한 유닛은 heal 로 깨어나지 않는다 (revive 사용). 실제 회복량을 돌려준다. */
    public int heal(int amount) {
        if (isFainted()) return 0;
        int before = currentHp;
        currentHp = Math.min(stats.getMaxHp(), currentHp + Math.max(0, amount));
        return currentHp - before;
    }

    /** 기절 상태에서 최대 HP 의 ratio 만큼으로 부활 */
    public void revive(double ratio) {
        if (!isFainted()) return;
        currentHp = Math.max(1, (int) Math.round(stats.getMaxHp() * ratio));
    }

    public boolean canPay(int mpCost) {
        return currentMp >= mpCost;
    }

    public void spendMp(int amount) {
        currentMp = Math.max(0, currentMp - amount);
    }

    public int restoreMp(int amount) {
        int before = currentMp;
        currentMp = Math.min(stats.getMaxMp(), currentMp + Math.max(0, amount));
        return currentMp - before;
    }

    public boolean isFainted() {
        return currentHp <= 0;
    }

    // ── 방어 ──
    public void setGuard(double rate) {
        guardRate = Math.min(guardRate, rate);
    }

    public void clearGuard() {
        guardRate = 1.0;
    }

    public double getGuardRate() {
        return guardRate;
    }

    // ── 스킬 ──
    protected void learn(Skill skill) {
        skills.add(skill);
    }

    /** 고유 스킬 목록 (기본 공격·방어 제외) */
    public List<Skill> getSkills() {
        return Collections.unmodifiableList(skills);
    }

    public Skill getBasicAttack() {
        return basicAttack;
    }

    public Skill getGuard() {
        return guard;
    }

    /** 기본 공격 + 고유 스킬 (AI 가 고를 수 있는 공격 수단) */
    public List<Skill> getAllSkills() {
        List<Skill> all = new ArrayList<>();
        all.add(basicAttack);
        all.addAll(skills);
        return all;
    }

    // ── 정렬: 속도 내림차순 ──
    @Override
    public int compareTo(Unit o) {
        return Integer.compare(o.stats.getSpeed(), this.stats.getSpeed());
    }

    // ── getter ──
    public String getName() { return name; }
    public Stats getStats() { return stats; }
    public Element getDefElement() { return defElement; }
    public int getHp() { return currentHp; }
    public int getMp() { return currentMp; }
    public int getMaxHp() { return stats.getMaxHp(); }
    public int getMaxMp() { return stats.getMaxMp(); }
    public int getSpeed() { return stats.getSpeed(); }

    @Override
    public String toString() {
        return name + " (HP " + currentHp + "/" + stats.getMaxHp() + ")";
    }
}
