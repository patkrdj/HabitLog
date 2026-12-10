# HabitLog 테마 설계: 판테온과 압도하는 높이

> 화면 테마를 고를 수 있게 하면서 두 번째 테마 '압도하는 높이'를 더했다. 이 문서는 그 테마의 빛기둥 연출을 사람의 지각과 감정을 다룬 연구에 기대어 어떻게 정했는지 적은 것이다. 특히 빛기둥이 넓어지며 채워지는 부분과 다 채웠을 때의 장면을 자세히 다룬다. 2026년 12월 2일에 썼다.
>
> 수치는 설계의 출발점이고, 실제로 써 보며 고친다. 참고 문헌은 학술지, 출판사, W3C 같은 공식 출처와 대조했다. 원문을 직접 확인하지 못하고 인용 정보나 이차 출처로만 확인한 항목에는 † 표시를 했다. 설계서는 [app-experience-design.md](app-experience-design.md)다.

## 1. 테마가 바꾸는 것과 바꾸지 않는 것

| | 내용 |
|---|---|
| 같은 것 | 기록 형식, 체크 동작(누르면 ●, 길게 누르거나 '2분'을 누르면 ◐), 저녁 기록, 한 주 돌아보기, 한 달 열기와 덮기, 어제 덮기, 위젯, 접근성(누르는 자리 44px, 동작 줄이기) |
| 다른 것 | 색과 글꼴, 오늘 화면의 장면(링 ↔ 빛기둥), 달력의 무늬(타일 ↔ 둥근 천장), 시스템 막대 색 |
| 저장 | 기록 파일의 `settings.theme`. 없어도 되는 칸이라 기록 형식은 4 그대로이고, 백업 파일에도 함께 남는다. 기본 테마로 돌아가면 이 칸을 지운다 |
| 고르는 곳 | 습관 편집 아래 '화면 테마'. 웹 시제품에서는 시연 조절의 '테마'. 고르면 바로 바뀌고, 습관 저장과는 따로 저장된다 |

기본 테마 '판테온'은 지금까지와 같다. 새 기능을 만들 때는 공통 부품(목록, 카드, 시트, 입력 칸)을 한 번 만들고, 테마는 색 변수로만 그 부품을 칠한다. 테마가 따로 그리는 것은 오늘의 장면과 달력의 무늬뿐이다.

## 2. 압도하는 높이: 무엇을 보여 주나

오늘 화면 위쪽(화면 높이의 46%)은 사람보다 훨씬 큰 공간의 바닥이다. 사람의 눈은 그 공간의 크기를 몇 가지 단서로 잰다. 그래서 그 단서를 일부러 넣었다.

- **크기의 잣대**: 빛 웅덩이 곁에 작은 사람이 하나 서 있다. 키가 화면의 2%도 안 된다.
- **화면 밖으로 이어지는 것**: 양옆의 기둥은 굵기의 일부만 보이고, 기둥머리는 위로 올라가야 보인다.
- **셀 수 있는 반복**: 같은 크기의 돌단이 몇 단인지 세다 보면 높이가 느껴진다.
- **벽에 새긴 문장**: 천장 바로 아래 벽에 정체성 문장('나는 … 사람이다')이 한 줄에 말 하나씩 새겨져 있다. 올려다볼 때만 보인다. 날마다 읽는 문장은 장면 바로 아래에 따로 한 줄로 있다(3장의 '문장은 읽을 수 있게').
- **위에서 오는 빛기둥**: 맨 위 천장의 눈(오쿨루스)에서 빛이 바닥까지 내려온다. 처음에는 실처럼 가늘고, 오늘 한 만큼 가운데에서 양옆으로 넓어진다.

장면을 아래로 끌어내리거나 '올려다보기'를 누르면 벽의 문장과 천장의 눈까지 올라간다.

## 3. 빛기둥이 넓어지는 부분

처음 판은 습관 하나마다 빛줄기 하나가 따로 내려왔다. 몇 개 안 되는 것은 세지 않고도 한눈에 알기 때문이다(서브아이타이징, Kaufman 외, 1949 †). 그런데 2026년 12월 2일 폰에서 써 보니 줄기가 하나씩 따로 켜져서 빛 같지 않았다. 그래서 빛기둥 하나가 가운데에서 양옆으로 넓어지게 바꿨다. 몇 개가 남았는지는 장면 아래의 습관 목록과 '빛을 보탠 습관 2 / 4' 같은 상태 줄이 알려 준다.

| 정한 것 | 근거 | 값 |
|---|---|---|
| **빛은 하나**, 한 만큼 넓어진다 | 밝기가 고르게 이어진 영역은 하나의 덩어리로 보인다(균일 연결성, Palmer & Rock, 1994. 이것이 처음 주장만큼 먼저 일어나는 단계인지는 반론이 있다 †). 그래서 떨어진 줄기들은 물건 여러 개로 보이고, 이어진 빛은 빛 하나로 보인다. 양을 읽을 때 길이는 넓이나 명암보다 정확하다(Cleveland & McGill, 1984 †). 그래서 한 만큼은 폭이 맡고 밝기는 거든다 | 오늘 한 비율 p(●는 1, ◐는 0.5로 센다)만큼 빛기둥이 가운데에서 양옆으로 넓어진다. 폭은 다 넓어진 폭의 0.08 + 0.92 × p다. 바닥의 빛 웅덩이도 폭 30%에서 100%까지 함께 넓어진다 |
| 한 걸음씩 **같은 만큼 밝아 보이게** | 사람이 느끼는 밝기는 빛의 양에 비례하지 않고 거듭제곱 꼴로 자란다. 스티븐스는 밝기의 지수를 약 0.33으로 보고했다(Stevens, 1957 †). 그래서 CIE 1976 명도 L*처럼 휘도의 세제곱근에 가깝게 만든 척도로 간격을 맞춘다 | 빛기둥의 명도 L*는 0개일 때 22이고, p에 비례해 다 했을 때 62까지 오른다. 습관이 4개면 하나에 ΔL* 10이다. 불투명도는 이 명도에서 거꾸로 계산한다(코드의 `alphaForL`). 바닥의 빛 웅덩이는 L* 10에서 62로 오른다 |
| **빛이 지나갈 자리**가 처음부터 보이게 | 목표에 가까울수록 더 애쓴다(목표 기울기, Hull 1932 †; Kivetz 외, 2006). 남은 거리가 보여야 가까워지는 것도 보인다 | 아무것도 안 한 아침에도 천장의 눈에서 바닥까지 실처럼 가는 빛(폭 8%, L* 22)이 내려온다. 다 넓어졌을 때의 자리는 늘 아주 희미하게(L* 10) 보여서 남은 폭을 알려 준다. 경고색이나 빨간색은 쓰지 않는다(설계서 7장) |
| **누른 손과 빛이 이어지게** | 0.1초 안에 오는 반응은 내가 직접 움직인 것처럼 느껴진다(Nielsen Norman Group의 응답 시간 세 한계. 근거는 Miller 1968, Card 외 1991 †). 움직임은 끝에서 천천히 멈춰야 자연스럽다(Lasseter, 1987의 slow in and slow out; Chang & Ungar, 1993) | 누르는 순간 목록의 카드가 눌리고 햅틱이 온다. 빛기둥도 바로 넓어지기 시작한다. 0.75초 동안 감속 곡선 `cubic-bezier(0.22, 0.61, 0.36, 1)`로 넓어져서, 0.1초에 갈 길의 35%, 0.3초에 79%를 가고 끝에서 천천히 멈춘다. 비우면 0.38초 만에 가운데로 좁아든다. 되돌리기는 보상이 아니라 고치기라서 짧게 둔다 |
| **원인 다음에 결과** | 한 물체가 다른 물체에 닿는 순간 그것이 움직이면 사람은 '부딪쳐서 움직였다'고 본다(미쇼트의 발사 효과, Michotte, 1963). 다만 지연의 효과는 최근 재현 연구에서 일부만 재현됐다(White, 2025) | 바닥의 빛 웅덩이와 공간 전체의 밝기는 누른 때가 아니라 빛기둥이 96%까지 넓어진 0.52초부터 0.6초에 걸쳐 오른다. 빛 속의 먼지는 가운데부터 보이기 시작해(p 10–40%) 바깥으로 번진다(p 50–90%) |
| **매일 보는 작은 보상은 짧게** | 같은 자극을 매일 받으면 반응이 무뎌진다(설계서 1.3절) | 한 걸음의 연출은 바닥이 다 밝아지기까지 약 1.1초다 |
| **문장은 읽을 수 있게** | 보통 시력에서 읽기가 가장 빠른 글자 크기는 시각 약 0.3–2°다. 한 번에 보이는 글자가 4자까지는 많을수록 빨리 읽는다(Legge 외, 1985 †) | 장면 바로 아래에 정체성 문장을 17px 명조로 한 줄 둔다(대비 약 16 : 1, 화면 읽기 기능도 읽는다). 벽에 새긴 문장은 한 줄에 말 하나씩, 말 중간에서 끊지 않고, 글자 크기 56(휴대폰에서 시각 약 1.6°)으로 새긴다. 새긴 문장은 기본 화면에서는 보이지 않는 높이에 두어 잘린 글자가 보이지 않게 한다. 처음 판은 글자 하나가 화면 폭의 3분의 1(시각 3–4°)이었고 네 글자 넘는 말을 두 글자씩 끊어서 읽기 어려웠다. 2026년 12월 2일 폰에서 써 본 피드백으로 고쳤다 |
| **새긴 글자가 새긴 것처럼** | 사람은 빛이 위에서 온다고 여기고 그늘을 읽는다(Ramachandran, 1988) | 글자 홈의 윗면은 그늘지고 아랫단에 빛이 걸린다. 쉴 때는 어두운 돌빛이고, 다 채우면 따뜻한 돌빛으로 밝아진다. 빛기둥 앞에서는 그늘진 홈이 어둡게 보인다(곱하기 혼합) |

## 4. 다 채웠을 때

오늘 할 습관을 모두 ● 또는 ◐로 채운 첫 순간에 하루 한 번만 일어난다. 다시 비웠다가 채우면 빛만 다시 가장 밝아지고 시선은 움직이지 않는다. 하루 한 번인지는 기록 파일의 그날 `oculus` 칸으로 안다(판테온의 오쿨루스 연출과 같은 칸).

| 때(마지막으로 누른 뒤) | 일어나는 일 | 근거 |
|---|---|---|
| 0–0.52초 | 빛기둥이 끝까지 넓어진다 | 원인 다음에 결과 |
| 0.52초 | 성공 햅틱, 소리를 켠 경우 짧은 화음. 빛기둥이 0.9초에 걸쳐 명도 88까지 밝아진다(62 → 88). 빛 웅덩이가 넓어지고 작은 사람의 가장자리에 빛이 걸린다 | 습관 하나의 걸음(4개면 ΔL* 10)보다 훨씬 큰 걸음(ΔL* 26)이어서 '하나 더'가 아니라 '다 했다'로 보이게 했다 |
| 0.52–0.97초 | 0.45초 동안 시선은 바닥에 머문다. 빛이 가장 밝아지는 것을 먼저 본다 | 결과를 먼저 보게 한다 |
| 0.97–3.17초 | 시선이 2.2초 동안 천장까지 올라간다. 느리게 출발해 느리게 멈춘다 | 경외는 거대함과 '이해의 틀을 넓혀야 하는 느낌'에서 온다(Keltner & Haidt, 2003). 가상 공간에서도 거대한 장면이 경외를 부른다(Chirico 외, 2018) |
| 3.17–3.87초 | 천장의 눈이 크게 빛난다 | 장면의 정점(피크) |
| 3.87–5.77초 | 1.9초 동안 내려오며, 시선이 지나는 줄부터 위에서 아래로 읽는 순서대로 새긴 글자에 빛이 든다 | 경외는 시간이 넉넉하다는 느낌을 준다(Rudd 외, 2012). 그래서 서두르지 않는다 |
| 끝 | 빛 웅덩이 속의 작은 사람에서 멈춘다. '빛이 가득 찼어요' | 경험은 정점과 끝으로 기억된다(Kahneman 외, 1993). 끝은 빛 속의 나다. 경외는 자기를 작게 느끼게 한다(Piff 외, 2015; Yaden 외, 2019의 '자기 축소') |

- 장면을 손으로 만지면 그 자리에서 멈추고, 글자는 모두 빛을 받은 상태가 된다.
- **설계서와 다른 점**: 설계서 5장은 1초가 넘는 연출을 1년의 장미창 하나로 정했다. 이 테마는 사용자가 '압도'를 골랐으므로 하루 한 번 약 6초를 쓴다. 매일 보며 무뎌질 수 있으니 실제로 써 보고 줄일지 정한다. 볼 것은 장면을 끝까지 보는지, 손을 대 멈추는지다.
- **경외와 위압의 경계**: 설계서 2.1절의 주의처럼 앱이 사람을 누르는 것이 아니라, 사람이 자기 문장의 크기에 놀라는 방향이어야 한다. 그래서 장면의 마지막 자리는 늘 빛 속의 '나'이고, 문장은 사용자가 쓴 정체성 문장이다.

## 5. 안전과 접근성

- **번쩍임 없음**: 시안에 있던 화면 전체가 하얗게 번쩍이는 효과는 넣지 않았다. 밝아짐은 0.6–0.9초에 걸쳐 오르고 하루에 한 번이어서, WCAG의 '1초에 세 번 이하' 기준(2.3.1)보다 훨씬 아래다.
- **동작 줄이기**: 기기의 동작 줄이기가 켜져 있으면 시선 이동, 빛이 넓어지는 움직임, 떠도는 먼지가 꺼진다. 빛기둥은 바로 그 폭과 밝기가 되고, 다 채우면 바로 다 채운 상태로 바뀐다(WCAG 2.3.3, `prefers-reduced-motion`).
- **화면 읽기**: 장면은 꾸밈이라 화면 읽기 기능에서 빼고, 진행은 '빛을 보탠 습관 3 / 4'처럼 읽어 준다. 달력의 둥근 천장은 화살표 키와 ‹ › 버튼으로 날을 고를 수 있다.
- **대비**: 본문 글자 #ECE5D8과 바탕 #07080B는 약 16 : 1, 보조 글자 #A9A194는 약 7 : 1이다.
- **켤 때**: 저장된 테마는 색 전환 없이 바로 그린다. 앱은 지난 화면의 바탕색을 기억했다가 페이지가 뜨기 전 WebView를 그 색으로 칠해 둔다. 안드로이드 시스템 시작 화면(스플래시)은 앱 테마와 상관없이 밝게 잠깐 보인다.

## 6. 둥근 천장(이달)

- 바로 아래에서 올려다본 둥근 천장이다. 하루가 부채꼴 하나, 습관이 고리 하나이고, 바깥 고리가 첫 습관이다. 한 날의 칸에만 빛이 새어 든다. 천장의 구멍으로 든 빛이 별이 되는 불레의 뉴턴 기념당 계획안에서 따온 착상이다 †.
- ●는 밝게, ◐는 반쯤, 쉬는 날은 테두리만, ✕와 아직은 어두운 돌로 둔다. 실패를 빨간색으로 칠하지 않는다(설계서 3.4절).
- 고리 밖으로도 천장의 칸이 화면 너머까지 이어진다. 숫자(이달의 숫자)는 그 아래에 둔다.
- 날 고르기: 부채꼴을 누르거나, 천장에 초점을 두고 화살표 키를 쓰거나, 아래의 ‹ › 버튼(44px)을 쓴다. 가운데 눈에는 고른 날의 날짜가 뜬다.

## 7. 확인한 것과 남은 것

- **확인한 것**:
  - 줄기 판은 헤드리스 크롬과 안드로이드 14 에뮬레이터의 앱에서 0개부터 4개까지의 채움, 한 줄기의 내려옴, 다 채운 장면 전체를 확인했다.
  - 넓어지는 판은 헤드리스 크롬에서 0개부터 4개까지의 폭과 밝기(◐ 포함), 한 걸음 넓어지는 모습(0.1초 간격으로 찍음), 다 채운 장면과 올려다보기, 새긴 문장에 빛이 드는 것을 확인했다.
  - 다시 켠 뒤 장면을 다시 보여 주지 않는지, 테마가 기록 파일에 저장되고 기본 테마로 돌아가면 칸이 지워지는지 확인했다.
  - 동작 줄이기가 켜졌을 때와 다른 화면(저녁 기록, 루틴, 원칙, 한 달 덮기)의 어두운 색도 확인했다.
  - 문장 가독성을 고친 뒤 기본 화면에 잘린 글자가 없는지, 읽는 문장 아래로 습관 네 줄이 첫 화면에 다 들어오는지, 올려다볼 때와 다 채운 뒤 새긴 문장이 한 문장으로 읽히는지 확인했다.
- **남은 것**:
  - 실제 폰(갤럭시 S10 5G)에서 움직임이 부드러운지 본다.
  - 습관이 많은 날(6개면 한 걸음이 폭의 약 15%)에도 한 걸음 넓어진 것이 느껴지는지 본다.
  - 매일 보며 다 채운 장면이 무뎌지는지 본다.

## 참고 문헌

- Stevens, S. S. (1957). On the psychophysical law. *Psychological Review*, 64(3), 153–181. https://doi.org/10.1037/h0046162 (밝기 지수 0.33은 RIT 강의 자료 같은 이차 출처로 확인 †)
- CIE. CIE 1976 lightness L*. *e-ILV* 17-23-076. https://cie.co.at/eilvterm/17-23-076 ; ISO/CIE 11664-4:2019. https://www.iso.org/standard/74166.html
- Kaufman, E. L., Lord, M. W., Reese, T. W., & Volkmann, J. (1949). The discrimination of visual number. *American Journal of Psychology*, 62, 498–525. (인용 정보로 확인 †)
- Palmer, S., & Rock, I. (1994). Rethinking perceptual organization: The role of uniform connectedness. *Psychonomic Bulletin & Review*, 1(1), 29–55. https://doi.org/10.3758/BF03200760 (초록으로 확인. 반론은 같은 학술지 1(4)호의 'The proper placement of uniform connectedness' 등 †)
- Cleveland, W. S., & McGill, R. (1984). Graphical perception: Theory, experimentation, and application to the development of graphical methods. *Journal of the American Statistical Association*, 79(387), 531–554. https://doi.org/10.1080/01621459.1984.10478080 (서지 정보와 '정확도에 따라 과제의 순위를 매겼다'는 것은 확인. 길이가 넓이와 명암보다 앞선다는 순서는 원문을 읽지 못해 확인하지 못함 †)
- Hull, C. L. (1932). The goal-gradient hypothesis and maze learning. *Psychological Review*, 39. (Kivetz 외의 인용으로 확인 †)
- Kivetz, R., Urminsky, O., & Zheng, Y. (2006). The goal-gradient hypothesis resurrected. *Journal of Marketing Research*, 43, 39–58.
- Nielsen, J. Response Times: The 3 Important Limits. Nielsen Norman Group. https://www.nngroup.com/alertbox/response-times.html (근거로 드는 Miller, 1968과 Card, Robertson, & Mackinlay, 1991 *CHI '91*, 181–186의 해당 내용은 원문 미확인 †)
- Lasseter, J. (1987). Principles of traditional animation applied to 3D computer animation. *Computer Graphics*, 21(4), 35–44.
- Chang, B.-W., & Ungar, D. (1993). Animation: From cartoons to the user interface. *UIST '93*, 45–55. https://doi.org/10.1145/168642.168647
- Michotte, A. (1963). *The Perception of Causality* (T. R. Miles & E. Miles, Trans.). Methuen. ; White, P. A. (2025). Michotte's research on perceptual impressions of causality: a registered replication study. *Royal Society Open Science*. https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12434928/
- Legge, G. E., Pelli, D. G., Rubin, G. S., & Schleske, M. M. (1985). Psychophysics of reading—I. Normal vision. *Vision Research*. https://legge.dl8.umn.edu/sites/legge.psych.umn.edu/files/2020-08/Psychophysics%20of%20Reading%20I%20Normal%20Vision%20Legge%20Pelli%20Rubin%20Schleske%201985.pdf.pdf (가장 빠른 크기 범위 0.3–2°는 같은 연구실 후속 논문의 요약으로, '한 번에 4자'는 초록으로 확인 †)
- Ramachandran, V. S. (1988). Perception of shape from shading. *Nature*, 331, 163–166. https://doi.org/10.1038/331163a0
- Keltner, D., & Haidt, J. (2003). Approaching awe, a moral, spiritual, and aesthetic emotion. *Cognition and Emotion*, 17(2), 297–314. https://doi.org/10.1080/02699930302297
- Chirico, A., Ferrise, F., Cordella, L., & Gaggioli, A. (2018). Designing awe in virtual reality: An experimental study. *Frontiers in Psychology*, 8, 2351. https://doi.org/10.3389/fpsyg.2017.02351
- Rudd, M., Vohs, K. D., & Aaker, J. (2012). Awe expands people's perception of time, alters decision making, and enhances well-being. *Psychological Science*, 23(10), 1130–1136. https://doi.org/10.1177/0956797612438731
- Piff, P. K., Dietze, P., Feinberg, M., Stancato, D. M., & Keltner, D. (2015). Awe, the small self, and prosocial behavior. *Journal of Personality and Social Psychology*, 108(6), 883–899. (APA 보도자료로 확인 †)
- Yaden, D. B., 외 (2019). The development of the Awe Experience Scale (AWE-S). *The Journal of Positive Psychology*, 14(4), 474–488. https://doi.org/10.1080/17439760.2018.1484940
- Kahneman, D., Fredrickson, B. L., Schreiber, C. A., & Redelmeier, D. A. (1993). When more pain is preferred to less: Adding a better end. *Psychological Science*, 4(6), 401–405.
- W3C. WCAG 2.2 Understanding 2.3.1 Three Flashes or Below Threshold. https://www.w3.org/WAI/WCAG22/Understanding/three-flashes-or-below-threshold.html ; 2.3.3 Animation from Interactions. https://www.w3.org/WAI/WCAG21/Understanding/animation-from-interactions
