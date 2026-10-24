package com.mrtabito.mipaguitov1.compartido.web;

import jakarta.validation.constraints.NotNull;

public record CambioActivoRequest(@NotNull(message = "El estado activo es obligatorio.") Boolean activo) {
}
