package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;

class FailureText {
    private FailureText() {
    }

    static String of(Failure failure) {
        return switch (failure) {
            case INVALID_REQUEST -> "Revisa los datos: falta alguno o no es válido.";
            case EMPLOYEE_NOT_FOUND -> "No existe ese empleado.";
            case EMPLOYEE_ALREADY_EXISTS, BUILDING_ALREADY_EXISTS -> "Ese identificador ya está en uso.";
            case EMPLOYEE_INACTIVE -> "Ese empleado está dado de baja.";
            case BUILDING_NOT_FOUND -> "No existe ese edificio.";
            case BUILDING_INACTIVE -> "Ese edificio está dado de baja y no admite entradas.";
            case SCHEDULE_NOT_FOUND -> "No existe ese horario.";
            case ASSIGNMENT_NOT_FOUND -> "No existe esa asignación.";
            case ASSIGNMENT_OVERLAP -> "Ya tiene un horario en esas fechas. Cierra antes la asignación anterior.";
            case ASSIGNMENT_CONFLICT -> "Otra asignación se ha guardado a la vez. Vuelve a intentarlo.";
            case SHIFT_OVERLAP -> "Un turno nocturno se solapa con el horario anterior o el siguiente.";
            case DATE_OUT_OF_ASSIGNMENT -> "La fecha queda fuera de esa asignación.";
            case HOLIDAY_NOT_FOUND -> "Ese festivo ya no existe.";
            case HOLIDAY_ALREADY_EXISTS -> "Ya hay un festivo en esa fecha.";
            case DUPLICATE_CLOCK_IN -> "Ya hay una entrada sin salida.";
            case CLOCK_OUT_WITHOUT_CLOCK_IN -> "No hay ninguna entrada abierta.";
            case EVENT_OUT_OF_ORDER -> "Debe ser posterior al último fichaje.";
            case EVENT_IN_FUTURE -> "La fecha y la hora no pueden ser futuras.";
            case TRACKING_CONFLICT -> "Se ha registrado otro fichaje a la vez. Revisa la lista.";
            case SERVICE_UNAVAILABLE -> "El servicio no está disponible en este momento. No se ha guardado nada.";
            case NO_RESPONSE -> "No hay respuesta del servidor.";
            case UNEXPECTED -> "Ha ocurrido un error inesperado.";
        };
    }
}
