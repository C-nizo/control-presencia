# control-presencia

Sistema de control de presencia para registrar asistencia, definir horarios y consultar su cumplimiento, desarrollado como proyecto individual de Ingeniería del Software 2 (ULPGC).

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK
- Docker Desktop con Docker Compose, para el broker de mensajería

## Módulos

- `applications/tracking-service`: servicio web de fichajes. De momento sólo ofrece la comprobación de estado `GET /health`.
- `message-broker`: configuración de ActiveMQ Classic 6.2.0.

## Pruebas

```shell
mvn test
```

`EmbeddedBrokerTest` arranca un ActiveMQ temporal y comprueba que los mensajes sobreviven a un reinicio y que se vuelven a entregar si no se confirma su procesamiento.

`ExternalBrokerTest` sólo se ejecuta si existe la variable `BROKER_URL`; sin ella aparece como omitida.

## Ejecutar tracking-service

Los argumentos son el puerto y el identificador de la instancia, que se devuelve en la cabecera `X-Node`.

```shell
mvn package
java -jar applications/tracking-service/target/tracking-service-1.0-SNAPSHOT.jar 8074 tracking-1
curl -i http://localhost:8074/health
```

## Ejecutar el broker

Las credenciales se eligen al arrancar y no se guardan en el repositorio. Deben tener sólo letras y números. En PowerShell:

```powershell
$env:BROKER_URL = "tcp://localhost:61616"
$env:BROKER_USER = "presence"
$env:BROKER_PASSWORD = "<contraseña>"
docker compose -f message-broker/compose.yaml up -d --wait
mvn test
docker compose -f message-broker/compose.yaml down
```

Los mensajes se conservan en un volumen de Docker aunque se elimine el contenedor. El puerto 61616 sólo es accesible desde el propio equipo.
