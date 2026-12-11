#!/usr/bin/env bash
# Instala k3s (Kubernetes liviano) en la VM y despliega el torneo completo.
# Se puede volver a ejecutar sin problema: actualiza lo que haya cambiado.
#
# Uso (en la VM, desde la raíz del repo):
#   DOMINIO=3-91-20-15.sslip.io  EMAIL=correo@ejemplo.com  bash deploy/desplegar.sh
#
# Sin IMAGENES, construye las imágenes en la misma VM (necesita Docker) y las carga en k3s.
# Con IMAGENES=ghcr.io/<usuario> usa las publicadas por .github/workflows/imagenes.yml
# (si esos paquetes son privados, agregue GHCR_USUARIO y GHCR_TOKEN con permiso read:packages).
# EMAIL es opcional (Let's Encrypt lo usa solo para avisos).
set -euo pipefail

: "${DOMINIO:?Falta DOMINIO (el nombre DNS de la VM)}"
EMAIL="${EMAIL:-}"
IMAGENES="${IMAGENES:-}"
IMAGENES="${IMAGENES,,}"

AQUI="$(cd "$(dirname "$0")" && pwd)"
RAIZ="$(dirname "$AQUI")"
export KUBECONFIG=/etc/rancher/k3s/k3s.yaml

paso() { echo; echo "==> $*"; }

paso "1/6 k3s"
if ! command -v k3s >/dev/null; then
  curl -sfL https://get.k3s.io | sh -s - --write-kubeconfig-mode 644
fi
until kubectl get nodes 2>/dev/null | grep -q " Ready"; do sleep 3; done
echo "Esperando a Traefik (viene incluido en k3s)..."
until kubectl get crd middlewares.traefik.io >/dev/null 2>&1; do sleep 5; done

paso "2/6 cert-manager (certificados HTTPS gratis de Let's Encrypt)"
kubectl apply -f https://github.com/cert-manager/cert-manager/releases/latest/download/cert-manager.yaml >/dev/null
kubectl -n cert-manager rollout status deploy/cert-manager-webhook --timeout=300s

paso "3/6 namespace y contraseñas"
kubectl apply -f "$AQUI/k8s/00-namespace.yaml"
if ! kubectl -n torneo get secret torneo-secretos >/dev/null 2>&1; then
  kubectl -n torneo create secret generic torneo-secretos \
    --from-literal=TORNEO_DB_PASSWORD="$(openssl rand -hex 16)" \
    --from-literal=ESTADISTICAS_DB_PASSWORD="$(openssl rand -hex 16)" \
    --from-literal=RABBITMQ_PASSWORD="$(openssl rand -hex 16)" \
    --from-literal=MINIO_PASSWORD="$(openssl rand -hex 16)" \
    --from-literal=KEYCLOAK_ADMIN_PASSWORD="$(openssl rand -hex 12)"
  echo "Contraseñas generadas y guardadas en el secreto torneo-secretos."
fi
# Secreto de la cuenta de servicio de Keycloak (crea los delegados); se agrega también en despliegues viejos
if [ -z "$(kubectl -n torneo get secret torneo-secretos -o jsonpath='{.data.KEYCLOAK_SERVICIO_SECRETO}')" ]; then
  kubectl -n torneo patch secret torneo-secretos --type merge \
    -p "{\"stringData\":{\"KEYCLOAK_SERVICIO_SECRETO\":\"$(openssl rand -hex 16)\"}}"
fi
if [ -n "${GHCR_TOKEN:-}" ]; then
  kubectl -n torneo create secret docker-registry ghcr \
    --docker-server=ghcr.io --docker-username="${GHCR_USUARIO:?Falta GHCR_USUARIO}" \
    --docker-password="$GHCR_TOKEN" --dry-run=client -o yaml | kubectl apply -f -
  kubectl -n torneo patch serviceaccount default -p '{"imagePullSecrets":[{"name":"ghcr"}]}'
fi

paso "4/6 realm de Keycloak con el dominio público"
python3 - "$RAIZ/infra/keycloak/realm.json" "$DOMINIO" > /tmp/realm.json <<'PY'
import json, sys
realm = json.load(open(sys.argv[1])); dominio = sys.argv[2]
for c in realm.get("clients", []):
    if c.get("clientId") == "torneo-frontend":
        c["redirectUris"] = sorted(set(c.get("redirectUris", []) + [f"https://{dominio}/*"]))
        c["webOrigins"] = sorted(set(c.get("webOrigins", []) + [f"https://{dominio}"]))
        attrs = c.setdefault("attributes", {})
        actuales = [u for u in attrs.get("post.logout.redirect.uris", "").split("##") if u]
        attrs["post.logout.redirect.uris"] = "##".join(sorted(set(actuales + [f"https://{dominio}/*"])))
print(json.dumps(realm, indent=2))
PY
kubectl -n torneo create configmap keycloak-realm --from-file=realm.json=/tmp/realm.json \
  --dry-run=client -o yaml | kubectl apply -f -

paso "5/6 imágenes y aplicaciones"
if [ -z "$IMAGENES" ]; then
  # Construcción local: docker build y se cargan en el containerd de k3s
  command -v docker >/dev/null || { echo "Falta Docker (sudo apt-get install -y docker.io)"; exit 1; }
  for c in torneo-service estadisticas-service frontend; do
    echo "Construyendo $c (la primera vez tarda varios minutos)..."
    sudo docker build -q -t "torneo-futbol-$c:local" "$RAIZ/$c"
    sudo docker save "torneo-futbol-$c:local" | sudo k3s ctr images import - >/dev/null
  done
  RENDER=(-e "s#__IMAGENES__/\(torneo-futbol-[a-z-]*\):latest#docker.io/library/\1:local#g"
          -e "s#imagePullPolicy: Always#imagePullPolicy: Never#g")
else
  RENDER=(-e "s#__IMAGENES__#$IMAGENES#g")
fi
for f in "$AQUI"/k8s/[1-9]*.yaml; do
  sed -e "s#__DOMINIO__#$DOMINIO#g" "${RENDER[@]}" "$f" \
    | if [ -n "$EMAIL" ]; then sed "s#__EMAIL__#$EMAIL#g"; else sed "/__EMAIL__/d"; fi \
    | kubectl apply -f -
done
# Vuelve a descargar las imágenes :latest y toma el realm nuevo
kubectl -n torneo rollout restart deploy/torneo-service deploy/estadisticas-service deploy/frontend deploy/keycloak

paso "6/6 esperando a que todo arranque (Keycloak y Spring tardan 1-3 minutos)"
for d in keycloak torneo-service estadisticas-service frontend; do
  kubectl -n torneo rollout status deploy/$d --timeout=600s
done
kubectl -n torneo get pods
kubectl -n torneo get certificate

echo
echo "Listo:            https://$DOMINIO"
echo "Consola Keycloak: https://$DOMINIO/auth/admin   (usuario admin)"
echo "Contraseña admin: $(kubectl -n torneo get secret torneo-secretos -o jsonpath='{.data.KEYCLOAK_ADMIN_PASSWORD}' | base64 -d)"
echo "Si el navegador avisa de certificado, espere 1-2 minutos a que Let's Encrypt lo emita."
