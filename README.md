# control-presencia

Sistema de control de presencia para registrar asistencia, definir horarios y consultar su cumplimiento, desarrollado como proyecto individual de Ingeniería del Software 2 (ULPGC).

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK
- Docker Desktop con Docker Compose, para el broker de mensajería

## Módulos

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
