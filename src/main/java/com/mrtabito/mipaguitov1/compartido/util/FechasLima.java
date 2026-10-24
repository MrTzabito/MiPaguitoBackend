package com.mrtabito.mipaguitov1.compartido.util;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

// Fechas de negocio en hora de Lima. Las fechas de suscripción viajan como instante a medianoche de Lima
public final class FechasLima {

    private FechasLima() {
    }

    public static LocalDate hoy(Clock reloj) {
        return LocalDate.now(reloj);
    }

    public static Instant inicioDelDia(LocalDate dia, Clock reloj) {
        return dia.atStartOfDay(reloj.getZone()).toInstant();
    }
}
