package com.example.thief_king.util;

public class ValidationConstants {
    private ValidationConstants() {
        throw new IllegalStateException("Utility class - No instances allowed");
    }

    public static final String REGEX_PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$";
    public static final String REGEX_NAME = "^[\\p{L}]++(?:[ \\-'][\\p{L}]++)*+$";
    public static final String REGEX_ALIAS = "^\\w+$";
    public static final String REGEX_NO_SPACES = "^[^\\s]+$";

    public static final String MSG_PASSWORD_COMPLEXITY = "La contraseña debe tener mayúscula, minúscula, número y carácter especial.";
    public static final String MSG_NAME_FORMAT = "Solo puede contener letras y separadores (espacio, guion o apóstrofe).";
    public static final String MSG_ALIAS_FORMAT = "El alias solo puede contener letras, números y guion bajo.";
    public static final String MSG_NO_SPACES = "El campo no puede contener espacios.";

}