package co.edu.univalle.torneo.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import co.edu.univalle.torneo.dto.JugadorRequest;
import co.edu.univalle.torneo.dto.JugadorResponse;
import co.edu.univalle.torneo.exception.RecursoNoEncontradoException;
import co.edu.univalle.torneo.exception.ReglaDeNegocioException;
import co.edu.univalle.torneo.model.Equipo;
import co.edu.univalle.torneo.model.Jugador;
import co.edu.univalle.torneo.repository.JugadorRepository;

@Service
public class JugadorService {

    private final JugadorRepository jugadores;
    private final EquipoService equipos;
    private final AlmacenamientoService almacenamiento;

    public JugadorService(JugadorRepository jugadores, EquipoService equipos, AlmacenamientoService almacenamiento) {
        this.jugadores = jugadores;
        this.equipos = equipos;
        this.almacenamiento = almacenamiento;
    }

    @Transactional
    public JugadorResponse inscribir(Long equipoId, JugadorRequest req) {
        Equipo equipo = equipos.buscar(equipoId);
        if (jugadores.existsByEquipoIdAndNumero(equipoId, req.numero())) {
            throw new ReglaDeNegocioException("El número " + req.numero() + " ya está en uso en este equipo");
        }
        if (jugadores.existsByDocumento(req.documento())) {
            throw new ReglaDeNegocioException("Ya hay un jugador inscrito con ese documento");
        }
        Jugador j = new Jugador();
        j.setNombre(req.nombre());
        j.setDocumento(req.documento());
        j.setNumero(req.numero());
        j.setEquipo(equipo);
        return aResponse(jugadores.save(j));
    }

    @Transactional(readOnly = true)
    public List<JugadorResponse> plantilla(Long equipoId) {
        equipos.buscar(equipoId);
        return jugadores.findByEquipoIdOrderByNumero(equipoId).stream().map(this::aResponse).toList();
    }

    public Jugador buscar(Long id) {
        return jugadores.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Jugador " + id + " no existe"));
    }

    JugadorResponse aResponse(Jugador j) {
        return new JugadorResponse(j.getId(), j.getNombre(), j.getDocumento(), j.getNumero(),
                j.getEquipo().getId(), j.getFotoClave() != null);
    }

    @Transactional
    public JugadorResponse subirFoto(Long jugadorId, MultipartFile archivo) {
        Jugador j = buscar(jugadorId);
        j.setFotoClave(almacenamiento.subir("jugadores/" + jugadorId, archivo));
        return aResponse(j);
    }

    @Transactional(readOnly = true)
    public ResponseBytes<GetObjectResponse> foto(Long jugadorId) {
        Jugador j = buscar(jugadorId);
        if (j.getFotoClave() == null) {
            throw new RecursoNoEncontradoException("El jugador no tiene foto");
        }
        return almacenamiento.descargar(j.getFotoClave());
    }
}
