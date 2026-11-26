# 정보나루 실제 응답 샘플

여기에 넣은 `.json` 파일은 `RealSampleTest`가 자동으로 검사한다. 이 폴더에 넣기 전에 **인증키가 들어 있지 않은지** 꼭 확인한다.

| 파일 | 저장한 날 | 테스트가 확인하는 것 |
|---|---|---|
| `libSrchByBook_9788936434120_11.json` | 2026-11-23 | 파싱 성공, 받은 개수 = resultNum, libCode 모두 있음 |
| `srchBooks_9788936434120.json`, `srchBooks_title.json` | 2026-11-23 | 파싱 성공, isbn13은 비었거나 13자리, 제목 있음 |
| `bookExist_711618_9788936434120.json` | 2026-11-23 | 파싱 성공 — hasBook·loanAvailable 값이 Y/N |
| `error_badkey.json` | 2026-11-22 (틀린 키) | 파서가 "정보나루 오류 응답"으로 판정 (`authErr`) |
| `error_inactive.json` | 2026-11-22 (승인 대기 키) | 같음 (`vitalizationErr`) |

처음에는 개발용 화면 `/dev/raw`(응답 속 키를 `****`로 가려 줌)로 받았다. 그 화면은 실제 데이터 검증을 마치고 2026-11-27에 지웠다.

새 샘플이 필요하면 PowerShell에서 사용자 환경변수의 키를 꺼내 바로 넘긴다. 키를 직접 입력하거나 화면에 출력하지 않는다.

```powershell
$k = [Environment]::GetEnvironmentVariable('D4L_AUTH_KEY','User'); curl.exe -s -o srchBooks_새것.json "https://data4library.kr/api/srchBooks?authKey=$k&isbn13=9788936434120&format=json"; Remove-Variable k
```

- 브라우저 주소창에 키를 넣지 않는다. 방문 기록에 남는다.
- 2026-11-23에 받은 응답의 `request` 부분에는 authKey가 들어 있지 않았다. 그래도 저장한 파일에서 키를 한 번 더 검색한다.
