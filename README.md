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

## CI/CD

GitHub Actions (`.github/workflows/ci.yml`) изпълнява:

| Job | Къде | Кога | Какво прави |
|---|---|---|---|
| `server`, `client` | GitHub | При всеки push в `main` и pull request | Тестове на сървисите, проверка на типовете и lint |
| `build-and-push` | Self-hosted runner | При push в `main`, след тестовете | Прави 7-те образа и ги качва в GHCR с таг SHA на commit-а |
| `deploy` | Self-hosted runner | След `build-and-push` | Обновява kind клъстера `trustage` с новите образи |

Self-hosted runner-ът е Mac с Apple Silicon. На него трябва да има Docker, `kubectl`, `kind` и `kustomize`, а клъстерът да е създаден веднъж с `./k8s/deploy.sh`, защото оттам идват тайните за базата, имейла и JWT ключовете.
