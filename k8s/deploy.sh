#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

CLUSTER="${CLUSTER:-trustage}"
DB_ENV_FILE="${DB_ENV_FILE:-.env}"
ENV_FILE="${ENV_FILE:-server/.env}"
KIND_CONFIG="${KIND_CONFIG:-k8s/kind-config.yaml}"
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
  kind create cluster --name "$CLUSTER" --config "$KIND_CONFIG"
elif ! docker port "$CLUSTER-control-plane" 30080 > /dev/null 2>&1; then
  echo "Cluster $CLUSTER is stopped or was created without port 30080."
  echo "Start it with: docker start $CLUSTER-control-plane"
  echo "Or recreate it (deletes its data) with: kind delete cluster --name $CLUSTER"
  exit 1
fi

docker compose build "${SERVICES[@]}"
kind load docker-image --name "$CLUSTER" "${IMAGES[@]}"

k apply -f k8s/namespace.yaml
k create secret generic database --from-env-file="$DB_ENV_FILE" --dry-run=client -o yaml | k apply -f -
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

echo "Ready: http://localhost:3000"
