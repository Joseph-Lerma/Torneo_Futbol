# Despliegue en AWS con Kubernetes (k3s)

Además del `docker compose up` local que pide el enunciado, el sistema se desplegó en una VM de
AWS con **k3s**, un Kubernetes liviano de un solo nodo. Todo sale por **un dominio con HTTPS**:

| Ruta | Va a |
|---|---|
| `/` | frontend (nginx con el build de producción de Angular) |
| `/auth` | Keycloak |
| `/api/tabla`, `/api/goleadores` | estadisticas-service |
| `/api/...` (el resto) | torneo-service |

Postgres (una base por servicio), RabbitMQ y MinIO quedan solo dentro del clúster. El certificado
lo emite Let's Encrypt con cert-manager. El dominio es gratis: `<IP-con-guiones>.sslip.io`.

## Archivos

| Archivo | Qué hace |
|---|---|
| `deploy/aws-user-data.sh` | Se pasa como *user data* al crear la instancia. Al primer arranque instala Docker, clona el repo y corre `desplegar.sh`, sin entrar por SSH. Al principio del archivo está la rama que clona (`RAMA=`). |
| `deploy/desplegar.sh` | Instala k3s y cert-manager, genera contraseñas aleatorias (secreto `torneo-secretos`), adapta el realm al dominio, construye las 3 imágenes en la VM y aplica los manifiestos. Se puede volver a correr. |
| `deploy/k8s/*.yaml` | Manifiestos: bases de datos, RabbitMQ, MinIO, Keycloak, los dos servicios, el frontend y el Ingress con TLS. |
| `frontend/Dockerfile`, `frontend/nginx.conf` | Imagen del frontend. |
| `frontend/src/environments/environment.prod.ts` | Rutas relativas al dominio (`/api`, `/auth`), para que la misma imagen sirva en cualquier dominio. El desarrollo local (`pnpm start`) sigue usando `environment.ts`. |

## Crear la VM (una sola vez)

Todo desde **CloudShell** en la consola de AWS, región `us-east-1`:

```bash
curl -sLo ud.sh https://raw.githubusercontent.com/Joseph-Lerma/Torneo_Futbol/despliegue-aws/deploy/aws-user-data.sh
AMI=$(aws ssm get-parameter --name /aws/service/canonical/ubuntu/server/24.04/stable/current/amd64/hvm/ebs-gp3/ami-id --query Parameter.Value --output text)
SG=$(aws ec2 create-security-group --group-name torneo-sg --description "Torneo futbol web y ssh" --query GroupId --output text)
for p in 22 80 443; do aws ec2 authorize-security-group-ingress --group-id $SG --protocol tcp --port $p --cidr 0.0.0.0/0; done
aws ec2 run-instances --image-id $AMI --instance-type t3.medium --security-group-ids $SG \
  --user-data file://ud.sh \
  --block-device-mappings '[{"DeviceName":"/dev/sda1","Ebs":{"VolumeSize":30,"VolumeType":"gp3"}}]' \
  --tag-specifications 'ResourceType=instance,Tags=[{Key=Name,Value=torneo-k3s}]'
```

- **t3.medium (4 GB)** es lo mínimo: Keycloak más dos Spring Boot no caben en menos.
- La primera vez tarda **15 a 20 minutos** (construye las imágenes). Para ver el avance:
  `aws ec2 get-console-output --instance-id <id> --latest --output text | grep torneo | tail`
- Al final queda en `https://<IP-con-guiones>.sslip.io`. La contraseña del admin de Keycloak
  (usuario `admin`) está en el secreto:
  `sudo k3s kubectl -n torneo get secret torneo-secretos -o jsonpath='{.data.KEYCLOAK_ADMIN_PASSWORD}' | base64 -d`

Despliegue actual: instancia `i-04c2d6a8f6a8eaeae` (`torneo-k3s`).

## Detener y volver a encender

Detenida no cobra cómputo, solo el disco (unos USD 0,08 al día):

```bash
aws ec2 stop-instances --instance-ids i-04c2d6a8f6a8eaeae
```

Al encenderla, **AWS le da otra IP pública** y el dominio cambia. Como el dominio está en Keycloak,
en el certificado y en la configuración de los servicios, hay que volver a correr el script. Los
datos y las imágenes se conservan, así que tarda unos 5 minutos:

```bash
aws ec2 start-instances --instance-ids i-04c2d6a8f6a8eaeae
aws ec2 wait instance-running --instance-ids i-04c2d6a8f6a8eaeae
aws ec2-instance-connect ssh --instance-id i-04c2d6a8f6a8eaeae --os-user ubuntu
# ya dentro de la VM:
cd /opt/torneo && sudo git pull
IP=$(curl -s https://checkip.amazonaws.com)
sudo DOMINIO="${IP//./-}.sslip.io" bash deploy/desplegar.sh
```

Para que la URL no cambie se le puede asociar una **IP elástica** (unos USD 0,12 al día). Con eso
el dominio queda fijo y basta con encender la instancia.

## Actualizar después de cambios en el código

Dentro de la VM: `cd /opt/torneo && sudo git pull` y volver a correr `deploy/desplegar.sh` con el
mismo `DOMINIO`. Reconstruye las imágenes y reinicia los servicios.

## Comandos útiles (dentro de la VM)

```bash
export KUBECONFIG=/etc/rancher/k3s/k3s.yaml
sudo -E kubectl -n torneo get pods                    # estado de todo
sudo -E kubectl -n torneo logs deploy/torneo-service  # logs de un servicio
sudo -E kubectl -n torneo get certificate             # READY=True cuando el HTTPS está emitido
sudo tail -f /var/log/torneo-despliegue.log           # registro del primer arranque
```

## Borrar todo al terminar el semestre

```bash
aws ec2 terminate-instances --instance-ids i-04c2d6a8f6a8eaeae
aws ec2 wait instance-terminated --instance-ids i-04c2d6a8f6a8eaeae
aws ec2 delete-security-group --group-name torneo-sg
```

## Limitaciones conocidas

- **Keycloak** corre en modo `start-dev` y reimporta `infra/keycloak/realm.json` al reiniciarse.
  Los usuarios del realm (`organizador`, `delegado`) siempre están. Las cuentas de delegado que
  crea torneo-service al inscribir un equipo (o las que se creen a mano en la consola) se pierden si
  el pod de Keycloak se reinicia o se vuelve a desplegar; el equipo sigue en la base, y la cuenta se
  vuelve a crear en la consola de Keycloak con el rol `delegado` y el atributo `equipo_id` del equipo.
- **Una réplica de cada cosa y un solo nodo:** alcanza para la demostración, no para alta
  disponibilidad.
- **`enableServiceLinks: false`** en los pods de la aplicación. Sin eso, Kubernetes inyecta
  variables como `RABBITMQ_PORT=tcp://10.43.x.x:5672` (por el Service `rabbitmq`), y Spring las
  toma como su configuración y no arranca.
