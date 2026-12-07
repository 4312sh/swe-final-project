# 바톤 원정대 (가제) — Endless 2vs2 JRPG

자바프로그래밍 팀 프로젝트 · 임채건(Back end) · 윤서희(Front end)
JavaFX 턴제 RPG. 3명을 골라 출발해 전원이 쓰러질 때까지 스테이지를 이어 갑니다.

![전투 화면](docs/screenshots/3_battle.png)

## 실행 방법

필요한 것: **JDK 17 이상**, **Maven** (IntelliJ 에는 Maven 이 내장되어 있음)

```bash
mvn javafx:run          # 게임 실행
mvn test                # 규칙 테스트 (기획서 8장 T1~T7)
```

**IntelliJ**
1. `File → Open` 으로 이 폴더(pom.xml 이 있는 곳)를 연다.
2. Maven 이 JavaFX 를 내려받을 때까지 잠시 기다린다.
3. 오른쪽 Maven 탭에서 `Plugins → javafx → javafx:run` 을 더블클릭한다.
   (`Launcher.java` 의 main 을 바로 실행해도 됩니다.)

조작: 방향키 · Enter · Esc (마우스도 가능) / F 또는 상단 '속도' 버튼 = 2배속 토글 / L = 전투 기록 / F11 = 전체 화면

## 구조

```
kr.jrpg
├── Launcher            진입점
├── type/               Element(오행 상성), DamageType, TargetType, StatType
├── unit/               Unit(추상, Comparable) → Hero / Enemy, Stats, Party, HeroClass, EnemyType
├── skill/              Skill(인터페이스) → AttackSkill / HealSkill / GuardSkill
├── item/               Item(인터페이스) → Recruit / Upgrade / Revive / Heal, ItemPool
├── ai/                 EnemyAI
├── game/               Battle(라운드 루프), Game(런), DamageCalculator, BattleEvent, PlayerCommand
└── ui/                 JavaFX 화면 (전투 로직에는 입출력 코드 없음)
```

**FE ↔ BE 약속**

```java
List<BattleEvent> events = battle.playRound(commands);   // UI → 로직: PlayerCommand 목록
// 로직 → UI: 일어난 일을 순서대로 (Action, Damage, Heal, Guard, Faint, Retarget, Skip, RoundEnd)
```

로직은 결과를 계산해서 이벤트로 남기기만 하고, 화면은 그 목록을 하나씩 연출합니다.
그래서 백엔드는 화면 없이 테스트할 수 있고, 프론트는 연출만 바꿀 수 있습니다.

## 수업 내용과 연결

| 주차 | 개념 | 코드 |
|---|---|---|
| 4주차 | 리스트와 객체 설계 | `Party` (`ArrayList<Hero>`, 앞 2칸 출전) |
| 5주차 | 상속과 오버라이딩 | `Unit` → `Hero` / `Enemy`, `isHero()` |
| 6주차 | 다형성과 인터페이스 | `Skill.execute()`, `Item.apply()` (종류별 if 분기 없음) |
| 7주차 | 추상 클래스와 Comparable | `abstract class Unit implements Comparable<Unit>` → 속도순 정렬 |

## 기획서와 다른 점 / 정한 값

- 적 스탯 기본값과 보스(5스테이지마다 고블린 대장)는 기획서에 없던 값이라 새로 정했습니다 (`EnemyType`).
- 같은 스프라이트를 색만 바꿔 적 6종을 만들었습니다 (불꽃 슬라임, 진흙 슬라임, 숲 고블린 등).
- 기사의 '철벽'은 아군 전체 방어, 궁수의 '관통 화살'은 방어력 30% 무시로 정했습니다.
- 기본 '방어'는 그 라운드 피해를 완전히 막습니다. 방어 계열 행동은 속도와 상관없이 라운드 맨 앞에 처리됩니다.
- '교체'는 라운드 행동을 소모하며 방어보다도 먼저 처리됩니다. 들어온 동료는 다음 라운드부터 행동합니다.
- 전투 화면은 아군이 왼쪽, 적이 오른쪽에서 서로 마주봅니다.
- 두 번째 스킬 슬롯은 화면에만 자리를 두고 비활성으로 남겨 두었습니다.
- `AutoPlaySimulation` (test 폴더) 으로 자동 플레이 밸런스를 확인할 수 있습니다.

## 에셋

- 배경·캐릭터 도트: 팀 피그마 디자인 시안 v2 (AI 생성 후 보정)
- 폰트 (모두 SIL OFL): Do Hyeon, Press Start 2P, Silkscreen, Galmuri11
