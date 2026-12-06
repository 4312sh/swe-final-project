package kr.jrpg.type;

/** 스킬이 누구를 대상으로 하는지 */
public enum TargetType {
    /** 상대편 1명 */
    ENEMY,
    /** 우리편 1명 (자기 자신 포함) */
    ALLY,
    /** 자기 자신 (대상 선택 없음) */
    SELF,
    /** 우리편 출전 인원 전체 (대상 선택 없음) */
    ALL_ALLIES,
    /** 우리편 대기석의 살아 있는 동료 1명 (교체용) */
    BENCH_ALLY;

    /** 플레이어가 대상을 직접 골라야 하는지 */
    public boolean needsChoice() {
        return this == ENEMY || this == ALLY || this == BENCH_ALLY;
    }
}
