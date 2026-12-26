# control-presencia

Sistema de control de presencia para registrar asistencia, definir horarios y consultar su cumplimiento, desarrollado como proyecto individual de Ingeniería del Software 2 (ULPGC).

## Objetivo

Una organización define los horarios de su personal, registra las entradas y salidas y comprueba si lo ocurrido coincide con lo previsto. El sistema admite horarios corridos, partidos y de turnos con guardias, y calcula horas, estado actual e incidencias.

Tiene cinco servicios web independientes, tres aplicaciones de escritorio, un broker de mensajería y una entrada común con descubrimiento y balanceo de carga.

## Idea propia: justificar incidencias

Una incidencia, como un retraso o una ausencia, se puede **justificar con un motivo sin alterar lo que ocurrió**.

- **Por qué encaja:** en un control de presencia real, una falta puede tener una razón válida, como una cita médica. Sin esta función sólo habría dos salidas: dejarla igual que una falta injustificada o falsear los fichajes para que desaparezca.
- **Qué mejora:** distingue las incidencias pendientes de las justificadas y mantiene la trazabilidad. La incidencia original, los fichajes y las horas no cambian.
- **Dónde está:** `IncidentJustifier` y `JustificationStore` en `presence-service`; `IncidentSection` en `presence-client`. Las reglas se detallan en [Justificar una incidencia](#justificar-una-incidencia).

![Una ausencia justificada junto a dos incidencias pendientes](docs/images/incidencias-justificadas.png)

## Capturas

Pertenecen a una misma ejecución del sistema completo, con personas ficticias.

**Registro de asistencia**

![Entrada registrada en el punto de fichaje](docs/images/registro-asistencia.png)

**Definición de horarios: corrido, partido y turnos con guardias**

![Los tres tipos de horario y el ciclo del hospital](docs/images/definicion-horarios.png)

**Asignación de un horario a una persona**

![Asignación del horario del hospital](docs/images/asignaciones.png)

**Fichaje manual desde administración**

![Fichajes añadidos con fecha y hora](docs/images/fichaje-manual.png)

**Consulta de una persona con horario de oficina**

![Horas esperadas, trabajadas, desviación e incidencias por día](docs/images/consulta-resumen.png)

**Consulta de turnos nocturnos y una guardia de 24 h**

![Resumen del horario del hospital](docs/images/consulta-hospital.png)

## Requisitos y dependencias

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK
- Docker Desktop con Docker Compose, para NGINX, Consul y ActiveMQ

| Dependencia | Versión | Uso |
|---|---|---|
| Javalin | 7.2.4 | Servicios HTTP |
| Gson | 2.15.0 | JSON y configuración |
| SQLite JDBC | 3.54.1.0 | Bases de datos |
| ActiveMQ Classic | 6.2.0 | Mensajería |
| JUnit | 5.11.4 | Pruebas |

Maven descarga las librerías. Las aplicaciones de escritorio usan Swing, incluido en el JDK.

## Estructura del proyecto

```text
applications/
    admin-client/        administración: empleados, edificios, horarios y fichajes manuales
    tracking-client/     punto de fichaje
    presence-client/     consulta de presencia y justificación de incidencias
    employee-service/    empleados: alta, consulta y baja
    building-service/    edificios donde se ficha
    schedule-service/    horarios, asignaciones, festivos y turnos esperados
    tracking-service/    fichajes de entrada y salida
    presence-service/    horas, estado, incidencias y justificaciones
load-balancer/           NGINX y Consul
message-broker/          ActiveMQ
docs/images/             capturas
```

Cada aplicación es un módulo Maven con su propio `Main` y se ejecuta por separado. Ningún módulo depende de otro: comparten contratos HTTP y mensajes, no clases.

| Módulo | Clases principales |
|---|---|
| `employee-service`, `building-service` | `Employee`, `Building` y una operación por caso de uso |
| `schedule-service` | `Schedule` y sus tres implementaciones, `AssignmentHistory`, `ScheduleAssigner`, `ExpectedShiftCalculator`, `HolidayCalendar` |
| `tracking-service` | `TrackingEvent`, `EmployeeTrack`, `ClockingRecorder`, `PendingEventPublisher` |
| `presence-service` | `EventHistory`, `Workday`, `IncidentRule` y sus cinco reglas, `PresenceEvaluator`, `IncidentJustifier` |
| Aplicaciones de escritorio | `ClockingView`, `AdminView`, `PresenceView` y las operaciones que utilizan |

## Ejecutar el sistema completo

NGINX, Consul y ActiveMQ se ejecutan en contenedores; los servicios Java, directamente en el equipo. Los comandos se lanzan desde la raíz del proyecto.

Primero se compila y se arrancan los contenedores, con las credenciales que se elijan para el broker. Deben tener sólo letras y números y no se guardan en el repositorio:

```powershell
mvn package
$env:BROKER_USER = "presence"
$env:BROKER_PASSWORD = "<contraseña>"
docker compose -f load-balancer/compose.yaml up -d --wait
docker compose -f message-broker/compose.yaml up -d --wait
```

Después, cada servicio en su propia terminal. Recibe la ruta de su fichero de configuración:

```shell
java -jar applications/employee-service/target/employee-service-1.0-SNAPSHOT.jar applications/employee-service/configuration.json
java -jar applications/building-service/target/building-service-1.0-SNAPSHOT.jar applications/building-service/configuration.json
java -jar applications/schedule-service/target/schedule-service-1.0-SNAPSHOT.jar applications/schedule-service/configuration.json
java -jar applications/tracking-service/target/tracking-service-1.0-SNAPSHOT.jar applications/tracking-service/configuration.json
java -jar applications/tracking-service/target/tracking-service-1.0-SNAPSHOT.jar applications/tracking-service/configuration-2.json
java -jar applications/presence-service/target/presence-service-1.0-SNAPSHOT.jar applications/presence-service/configuration.json
```

Las terminales de `tracking-service` y `presence-service` necesitan también `BROKER_USER` y `BROKER_PASSWORD`. Estos servicios pueden arrancar antes que ActiveMQ, pero todos necesitan que Consul esté en marcha.

Por último, las aplicaciones de escritorio:

```shell
java -jar applications/admin-client/target/admin-client-1.0-SNAPSHOT.jar applications/admin-client/configuration.json
java -jar applications/tracking-client/target/tracking-client-1.0-SNAPSHOT.jar applications/tracking-client/configuration.json
java -jar applications/presence-client/target/presence-client-1.0-SNAPSHOT.jar applications/presence-client/configuration.json
```

El punto de fichaje está configurado para el edificio `A20`, que hay que crear antes en `admin-client` junto con algún empleado.

| Componente | Puerto | Base de datos |
|---|---|---|
| NGINX, entrada pública | 8070 | — |
| `employee-service` | 8071 | `data/employees.db` |
| `building-service` | 8072 | `data/buildings.db` |
| `schedule-service` | 8073 | `data/schedules.db` |
| `tracking-service` | 8074 y 8075 | `data/tracking.db` |
| `presence-service` | 8076 | `data/presence.db` |
| Consul, API e interfaz web | 8510 | — |
| ActiveMQ | 61616 | Volumen de Docker |

La configuración contiene el puerto, el identificador de la instancia, la base de datos, la dirección de entrada a los demás servicios, la de Consul, la de ActiveMQ y la zona horaria, según lo que use cada uno. Cada servicio crea su base de datos SQLite al arrancar, en la carpeta `data/`, que no se publica. Para empezar de cero se borra esa carpeta con los servicios detenidos.

Una instancia recién arrancada recibe peticiones en unos segundos, cuando Consul la da por sana. Para ver el reparto, se repite esta consulta y se observa cómo cambia `X-Node`:

```shell
curl -i http://localhost:8070/api/tracking/employees/U101/state
```

Para detener los contenedores:

```shell
docker compose -f load-balancer/compose.yaml down
docker compose -f message-broker/compose.yaml down
```

ActiveMQ conserva los mensajes en un volumen de Docker aunque se elimine el contenedor. Su puerto sólo es accesible desde el propio equipo.

## Recorrido de prueba

No hay datos iniciales: cada base de datos empieza vacía y se rellena desde `admin-client`. Estos son los datos de las capturas. El 21/12/2026 es lunes.

1. **Empleados:** `U101` Ada Ejemplo, `U102` Bruno Muestra y `U103` Carla Ficticia.
2. **Edificios:** `A20` Sede central, el que usa el punto de fichaje.
3. **Horarios:**

   | Nombre | Tipo | Definición |
   |---|---|---|
   | Oficina | Corrido | De lunes a viernes, de 08:00 a 16:00 |
   | Tienda | Partido | De lunes a sábado, de 09:00 a 13:00 y de 16:00 a 20:00 |
   | Hospital | Turnos y guardias | Ciclo desde el 21/12/2026: noche de 22:00 a 06:00, otra noche, descanso, guardia de 08:00 a 08:00 y dos descansos. Trabaja en festivos |

4. **Festivos:** 25/12/2026, Navidad.
5. **Asignaciones:** Ada en Oficina, Bruno en Tienda y Carla en Hospital, desde el 21/12/2026.
6. **Fichaje manual:** los de la tabla, en orden.

   | Persona | Fichajes de diciembre | Resultado en la consulta del 21 al 24 |
   |---|---|---|
   | Ada | 21: 08:20–16:00. 22: 07:58–16:01. 23: 08:00–15:00 | 22 h 43 min de 32 h; retraso, salida anticipada y ausencia |
   | Bruno | 21: 09:00–13:00 y 16:00–20:00. 22: 09:00–13:00 y 16:00–19:30. 23: 09:00–13:00. 24: 09:03–13:00 y 15:58–20:00 | 27 h 29 min de 32 h; salida anticipada y ausencia de una tarde |
   | Carla | 21: 21:55–06:05. 22: 22:30–06:00. 24: 08:00–08:00 | 39 h 40 min de 40 h; retraso |

7. **Punto de fichaje:** identificarse en `tracking-client` como `U102` y fichar una entrada con la hora actual.
8. **Consulta:** elegir a Ada en `presence-client`, abrir «Incidencias», seleccionar la ausencia y justificarla. Las horas del resumen no cambian.

Cualquier dato se puede crear también con los [contratos HTTP](#contratos-http).

## Arquitectura del sistema

```mermaid
flowchart LR
    client["tracking-client<br/>admin-client<br/>presence-client"]
    subgraph docker["Docker"]
        nginx["NGINX :8070<br/>entrada y balanceo"]
        consul["Consul :8510<br/>registro y salud"]
        activemq["ActiveMQ :61616<br/>cola tracking.events"]
    end
    subgraph services["Servicios Java: backend"]
        employee["employee-service :8071"]
        building["building-service :8072"]
        schedule["schedule-service :8073"]
        tracking1["tracking-service :8074"]
        tracking2["tracking-service :8075"]
        presence["presence-service :8076"]
    end
    subgraph databases["Bases de datos SQLite"]
        employeesDb[("employees.db")]
        buildingsDb[("buildings.db")]
        schedulesDb[("schedules.db")]
        trackingDb[("tracking.db")]
        presenceDb[("presence.db")]
    end
    client -->|"HTTP y JSON"| nginx
    nginx -->|"/api/employees"| employee
    nginx -->|"/api/buildings"| building
    nginx -->|"/api/schedules"| schedule
    nginx -->|"/api/tracking"| tracking1
    nginx -->|"/api/tracking"| tracking2
    nginx -->|"/api/presence"| presence
    tracking1 -->|"fichajes"| activemq
    tracking2 -->|"fichajes"| activemq
    activemq -->|"fichajes"| presence
    employee --> employeesDb
    building --> buildingsDb
    schedule --> schedulesDb
    tracking1 --> trackingDb
    tracking2 --> trackingDb
    presence --> presenceDb
    services -.->|"consultas entre servicios"| nginx
    services -.->|"registro"| consul
    consul -.->|"/health"| services
    nginx -.->|"DNS: instancias sanas"| consul
```

1. Al arrancar, cada instancia se registra en Consul con su identificador, dirección, puerto y comprobación de salud. Si el registro falla, la instancia se detiene.
2. Consul consulta `/health` cada 5 segundos y retira de su DNS las instancias que fallan varias comprobaciones seguidas. Un fallo aislado no basta.
3. NGINX pregunta a ese DNS qué instancias están sanas y reparte las peticiones entre ellas, sin reiniciarse ni cambiar su configuración. Si una acaba de caer y aún no se ha retirado, prueba con la otra.

Las llamadas entre servicios también entran por NGINX. Ningún servicio abre la base de datos de otro ni importa sus clases. Las dos instancias de `tracking-service` comparten la misma base de datos, así que cualquiera puede atender a cualquier persona.

## Arquitectura hexagonal de los servicios

El ejemplo es `presence-service`; los otros cuatro siguen el mismo esquema. Las flechas indican quién conoce a quién: todas llegan al núcleo y ninguna sale de él.

```mermaid
flowchart LR
    subgraph adaptersIn["infrastructure.adapters.in"]
        endpoint["OperationEndPoint<br/>JavalinContextInput<br/>FailureEndPoint"]
        subscriber["ActiveMqEventSubscriber<br/>JsonMessageInput"]
    end
    subgraph core["architecture"]
        portIn(["ports.in<br/>Operation"])
        operations["operations<br/>RecordEventOperation<br/>RetrieveStatusOperation<br/>SummarizePresenceOperation<br/>ListIncidentsOperation<br/>JustifyIncidentOperation"]
        domain["domain<br/>PresenceEvaluator<br/>WorkdayAssembler<br/>IncidentDetector, IncidentRule<br/>IncidentJustifier"]
        model["model<br/>EventHistory, Stay, Workday<br/>Incident, Justification"]
        portOut(["ports.out<br/>EventStore, JustificationStore<br/>ScheduleService<br/>PresenceSerializer"])
    end
    subgraph adaptersOut["infrastructure.adapters.out"]
        store["SqliteEventStore<br/>SqliteJustificationStore"]
        http["HttpScheduleService"]
        json["JsonPresenceSerializer"]
    end
    endpoint -->|usa| portIn
    subscriber -->|usa| portIn
    operations -.->|implementa| portIn
    operations --> domain
    operations --> model
    domain --> model
    operations -->|usa| portOut
    domain -->|usa| portOut
    store -.->|implementa| portOut
    http -.->|implementa| portOut
    json -.->|implementa| portOut
```

Una petición HTTP y un mensaje de ActiveMQ entran por el mismo puerto, `Operation`, así que el núcleo no sabe de dónde vienen.

`Main` lee la configuración y elige los adaptadores; `PresenceService` los conecta por constructor y define las rutas. Cambiar SQLite por otra base de datos sólo exige otra implementación de los puertos `Store`: las pruebas usan versiones en memoria sin tocar el núcleo.

`ArchitectureTest` se repite en los ocho módulos y falla si el núcleo importa una librería externa, si el modelo depende del dominio o si los adaptadores de entrada y salida se importan entre sí.

## Modelo de horarios

El dominio está en `applications/schedule-service`, separado de HTTP y de la base de datos.

| Tipo | Ejemplo | Clase |
|---|---|---|
| Corrido | Oficina, de lunes a viernes de 08:00 a 16:00: 8 h al día | `ContinuousSchedule` |
| Partido | Tienda, de lunes a sábado de 09:00 a 13:00 y de 16:00 a 20:00: 8 h al día | `SplitSchedule` |
| Turnos y guardias | Hospital, ciclo de dos noches de 22:00 a 06:00, descanso, guardia de 24 h desde las 08:00 y dos descansos | `RotatingSchedule` |

```mermaid
classDiagram
    class Schedule {
        <<interface>>
        +shiftsOn(LocalDate) List~Shift~
    }
    class ContinuousSchedule {
        <<record>>
    }
    class SplitSchedule {
        <<record>>
    }
    class RotatingSchedule {
        <<record>>
        +startingOn(LocalDate) Builder
    }
    class Workdays {
        <<record>>
    }
    class CycleDay {
        <<record>>
    }
    class Shift {
        <<record>>
        type
        slot
    }
    class TimeSlot {
        <<record>>
        start
        end
    }
    class Assignment {
        <<record>>
        employee
        schedule
        period
    }
    class Period {
        <<record>>
    }
    class AssignmentHistory {
        <<record>>
        +with(Assignment) AssignmentHistory
        +validIn(Period) List~Assignment~
    }
    class ScheduleAssigner {
        +assign(Assignment, AssignmentHistory) AssignmentHistory
    }
    class ExpectedShiftCalculator {
        +shiftsIn(Period, AssignmentHistory, HolidayCalendar) List~ExpectedShift~
    }
    class HolidayCalendar {
        <<record>>
        +keeps(ExpectedShift, NamedSchedule) boolean
    }
    class NamedSchedule {
        <<record>>
        id
        name
        worksOnHolidays
    }
    class ShiftPlanner {
        +plan(Schedule, Period) List~ExpectedShift~
    }
    class ExpectedShift {
        <<record>>
        date
        type
        start
        end
    }

    Schedule <|.. ContinuousSchedule
    Schedule <|.. SplitSchedule
    Schedule <|.. RotatingSchedule
    ContinuousSchedule *-- Workdays
    ContinuousSchedule *-- TimeSlot
    SplitSchedule *-- Workdays
    SplitSchedule *-- "2..*" TimeSlot
    RotatingSchedule *-- "1..*" CycleDay
    CycleDay *-- "0..1" Shift
    Shift *-- TimeSlot
    AssignmentHistory o-- "0..*" Assignment
    Assignment *-- Period
    ScheduleAssigner --> ExpectedShiftCalculator
    ScheduleAssigner ..> AssignmentHistory
    ExpectedShiftCalculator ..> AssignmentHistory
    ExpectedShiftCalculator --> ShiftPlanner
    ExpectedShiftCalculator ..> HolidayCalendar
    NamedSchedule *-- Schedule
    ShiftPlanner ..> Schedule
    ShiftPlanner ..> ExpectedShift : crea
```

- **Tramo** (`TimeSlot`): hora de inicio y fin. Si el fin no es posterior al inicio, termina al día siguiente.
- **Turno** (`Shift`): un tramo con su tipo, `REGULAR` o `GUARD`.
- **Horario** (`Schedule`): indica los turnos de una fecha. Añadir un tipo de horario es añadir una clase y su formato JSON; el compilador señala dónde falta.
- **Asignación** (`Assignment`): une una persona y un horario durante un periodo. Las dos fechas están incluidas y el final puede quedar abierto.
- **Turno esperado** (`ExpectedShift`): un turno en una fecha concreta, con instantes de inicio y fin.

### Reglas

- Un turno pertenece al día en que empieza, aunque termine al siguiente.
- Los turnos de un horario no se pueden solapar, tampoco entre el final de un ciclo y su repetición.
- Una persona no puede tener dos asignaciones el mismo día. Para cambiar de horario se cierra la anterior y se crea otra.
- Al cambiar de horario, los turnos de la frontera tampoco se pueden solapar: una noche que acaba a las 06:00 permite empezar el nuevo horario a las 06:00, pero no a las 05:59. En ese caso se produce `SHIFT_OVERLAP`.
- Consultar a una persona sin asignaciones produce `NO_ASSIGNED_SCHEDULE`; consultar fechas sin asignación, `DATE_OUT_OF_ASSIGNMENT`.
- Los cambios de hora cuentan: en Canarias, la noche del 27 al 28 de marzo de 2027 un turno de 22:00 a 06:00 dura 7 h, y la del 30 al 31 de octubre, 9 h.

### Festivos

- Un festivo suspende los turnos ordinarios que empiezan ese día.
- Las guardias se mantienen siempre.
- Un horario con `worksOnHolidays` mantiene también sus turnos ordinarios, como el de un hospital abierto todo el año.
- Un turno nocturno que empieza la víspera no se suspende, aunque termine en festivo.
- Al cambiar de horario, los solapes se comprueban sin contar los festivos: si después se quita uno, no aparecen turnos solapados.

### Baja de un empleado

Desde el momento de la baja no se esperan más turnos, así que no se generan ausencias ni horas pendientes. Si ocurre durante un turno, éste cuenta sólo hasta ese momento. Las asignaciones, los turnos anteriores y los fichajes se conservan.

`employee-service` guarda el instante de la baja y `schedule-service` lo consulta al calcular los turnos. No hay copias que sincronizar; a cambio, sin `employee-service` no se pueden calcular.

## Registro de fichajes

`tracking-service` guarda cada entrada o salida como un evento que no se modifica ni se borra. El estado de una persona se obtiene de su último evento.

```mermaid
classDiagram
    class ClockingRecorder {
        +record(Clocking) TrackingEvent
    }
    class EmployeeTrack {
        <<record>>
        +isInside() boolean
        +next(Clocking) TrackingEvent
    }
    class Clocking {
        <<record>>
        employee
        building
        ts
        type
        origin
    }
    class TrackingEvent {
        <<record>>
        id
        sequence
        clocking
    }
    class PendingEventPublisher {
        +publishAll()
    }
    class EventStore {
        <<interface>>
    }
    class EventPublisher {
        <<interface>>
        +publish(TrackingEvent)
    }
    class EmployeeService {
        <<interface>>
    }
    class BuildingService {
        <<interface>>
    }

    ClockingRecorder --> EmployeeService
    ClockingRecorder --> BuildingService
    ClockingRecorder --> EventStore
    ClockingRecorder ..> EmployeeTrack
    EmployeeTrack ..> TrackingEvent : crea
    EmployeeTrack o-- "0..1" TrackingEvent
    TrackingEvent *-- Clocking
    PendingEventPublisher --> EventStore
    PendingEventPublisher --> EventPublisher
```

- Entradas y salidas se alternan, y cada fichaje es posterior al anterior de la misma persona.
- El fichaje normal (`DEVICE`) usa siempre la hora del servidor. El manual (`MANUAL`) lleva una fecha y hora pasadas y lo usa `admin-client`.
- Una salida olvidada se corrige añadiendo una salida manual; hasta entonces no se admite otra entrada.
- Para entrar hay que estar de alta en ese momento y el edificio debe estar activo. Salir se permite siempre, para no dejar a nadie dentro.
- La base de datos impide dos eventos con el mismo número de secuencia para una persona. Si dos fichajes llegan a la vez, aunque sea a instancias distintas, sólo se guarda uno.
- Cada evento se guarda en la misma transacción que su aviso pendiente de publicar.

## Mensajería entre servicios

`tracking-service` publica cada fichaje en ActiveMQ y `presence-service` lo recibe y guarda su propia copia para calcular. Ninguno conoce al otro: sólo comparten la cola `tracking.events` y el formato del mensaje, que es el evento de los [contratos](#tracking-service).

```mermaid
sequenceDiagram
    participant C as Cliente
    participant T as tracking-service
    participant A as ActiveMQ
    participant P as presence-service
    C->>T: Fichaje
    T->>T: Guarda evento y aviso pendiente
    T-->>C: 201
    loop Cada segundo, si hay pendientes
        T->>A: Publica el evento
        A-->>T: Confirma que lo ha guardado
        T->>T: Borra el aviso pendiente
    end
    A->>P: Entrega el evento
    P->>P: Lo guarda si no lo tenía
    P-->>A: Confirma
```

| Situación | Qué ocurre |
|---|---|
| ActiveMQ está caído | Se puede seguir fichando. Los eventos quedan pendientes en la base de datos y se envían cuando vuelve |
| `tracking-service` se detiene con pendientes | Los envía al arrancar |
| `presence-service` está parado | ActiveMQ conserva los mensajes |
| Se corta entre enviar y borrar el aviso, o dos instancias envían lo mismo | El evento llega repetido y se ignora, porque su `id` ya está guardado |
| Llega antes un evento posterior | Se guarda, pero sólo se calcula hasta el hueco y la respuesta indica `"complete":false`. Al llegar el que falta, el resultado se corrige |
| Falla la base de datos de `presence-service` | No confirma el mensaje y lo reintenta cada segundo |
| El mensaje no es válido o contradice a otro ya guardado | Pasa a la cola `tracking.events.rejected` y no bloquea a los demás |

La entrega es «al menos una vez». No se cuentan fichajes dos veces porque cada evento se guarda una sola vez y las horas se calculan siempre a partir de los eventos guardados, sin contadores acumulados. Una consulta puede ir ligeramente por detrás del último fichaje.

## Cálculo de presencia

El dominio está en `applications/presence-service`. Compara los fichajes con los turnos esperados.

```mermaid
classDiagram
    class EventHistory {
        <<record>>
        +stays() List~Stay~
        +isComplete() boolean
    }
    class TrackingEvent {
        <<record>>
        id
        employee
        building
        sequence
        ts
        type
        origin
    }
    class Stay {
        <<record>>
        entry
        exit
    }
    class PresenceReporter {
        +report(Period, List~ExpectedShift~, List~Stay~, Instant) PresenceReport
    }
    class WorkdayAssembler {
        +assemble(Period, List~ExpectedShift~, List~Stay~, Instant) List~Workday~
    }
    class Workday {
        <<record>>
        +expected() Duration
        +worked() Duration
        +deviation() Duration
    }
    class IncidentDetector {
        +incidentsIn(Workday) List~Incident~
    }
    class IncidentRule {
        <<interface>>
        +incidentsIn(Workday) Stream~Incident~
    }
    class PresenceStatusCalculator {
        +statusIn(List~Workday~) PresenceStatus
    }
    class LateArrivalRule
    class EarlyDepartureRule
    class AbsenceRule
    class MissingClockOutRule
    class UnplannedWorkRule

    EventHistory o-- "0..*" TrackingEvent
    EventHistory ..> Stay : crea
    PresenceReporter --> WorkdayAssembler
    PresenceReporter --> IncidentDetector
    WorkdayAssembler ..> Workday : crea
    PresenceStatusCalculator ..> Workday
    Workday o-- "0..*" Stay
    Workday o-- "0..*" ExpectedShift
    IncidentDetector o-- "1..*" IncidentRule
    IncidentRule <|.. LateArrivalRule
    IncidentRule <|.. EarlyDepartureRule
    IncidentRule <|.. AbsenceRule
    IncidentRule <|.. MissingClockOutRule
    IncidentRule <|.. UnplannedWorkRule
```

### De los fichajes a las horas

- `EventHistory` contiene los fichajes de una sola persona. Los ordena por su número de secuencia, no por orden de llegada. Si falta uno, calcula sólo hasta el hueco y lo indica; cuando llega, el resultado se corrige.
- Cada entrada y su salida forman una estancia (`Stay`). Cuenta entera en la jornada con la que más coincide.
- Las horas trabajadas son la suma de las estancias cerradas. Una entrada sin salida no suma horas.
- La desviación es trabajadas menos esperadas. Los totales de un periodo sólo incluyen jornadas terminadas.

| Horario | Fichado | Trabajado | Desviación | Incidencia |
|---|---|---|---|---|
| Oficina 08:00–16:00 | 08:20–16:00 | 7 h 40 | −20 min | Retraso |
| Tienda 09:00–13:00 y 16:00–20:00 | 09:00–13:00 y 16:00–19:30 | 7 h 30 | −30 min | Salida anticipada |
| Hospital 22:00–06:00 | 21:55–06:05 | 8 h 10 | +10 min | Ninguna |
| Guardia de 24 h desde las 08:00 | 08:00–08:00 | 24 h | 0 | Ninguna |

### Incidencias

La tolerancia, de 5 minutos en los ejemplos, decide si hay incidencia, pero no cambia las horas. Una diferencia de 5 minutos justos no es incidencia.

| Incidencia | Cuándo aparece |
|---|---|
| `LATE_ARRIVAL` | La primera entrada de un turno supera la tolerancia |
| `EARLY_DEPARTURE` | El turno ha terminado y la última salida fue antes de la tolerancia |
| `ABSENCE` | El turno ha terminado sin ninguna presencia |
| `MISSING_CLOCK_OUT` | La jornada ha terminado y sigue sin haber salida |
| `UNPLANNED_WORK` | Una estancia cerrada no coincide con ningún turno |

Cada incidencia es una clase `IncidentRule`; añadir otra no modifica las existentes.

### Estado actual

| Estado | Significado |
|---|---|
| `PRESENT` | Ha entrado y no ha salido |
| `PENDING_CLOCK_OUT` | Sigue dentro después de terminar su jornada |
| `LATE` | Su turno ha empezado y aún no ha llegado |
| `ABSENT` | Su turno sigue en curso y se ha ido antes de terminarlo |
| `OFF_DUTY` | Fuera de turno |

El estado describe sólo el momento de la consulta. Quien no acudió a un turno aparece como `LATE` mientras dura y como `OFF_DUTY` cuando termina; la falta queda registrada como incidencia `ABSENCE` de ese día.

### Justificar una incidencia

Es la [aportación propia](#idea-propia-justificar-incidencias) del proyecto.

- La incidencia original no se borra ni se modifica: sigue apareciendo, marcada como justificada, con el motivo y el momento en que se registró.
- La justificación se guarda en su propia tabla. No cambia los fichajes, las horas ni la desviación.
- Sólo se justifica una incidencia que exista, y una sola vez. El motivo no se puede cambiar después.
- Se asocia a la incidencia exacta: persona, tipo, día, inicio y duración. Si un fichaje posterior la cambia, por ejemplo una ausencia que pasa a ser un retraso, la nueva aparece sin justificar.

```mermaid
flowchart LR
    operation["JustifyIncidentOperation"] --> justifier["IncidentJustifier"]
    justifier -->|"¿existe la incidencia?"| evaluator["PresenceEvaluator"]
    justifier -->|"guarda el motivo"| store(["JustificationStore"])
    evaluator --> events[("events")]
    store --> justifications[("justifications")]
```

## Aplicaciones de escritorio

Son tres aplicaciones Swing independientes. Se comunican sólo por HTTP con la entrada pública y no conocen las bases de datos ni el broker.

- **`tracking-client`** simula el punto de fichaje de un edificio, fijado en su configuración. La persona escribe su identificador, ve si consta dentro o fuera y ficha. Siempre se registra la hora del servidor.
- **`admin-client`** gestiona empleados, edificios, horarios de los tres tipos, asignaciones, festivos y fichajes manuales con fecha y hora.
- **`presence-client`** consulta el estado actual, las horas, las incidencias y los fichajes de una persona en un día o periodo. Filtra las incidencias por tipo y situación, y permite justificarlas.

```mermaid
flowchart LR
    subgraph client["tracking-client"]
        view["ClockingView<br/>adapters.in"] --> interaction(["ClockingInteraction<br/>ports.in"])
        operation["ClockingOperation<br/>operations"] -.->|implementa| interaction
        operation --> port(["TrackingService<br/>ports.out"])
        http["HttpTrackingService<br/>adapters.out"] -.->|implementa| port
    end
    http -->|"HTTP y JSON"| nginx["NGINX"]
```

`admin-client` y `presence-client` siguen la misma estructura, con un puerto por cada servicio que utilizan. Las peticiones son asíncronas y no bloquean la ventana.

### Si no llega la confirmación de un fichaje

Un rechazo, como fichar dos entradas seguidas, asegura que no se ha guardado nada. En cambio, si se corta la conexión o el servidor falla, no se sabe. En ese caso, las dos aplicaciones que fichan:

1. Avisan y desactivan los botones de fichar.
2. Consultan los fichajes en `tracking-service`, que es quien los guarda. No usan `presence-service`, porque puede ir por detrás.
3. Si el fichaje consta, lo dicen y no ofrecen repetirlo. Si no consta, permiten intentarlo de nuevo.
4. Si tampoco pueden consultar, siguen bloqueados y ofrecen «Comprobar estado». Salir y volver a entrar no evita la comprobación.

Si el primer envío llegara tarde, después de repetirlo, `tracking-service` rechazaría el segundo, porque no admite dos entradas ni dos salidas seguidas.

En las demás operaciones, como administrar o justificar, un resultado dudoso avisa y vuelve a cargar la lista.

## Modelo de datos

Cada servicio crea su propia base de datos SQLite. Las líneas discontinuas unen datos de servicios distintos: son identificadores, no claves ajenas.

```mermaid
erDiagram
    employees ||..o{ assignments : tiene
    schedules ||--o{ assignments : "se asigna en"
    employees ||..o{ events : ficha
    buildings ||..o{ events : "se ficha en"
    events ||--o| pending_events : "por publicar"
    events ||..o| received_events : "copia por ActiveMQ"
    employees ||..o{ justifications : "se le justifica"
    employees {
        text id PK
        text name
        text registered_at
        text deactivated_at
    }
    buildings {
        text id PK
        text name
        integer active
        text registered_at
        text deactivated_at
    }
    schedules {
        text id PK
        text definition
        text created_at
    }
    assignments {
        text id PK
        text employee_id
        text schedule_id FK
        text start_date
        text end_date
        text created_at
        text updated_at
    }
    holidays {
        text date PK
        text name
    }
    changes {
        integer position PK
        text action
        text subject
        text detail
        text recorded_at
    }
    events {
        integer position PK
        text id UK
        text employee_id
        text building_id
        integer sequence
        text ts
        text type
        text origin
        text recorded_at
    }
    pending_events {
        text event_id PK
    }
    received_events {
        text id PK
        text employee_id
        integer sequence
        text ts
        text received_at
    }
    justifications {
        text employee_id PK
        text type PK
        text date PK
        text start PK
        text duration PK
        text reason
        text ts
    }
```

- `employees` está en `employees.db` y `buildings` en `buildings.db`.
- `schedules`, `assignments`, `holidays` y `changes` están en `schedules.db`. `definition` contiene el horario en JSON, con el formato de los [contratos](#schedule-service).
- `events` y `pending_events` están en `tracking.db`.
- `received_events` representa la tabla `events` de `presence.db`, con las mismas columnas que la original más el momento de llegada. `justifications` está en la misma base de datos.

### Qué queda registrado

| Cambio | Registro |
|---|---|
| Fichaje normal o manual | Evento nuevo con su origen y el momento en que se guardó. Los eventos no se modifican |
| Baja de un empleado o edificio | Se conserva la ficha, con el instante de la baja |
| Cierre de una asignación | Fila en `changes` con la fecha final anterior y la nueva |
| Festivo añadido o quitado | Fila en `changes` con la fecha y el nombre |
| Justificación | Fila en `justifications`, sin tocar la incidencia ni los fichajes |

Horas, estados e incidencias no se guardan: se calculan de nuevo a partir de los fichajes y los turnos, así que siempre se pueden reproducir. La tabla `changes` se rellena con disparadores de SQLite en la misma operación que el cambio. No tiene ruta HTTP; se consulta abriendo la base de datos:

```sql
SELECT recorded_at, action, subject, detail FROM changes ORDER BY position;
```

## Contratos HTTP

Las peticiones y respuestas usan JSON. La entrada pública es `http://localhost:8070/api`, a la que se añaden las rutas de las tablas. Cada respuesta indica en `X-Node` la instancia que la atendió, y `GET /health` comprueba el estado.

### employee-service y building-service

`building-service` ofrece las mismas operaciones en `/buildings`, con los errores `BUILDING_NOT_FOUND` y `BUILDING_ALREADY_EXISTS`.

| Operación | Cuerpo | Respuesta | Errores |
|---|---|---|---|
| `POST /employees` | `{"id":"U101","name":"Ada Example"}` | 201 `{"id":"U101","name":"Ada Example","active":true}` | 400 `INVALID_REQUEST`, 409 `EMPLOYEE_ALREADY_EXISTS` |
| `GET /employees` | — | 200 `{"employees":[...]}` | — |
| `GET /employees/{id}` | — | 200 empleado | 404 `EMPLOYEE_NOT_FOUND` |
| `DELETE /employees/{id}` | — | 204 | 404 `EMPLOYEE_NOT_FOUND` |

El identificador tiene entre 2 y 20 mayúsculas, números o guiones. Dar de baja no borra: queda `active` a `false` y el identificador no se reutiliza. En los empleados, `deactivatedAt` indica además el instante de la baja.

### schedule-service

| Operación | Cuerpo o parámetros | Respuesta | Errores |
|---|---|---|---|
| `POST /schedules` | Horario | 201 horario con `id` | 400 `INVALID_REQUEST` |
| `GET /schedules` | — | 200 `{"schedules":[...]}` | — |
| `GET /schedules/{id}` | — | 200 horario | 404 `SCHEDULE_NOT_FOUND` |
| `POST /schedules/assignments` | `{"employeeId":"U101","scheduleId":"...","from":"2027-01-04","to":"2027-01-31"}`, con `to` opcional | 201 asignación con `id` | 404 `EMPLOYEE_NOT_FOUND`, `SCHEDULE_NOT_FOUND`; 409 `EMPLOYEE_INACTIVE`, `ASSIGNMENT_OVERLAP`, `SHIFT_OVERLAP`, `ASSIGNMENT_CONFLICT`; 503 `SERVICE_UNAVAILABLE` |
| `GET /schedules/assignments` | `employeeId` | 200 `{"assignments":[...]}` | 400 |
| `PUT /schedules/assignments/{id}/end` | `{"date":"2027-01-31"}` | 200 asignación | 404 `ASSIGNMENT_NOT_FOUND`, 409 `DATE_OUT_OF_ASSIGNMENT` |
| `GET /schedules/expected` | `employeeId`, `from`, `to`, hasta 400 días | 200 `{"shifts":[{"date":"2027-01-04","type":"REGULAR","start":"2027-01-04T08:00:00Z","end":"2027-01-04T16:00:00Z"}]}` | 404 `EMPLOYEE_NOT_FOUND`; 409 `NO_ASSIGNED_SCHEDULE`, `DATE_OUT_OF_ASSIGNMENT`; 503 `SERVICE_UNAVAILABLE` |
| `POST /schedules/holidays` | `{"date":"2027-01-06","name":"Epifanía"}` | 201 festivo | 409 `HOLIDAY_ALREADY_EXISTS` |
| `GET /schedules/holidays` | — | 200 `{"holidays":[...]}` | — |
| `DELETE /schedules/holidays/{date}` | — | 204 | 404 `HOLIDAY_NOT_FOUND` |

Los datos incompletos o con formato incorrecto producen siempre 400 `INVALID_REQUEST`. Los errores tienen la forma `{"error":"SCHEDULE_NOT_FOUND"}`. `ASSIGNMENT_CONFLICT` indica que otra asignación de la misma persona se guardó a la vez; basta con repetir la petición.

Un ejemplo de cada tipo de horario:

```json
{"name":"Oficina","type":"CONTINUOUS","workdays":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY"],"slots":[{"start":"08:00","end":"16:00"}]}
```

```json
{"name":"Tienda","type":"SPLIT","workdays":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY"],"slots":[{"start":"09:00","end":"13:00"},{"start":"16:00","end":"20:00"}]}
```

```json
{"name":"Hospital","type":"ROTATING","worksOnHolidays":true,"cycleStart":"2027-01-04","cycle":[{"type":"REGULAR","start":"22:00","end":"06:00"},{"type":"REGULAR","start":"22:00","end":"06:00"},{"type":"REST"},{"type":"GUARD","start":"08:00","end":"08:00"},{"type":"REST"},{"type":"REST"}]}
```

### tracking-service

| Operación | Cuerpo | Respuesta | Errores |
|---|---|---|---|
| `POST /tracking/events` | `{"employeeId":"U101","buildingId":"A20","type":"IN"}` | 201 evento | 400 `INVALID_REQUEST`; 404 `EMPLOYEE_NOT_FOUND`, `BUILDING_NOT_FOUND`; 409 `EMPLOYEE_INACTIVE`, `BUILDING_INACTIVE`, `DUPLICATE_CLOCK_IN`, `CLOCK_OUT_WITHOUT_CLOCK_IN`, `EVENT_OUT_OF_ORDER`, `TRACKING_CONFLICT`; 503 `SERVICE_UNAVAILABLE` |
| `POST /tracking/events/manual` | El anterior más `"ts":"2027-01-04T08:00:00Z"` | 201 evento | Los anteriores y 409 `EVENT_IN_FUTURE` |
| `GET /tracking/employees/{id}/state` | — | 200 `{"inside":true,"lastEvent":{...}}` | 404 `EMPLOYEE_NOT_FOUND`, 503 `SERVICE_UNAVAILABLE` |
| `GET /tracking/employees/{id}/events` | — | 200 `{"events":[...]}` | 404 `EMPLOYEE_NOT_FOUND`, 503 `SERVICE_UNAVAILABLE` |

`type` es `IN` o `OUT`. `ts` admite `Z` o un desfase como `+01:00`; enviarlo en el fichaje normal produce `INVALID_REQUEST`. `TRACKING_CONFLICT` indica que otro fichaje de la misma persona se guardó a la vez. Un evento tiene esta forma:

```json
{"id":"9dfc8bfc-2b1b-416c-9a9f-11a6be4394d2","employeeId":"U101","buildingId":"A20","sequence":1,"ts":"2027-01-04T08:00:00Z","type":"IN","origin":"DEVICE"}
```

### presence-service

| Operación | Parámetros | Respuesta |
|---|---|---|
| `GET /presence/{employeeId}/status` | — | 200 `{"complete":true,"status":"PRESENT"}` |
| `GET /presence/{employeeId}/summary` | `from`, `to` | 200 horas esperadas, trabajadas y desviación, en total y por día |
| `GET /presence/{employeeId}/incidents` | `from`, `to`; `type` y `justified` opcionales | 200 `{"complete":true,"incidents":[...]}` |
| `GET /presence/{employeeId}/events` | `from`, `to` | 200 `{"complete":true,"events":[...]}` |
| `POST /presence/{employeeId}/justifications` | Incidencia y motivo, en el cuerpo | 201 incidencia justificada |

Errores: 400 `INVALID_REQUEST`; 404 `EMPLOYEE_NOT_FOUND`; 409 `NO_ASSIGNED_SCHEDULE`, `DATE_OUT_OF_ASSIGNMENT`; 503 `SERVICE_UNAVAILABLE`. `events` no consulta los horarios, así que sólo produce el primero y devuelve una lista vacía si no conoce a la persona. `complete` es `false` mientras falte por llegar algún evento intermedio.

Si el periodo no comparte ningún día con una asignación, la respuesta es `DATE_OUT_OF_ASSIGNMENT`. Un turno nocturno pertenece al día en que empieza: la última noche de una asignación se consulta con esa fecha, y mientras dura, el estado sigue disponible después de medianoche.

Para justificar se envían los datos de la incidencia tal como se consultaron y un motivo de hasta 200 caracteres:

```json
{"type":"LATE_ARRIVAL","date":"2027-01-04","start":"2027-01-04T08:00:00Z","duration":"PT20M","reason":"Cita médica"}
```

Además de los errores anteriores, puede responder 404 `INCIDENT_NOT_FOUND` o 409 `INCIDENT_ALREADY_JUSTIFIED`. Una incidencia justificada tiene esta forma:

```json
{"type":"LATE_ARRIVAL","date":"2027-01-04","start":"2027-01-04T08:00:00Z","duration":"PT20M","justified":true,"justification":{"reason":"Cita médica","ts":"2027-01-07T12:00:00Z"}}
```

Las duraciones usan el formato ISO 8601: `PT7H40M` son 7 h 40 min. Un resumen de un día:

```json
{"complete":true,"expected":"PT8H","worked":"PT7H40M","deviation":"PT-20M","days":[{"date":"2027-01-04","finished":true,"expected":"PT8H","worked":"PT7H40M","deviation":"PT-20M","incidents":[{"type":"LATE_ARRIVAL","date":"2027-01-04","start":"2027-01-04T08:00:00Z","duration":"PT20M","justified":false}]}]}
```

## Verificación

### Pruebas automáticas

```shell
mvn test
```

Son 426: 424 no necesitan Docker ni otros servicios y las 2 de `ExternalBrokerTest` se omiten si no existe `BROKER_URL`. GitHub Actions las repite en cada publicación.

| Módulo | Pruebas | Qué comprueban |
|---|---|---|
| `schedule-service` | 118 | Tres tipos de horario, medianoche, cambios de hora, solapes, festivos, bajas, persistencia y API |
| `presence-service` | 103 | Horas, estados, incidencias, justificaciones, mensajes repetidos y desordenados, persistencia y API |
| `tracking-service` | 50 | Alternancia de fichajes, simultaneidad, pendientes, publicación con caídas del broker y API |
| `employee-service` y `building-service` | 32 y 32 | Altas, bajas, persistencia y API |
| `tracking-client` y `admin-client` | 32 y 32 | Pantallas con un doble del servidor, fichajes sin confirmar y adaptadores HTTP |
| `presence-client` | 27 | Consultas, filtros, justificación y adaptadores HTTP |

Las mismas pruebas de almacenamiento se ejecutan con SQLite y con los dobles en memoria, para comprobar que son intercambiables. `EventPublicationTest` y `EventSubscriptionTest` arrancan un ActiveMQ temporal. Para probar también con el contenedor real, se definen `BROKER_URL` y sus credenciales:

```powershell
$env:BROKER_URL = "tcp://localhost:61616"
$env:BROKER_USER = "presence"
$env:BROKER_PASSWORD = "<contraseña>"
mvn test
```

### Prueba completa

El 26/12/2026 se ejecutó el [recorrido de prueba](#recorrido-de-prueba) desde un clon limpio, con los contenedores, los seis procesos y las tres aplicaciones. Un programa auxiliar pulsaba los controles de las ventanas y enviaba por HTTP el resto de los fichajes:

1. Se crearon y asignaron los tres horarios, y las horas de las tres personas coincidieron con las calculadas a mano.
2. El fichaje de `tracking-client` llegó a `presence-client` a través de ActiveMQ.
3. La ausencia justificada conservó sus fichajes, horas y desviación.
4. Ocho consultas seguidas se repartieron a partes iguales entre las dos instancias de `tracking-service`. Con una detenida, la otra atendió todas.
5. Se detuvieron y arrancaron los seis procesos. Empleados, edificios, horarios, asignaciones, festivos, fichajes, horas, incidencias y justificación eran idénticos.

### Peticiones rechazadas

Respuestas obtenidas en esa misma ejecución. Ninguna cambió los datos:

| Petición | Respuesta |
|---|---|
| Fichar con una persona que no existe | 404 `EMPLOYEE_NOT_FOUND` |
| Fichar dos entradas seguidas | 409 `DUPLICATE_CLOCK_IN` |
| Fichar una salida sin entrada | 409 `CLOCK_OUT_WITHOUT_CLOCK_IN` |
| Fichar sin indicar el edificio | 400 `INVALID_REQUEST` |
| Añadir un fichaje manual futuro | 409 `EVENT_IN_FUTURE` |
| Añadir un fichaje manual anterior al último | 409 `EVENT_OUT_OF_ORDER` |
| Consultar a una persona sin horario asignado | 409 `NO_ASSIGNED_SCHEDULE` |
| Consultar un mes sin asignación | 409 `DATE_OUT_OF_ASSIGNMENT` |
| Consultar un periodo que termina antes de empezar | 400 `INVALID_REQUEST` |
| Asignar un segundo horario en las mismas fechas | 409 `ASSIGNMENT_OVERLAP` |
| Asignar un horario que no existe | 404 `SCHEDULE_NOT_FOUND` |
| Justificar una incidencia que no existe | 404 `INCIDENT_NOT_FOUND` |
| Justificar dos veces la misma incidencia | 409 `INCIDENT_ALREADY_JUSTIFIED` |

## Límites conocidos

**Reglas de cómputo**

- Una pausa dentro de un turno reduce las horas, pero no genera incidencia.
- Una entrada sin salida en un día sin turno no genera `MISSING_CLOCK_OUT`.
- La tolerancia es la misma para todos los horarios.

**Horarios**

- Se asignan a personas, no a grupos, y no se editan ni se borran: se crea otro y se cambia la asignación.
- Los festivos son comunes a todos los edificios. Añadir o quitar uno pasado cambia los cálculos de ese día.

**Fichajes e incidencias**

- Un fichaje equivocado no se puede borrar ni insertar otro antes del último.
- El motivo de una justificación no se puede corregir.

**Seguridad y permisos**

- No hay inicio de sesión: quien abre un cliente puede fichar por otra persona, administrar o justificar. Las rutas de administración tampoco están protegidas y la justificación no guarda quién la registró.
- La comunicación local es HTTP sin cifrar. Sólo se deben usar datos ficticios.

**Persistencia y concurrencia**

- Si llegan a la vez dos fichajes o dos asignaciones de la misma persona, sólo se guarda uno; el otro recibe un conflicto y se puede repetir.
- Las instancias de `tracking-service` comparten un archivo SQLite, por lo que deben estar en el mismo equipo.
- La consulta puede ir ligeramente por detrás del último fichaje, porque llega por mensajería.

**Infraestructura**

- Hay un solo NGINX, un solo Consul y un solo ActiveMQ: se comprueba la caída de una instancia, no la de estas piezas.
- Consul funciona en modo de desarrollo y no guarda los registros. Si se reinicia, hay que arrancar de nuevo los servicios.
- Si una instancia cae mientras atiende un fichaje, NGINX no lo repite. Los clientes comprueban si se guardó [antes de permitir otro intento](#si-no-llega-la-confirmación-de-un-fichaje).
