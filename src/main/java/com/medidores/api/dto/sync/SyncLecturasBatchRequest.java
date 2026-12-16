package com.medidores.api.dto.sync;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SyncLecturasBatchRequest(
        @NotEmpty(message = "Debe enviar al menos una lectura para sincronizar")
        List<@Valid LecturaOfflineRequest> lecturas
) {}
