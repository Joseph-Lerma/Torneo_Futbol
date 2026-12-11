#!/bin/bash
# "User data" de EC2: se pega al crear la instancia (Advanced details -> User data).
# La VM se despliega sola al primer arranque, sin entrar por SSH:
#   instala Docker, clona el repo, construye las imágenes y corre deploy/desplegar.sh (k3s).
# Progreso: en la consola de EC2 -> la instancia -> Actions -> Monitor and troubleshoot ->
# Get system log, o por SSH: sudo tail -f /var/log/torneo-despliegue.log
# Tarda unos 15-20 minutos. El sitio queda en https://<IP-con-guiones>.sslip.io
RAMA=despliegue-aws
REPO=https://github.com/Joseph-Lerma/Torneo_Futbol.git

exec > >(tee /var/log/torneo-despliegue.log | logger -t torneo -s 2>/dev/console) 2>&1
set -eux

# 2 GB de swap como colchón mientras compila Maven y Angular
if [ ! -f /swapfile ]; then
  fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
  echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y git docker.io python3 openssl curl

# IP pública de la instancia (IMDSv2) -> dominio gratis con sslip.io
TOKEN=$(curl -sX PUT http://169.254.169.254/latest/api/token -H "X-aws-ec2-metadata-token-ttl-seconds: 300")
IP=$(curl -s -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/public-ipv4)
DOMINIO="${IP//./-}.sslip.io"

rm -rf /opt/torneo
git clone --depth 1 -b "$RAMA" "$REPO" /opt/torneo
cd /opt/torneo
HOME=/root DOMINIO="$DOMINIO" bash deploy/desplegar.sh

echo "TORNEO LISTO: https://$DOMINIO"
