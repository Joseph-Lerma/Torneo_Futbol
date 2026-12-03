package co.edu.univalle.torneo.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

/** Arma la respuesta HTTP de una imagen descargada de MinIO (escudos y fotos). */
final class RespuestaImagen {

    private RespuestaImagen() {}

    static ResponseEntity<byte[]> de(ResponseBytes<GetObjectResponse> imagen) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagen.response().contentType()))
                .body(imagen.asByteArray());
    }
}
