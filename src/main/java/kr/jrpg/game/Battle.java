package kr.jrpg.game;

import kr.jrpg.ai.EnemyAI;
import kr.jrpg.skill.Skill;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;
import kr.jrpg.unit.Unit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * 전투 1판 (2대2).
 *
 * 사용법 (화면 쪽):
 *   1. 출전 영웅마다 PlayerCommand 를 만든다
 *   2. List<BattleEvent> events = battle.playRound(commands);
 *   3. events 를 순서대로 연출한다
 *   4. party.slotsNeedingSwap() 이 있으면 교체 화면 → party.swapIn(...)
 *   5. isVictory() / isDefeat() 확인
 */
public class Battle {
    /** 한 행동 = 누가, 무엇을, 누구에게 */
    private record Action(Unit actor, Skill skill, Unit target) {}

    private final Party party;
    private final List<Enemy> enemies;
    private final Random random;
    private final EnemyAI ai;
    private final List<BattleEvent> events = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private int round = 1;

    public Battle(Party party, List<Enemy> enemies, Random random) {
        this.party = party;
        this.enemies = new ArrayList<>(enemies);
        this.random = random;
        this.ai = new EnemyAI(random);
    }

    // ───────────────────────── 라운드 진행 ─────────────────────────

    /** 라운드 1회를 처리하고 일어난 일을 순서대로 돌려준다 */
    public List<BattleEvent> playRound(List<PlayerCommand> commands) {
        if (isOver()) throw new IllegalStateException("이미 끝난 전투입니다");
        events.clear();

        // 1. 행동 목록 만들기 (플레이어 + 적 AI)
        List<Action> actions = new ArrayList<>();
        for (PlayerCommand c : commands) {
            if (!party.isActive(c.actor()) || c.actor().isFainted()) {
                throw new IllegalArgumentException(c.actor().getName() + "은(는) 지금 행동할 수 없습니다");
            }
            actions.add(new Action(c.actor(), c.skill(), c.target()));
        }
        for (Enemy e : getEnemiesAlive()) {
            EnemyAI.Decision decided = ai.decide(e, this);
            actions.add(new Action(e, decided.skill(), decided.target()));
        }

        // 2. 정렬: 방어류(우선도 1) 먼저 → 같은 우선도는 속도 내림차순 (Unit.compareTo)
        //    shuffle 후 안정 정렬 → 속도가 같으면 무작위 순서
        Collections.shuffle(actions, random);
        actions.sort(Comparator.comparingInt((Action a) -> -a.skill().getPriority())
                .thenComparing(Action::actor));

        // 3. 순서대로 실행
        for (Action a : actions) {
            if (isVictory() || party.getActiveAlive().isEmpty()) break;
            execute(a);
        }

        // 4. 라운드 종료 처리
        endRound();
        for (BattleEvent e : events) log.add(e.describe());
        return new ArrayList<>(events);
    }

    private void execute(Action a) {
        Unit actor = a.actor();
        if (actor.isFainted()) return;                 // 차례 전에 쓰러졌으면 행동하지 않음
        Skill skill = a.skill();
        if (!actor.canPay(skill.getMpCost())) {
            emit(new BattleEvent.Skip(actor, "MP 부족"));
            return;
        }

        Unit target = resolveTarget(actor, skill, a.target());
        if (target == null) {
            emit(new BattleEvent.Skip(actor, "대상이 없음"));
            return;
        }

        emit(new BattleEvent.Action(actor, skill, target));
        actor.spendMp(skill.getMpCost());
        skill.execute(actor, target, this);
    }

    /** 지정한 대상이 이미 쓰러졌으면 살아 있는 다른 대상으로 바꾼다 */
    private Unit resolveTarget(Unit actor, Skill skill, Unit wanted) {
        TargetType type = skill.getTargetType();
        if (type == TargetType.SELF || type == TargetType.ALL_ALLIES) return actor;

        List<Unit> pool = (type == TargetType.ENEMY) ? opponentsOf(actor) : alliesOf(actor);
        if (pool.isEmpty()) return null;
        if (wanted != null && pool.contains(wanted)) return wanted;

        Unit picked;
        if (type == TargetType.ENEMY) {
            picked = pool.get(random.nextInt(pool.size()));
        } else { // 아군 회복: HP 비율이 가장 낮은 아군
            picked = Collections.min(pool, Comparator.comparingDouble(u -> (double) u.getHp() / u.getMaxHp()));
        }
        if (wanted != null) emit(new BattleEvent.Retarget(actor, picked));
        return picked;
    }

    private void endRound() {
        List<Unit> alive = new ArrayList<>(party.getActiveAlive());
        alive.addAll(getEnemiesAlive());
        for (Unit u : alive) u.restoreMp((int) Math.ceil(u.getMaxMp() * 0.1));
        for (Hero h : party.getMembers()) h.clearGuard();
        for (Enemy e : enemies) e.clearGuard();
        emit(new BattleEvent.RoundEnd(round));
        round++;
    }

    // ───────────────────────── 스킬이 사용하는 도우미 ─────────────────────────

    public void emit(BattleEvent event) {
        events.add(event);
    }

    public Random getRandom() {
        return random;
    }

    /** unit 의 상대편 중 살아 있는 출전 유닛 */
    public List<Unit> opponentsOf(Unit unit) {
        return new ArrayList<>(unit.isHero() ? getEnemiesAlive() : party.getActiveAlive());
    }

    /** unit 의 같은 편 중 살아 있는 출전 유닛 */
    public List<Unit> alliesOf(Unit unit) {
        return new ArrayList<>(unit.isHero() ? party.getActiveAlive() : getEnemiesAlive());
    }

    // ───────────────────────── 상태 조회 ─────────────────────────

    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Enemy> getEnemiesAlive() {
        List<Enemy> list = new ArrayList<>();
        for (Enemy e : enemies) if (!e.isFainted()) list.add(e);
        return list;
    }

    /** 이번 라운드 예상 행동 순서 (살아 있는 출전 4명, 속도순) — 화면 ORDER 표시용 */
    public List<Unit> getTurnOrder() {
        List<Unit> order = new ArrayList<>(party.getActiveAlive());
        order.addAll(getEnemiesAlive());
        Collections.sort(order);
        return order;
    }

    public Party getParty() { return party; }
    public int getRound() { return round; }
    public List<String> getLog() { return Collections.unmodifiableList(log); }

    public boolean isVictory() { return getEnemiesAlive().isEmpty(); }
    public boolean isDefeat() { return party.isAllFainted(); }
    public boolean isOver() { return isVictory() || isDefeat(); }
}
