package kr.jrpg.game;

import kr.jrpg.skill.Skill;
import kr.jrpg.type.Element;
import kr.jrpg.unit.Unit;
import kr.jrpg.util.Josa;

/**
 * 전투 로직(Battle) → 화면(UI) 으로 넘어가는 결과 기록.
 * 로직은 이벤트를 순서대로 남기기만 하고, 화면은 이 목록을 차례로 연출한다.
 */
public sealed interface BattleEvent {

    /** 로그창에 쓰는 한 줄 설명 */
    String describe();

    /** 행동 시작: "전사의 불꽃 베기!" */
    record Action(Unit actor, Skill skill, Unit target) implements BattleEvent {
        public String describe() {
            return actor.getName() + "의 " + skill.getName() + "!";
        }
    }

    /** 대상이 이미 쓰러져서 다른 대상으로 바뀜 */
    record Retarget(Unit actor, Unit newTarget) implements BattleEvent {
        public String describe() {
            return "대상이 쓰러져 " + Josa.eulReul(newTarget.getName()) + " 노린다";
        }
    }

    record Damage(Unit source, Unit target, int amount, double multiplier, boolean guarded) implements BattleEvent {
        public String describe() {
            if (amount == 0) return Josa.eunNeun(target.getName()) + " 공격을 완전히 막았다";
            String s = Josa.eunNeun(target.getName()) + " " + amount + " 피해";
            if (multiplier != 1.0) s += " (" + Element.describe(multiplier) + ")";
            if (guarded) s += " · 방어";
            return s;
        }
    }

    record Heal(Unit source, Unit target, int amount) implements BattleEvent {
        public String describe() {
            return target.getName() + "의 HP " + amount + " 회복";
        }
    }

    record Guard(Unit source, Unit target) implements BattleEvent {
        public String describe() {
            return Josa.iGa(target.getName()) + " 방어 태세를 갖췄다";
        }
    }

    record Faint(Unit unit) implements BattleEvent {
        public String describe() {
            return Josa.iGa(unit.getName()) + " 쓰러졌다!";
        }
    }

    /** 교체: 출전 중이던 out 이 빠지고 대기하던 in 이 그 자리에 들어옴 */
    record Swap(Unit out, Unit in) implements BattleEvent {
        public String describe() {
            return Josa.iGa(in.getName()) + " " + out.getName() + " 대신 출전했다";
        }
    }

    record Skip(Unit actor, String reason) implements BattleEvent {
        public String describe() {
            return Josa.eunNeun(actor.getName()) + " 행동하지 못했다 (" + reason + ")";
        }
    }

    record RoundEnd(int round) implements BattleEvent {
        public String describe() {
            return "── 라운드 " + round + " 종료 · MP 10% 회복 ──";
        }
    }
}
