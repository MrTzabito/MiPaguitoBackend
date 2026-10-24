package com.mrtabito.mipaguitov1.configuracion.aplicacion;

import com.mrtabito.mipaguitov1.configuracion.dominio.Configuracion;
import com.mrtabito.mipaguitov1.configuracion.persistencia.ConfiguracionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConfiguracionInicial implements ApplicationRunner {

    private final ConfiguracionRepository configuraciones;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!configuraciones.existsById(Configuracion.ID_UNICO)) {
            Configuracion config = new Configuracion();
            config.setId(Configuracion.ID_UNICO);
            config.setSoporteCorreo("histrosoft@gmail.com");
            config.setSoporteWhatsapp("+51913862963");
            config.setDiasAvisoVencimiento(5);
            config.setDiasGracia(3);
            config.setAvisoPorVencer(true);
            config.setAvisoVencida(true);
            config.setAvisoTitularNuevo(true);
            configuraciones.save(config);
        }
    }
}
