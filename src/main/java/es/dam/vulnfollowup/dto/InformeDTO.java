package es.dam.vulnfollowup.dto;

import java.util.UUID;

public record InformeDTO(UUID id, Estado estado, String csv, String error) {
    public enum Estado {
        EN_COLA, PROCESANDO, LISTO, ERROR
    }
}
