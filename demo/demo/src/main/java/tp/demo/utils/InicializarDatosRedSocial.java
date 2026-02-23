package tp.demo.utils;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tp.demo.model.Publicacion;
import tp.demo.model.TipoPublicacion;
import tp.demo.model.Usuario;
import tp.demo.repository.PublicacionRepository;
import tp.demo.repository.UsuarioRepository;

import java.util.*;

/**
 * Script de inicialización de datos para la red social.
 * Crea usuarios con amigos y publicaciones para probar el sistema BFS.
 *
 * Para ejecutar: Solo iniciar la aplicación Spring Boot
 * Para desactivar: Comentar o eliminar el @Bean
 */
@Configuration
public class InicializarDatosRedSocial {

    /**
     * Descomentar este @Bean para ejecutar la inicialización al iniciar la app
     */
    @Bean
    public CommandLineRunner inicializarDatos(UsuarioRepository usuarioRepository,
                                              PublicacionRepository publicacionRepository) {
        return args -> {
            System.out.println("🚀 Iniciando carga de datos de red social...");

            // Limpiar datos existentes (opcional)
            System.out.println("🧹 Limpiando datos existentes...");
            publicacionRepository.deleteAll();
            usuarioRepository.deleteAll();

            // PASO 1: Crear usuarios básicos
            System.out.println("👥 Creando usuarios...");

            Usuario alice = crearUsuario("Alice", 120);
            Usuario bob = crearUsuario("Bob", 90);
            Usuario charlie = crearUsuario("Charlie", 150);
            Usuario diana = crearUsuario("Diana", 100);
            Usuario eve = crearUsuario("Eve", 80);
            Usuario frank = crearUsuario("Frank", 110);
            Usuario grace = crearUsuario("Grace", 95);
            Usuario henry = crearUsuario("Henry", 130);

            // Guardar usuarios primero para obtener IDs
            alice = usuarioRepository.save(alice);
            bob = usuarioRepository.save(bob);
            charlie = usuarioRepository.save(charlie);
            diana = usuarioRepository.save(diana);
            eve = usuarioRepository.save(eve);
            frank = usuarioRepository.save(frank);
            grace = usuarioRepository.save(grace);
            henry = usuarioRepository.save(henry);

            System.out.println("✅ Usuarios creados: " + usuarioRepository.count());

            // PASO 2: Establecer conexiones de amistad (bidireccionales)
            System.out.println("🤝 Estableciendo amistades...");

            // Red de amistades:
            // Alice (centro) -> Bob, Charlie, Diana
            // Bob -> Alice, Eve, Frank
            // Charlie -> Alice, Grace
            // Diana -> Alice, Henry
            // Eve -> Bob, Frank
            // Frank -> Bob, Eve, Grace
            // Grace -> Charlie, Frank
            // Henry -> Diana

            establecerAmistad(alice, bob);
            establecerAmistad(alice, charlie);
            establecerAmistad(alice, diana);

            establecerAmistad(bob, eve);
            establecerAmistad(bob, frank);

            establecerAmistad(charlie, grace);

            establecerAmistad(diana, henry);

            establecerAmistad(eve, frank);

            establecerAmistad(frank, grace);

            // Guardar usuarios con amigos actualizados
            usuarioRepository.save(alice);
            usuarioRepository.save(bob);
            usuarioRepository.save(charlie);
            usuarioRepository.save(diana);
            usuarioRepository.save(eve);
            usuarioRepository.save(frank);
            usuarioRepository.save(grace);
            usuarioRepository.save(henry);

            System.out.println("✅ Amistades establecidas");

            // PASO 3: Crear publicaciones para cada usuario
            System.out.println("📝 Creando publicaciones...");

            // Publicaciones de Alice (contenido popular)
            Publicacion pub1 = crearPublicacion(alice.getId(), "Mi primera publicación en la red social! 🎉",
                                               TipoPublicacion.TEXTO, 1000, 30, 5);
            agregarReacciones(pub1, 25, 15);

            Publicacion pub2 = crearPublicacion(alice.getId(), "Compartiendo mis pensamientos del día ☀️",
                                               TipoPublicacion.TEXTO, 800, 25, 4);
            agregarReacciones(pub2, 18, 10);

            // Publicaciones de Bob
            Publicacion pub3 = crearPublicacion(bob.getId(), "Nuevo proyecto en el que estoy trabajando! 💻",
                                               TipoPublicacion.TEXTO, 1200, 35, 6);
            agregarReacciones(pub3, 30, 20);

            Publicacion pub4 = crearPublicacion(bob.getId(), "Tips de programación para principiantes 📚",
                                               TipoPublicacion.TEXTO, 900, 28, 5);
            agregarReacciones(pub4, 22, 12);

            // Publicaciones de Charlie
            Publicacion pub5 = crearPublicacion(charlie.getId(), "Review de la nueva tecnología ⚡",
                                               TipoPublicacion.TEXTO, 1500, 40, 7);
            agregarReacciones(pub5, 35, 25);

            Publicacion pub6 = crearPublicacion(charlie.getId(), "Mi opinión sobre IA 🤖",
                                               TipoPublicacion.TEXTO, 1100, 32, 6);
            agregarReacciones(pub6, 28, 18);

            // Publicaciones de Diana
            Publicacion pub7 = crearPublicacion(diana.getId(), "Viaje increíble a las montañas 🏔️",
                                               TipoPublicacion.IMAGEN, 700, 22, 4);
            agregarReacciones(pub7, 15, 8);

            Publicacion pub8 = crearPublicacion(diana.getId(), "Receta de cocina favorita 🍝",
                                               TipoPublicacion.TEXTO, 600, 20, 3);
            agregarReacciones(pub8, 12, 6);

            // Publicaciones de Eve
            Publicacion pub9 = crearPublicacion(eve.getId(), "Mis rutinas de ejercicio 💪",
                                               TipoPublicacion.TEXTO, 500, 18, 3);
            agregarReacciones(pub9, 10, 5);

            // Publicaciones de Frank
            Publicacion pub10 = crearPublicacion(frank.getId(), "Concierto de música en vivo 🎵",
                                                TipoPublicacion.IMAGEN, 800, 25, 4);
            agregarReacciones(pub10, 20, 10);

            Publicacion pub11 = crearPublicacion(frank.getId(), "Aprendiendo a tocar guitarra 🎸",
                                                TipoPublicacion.TEXTO, 650, 22, 4);
            agregarReacciones(pub11, 14, 7);

            // Publicaciones de Grace
            Publicacion pub12 = crearPublicacion(grace.getId(), "Arte digital que creé hoy 🎨",
                                                TipoPublicacion.IMAGEN, 1000, 30, 5);
            agregarReacciones(pub12, 25, 15);

            // Publicaciones de Henry
            Publicacion pub13 = crearPublicacion(henry.getId(), "Reflexiones sobre la vida 💭",
                                                TipoPublicacion.TEXTO, 550, 20, 3);
            agregarReacciones(pub13, 11, 6);

            // Guardar todas las publicaciones
            List<Publicacion> publicaciones = Arrays.asList(
                pub1, pub2, pub3, pub4, pub5, pub6, pub7,
                pub8, pub9, pub10, pub11, pub12, pub13
            );
            publicacionRepository.saveAll(publicaciones);

            System.out.println("✅ Publicaciones creadas: " + publicacionRepository.count());

            // PASO 4: Asociar publicaciones a usuarios
            System.out.println("🔗 Asociando publicaciones a usuarios...");

            alice.setPublicacionesIds(pub1.getId());
            alice.setPublicacionesIds(pub2.getId());

            bob.setPublicacionesIds(pub3.getId());
            bob.setPublicacionesIds(pub4.getId());

            charlie.setPublicacionesIds(pub5.getId());
            charlie.setPublicacionesIds(pub6.getId());

            diana.setPublicacionesIds(pub7.getId());
            diana.setPublicacionesIds(pub8.getId());

            eve.setPublicacionesIds(pub9.getId());

            frank.setPublicacionesIds(pub10.getId());
            frank.setPublicacionesIds(pub11.getId());

            grace.setPublicacionesIds(pub12.getId());

            henry.setPublicacionesIds(pub13.getId());

            // Guardar usuarios con IDs de publicaciones
            usuarioRepository.save(alice);
            usuarioRepository.save(bob);
            usuarioRepository.save(charlie);
            usuarioRepository.save(diana);
            usuarioRepository.save(eve);
            usuarioRepository.save(frank);
            usuarioRepository.save(grace);
            usuarioRepository.save(henry);

            System.out.println("✅ Publicaciones asociadas a usuarios");

            // PASO 5: Calcular y actualizar relevancia de usuarios
            System.out.println("📊 Calculando relevancia de usuarios...");

            actualizarRelevanciaUsuario(alice, Arrays.asList(pub1, pub2), usuarioRepository);
            actualizarRelevanciaUsuario(bob, Arrays.asList(pub3, pub4), usuarioRepository);
            actualizarRelevanciaUsuario(charlie, Arrays.asList(pub5, pub6), usuarioRepository);
            actualizarRelevanciaUsuario(diana, Arrays.asList(pub7, pub8), usuarioRepository);
            actualizarRelevanciaUsuario(eve, Arrays.asList(pub9), usuarioRepository);
            actualizarRelevanciaUsuario(frank, Arrays.asList(pub10, pub11), usuarioRepository);
            actualizarRelevanciaUsuario(grace, Arrays.asList(pub12), usuarioRepository);
            actualizarRelevanciaUsuario(henry, Arrays.asList(pub13), usuarioRepository);

            System.out.println("✅ Relevancia de usuarios calculada");

            // PASO 6: Mostrar resumen
            System.out.println("\n📊 RESUMEN DE LA RED SOCIAL");
            System.out.println("═══════════════════════════════════════════");
            System.out.println("👥 Total de usuarios: " + usuarioRepository.count());
            System.out.println("📝 Total de publicaciones: " + publicacionRepository.count());
            System.out.println("\n🌐 ESTRUCTURA DE LA RED:");
            System.out.println("───────────────────────────────────────────");

            imprimirRedSocial(alice, "Alice (Centro)");
            imprimirRedSocial(bob, "Bob");
            imprimirRedSocial(charlie, "Charlie");
            imprimirRedSocial(diana, "Diana");
            imprimirRedSocial(eve, "Eve");
            imprimirRedSocial(frank, "Frank");
            imprimirRedSocial(grace, "Grace");
            imprimirRedSocial(henry, "Henry");

            System.out.println("═══════════════════════════════════════════");
            System.out.println("✅ Datos cargados exitosamente!");
            System.out.println("🌐 Accede a /view/portada-personalizada para probar el sistema");
            System.out.println("═══════════════════════════════════════════\n");
        };
    }

    // ========== MÉTODOS AUXILIARES ==========

    private Usuario crearUsuario(String nombre, int tiempoMaximo) {
        Usuario usuario = new Usuario(nombre);
        usuario.setTiempoMaximoExposicion(tiempoMaximo);
        usuario.setRelevanciaEnPosteos(0);
        return usuario;
    }

    private void establecerAmistad(Usuario user1, Usuario user2) {
        // Amistad bidireccional
        user1.agregarAmigo(user2.getId());
        user2.agregarAmigo(user1.getId());
    }

    private Publicacion crearPublicacion(String idCreador, String contenido,
                                        TipoPublicacion tipo, int costo,
                                        int duracion, int tamanio) {
        Publicacion pub = new Publicacion();
        pub.setIdCreador(idCreador);
        pub.setContenido(contenido);
        pub.setTipo(tipo);
        pub.setCosto(costo);
        pub.setDuracion(duracion);
        pub.setTamaño(tamanio);
        pub.setFechaCreacion(generarFechaAleatoria());
        return pub;
    }

    private void agregarReacciones(Publicacion pub, int likes, int comentarios) {
        // Agregar likes
        for (int i = 0; i < likes; i++) {
            pub.agregarLike("user_like_" + i);
        }

        // Agregar comentarios
        for (int i = 0; i < comentarios; i++) {
            pub.agregarComentarios("user_comment_" + i, 1, "Comentario de ejemplo " + i);
        }
    }

    private Date generarFechaAleatoria() {
        // Generar fecha en los últimos 30 días
        long ahora = System.currentTimeMillis();
        long treintaDias = 30L * 24 * 60 * 60 * 1000;
        long fechaAleatoria = ahora - (long)(Math.random() * treintaDias);
        return new Date(fechaAleatoria);
    }

    private void actualizarRelevanciaUsuario(Usuario usuario, List<Publicacion> publicaciones,
                                            UsuarioRepository usuarioRepository) {
        int relevanciaTotal = 0;

        for (Publicacion pub : publicaciones) {
            int engagement = pub.getLikes() + pub.getComentarios();
            relevanciaTotal += engagement;
        }

        usuario.setRelevanciaEnPosteos(relevanciaTotal);
        usuarioRepository.save(usuario);

        System.out.println("   👤 " + usuario.getNombre() + " → Relevancia: " + relevanciaTotal +
                         " (" + publicaciones.size() + " publicaciones)");
    }

    private void imprimirRedSocial(Usuario usuario, String descripcion) {
        System.out.println("\n👤 " + descripcion);
        System.out.println("   ID: " + usuario.getId());
        System.out.println("   🤝 Amigos: " + usuario.getAmigosIds().size() + " - " + usuario.getAmigosIds());
        System.out.println("   📝 Publicaciones: " + usuario.getPublicacionesIds().size() + " - " + usuario.getPublicacionesIds());
        System.out.println("   ⭐ Relevancia: " + usuario.getRelevanciaEnPosteos() + " (engagement total)");
    }
}

