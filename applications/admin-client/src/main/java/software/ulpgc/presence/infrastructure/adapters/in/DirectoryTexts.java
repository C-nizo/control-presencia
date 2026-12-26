package software.ulpgc.presence.infrastructure.adapters.in;

record DirectoryTexts(String title, String description, String form, String idHint, String empty, String deactivation) {
    static DirectoryTexts employees() {
        return new DirectoryTexts("Empleados", "Personas que pueden fichar.", "Nuevo empleado",
                "De 2 a 20 letras sin tilde, números o guiones. Por ejemplo, U101.", "Todavía no hay empleados.",
                "No podrá entrar ni se esperarán más turnos. Su historial se conserva.");
    }

    static DirectoryTexts buildings() {
        return new DirectoryTexts("Edificios", "Lugares donde se ficha.", "Nuevo edificio",
                "De 2 a 20 letras sin tilde, números o guiones. Por ejemplo, A20.", "Todavía no hay edificios.",
                "No se podrá entrar, pero quien esté dentro podrá salir.");
    }
}
