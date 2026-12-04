package kr.jrpg;

import kr.jrpg.game.Battle;
import kr.jrpg.game.Game;
import kr.jrpg.game.PlayerCommand;
import kr.jrpg.item.Item;
import kr.jrpg.skill.Skill;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.HeroClass;
import kr.jrpg.unit.Unit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * 밸런스 확인용: 단순한 자동 플레이어로 런을 여러 번 돌려 평균 도달 스테이지를 본다.
 * 실행: IDE 에서 main 실행 (테스트가 아님)
 */
public class AutoPlaySimulation {

    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 300;
        int[] reached = new int[runs];
        long total = 0;
        for (int i = 0; i < runs; i++) {
            reached[i] = playRun(new Random(i));
            total += reached[i];
        }
        java.util.Arrays.sort(reached);
        System.out.printf("런 %d회 · 평균 도달 스테이지 %.1f · 중앙값 %d · 최저 %d · 최고 %d%n",
                runs, (double) total / runs, reached[runs / 2], reached[0], reached[runs - 1]);
    }

    static int playRun(Random random) {
        Game game = new Game(random);
        List<HeroClass> classes = new ArrayList<>(List.of(HeroClass.values()));
        java.util.Collections.shuffle(classes, random);
        game.start(List.of(new Hero(classes.get(0), 0), new Hero(classes.get(1), 0), new Hero(classes.get(2), 0)));

        while (true) {
            Battle battle = game.startStage();
            while (!battle.isOver()) {
                List<PlayerCommand> cmds = new ArrayList<>();
                for (Hero h : game.getParty().getActiveAlive()) cmds.add(choose(h, battle));
                battle.playRound(cmds);
                List<Hero> bench = new ArrayList<>(game.getParty().getBenchAlive());
                for (int slot : game.getParty().slotsNeedingSwap()) game.getParty().swapIn(slot, bench.remove(0));
                if (battle.getRound() > 200) return game.getStage(); // 무한 루프 방지
            }
            game.recordBattleEnd();
            if (battle.isDefeat()) return game.getStage();
            game.healAfterVictory();
            List<Item> rewards = game.rollRewards();
            Item item = pickReward(rewards, game);
            Hero target = null;
            for (Hero h : game.getParty().getMembers()) if (item.canTarget(h)) target = h;
            game.claimReward(item, target);
        }
    }

    /** 부활 > (HP 가 낮으면) 회복 > 영입 > 강화 순으로 고른다 */
    static Item pickReward(List<Item> rewards, Game game) {
        int hp = 0, max = 0;
        for (Hero h : game.getParty().getMembers()) { hp += h.getHp(); max += h.getMaxHp(); }
        double ratio = (double) hp / max;
        Item best = rewards.get(0);
        int bestScore = -1;
        for (Item item : rewards) {
            int score = switch (item.getCategory()) {
                case REVIVE -> 4;
                case HEAL -> ratio < 0.6 ? 5 : 1;
                case RECRUIT -> 3;
                case UPGRADE -> 2;
            };
            if (score > bestScore) { bestScore = score; best = item; }
        }
        return best;
    }

    /** 고유 스킬을 쓸 수 있으면 쓰고, 상성이 가장 좋은 적을 노린다 */
    static PlayerCommand choose(Hero hero, Battle battle) {
        Skill skill = hero.getBasicAttack();
        Skill sig = hero.getSkills().get(0);
        if (hero.canPay(sig.getMpCost())) skill = sig;
        if (skill.getTargetType() == TargetType.ALLY) {
            Unit weakest = battle.alliesOf(hero).stream()
                    .min(Comparator.comparingDouble(u -> (double) u.getHp() / u.getMaxHp())).orElse(hero);
            if ((double) weakest.getHp() / weakest.getMaxHp() > 0.7) skill = hero.getBasicAttack();
            else return new PlayerCommand(hero, skill, weakest);
        }
        Skill s = skill;
        Unit target = battle.opponentsOf(hero).stream()
                .max(Comparator.comparingDouble(u -> s.getElement() == null ? 1 : s.getElement().against(u.getDefElement())))
                .orElse(null);
        return new PlayerCommand(hero, skill, target);
    }
}
