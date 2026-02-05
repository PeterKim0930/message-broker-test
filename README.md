# Message Broker Connectivity & QoS Explorer

이 프로젝트는 4종의 주요 메시지 브로커(Kafka, RabbitMQ, NATS, Mosquitto)에 대한 연결 상태 관리, 자동 복구, 그리고 QoS(Quality of Service)별 메시지 전송을 테스트하기 위한 도구입니다.

## 주요 기능

- **실시간 상태 모니터링**: 브로커의 연결 상태를 대시보드에서 실시간으로 확인 (Connected/Disconnected).
- **복구 시간 측정**: 연결이 끊겼다가 다시 연결될 때 소요되는 시간(ms)을 자동으로 계산 및 기록.
- **QoS 테스트**: 각 브로커별로 지원되는 QoS(0, 1, 2) 수준에 맞춰 메시지 전송 테스트 가능.
- **네트워크 장애 대응 테스트**: 도커 컨테이너 중지/시작 또는 실제 네트워크 환경(Wi-Fi On/Off 등)에서의 복구 동작 검증.

## 기술 스택

- **Backend**: Kotlin 2.3, Spring Boot 3.4
- **Frontend**: React (Vite), Tailwind CSS 4.0, STOMP/SockJS (WebSocket)
- **Infrastructure**: Docker, Docker Compose
- **Brokers**:
  - Apache Kafka (Bitnami)
  - RabbitMQ (Management enable)
  - NATS (JetStream enable)
  - Eclipse Mosquitto (MQTT v5)

## 시작하기

### 1. 프로젝트 실행 (Docker)

프로젝트 루트 디렉토리에서 아래 명령어를 실행합니다:

```bash
docker-compose up --build
```

### 2. 접속 정보

- **Dashboard (Frontend)**: [http://localhost](http://localhost) (포트 80)
- **API Server (Backend)**: [http://localhost:8080](http://localhost:8080)
- **RabbitMQ Management**: [http://localhost:15672](http://localhost:15672) (guest/guest)

## 테스트 시나리오

1. **브로커 복구 테스트**:
   - `docker compose stop <broker_name>`으로 특정 브로커를 중지합니다.
   - 대시보드 상태가 Red로 변하는 것을 확인합니다.
   - `docker compose start <broker_name>`으로 다시 시작합니다.
   - 복구 완료 후 `Recovery Time`이 표시되는지 확인합니다.

2. **QoS 수준별 전송**:
   - 브로커 카드에서 QoS 0, 1, 2 버튼을 눌러 메시지를 전송합니다.
   - Activity Log에서 전송 내역을 확인합니다.

3. **네트워크 지연/차단 테스트**:
   - 다른 PC나 모바일 기기에서 접속하여 Wi-Fi를 끄거나 신호가 약한 곳으로 이동하며 상태 복구력을 확인합니다.
