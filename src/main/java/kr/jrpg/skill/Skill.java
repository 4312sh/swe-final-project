package kr.jrpg.skill;

import kr.jrpg.game.Battle;
import kr.jrpg.type.Element;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Unit;

/**
 * 모든 행동(공격·회복·방어)의 공통 인터페이스.
 * 전투 로직은 스킬 종류를 if 로 나누지 않고 execute() 를 호출하기만 한다.
 */
public interface Skill {
    String getName();

    int getMpCost();

    TargetType getTargetType();

    /** 설명 문구 (스킬 메뉴 하단 표시용) */
    String getDescription();

    /** 메뉴에 보이는 요약. 예) "화 · 위력 18 · MP 10" */
    String getSummary();

    /** 공격 속성. 공격 스킬이 아니면 null */
    default Element getElement() {
        return null;
    }

    /** 우선도가 높은 행동은 속도와 상관없이 라운드 맨 앞에 처리된다 (방어류 = 1) */
    default int getPriority() {
        return 0;
    }

    /**
     * 실행. target 은 Battle 이 이미 살아 있는 대상으로 재지정한 뒤 넘겨준다
     * (대상이 필요 없는 스킬은 user 자신).
     * 결과는 battle.emit(...) 으로 이벤트를 남긴다.
     */
    void execute(Unit user, Unit target, Battle battle);
}
