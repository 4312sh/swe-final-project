package kr.jrpg.game;

import kr.jrpg.skill.Skill;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Unit;

/**
 * 화면(UI) → 전투 로직(Battle) 으로 넘어가는 플레이어 입력.
 * 출전 영웅 1명이 이번 라운드에 쓸 스킬과 대상.
 * 대상이 필요 없는 스킬(방어 등)은 target 이 null 이어도 된다.
 */
public record PlayerCommand(Hero actor, Skill skill, Unit target) {}
