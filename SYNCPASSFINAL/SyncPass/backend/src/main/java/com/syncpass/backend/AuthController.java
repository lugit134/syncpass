package com.syncpass.backend;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UsuarioRepository usuarios;

    public AuthController(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @PostMapping("/auth/registro")
    public ResponseEntity<Usuario> registro(@RequestBody Usuario nuevo) {
        if (nuevo.correo == null || nuevo.clave == null || nuevo.nombre == null || nuevo.rol == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        String correo = nuevo.correo.toLowerCase();
        if (usuarios.findByCorreo(correo).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        nuevo.id = null;
        nuevo.correo = correo;
        nuevo.recibidoEn = System.currentTimeMillis();
        return ResponseEntity.ok(usuarios.save(nuevo));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Usuario> login(@RequestBody LoginRequest datos) {
        if (datos.correo == null || datos.clave == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        Optional<Usuario> encontrado = usuarios.findByCorreo(datos.correo.toLowerCase());
        if (encontrado.isPresent() && encontrado.get().clave.equals(datos.clave)) {
            return ResponseEntity.ok(encontrado.get());
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @GetMapping("/usuarios")
    public List<Usuario> listar() {
        return usuarios.findAll();
    }
}
