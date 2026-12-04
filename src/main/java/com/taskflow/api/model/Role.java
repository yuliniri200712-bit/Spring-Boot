package com.taskflow.api.model;

/**
 * Roles de la aplicación. Spring Security los usa con el prefijo "ROLE_" (ROLE_ADMIN, ROLE_USER).
 */
public enum Role {
    /** Acceso total: tareas y gestión de categorías. */
    ADMIN,
    /** Desarrollador: acceso a tareas; en lo demás, igual que USER. */
    DEV,
    /** Usuario básico (rol por defecto al registrarse): sin acceso a tareas. */
    USER
}
