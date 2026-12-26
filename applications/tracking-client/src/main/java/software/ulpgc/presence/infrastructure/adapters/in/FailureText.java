package software.ulpgc.presence.infrastructure.adapters.in;

import software.ulpgc.presence.architecture.Failure;

class FailureText {
    private FailureText() {
    }

    static String of(Failure failure) {
        return switch (failure) {
            case INVALID_EMPLOYEE_ID -> "Escribe tu identificador: de 2 a 20 letras sin tilde, números o guiones.";
            case INVALID_REQUEST -> "El servidor no ha aceptado los datos.";
            case EMPLOYEE_NOT_FOUND -> "No existe nadie con ese identificador.";
            case EMPLOYEE_INACTIVE -> "Esta persona está dada de baja y no puede entrar.";
            case BUILDING_NOT_FOUND -> "Este punto de fichaje usa un edificio que no existe. Avisa a administración.";
            case BUILDING_INACTIVE -> "Este edificio está dado de baja y no admite entradas.";
            case DUPLICATE_CLOCK_IN -> "Ya constaba una entrada sin salida.";
            case CLOCK_OUT_WITHOUT_CLOCK_IN -> "No constaba ninguna entrada abierta.";
            case EVENT_OUT_OF_ORDER -> "Ya consta un fichaje con una hora igual o posterior.";
            case TRACKING_CONFLICT -> "Se ha registrado otro fichaje tuyo a la vez. Revisa tu estado.";
            case SERVICE_UNAVAILABLE -> "El servicio no está disponible en este momento. No se ha registrado nada.";
            case NO_RESPONSE -> "No hay respuesta del servidor.";
            case UNEXPECTED -> "Ha ocurrido un error inesperado.";
        };
    }
}
