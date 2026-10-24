package com.mrtabito.mipaguitov1.negocios.aplicacion;

// Acceso del negocio. El valor es el que recibe el frontend en "acceso" y en los errores 403
public enum EstadoAcceso {
    ACTIVO("activo", null),
    CUENTA_SUSPENDIDA("cuenta_suspendida", "Tu negocio está suspendido. Contacta a soporte."),
    SUSCRIPCION_VENCIDA("suscripcion_vencida", "Tu suscripción ha vencido. Renuévala para seguir operando.");

    private final String valor;
    private final String mensaje;

    EstadoAcceso(String valor, String mensaje) {
        this.valor = valor;
        this.mensaje = mensaje;
    }

    public String valor() {
        return valor;
    }

    public String mensaje() {
        return mensaje;
    }
}
