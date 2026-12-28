# 11B_17_Kristiyan_Mihaylov

## Настройка

Нужни са два файла, които не са в Git:

1. `.env` с паролата за базата: `cp .env.example .env` и смени `DB_PASSWORD`.
2. `server/.env` с `ADMIN_EMAIL` и `ADMIN_PASSWORD` за първия администратор. За истински имейли добави `SPRING_PROFILES_ACTIVE=prod`, `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD` и `MAIL_FROM`. Без тях линковете за потвърждение се пишат в логовете на `auth-service`.

В `server/auth-service/keys` трябва да има RSA ключове за JWT:

```
mkdir -p server/auth-service/keys
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out server/auth-service/keys/private.pem
openssl pkey -in server/auth-service/keys/private.pem -pubout -out server/auth-service/keys/public.pem
```

## Пускане с Docker Compose

```
docker compose up -d --build --wait
```

Сайтът е на http://localhost:3000. Мрежата `frontend` свързва `client` и `gateway`, а `backend` свързва `gateway`, сървисите, Postgres и Kafka.

## Пускане с Kubernetes

Нужни са Docker, `kubectl` и `kind`. Compose и клъстерът ползват един и същ порт 3000, затова първо спри compose:

```
docker compose stop
./k8s/deploy.sh
```

Скриптът създава kind клъстера `trustage` с настройките от `k8s/kind-config.yaml`, прави образите и пуска всичко. Сайтът е на http://localhost:3000 през NodePort 30080.

```
kubectl --context kind-trustage -n trustage get pods
kind delete cluster --name trustage
```

Втората команда изтрива клъстера заедно с данните в него.

### Мрежови правила

`k8s/network-policies.yaml` забранява целия входящ трафик в namespace `trustage` и разрешава само нужните връзки:

| До | От |
|---|---|
| `client` | Отвсякъде (NodePort 30080) |
| `gateway` | `client` |
| `auth-service` | `gateway` и останалите четири сървиса |
| `company-service` | `gateway`, `job-service` |
| `job-service` | `gateway`, `feedback-service` |
| `feedback-service`, `notification-service` | `gateway` |
| Postgres | Петте Java сървиса |
| Kafka | `job-service`, `notification-service` |

Изходящият трафик не е ограничен, затова DNS работи.

Правилата се прилагат от мрежовия плъгин (CNI) на клъстера. CNI-то на kind (`kindnet`) ги прилага, проверено е с kind v0.33.0. k3s също ги прилага по подразбиране.

## Kafka

Когато се случи нещо по заявка или ремонт, `job-service` праща събитие в топика `notifications`. `notification-service` го чете и записва известие за всеки получател. Сървисите не се викат директно, затова известията не се губят, ако `notification-service` временно не работи.

- Всяко събитие има `eventId`. Ако пристигне повторно, не се създават дублирани известия.
- При временна грешка `notification-service` опитва отново около 2 минути. Съобщенията, които не могат да се обработят, отиват в `notifications.DLT`.
- `job-service` праща с `acks: all` и `enable.idempotence: true`.
- В Docker Compose портовете на Kafka (29092) и Postgres (5432) са отворени само за `127.0.0.1`. В Kubernetes двете са достъпни само вътре в клъстера.

Полетата, видовете събития и правилата за промени са в [docs/events.md](docs/events.md).

## CI/CD

GitHub Actions (`.github/workflows/ci.yml`) изпълнява:

| Job | Къде | Кога | Какво прави |
|---|---|---|---|
| `server`, `client` | GitHub | При всеки push в `main` и pull request | Тестове на сървисите, проверка на типовете и lint |
| `build-and-push` | Self-hosted runner | При push в `main`, след тестовете | Прави 7-те образа и ги качва в GHCR с таг SHA на commit-а |
| `deploy` | Self-hosted runner | След `build-and-push` | Обновява kind клъстера `trustage` с новите образи |

Self-hosted runner-ът е Mac с Apple Silicon. На него трябва да има Docker, `kubectl`, `kind` и `kustomize`, а клъстерът да е създаден веднъж с `./k8s/deploy.sh`, защото оттам идват тайните за базата, имейла и JWT ключовете.
