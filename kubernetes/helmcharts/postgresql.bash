# !/bin/bash
helm repo add bitnami https://charts.bitnami.com/bitnami
helm install postgresql bitnami/postgresql -f ./postgresql.yaml --version 18.8.13 --namespace infra --create-namespace
kubectl apply -f ../manifests/k8s-postgresql-service.yaml