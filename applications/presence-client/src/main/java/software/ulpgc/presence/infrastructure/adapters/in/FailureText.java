package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;

class FailureText {
    private FailureText() {
    }

    static String of(Failure failure) {
        return switch (failure) {
            case INVALID_REQUEST -> "Revisa los datos: falta alguno o no es válido.";
            case EMPLOYEE_NOT_FOUND -> "No existe ese empleado.";
            case NO_ASSIGNED_SCHEDULE -> "Esta persona no tiene ningún horario asignado.";
            case DATE_OUT_OF_ASSIGNMENT -> "No tenía ningún horario asignado en esas fechas.";
            case INCIDENT_NOT_FOUND -> "Esa incidencia ha cambiado o ya no existe. Revisa la lista.";
            case INCIDENT_ALREADY_JUSTIFIED -> "Esa incidencia ya está justificada. Se conserva el motivo original.";
            case SERVICE_UNAVAILABLE -> "El servicio no está disponible en este momento.";
            case NO_RESPONSE -> "No hay respuesta del servidor.";
            case UNEXPECTED -> "Ha ocurrido un error inesperado.";
        };
    }
}
