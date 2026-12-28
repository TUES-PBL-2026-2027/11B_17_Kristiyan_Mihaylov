#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

CLUSTER="${CLUSTER:-trustage}"
ENV_FILE="${ENV_FILE:-server/.env}"
KEYS_DIR="${KEYS_DIR:-server/auth-service/keys}"
SERVICES=(auth-service company-service job-service feedback-service notification-service gateway client)
IMAGES=()
for service in "${SERVICES[@]}"; do
  IMAGES+=("trustage/$service:latest")
done

k() {
  kubectl --context "kind-$CLUSTER" --namespace trustage "$@"
}

if ! kind get clusters 2>/dev/null | grep -qx "$CLUSTER"; then
  kind create cluster --name "$CLUSTER"
fi

docker compose build "${SERVICES[@]}"
kind load docker-image --name "$CLUSTER" "${IMAGES[@]}"

k apply -f k8s/namespace.yaml
k create secret generic database --from-literal=DB_USERNAME=trustage --from-literal=DB_PASSWORD=trustage \
  --dry-run=client -o yaml | k apply -f -
k create secret generic auth-env --from-env-file="$ENV_FILE" --dry-run=client -o yaml | k apply -f -
k create secret generic auth-keys --from-file="$KEYS_DIR/private.pem" --from-file="$KEYS_DIR/public.pem" \
  --dry-run=client -o yaml | k apply -f -

running="$(k get deployments -o name)"
k apply -k k8s
if [ -n "$running" ]; then
  k rollout restart deployment
fi
for service in "${SERVICES[@]}"; do
  k rollout status "deployment/$service" --timeout=10m
done

echo "Ready. Run: kubectl --context kind-$CLUSTER -n trustage port-forward service/client 3000:8080"
