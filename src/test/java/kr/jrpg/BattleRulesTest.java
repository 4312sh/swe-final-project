package kr.jrpg;

import kr.jrpg.game.Battle;
import kr.jrpg.game.BattleEvent;
import kr.jrpg.game.DamageCalculator;
import kr.jrpg.game.PlayerCommand;
import kr.jrpg.item.Item;
import kr.jrpg.item.ItemCategory;
import kr.jrpg.item.ItemPool;
import kr.jrpg.skill.AttackSkill;
import kr.jrpg.skill.GuardSkill;
import kr.jrpg.skill.SwapSkill;
import kr.jrpg.type.Element;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.EnemyType;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.HeroClass;
import kr.jrpg.unit.Party;
import kr.jrpg.unit.Unit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** 기획서 8장 검증 시나리오 T1 ~ T7 */
class BattleRulesTest {

    private static Party partyOf(HeroClass... classes) {
        Party p = new Party();
        for (HeroClass c : classes) p.add(new Hero(c, Hero.SKIN_A));
        return p;
    }

    @Test
    void T1_화속성으로_금속성을_때리면_2배() {
        assertEquals(2.0, Element.FIRE.against(Element.METAL));
        // 모든 속성 행에 2.0 / 1.5 / 1.0 / 0.75 / 0.5 가 한 번씩
        for (Element atk : Element.values()) {
            List<Double> row = new ArrayList<>();
            for (Element def : Element.values()) row.add(atk.against(def));
            Collections.sort(row);
            assertEquals(List.of(0.5, 0.75, 1.0, 1.5, 2.0), row);
        }
    }

    @Test
    void 기획서_계산_예시_불꽃베기_도적에게_54() {
        Hero warrior = new Hero(HeroClass.WARRIOR, 0);
        Hero rogue = new Hero(HeroClass.ROGUE, 0);
        AttackSkill flameSlash = (AttackSkill) warrior.getSkills().get(0);
        DamageCalculator.Result r = DamageCalculator.calculate(warrior, rogue, flameSlash, null);
        assertEquals(1.5, r.multiplier());
        assertEquals(54, r.amount());
    }

    @Test
    void T2_속도_18이_6보다_먼저() {
        List<Unit> order = new ArrayList<>(List.of(new Hero(HeroClass.KNIGHT, 0), new Hero(HeroClass.ROGUE, 0)));
        Collections.sort(order);
        assertEquals("도적", order.get(0).getName());
    }

    @Test
    void T3_같은_속도는_반반() {
        int rogueFirst = 0;
        Random random = new Random(42);
        for (int i = 0; i < 1000; i++) {
            Hero a = new Hero(HeroClass.ROGUE, 0);
            Hero b = new Hero(HeroClass.ROGUE, 1);
            List<Unit> order = new ArrayList<>(List.of(a, b));
            Collections.shuffle(order, random);
            Collections.sort(order);
            if (order.get(0) == a) rogueFirst++;
        }
        assertTrue(rogueFirst > 430 && rogueFirst < 570, "선공 비율 " + rogueFirst);
    }

    @Test
    void T4_대상이_먼저_쓰러지면_다른_적으로_재지정() {
        Party party = partyOf(HeroClass.ROGUE, HeroClass.ARCHER);
        Enemy weak = new Enemy(EnemyType.SLIME, 1);
        Enemy other = new Enemy(EnemyType.GOBLIN, 1);
        weak.takeDamage(weak.getMaxHp() - 1); // 한 방이면 쓰러짐
        Battle battle = new Battle(party, List.of(weak, other), new Random(1));

        Hero rogue = party.getActive(0);   // 속도 18
        Hero archer = party.getActive(1);  // 속도 15
        List<BattleEvent> events = battle.playRound(List.of(
                new PlayerCommand(rogue, rogue.getBasicAttack(), weak),
                new PlayerCommand(archer, archer.getBasicAttack(), weak)));

        assertTrue(weak.isFainted());
        assertTrue(events.stream().anyMatch(e -> e instanceof BattleEvent.Retarget r && r.newTarget() == other));
    }

    @Test
    void T5_출전_1명_기절_대기_1명이면_교체() {
        Party party = partyOf(HeroClass.MAGE, HeroClass.WARRIOR, HeroClass.KNIGHT);
        Hero mage = party.getActive(0);
        mage.takeDamage(9999);
        assertEquals(List.of(0), party.slotsNeedingSwap());

        Hero knight = party.getBench().get(0);
        party.swapIn(0, knight);
        assertSame(knight, party.getActive(0));
        assertTrue(party.getBench().contains(mage));
        assertTrue(party.slotsNeedingSwap().isEmpty());
    }

    @Test
    void T6_파티_6명이면_영입_후보_없음() {
        Party party = partyOf(HeroClass.values());
        for (int i = 0; i < 200; i++) {
            for (Item item : ItemPool.roll(party, new Random(i), 3)) {
                assertNotEquals(ItemCategory.RECRUIT, item.getCategory());
            }
        }
    }

    @Test
    void T7_파티_전원_기절하면_패배() {
        Party party = partyOf(HeroClass.MAGE, HeroClass.CLERIC);
        Battle battle = new Battle(party, List.of(new Enemy(EnemyType.GOBLIN, 1), new Enemy(EnemyType.SLIME, 1)), new Random(3));
        for (Hero h : party.getMembers()) h.takeDamage(9999);
        assertTrue(battle.isDefeat());
        assertTrue(battle.isOver());
    }

    @Test
    void 부분_방어는_피해를_비율만큼_줄인다() {
        // 기사의 '철벽'처럼 0.5 배율로 막는 경우 (완전 방어와 별개로 유지)
        Hero warrior = new Hero(HeroClass.WARRIOR, 0);
        Enemy goblin = new Enemy(EnemyType.GOBLIN, 1);
        AttackSkill atk = (AttackSkill) goblin.getBasicAttack();
        int normal = DamageCalculator.calculate(goblin, warrior, atk, null).amount();
        warrior.setGuard(0.5);
        int guarded = DamageCalculator.calculate(goblin, warrior, atk, null).amount();
        assertEquals(Math.round(normal / 2.0), guarded, 1);
    }

    @Test
    void 방어하면_피해를_전혀_받지_않는다() {
        Hero warrior = new Hero(HeroClass.WARRIOR, 0);
        Enemy goblin = new Enemy(EnemyType.GOBLIN, 1);
        AttackSkill atk = (AttackSkill) goblin.getBasicAttack();
        warrior.setGuard(GuardSkill.BASIC_GUARD_RATE);
        assertEquals(0, DamageCalculator.calculate(goblin, warrior, atk, null).amount());
        // 난수보정이 있어도 마찬가지
        for (int seed = 0; seed < 20; seed++) {
            assertEquals(0, DamageCalculator.calculate(goblin, warrior, atk, new Random(seed)).amount());
        }
    }

    @Test
    void 방어한_채_라운드를_보내면_HP가_그대로다() {
        for (int seed = 0; seed < 30; seed++) {
            Party party = partyOf(HeroClass.WARRIOR, HeroClass.MAGE);
            Hero a = party.getActive(0);
            Hero b = party.getActive(1);
            int hpA = a.getHp(), hpB = b.getHp();
            Battle battle = new Battle(party, twoEnemies(), new Random(seed));

            List<BattleEvent> events = battle.playRound(List.of(
                    new PlayerCommand(a, a.getGuard(), null),
                    new PlayerCommand(b, b.getGuard(), null)));

            assertEquals(hpA, a.getHp());
            assertEquals(hpB, b.getHp());
            // 적은 공격했지만 피해는 전부 0
            assertTrue(events.stream().noneMatch(e -> e instanceof BattleEvent.Damage d && d.amount() > 0));
        }
    }

    @Test
    void HP는_0과_최대치_사이() {
        Hero h = new Hero(HeroClass.CLERIC, 0);
        h.takeDamage(10_000);
        assertEquals(0, h.getHp());
        assertEquals(0, h.heal(50)); // 기절자는 heal 로 안 깨어남
        h.revive(0.5);
        assertEquals(48, h.getHp());
        h.heal(10_000);
        assertEquals(h.getMaxHp(), h.getHp());
    }

    // ───────────── 자발적 교체 (전투 중 출전 영웅 ↔ 대기 동료) ─────────────

    private static final SwapSkill SWAP = new SwapSkill();

    private static List<Enemy> twoEnemies() {
        return List.of(new Enemy(EnemyType.SLIME, 1), new Enemy(EnemyType.GOBLIN, 1));
    }

    @Test
    void T8_교체는_행동을_소모하고_대기_동료가_출전한다() {
        Party party = partyOf(HeroClass.WARRIOR, HeroClass.MAGE, HeroClass.CLERIC);
        Hero warrior = party.getActive(0);
        Hero mage = party.getActive(1);
        Hero cleric = party.getBench().get(0);
        Battle battle = new Battle(party, twoEnemies(), new Random(1));

        List<BattleEvent> events = battle.playRound(List.of(
                new PlayerCommand(warrior, SWAP, cleric),
                new PlayerCommand(mage, mage.getGuard(), null)));

        assertSame(cleric, party.getActive(0));
        assertTrue(party.getBench().contains(warrior));
        assertTrue(events.stream().anyMatch(e -> e instanceof BattleEvent.Swap s && s.out() == warrior && s.in() == cleric));
        // 교체한 영웅은 이번 라운드에 공격하지 않는다 (교체가 곧 그 영웅의 행동)
        assertTrue(events.stream().noneMatch(e -> e instanceof BattleEvent.Damage d && d.source() == warrior));
        // 들어온 동료도 이번 라운드에는 행동하지 못한다
        assertTrue(events.stream().noneMatch(e -> e instanceof BattleEvent.Action a && a.actor() == cleric));
    }

    @Test
    void T9_교체는_방어보다_먼저_처리된다() {
        // 기사(속도 6)가 가장 느리고 도적(속도 18)이 방어(우선도 1)를 써도, 교체(우선도 2)가 먼저
        Party party = partyOf(HeroClass.KNIGHT, HeroClass.ROGUE, HeroClass.MAGE);
        Hero knight = party.getActive(0);
        Hero rogue = party.getActive(1);
        Hero mage = party.getBench().get(0);
        Battle battle = new Battle(party, twoEnemies(), new Random(2));

        List<BattleEvent> events = battle.playRound(List.of(
                new PlayerCommand(knight, SWAP, mage),
                new PlayerCommand(rogue, rogue.getGuard(), null)));

        int swapAt = -1, guardAt = -1;
        for (int i = 0; i < events.size(); i++) {
            if (swapAt < 0 && events.get(i) instanceof BattleEvent.Swap) swapAt = i;
            if (guardAt < 0 && events.get(i) instanceof BattleEvent.Guard) guardAt = i;
        }
        assertTrue(swapAt >= 0 && guardAt >= 0);
        assertTrue(swapAt < guardAt);
    }

    @Test
    void T10_교체로_빠진_영웅을_노린_적은_들어온_영웅을_공격한다() {
        int hitReplacement = 0;
        for (int seed = 0; seed < 60; seed++) {
            Party party = partyOf(HeroClass.WARRIOR, HeroClass.KNIGHT, HeroClass.MAGE);
            Hero warrior = party.getActive(0);
            Hero knight = party.getActive(1);
            Hero mage = party.getBench().get(0);
            List<Enemy> enemies = twoEnemies();
            Battle battle = new Battle(party, enemies, new Random(seed));

            List<BattleEvent> events = battle.playRound(List.of(
                    new PlayerCommand(warrior, SWAP, mage),
                    new PlayerCommand(knight, knight.getBasicAttack(), enemies.get(0))));

            for (BattleEvent e : events) {
                if (e instanceof BattleEvent.Action a && a.actor() instanceof Enemy) {
                    assertNotEquals(warrior, a.target());   // 빠진 영웅은 맞지 않는다
                    if (a.target() == mage) hitReplacement++;
                }
                // 단순 교체 때문에 '대상이 쓰러져…' 재지정 메시지가 나오면 안 된다
                assertTrue(!(e instanceof BattleEvent.Retarget));
            }
        }
        assertTrue(hitReplacement > 0); // 실제로 들어온 영웅에게 공격이 돌려진 경우가 있었다
    }

    @Test
    void T11_기절한_대기_동료로는_교체할_수_없다() {
        Party party = partyOf(HeroClass.WARRIOR, HeroClass.KNIGHT, HeroClass.MAGE);
        Hero warrior = party.getActive(0);
        Hero mage = party.getBench().get(0);
        mage.takeDamage(9999);
        Battle battle = new Battle(party, twoEnemies(), new Random(4));

        List<BattleEvent> events = battle.playRound(List.of(new PlayerCommand(warrior, SWAP, mage)));

        assertSame(warrior, party.getActive(0));
        assertTrue(events.stream().anyMatch(e -> e instanceof BattleEvent.Skip s && s.actor() == warrior));
        assertTrue(events.stream().noneMatch(e -> e instanceof BattleEvent.Swap));
    }

    @Test
    void T12_두_영웅이_같은_동료로_동시에_교체할_수_없다() {
        Party party = partyOf(HeroClass.WARRIOR, HeroClass.KNIGHT, HeroClass.MAGE);
        Hero warrior = party.getActive(0);
        Hero knight = party.getActive(1);
        Hero mage = party.getBench().get(0);
        Battle battle = new Battle(party, twoEnemies(), new Random(5));

        List<BattleEvent> events = battle.playRound(List.of(
                new PlayerCommand(warrior, SWAP, mage),
                new PlayerCommand(knight, SWAP, mage)));

        assertEquals(1L, events.stream().filter(e -> e instanceof BattleEvent.Swap).count());
        assertEquals(1L, events.stream().filter(e -> e instanceof BattleEvent.Skip).count());
        assertEquals(1L, party.getActive().stream().filter(h -> h == mage).count());
    }
}
