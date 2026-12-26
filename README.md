<p align="center">
  <img src="media/pingstone.png" width="100%" alt="Pingstone — 좌표 대신, 핑 한 번. V로 핑, F9로 설정">
</p>

<p align="center">
  <strong><a href="https://github.com/Kinetic27/pingstone/releases/latest">최신 릴리스에서 Pingstone 다운로드 (.jar)</a></strong>
  &nbsp; · &nbsp; <a href="https://files.minecraftforge.net/net/minecraftforge/forge/index_26.4.1.html">Forge 설치</a>
</p>

**핑스톤**은 마인크래프트에서 친구에게 위치와 의도를 함께 보내는 모드입니다. 다이아몬드 광석을 조준하고 <kbd>V</kbd>를 누른 채 오른쪽 위로 마우스를 옮겨 보세요. 키를 놓으면 친구 화면에 **자원 발견** 마커와 함께 광석 이름, 보낸 사람, 거리가 표시됩니다.

> **버전 안내** — 이 문서는 2.1.3 소스 기준입니다. 2.1.2 이하의 기본 핑 키는 <kbd>Z</kbd>입니다. 떨어진 아이템 핑과 정보 크기 조절은 2.1.3부터 지원합니다.

<p align="center">
  <img width="49%" src="media/wheel.png" alt="보내는 화면: 8방향 휠에서 자원 발견 선택">
  <img width="49%" src="media/received.png" alt="친구 화면: 다이아몬드 광석 위에 보낸 사람과 거리 표시">
  <br>
  <sub>같은 핑을 한국어로 보내고 영어로 받은 실제 플레이 화면입니다.</sub>
</p>

## 친구와 같이 설치하기

**Minecraft Java 26.4.1** · **Forge 68.0.2** · **Java 25**

1. 서버와 친구들 모두 같은 Minecraft 버전과 [Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_26.4.1.html)를 준비합니다.
2. 게임과 서버를 종료한 뒤 [릴리스](https://github.com/Kinetic27/pingstone/releases/latest)에서 **`.jar` 파일**을 받습니다. `Source code` 압축 파일은 설치용이 아닙니다.
3. **서버와 모든 플레이어**의 `mods/` 폴더에 같은 JAR을 하나씩 넣습니다. LAN도 방장과 참가자 모두 설치합니다. 기존 `mc_ping-*.jar`나 이전 `pingstone-*.jar`는 먼저 빼 주세요.
4. 게임을 실행해 **모드 → Pingstone**을 확인하고 같은 월드에 접속합니다. 친구가 보이는 곳에 <kbd>V</kbd>를 짧게 눌러 첫 핑을 보내 보세요.

CurseForge 앱에서는 해당 프로필의 `⋮` → **폴더 열기**로 `mods/`를 찾을 수 있습니다.

## 키 지정

| 조작 | 동작 |
| --- | --- |
| <kbd>V</kbd> 짧게 | 조준한 위치에 일반 핑 |
| <kbd>V</kbd> 누른 채 마우스 이동 → 키 놓기 | 선택한 방향의 핑 전송 |
| 휠에서 클릭 또는 <kbd>Esc</kbd> | 전송 취소 |
| <kbd>F9</kbd> | 표시·소리·핑 휠·서버 설정 |

이전에 지정한 키는 업데이트해도 유지됩니다. **<kbd>F9</kbd> → 핑 휠**에서 **기본 키 V** 또는 **할당 해제**를 고른 뒤 **저장**하세요. 핑 키만 바뀌고 휠 배치는 유지됩니다.

다른 키나 마우스 버튼은 **설정 → 조작 → 키 지정 → Pingstone**에서 바꿀 수 있습니다. 키 버튼을 누른 뒤 <kbd>Esc</kbd>를 누르면 해당 키의 할당이 해제됩니다.

> **MC Ping 2.1.0에서 업데이트했다면** 친구 창과 같은 <kbd>O</kbd>가 남아 있을 수 있습니다. **핑 설정 열기** 오른쪽의 **초기화**만 누르고 **완료**를 선택하세요. 이 항목만 <kbd>F9</kbd>로 돌아오고 다른 키는 유지됩니다.

<p align="center"><img src="media/keys.png" alt="Pingstone 키 지정: 핑 설정 열기 F9, 핑 휠 열기 V"></p>

## 내 화면과 소리

- **대상 표시** — 최대 128블록까지 조준합니다. 블록에는 이름과 아이템 아이콘이 뜨고, 움직이는 대상은 보이는 동안 따라갑니다. 대상이 가려지면 마지막으로 보인 위치에 핀이 남습니다.
- **떨어진 아이템** — 바닥에 떠 있는 아이템을 조준해 핑을 찍으면 화면에서 확인할 수 있는 아이템의 이름과 아이콘이 뜹니다. 여러 개가 겹쳐 있으면 묶음 수량도 표시됩니다. **개체 추적**을 끄면 핑은 처음 위치에 고정됩니다.
- **핑 휠** — 위험, 자원 발견, 가는 중, 공격, 도움 요청, 여기 모여, 물음표, 몬스터 발견이 기본입니다. 바꿀 방향을 누른 뒤 후퇴·전진·방어·유인을 포함한 12개 중 하나를 고르세요. 가운데는 일반 핑입니다.
- **표시 설정** — <kbd>F9</kbd> → **표시**에서 마커, 정보 글자, 정보 상자 크기를 각각 60~150%로 조절하세요. **정보 글자 크기**는 대상 이름과 보낸 사람·거리에, **정보 상자 크기**는 아이템 아이콘과 배경 여백에 적용됩니다. 불투명도·표시 시간과 화면 밖 표시도 조정할 수 있습니다.
- **소리 설정** — 일반 핑을 포함한 13종의 효과음을 미리 듣고 각각 음량을 바꿀 수 있습니다.

<details>
<summary><strong>F9 설정 화면 네 개 보기</strong></summary>

![표시, 소리, 핑 휠, 서버 탭의 실제 화면](media/settings.png)

**저장**해야 적용됩니다. **기본값**은 현재 탭만 되돌리고, **취소** 또는 <kbd>Esc</kbd>는 저장하지 않고 닫습니다. 모드 목록의 **Pingstone → 설정**으로도 열 수 있습니다.

</details>

### 소리만 바꾸기

**Clear**는 인공 잔향 없이 맑고 또렷하게 만든 핑 효과음 13종입니다. **2.1.2부터 기본으로 들어 있어 ZIP을 받을 필요가 없습니다.** 다른 핑 사운드팩을 사용 중이라면 먼저 꺼 주세요.

**2.1.1을 그대로 쓰는 경우** [Pingstone-Clear.zip](https://github.com/Kinetic27/pingstone/releases/download/v2.1.2/Pingstone-Clear.zip)을 받아 내 소리만 바꿀 수 있습니다.

1. 게임의 **설정 → 리소스 팩 → 팩 폴더 열기**에서 ZIP을 풀지 않고 `resourcepacks/`에 넣습니다. `mods/`에 넣는 파일이 아닙니다.
2. 원하는 사운드팩을 활성화하고 **완료**를 누릅니다. 여러 팩이 같은 핑을 바꾸면 위쪽 팩이 우선합니다.
3. <kbd>F9</kbd> → **소리 → 미리 듣기**에서 확인하세요. 팩을 끄면 설치한 모드의 기본음으로 돌아갑니다.

기존 팩도 같은 `assets/mcping/sounds/` 경로를 사용합니다. 소리만 바꾸는 경우 서버나 친구들은 따로 설치할 필요가 없습니다.

## 서버장 설정

월드에 접속해 <kbd>F9</kbd> → **서버**를 엽니다. 월드 주인 또는 권한 레벨 4의 OP만 바꿀 수 있고, 다른 플레이어는 현재 값을 볼 수 있습니다.

| 항목 | 처음 설치했을 때 | 동작 |
| --- | --- | --- |
| 전파 반경 | 500블록 | 같은 차원에서 핑 위치를 기준으로 16~4096블록 |
| 팀 전용 | 꺼짐 | 켜면 같은 `/team` 구성원에게만 공유. 무소속은 본인만 표시 |
| 기본 쿨타임 | 0틱 | 플레이어별 전송 간격, 0~200틱 |
| 연타 제한 | 꺼짐 | 켜면 5초 안에 6번 보낸 사람만 5초간 추가 전송 제한 |

<details>
<summary><strong>설정 파일과 소스 빌드</strong></summary>

이전 설정을 그대로 쓰도록 내부 모드 ID는 `mcping`입니다. 개인 설정은 `config/mcping-client.toml`, 서버 설정은 월드별 `serverconfig/mcping-server.toml`, 단축키는 게임의 `options.txt`에 저장됩니다.

JDK 25에서 `./gradlew test build`를 실행합니다. Windows에서는 `gradlew.bat test build`를 사용하세요. 결과물은 `build/libs/`에 생성됩니다.

`./gradlew soundPack`은 `build/distributions/Pingstone-Clear.zip`을 생성합니다. 일반 빌드에도 포함됩니다. ZIP에는 팩 정보, 아이콘, 게임에서 사용하는 OGG만 들어갑니다.

이미지와 효과음이 포함되어 있어 빌드에 Python은 필요하지 않습니다. 소리를 직접 합성하려면 Python 3, NumPy, SciPy, FFmpeg(`libvorbis`)를 설치한 뒤 `python3 tools/draw_sounds.py build/new-sounds`를 실행합니다. 외부 음원 없이 발진기와 고정 시드 잡음으로 생성하며, 기존 OGG가 있는 디렉터리는 덮어쓰지 않습니다. 아이콘과 휠 생성 도구에는 Pycairo가 필요합니다.

</details>

---

Pingstone은 Mojang이나 Microsoft가 제작하거나 승인한 공식 Minecraft 제품이 아닙니다.<br>
Pingstone © Kinetic27 · All Rights Reserved · [Minecraft Forge 라이선스](licenses/MinecraftForge.txt)
