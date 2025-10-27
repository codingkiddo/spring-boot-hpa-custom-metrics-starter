# Spring Boot + Kubernetes HPA (Custom Metrics) — Starter Kit

This repo shows an end‑to‑end setup to autoscale a Spring Boot service on Kubernetes using Horizontal Pod Autoscaler (HPA) with a **custom Prometheus metric (req/s)** exposed via **Prometheus Adapter**.

---

## Quickstart

### Prerequisites
- A Kubernetes cluster with `kubectl` access (and metrics‑server installed)
- Helm 3
- A container registry you can push to (set `IMAGE=yourrepo/demo:1.0.0`)

### 1) Install Prometheus stack + Adapter
```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo update

# Prometheus, Grafana, Operator CRDs
kubectl create ns monitoring || true
helm upgrade --install prom prometheus-community/kube-prometheus-stack -n monitoring   --set grafana.enabled=true

# Prometheus Adapter with custom mapping
helm upgrade --install prom-adapter prometheus-community/prometheus-adapter   -n monitoring -f monitoring/values-prom-adapter.yaml
```

### 2) Build & push the app image
```bash
export IMAGE=yourrepo/demo:1.0.0
# Build jar
mvn -q -DskipTests package
# Build & push image (Docker or any compatible CLI)
docker build -t $IMAGE .
docker push $IMAGE
```

### 3) Deploy app, metrics scrape, and HPA
```bash
# Create app namespace
kubectl apply -f k8s/namespace-apps.yaml

# Deploy app + service
# Edit k8s/deployment.yaml to point to your $IMAGE
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml

# If using Prometheus Operator, use ServiceMonitor for discovery
kubectl apply -f k8s/servicemonitor.yaml

# Create HPA targeting the custom metric
kubectl apply -f k8s/hpa.yaml
```

### 4) Generate load and watch HPA scale
```bash
kubectl apply -f k8s/hey-job.yaml
kubectl get hpa -n apps -w
kubectl get pods -n apps -l app=demo -w
```

> Tip: In Prometheus, run `sum by (pod) (rate(app_requests_total[2m]))` to verify your metric. The Adapter exposes it to the Custom Metrics API as `app_requests_per_second`.

---

## Project Tree
```
.
├─ README.md
├─ pom.xml
├─ Dockerfile
├─ src/main/java/com/codingkiddo/hpa/DemoApplication.java
├─ src/main/java/com/codingkiddo/hpa/HelloController.java
├─ src/main/resources/application.yml
├─ k8s/
│  ├─ namespace-apps.yaml
│  ├─ deployment.yaml
│  ├─ service.yaml
│  ├─ hpa.yaml
│  └─ hey-job.yaml
└─ monitoring/
   └─ values-prom-adapter.yaml
```

---

## Useful commands
```bash
# Check adapter API registration
kubectl get --raw "/apis/custom.metrics.k8s.io/v1beta1" | jq '.'

# Describe HPA decisions
kubectl describe hpa demo -n apps

# Verify Prometheus scrape
kubectl -n monitoring port-forward svc/prom-kube-prometheus-stack-prometheus 9090:9090
# Open http://localhost:9090 and query: sum by (pod) (rate(app_requests_total[2m]))

# Inspect created resources
kubectl get all -n apps
kubectl get servicemonitors -n monitoring
```
