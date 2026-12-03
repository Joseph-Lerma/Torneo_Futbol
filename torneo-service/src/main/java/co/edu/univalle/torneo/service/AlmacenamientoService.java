package co.edu.univalle.torneo.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import co.edu.univalle.torneo.exception.RecursoNoEncontradoException;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class AlmacenamientoService {

    private static final Set<String> TIPOS = Set.of("image/png", "image/jpeg");
    private final S3Client s3;
    private final String bucket;

    public AlmacenamientoService(S3Client s3, @Value("${minio.bucket}") String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    public String subir(String clave, MultipartFile archivo) {
        if (archivo.isEmpty() || !TIPOS.contains(archivo.getContentType())) {
            throw new ReglaDeNegocioException("La imagen debe ser PNG o JPEG");
        }
        try {
            s3.putObject(PutObjectRequest.builder().bucket(bucket).key(clave)
                            .contentType(archivo.getContentType()).build(),
                    RequestBody.fromInputStream(archivo.getInputStream(), archivo.getSize()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return clave;
    }

    /** Descarga la imagen guardada con esa clave; si no hay clave, responde 404 con el mensaje dado. */
    public ResponseBytes<GetObjectResponse> descargar(String clave, String mensajeSiNoHay) {
        if (clave == null) {
            throw new RecursoNoEncontradoException(mensajeSiNoHay);
        }
        return s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(clave).build());
    }
}
