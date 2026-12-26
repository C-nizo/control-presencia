# control-presencia

Sistema de control de presencia para registrar asistencia, definir horarios y consultar su cumplimiento, desarrollado como proyecto individual de Ingeniería del Software 2 (ULPGC).

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK
- Docker Desktop con Docker Compose, para el broker de mensajería

## Módulos

- `applications/presence-service`: horas trabajadas, estados e incidencias. De momento sólo contiene el dominio.
- `applications/schedule-service`: horarios, asignaciones y turnos esperados. De momento sólo contiene el dominio.
- `applications/tracking-service`: servicio web de fichajes. De momento sólo ofrece la comprobación de estado `GET /health`.
- `message-broker`: configuración de ActiveMQ Classic 6.2.0.


## Modelo de horarios

El dominio está en `applications/schedule-service`, sin HTTP ni base de datos. Todavía no se puede ejecutar como servicio.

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
        +shiftsIn(Period, AssignmentHistory) List~ExpectedShift~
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
    ShiftPlanner ..> Schedule
    ShiftPlanner ..> ExpectedShift : crea
```

- **Tramo** (`TimeSlot`): hora de inicio y fin. Si el fin no es posterior al inicio, termina al día siguiente.
- **Turno** (`Shift`): un tramo con su tipo, `REGULAR` o `GUARD`.
- **Horario** (`Schedule`): indica los turnos de una fecha. Añadir un tipo de horario es añadir una clase.
- **Asignación** (`Assignment`): une una persona y un horario durante un periodo. Las dos fechas están incluidas y el final puede quedar abierto.
- **Turno esperado** (`ExpectedShift`): un turno en una fecha concreta, con instantes de inicio y fin.

### Reglas

- Un turno pertenece al día en que empieza, aunque termine al siguiente.
- Los turnos de un horario no se pueden solapar, tampoco entre el final de un ciclo y su repetición.
- Una persona no puede tener dos asignaciones el mismo día. Para cambiar de horario se cierra la anterior y se crea otra.
- Al cambiar de horario, los turnos de la frontera tampoco se pueden solapar: una noche que acaba a las 06:00 permite empezar el nuevo horario a las 06:00, pero no a las 05:59. En ese caso se produce `SHIFT_OVERLAP`.
- Consultar a una persona sin asignaciones produce `NO_ASSIGNED_SCHEDULE`; consultar fechas sin asignación, `DATE_OUT_OF_ASSIGNMENT`.
- Los cambios de hora cuentan: en Canarias, la noche del 27 al 28 de marzo de 2027 un turno de 22:00 a 06:00 dura 7 h, y la del 30 al 31 de octubre, 9 h.

### Límites

- Los horarios se asignan a personas, no a grupos.
- No hay festivos ni excepciones de calendario.

## Cálculo de presencia

El dominio está en `applications/presence-service`, sin HTTP, base de datos ni broker. Compara los fichajes con los turnos esperados.

```mermaid
classDiagram
    class EventHistory {
        <<record>>
        +with(TrackingEvent) EventHistory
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

- `EventHistory` contiene los fichajes de una sola persona. Los ordena por su número de secuencia, no por orden de llegada, e ignora los repetidos. Si falta uno, calcula sólo hasta el hueco y lo indica; cuando llega, el resultado se corrige.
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

### Límites del cálculo

- Una pausa dentro de un turno reduce las horas, pero no genera incidencia.
- Una entrada sin salida en un día sin turno no genera `MISSING_CLOCK_OUT`.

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
