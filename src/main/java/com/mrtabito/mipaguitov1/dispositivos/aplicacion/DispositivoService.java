package com.mrtabito.mipaguitov1.dispositivos.aplicacion;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.seguridad.UsuarioActual;
import com.mrtabito.mipaguitov1.compartido.util.Criptografia;
import com.mrtabito.mipaguitov1.dispositivos.dominio.Dispositivo;
import com.mrtabito.mipaguitov1.dispositivos.persistencia.DispositivoRepository;
import com.mrtabito.mipaguitov1.dispositivos.web.DispositivosDtos.CrearDispositivoRequest;
import com.mrtabito.mipaguitov1.dispositivos.web.DispositivosDtos.DispositivoCreado;
import com.mrtabito.mipaguitov1.dispositivos.web.DispositivosDtos.DispositivoResponse;
import com.mrtabito.mipaguitov1.negocios.persistencia.NegocioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Celular del dueño que envía pagos. El token se muestra una sola vez; en la base solo queda su hash
@Service
@RequiredArgsConstructor
public class DispositivoService {

    private final DispositivoRepository dispositivos;
    private final NegocioRepository negocios;

    @Transactional(readOnly = true)
    public List<DispositivoResponse> listar(UsuarioActual titular) {
        return dispositivos.findByNegocioIdOrderByCreadoElDesc(titular.negocioId()).stream()
                .map(d -> new DispositivoResponse(d.getId(), d.getNombre(), d.getCelularEnmascarado(),
                        d.isActivo(), d.getUltimoUso()))
                .toList();
    }

    @Transactional
    public DispositivoCreado vincular(UsuarioActual titular, CrearDispositivoRequest solicitud) {
        Dispositivo dispositivo = new Dispositivo();
        dispositivo.setNegocio(negocios.findById(titular.negocioId())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Negocio no encontrado.")));
        dispositivo.setNombre(solicitud.nombre());
        dispositivo.setCelularEnmascarado(solicitud.celularEnmascarado());
        dispositivo.setTitularCuenta(solicitud.titularCuenta());
        String token = Criptografia.tokenAleatorio(32);
        dispositivo.setTokenHash(Criptografia.sha256(token));
        dispositivos.save(dispositivo);
        return new DispositivoCreado(dispositivo.getId(), token);
    }

    // Se desactiva en vez de borrar: los pagos ya recibidos conservan su dispositivo de origen
    @Transactional
    public void desvincular(UsuarioActual titular, Long id) {
        Dispositivo dispositivo = dispositivos.findByIdAndNegocioId(id, titular.negocioId())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Dispositivo no encontrado."));
        dispositivo.setActivo(false);
    }
}
