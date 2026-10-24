package com.mrtabito.mipaguitov1.autenticacion.aplicacion;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import com.mrtabito.mipaguitov1.autenticacion.dominio.Usuario;
import com.mrtabito.mipaguitov1.autenticacion.persistencia.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Crea el admin de la plataforma al arrancar, si las variables de entorno están definidas y aún no existe
@Component
@RequiredArgsConstructor
public class AdministradorInicial implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;

    @Value("${app.admin.email}")
    private String email;

    @Value("${app.admin.password}")
    private String contrasena;

    @Override
    @Transactional
    public void run(ApplicationArguments argumentos) {
        if (email.isBlank() || contrasena.isBlank() || usuarios.existsByIdentificador(email)) {
            return;
        }
        Usuario admin = new Usuario();
        admin.setRol(Rol.admin);
        admin.setNombre("Administrador");
        admin.setIdentificador(email);
        admin.setContrasenaHash(codificador.encode(contrasena));
        usuarios.save(admin);
    }
}
