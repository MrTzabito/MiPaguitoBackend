package com.mrtabito.mipaguitov1.auditoria.aplicacion;

import com.mrtabito.mipaguitov1.auditoria.dominio.Auditoria;
import com.mrtabito.mipaguitov1.auditoria.dominio.TipoAuditoria;
import com.mrtabito.mipaguitov1.auditoria.persistencia.AuditoriaRepository;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditorias;

    @Transactional
    public void registrar(Usuario actor, String accion, String detalle, TipoAuditoria tipo) {
        Auditoria registro = new Auditoria();
        registro.setUsuario(actor);
        registro.setUsuarioNombre(actor == null ? "Sistema" : actor.getNombre());
        registro.setAccion(accion);
        registro.setDetalle(detalle);
        registro.setTipo(tipo);
        auditorias.save(registro);
    }

    @Transactional(readOnly = true)
    public List<Auditoria> ultimas(int limite) {
        return auditorias.findAllByOrderByCreadoElDesc(PageRequest.of(0, limite));
    }
}
