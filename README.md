# 온라인 쇼핑몰 연계 시스템(EAI)

온라인 쇼핑몰의 분산된 업무(주문, 회계, 운송)를 통합하여 데이터 안정화를 지원하는 시스템입니다.

## 주문 처리 과정

```text
외부 시스템
  │ 1. 주문 XML 전송 (API 호출)
  ▼
 EAI
  ├─ 2. 주문 저장 ──▶ 쇼핑몰 DB
  └─ 3. CSV 업로드 ─▶ 회계용 FTP

배치 처리
  ├─ 업로드에 실패한 CSV 재시도 ─▶ 회계용 FTP
  └─ 운송 등록 ──▶ 운송회사 DB

```

1. **주문 수신**: 외부에서 이 시스템의 API를 호출해 주문 XML을 전송합니다.
2. **주문 저장**: 받은 주문을 쇼핑몰 DB에 자동으로 저장합니다. (기존에는 담당자가 직접 입력)
3. **회계 연계**: 등록된 데이터를 회계용 CSV 파일로 만들어 바로 FTP에 업로드합니다. 실패하면 배치가 성공할 때까지 다시 시도합니다.
4. **운송 등록**: 저장한 주문을 운송회사 DB에 직접 등록합니다.

## 전체 구조

```mermaid
flowchart LR
    client["외부 시스템"]
    eai["EAI<br/>(Spring Boot)"]
    ftp[/"FTP<br/>(회계팀)"/]
    orderTb[("쇼핑몰 DB<br/>ORDER_TB")]
    shipmentTb[("운송회사 DB<br/>SHIPMENT_TB")]

    client -->|"주문 XML 전송"| eai
    eai <-->|"주문 저장, 조회, 상태 변경"| orderTb
    eai -->|"CSV 업로드"| ftp
    eai -->|"운송 등록 (배치)"| shipmentTb
```

## 설계 원칙

- 아래 결정 사항은 요구 사항에 따라 바뀔 수 있으므로, 인터페이스나 설정값을 활용해 쉽게 변경할 수 있도록 구현합니다.

## 결정 사항

| 항목 | 결정 내용                              |
| --- |------------------------------------|
| FTP 업로드 파일 형식 | CSV + BOM => 엑셀 파일로 바로 열람 가능하도록 함                               |
| 주문 XML 형식 | 루트 태그 없이 HEADER와 ITEM을 나열하는 형식에 대응 |

## 기술 스택

- Java 21
- Spring Boot 4.2.1 (Web MVC, JDBC)
- Oracle Database
- Gradle

## 실행 설정

`.env.example`을 `.env`로 복사하고 주문 DB(`DB_*`)와 운송 DB(`SHIPMENT_DB_*`) 접속 정보, `APPLICANT_KEY`, `APPLICANT_NAME`, FTP 접속 정보(`FTP_*`)를 모두 입력합니다. 값이 없으면 기동에 실패합니다.

### 로그

로그는 콘솔과 함께 실행 위치의 `logs` 폴더에 저장됩니다.

| 파일 | 내용 |
| --- | --- |
| `shopping-mall-eai.log` | 전체 로그 |
| `shopping-mall-eai-error.log` | WARN, ERROR 로그만 저장 (전체 로그에도 함께 저장) |

- 날짜가 바뀌거나 10MB를 넘으면 파일을 나누고, 이전 파일은 `.gz`로 압축합니다.
- 이전 파일은 종류별로 30일간, 합계 1GB까지 보관하고 오래된 것부터 삭제합니다.
- 분할과 보관 기준은 `application.yaml`의 `logging`에서, WARN 이상 로그의 파일명과 레벨은 `logback-spring.xml`에서 바꿀 수 있습니다.

## 주요 기능

### 1. 주문 업로드 API

업로드한 XML의 주문을 `ORDER_TB`에 저장합니다.

#### 요청

| 항목 | 내용 |
| --- | --- |
| 메서드, 경로 | `POST /order/upload` |
| Content-Type | `multipart/form-data` |
| 필드 | `file` (필수, 주문 XML 파일) |
| 문자 인코딩 | UTF-8 또는 MS949(EUC-KR 포함). XML 선언의 `encoding` 값은 사용하지 않고 자동으로 판별 |
| 파일 크기 | 최대 1MB (Spring Boot 기본값) |

```bash
curl -F "file=@src/main/resources/sample_data.xml" http://localhost:8080/order/upload
```

XML은 루트 태그 없이 `HEADER`(주문자)와 `ITEM`(상품)을 나열합니다. 순서는 상관없습니다.

```xml
<HEADER>
    <USER_ID>USER01</USER_ID>
    <NAME>홍길동</NAME>
    <ADDRESS>서울특별시 강남구</ADDRESS>
</HEADER>
<ITEM>
    <USER_ID>USER01</USER_ID>
    <ITEM_ID>ITEM01</ITEM_ID>
    <ITEM_NAME>우산</ITEM_NAME>
    <PRICE>19000</PRICE>
</ITEM>
```
- ITEM 하나를 주문 한 건으로 보며, 주문자는 `USER_ID`가 같은 HEADER로 찾습니다.
- 받는 xml 파일 형식이 달라지면 `OrderXmlParser`의 구현체를 바꿔 대응할 수 있습니다.

#### 응답

**성공**: `200 OK`, 본문 없음

- 값이 누락됐거나 맞는 HEADER가 없는 ITEM은 제외하고 나머지만 저장합니다. 한 건이라도 저장하면 200으로 응답하며, 제외한 내역은 응답이 아니라 로그에만 남습니다.
- ITEM이 없는 HEADER는 주문이 아니므로 저장하지 않고 로그에 남깁니다.

**실패**: 상태 코드와 JSON 본문. 파일 전체를 저장하지 않습니다.

```json
{
  "code": "INVALID_XML_FORMAT",
  "message": "지원하지 않는 XML 형식입니다."
}
```

#### 저장 규칙

- 같은 파일을 다시 업로드하면 중복 저장됩니다.
- `ORDER_ID`는 `APPLICANT_KEY`별로 `A001`부터 순서대로 발급합니다. (대문자 1자 + 숫자 3자리)
  - 순서: `A001` … `A999` → `B001` … `Z999`
  - 대문자가 바뀔 때마다 WARN 로그를 남깁니다. 저장에 실패해 다시 발급하면 같은 로그가 또 남을 수 있습니다.
  - ID가 부족해지면 `IdGenerator` 구현체와 ID 발급 규칙을 변경해 자릿수를 늘립니다.

### 2. 회계팀 파일 저장

주문을 저장할 때마다 CSV 파일 하나를 로컬에 저장한 뒤 바로 FTP 서버에 업로드합니다. 실패한 파일은 로컬에 남겨 두고 배치가 다시 업로드합니다.

| 항목 | 내용                                                                                 |
| --- |------------------------------------------------------------------------------------|
| 재시도 배치 주기 | 30초 (`eai.ftp.batch-cron`)                                                         |
| 전송 대기 폴더 | `data/ftp-pending` (`eai.ftp.pending-dir`)                                         |
| 업로드 위치 | `FTP_URL` 서버의 `FTP_PATH` 폴더                                                        |
| 파일명 | `{APPLICANT_NAME}_{yyyyMMdd_HHmmssSSS}.csv`                                        |
| 컬럼 | `ORDER_ID`, `USER_ID`, `ITEM_ID`, `NAME`, `ADDRESS`, `ITEM_NAME`, `PRICE` (첫 줄은 컬럼명) |

- 업로드하는 동안 서버가 중단돼도 다시 보낼 수 있도록 CSV를 먼저 전송 대기 폴더에 저장하고, 성공하면 지웁니다. 따라서 **남아 있는 `.csv`가 미전송 목록**입니다.
- 인코딩은 UTF-8(BOM 포함), 줄바꿈은 CRLF입니다.
- 업로드에 실패하면 파일명과 원인을 ERROR 로그로 남기고 배치가 다시 시도합니다. 횟수 제한은 없습니다.
- API는 FTP 업로드를 기다리지 않고 응답합니다. 전송 대기 폴더에 CSV를 저장하지 못하면 주문도 저장하지 않고 500으로 응답합니다.
- 이름이 같은 파일이 FTP에 이미 있으면 크기를 비교해 같으면 성공, 다르면 실패로 처리합니다.

### 3. 운송 등록 배치

저장된 주문을 배치가 주기적으로 조회해 운송 DB에 등록합니다.

| 항목 | 내용                              |
| --- |---------------------------------|
| 배치 주기 | 30초 (`eai.shipment.batch-cron`) |

- `ORDER_SAVED`(주문이 DB에 저장됨)와 `SHIPMENT_CONNECTION_FAILED`(운송 DB 접속 실패) 주문을 조회해 한 건씩 `SHIPMENT_TB`에 저장하고, 주문 상태를 `SHIPMENT_SAVED`로 바꿉니다.
- `SHIPMENT_ID`는 `ORDER_ID`와 같은 형식으로 `A001`부터 발급합니다. 실패한 주문의 번호는 건너뛸 수 있습니다.
- 데이터가 제약 조건에 맞지 않는 주문은 `SHIPMENT_INVALID_DATA`로 바꾸고, 나머지 주문은 계속 등록합니다.
- 운송 DB 연결에 실패하면 중단한 뒤 다음 주기에 다시 시도합니다.
  (운송 DB 연결에 실패한 경우 `SHIPMENT_CONNECTION_FAILED`로 상태가 바뀝니다.)

## 프로젝트 규칙

### 주문 상태 종류

| 코드 | 설명 |
| --- | --- |
| ORDER_SAVED | 주문 저장 완료 |
| SHIPMENT_SAVED | 운송 등록 완료 |
| SHIPMENT_CONNECTION_FAILED | 운송 등록 중 데이터 연결 실패 |
| SHIPMENT_INVALID_DATA | 운송 데이터가 유효하지 않음(FK 불일치, 필수값 누락 등) |

FTP 업로드 결과는 주문 상태에 반영하지 않습니다.
