package tp.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tp.demo.utils.InicializarDatosRedSocial;
import tp.demo.model.ResultadoAsignacion;
import tp.demo.model.ResultadoPortada;
import tp.demo.repository.PublicacionRepository;
import tp.demo.repository.UsuarioRepository;
import tp.demo.service.PublicacionService;
import tp.demo.service.UsuarioService;

import java.util.List;

@Controller
public class ThymeleafController {

    private final UsuarioService usuarioService;
    private final PublicacionService publicacionService;
    private final UsuarioRepository usuarioRepository;
    private final PublicacionRepository publicacionRepository;

    public ThymeleafController(UsuarioService usuarioService, PublicacionService publicacionService,
                               UsuarioRepository usuarioRepository, PublicacionRepository publicacionRepository) {
        this.usuarioService = usuarioService;
        this.publicacionService = publicacionService;
        this.usuarioRepository = usuarioRepository;
        this.publicacionRepository = publicacionRepository;
    }

    @PostMapping("/admin/reinicializar")
    public String reinicializar(RedirectAttributes redirectAttributes) {
        try {
            InicializarDatosRedSocial init = new InicializarDatosRedSocial();
            init.inicializarDatos(usuarioRepository, publicacionRepository).run();
            publicacionService.calcularYActualizarRelevancia();
            redirectAttributes.addFlashAttribute("mensaje", "✅ Datos reinicializados correctamente. La red social tiene 8 usuarios y 13 publicaciones.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "❌ Error al reinicializar: " + e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/view/usuarios")
    public String listarUsuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listar());
        return "view/usuarios";
    }

    @GetMapping("/view/publicaciones")
    public String listarPublicaciones(Model model) {
        model.addAttribute("publicaciones", publicacionService.listarTodas());

        // Crear mapa de IDs a nombres de usuarios para mostrar nombres
        java.util.Map<String, String> usuariosMap = new java.util.HashMap<>();
        for (var usuario : usuarioService.listar()) {
            usuariosMap.put(usuario.getId(), usuario.getNombre());
        }
        model.addAttribute("usuariosMap", usuariosMap);

        return "view/publicaciones";
    }

    @GetMapping("/view/relevantes")
    public String publicacionesRelevantes(Model model) {
        model.addAttribute("publicaciones", publicacionService.obtenerPublicacionesRelevantes());
        return "view/relevantes";
    }

    @GetMapping("/view/optimizar-publicidad")
    public String optimizarPublicidad(Model model, @RequestParam(required = false, defaultValue = "10000") int presupuesto) {
        List<ResultadoAsignacion> resultados = publicacionService.generarCampaña(presupuesto);

        // Filtrar solo usuarios que recibieron anuncios (tienen costo > 0)
        List<ResultadoAsignacion> resultadosConAnuncios = resultados.stream()
            .filter(r -> r.getCostoEconomicoTotal() > 0)
            .toList();

        // Calcular totales
        int costoTotal = resultadosConAnuncios.stream().mapToInt(ResultadoAsignacion::getCostoEconomicoTotal).sum();
        int alcanceTotal = resultadosConAnuncios.stream().mapToInt(ResultadoAsignacion::getAlcanceTotal).sum();
        int tiempoTotal = resultadosConAnuncios.stream().mapToInt(ResultadoAsignacion::getTiempoTotalUsado).sum();

        // Mapa id → nombre para resolver el creador de cada anuncio
        java.util.Map<String, String> usuariosMap = new java.util.HashMap<>();
        for (var usuario : usuarioService.listar()) {
            usuariosMap.put(usuario.getId(), usuario.getNombre());
        }

        model.addAttribute("presupuestoDefault", presupuesto);
        model.addAttribute("resultados", resultadosConAnuncios);
        model.addAttribute("costoTotal", costoTotal);
        model.addAttribute("alcanceTotal", alcanceTotal);
        model.addAttribute("tiempoTotal", tiempoTotal);
        model.addAttribute("usuariosSinPresupuesto", resultados.size() - resultadosConAnuncios.size());
        model.addAttribute("usuariosMap", usuariosMap);

        // Chart.js data — one entry per user with anuncios
        List<String> chartLabels   = new java.util.ArrayList<>();
        List<Integer> chartAlcance = new java.util.ArrayList<>();
        List<Integer> chartCosto   = new java.util.ArrayList<>();
        List<Integer> chartTiempo  = new java.util.ArrayList<>();
        for (ResultadoAsignacion r : resultadosConAnuncios) {
            chartLabels.add(r.getUsuarioNombre());
            chartAlcance.add(r.getAlcanceTotal());
            chartCosto.add(r.getCostoEconomicoTotal());
            chartTiempo.add(r.getTiempoTotalUsado());
        }
        model.addAttribute("chartLabels",  chartLabels);
        model.addAttribute("chartAlcance", chartAlcance);
        model.addAttribute("chartCosto",   chartCosto);
        model.addAttribute("chartTiempo",  chartTiempo);

        return "view/optimizar-publicidad";
    }

    @GetMapping("/view/optimizar-portada")
    public String optimizarPortada(Model model,
                                   @RequestParam(required = false, defaultValue = "20") int espacioDisponible) {
        ResultadoPortada resultado = publicacionService.optimizarPortada(espacioDisponible);

        model.addAttribute("espacioDefault", espacioDisponible);
        model.addAttribute("resultado", resultado);

        return "view/optimizar-portada";
    }

    @GetMapping("/view/portada-personalizada")
    public String portadaPersonalizada(Model model,
                                      @RequestParam(required = false) String userId,
                                      @RequestParam(required = false, defaultValue = "20") int espacioDisponible) {

        // Obtener lista de usuarios para el selector
        model.addAttribute("usuarios", usuarioService.listar());
        model.addAttribute("espacioDefault", espacioDisponible);

        // Si se seleccionó un usuario, generar su portada personalizada
        if (userId != null && !userId.isEmpty()) {
            try {
                ResultadoPortada resultado = publicacionService.optimizarPortadaPersonalizada(userId, espacioDisponible);
                model.addAttribute("resultado", resultado);
                model.addAttribute("usuarioSeleccionado", usuarioService.getUsuario(userId));
                model.addAttribute("userId", userId);

                // Crear mapa de IDs a nombres de usuarios para mostrar en las publicaciones
                java.util.Map<String, String> usuariosMap = new java.util.HashMap<>();
                for (var usuario : usuarioService.listar()) {
                    usuariosMap.put(usuario.getId(), usuario.getNombre());
                }
                model.addAttribute("usuariosMap", usuariosMap);
            } catch (Exception e) {
                model.addAttribute("error", "Error al generar portada personalizada: " + e.getMessage());
            }
        }

        return "view/portada-personalizada";
    }

    @GetMapping("/view/red-social")
    public String visualizarRedSocial(Model model) {
        List<tp.demo.model.Usuario> usuarios = usuarioService.listar();
        model.addAttribute("usuarios", usuarios);

        // Crear mapa de IDs a nombres de usuarios
        java.util.Map<String, String> usuariosMap = new java.util.HashMap<>();
        for (var usuario : usuarios) {
            usuariosMap.put(usuario.getId(), usuario.getNombre());
        }
        model.addAttribute("usuariosMap", usuariosMap);

        // Preparar datos para el grafo (formato JSON)
        StringBuilder nodes = new StringBuilder("[");
        StringBuilder edges = new StringBuilder("[");

        for (int i = 0; i < usuarios.size(); i++) {
            tp.demo.model.Usuario usuario = usuarios.get(i);

            // Agregar nodo
            if (i > 0) nodes.append(",");
            nodes.append(String.format(
                "{id: '%s', label: '%s', title: '<strong style=\"font-size: 16px;\">%s</strong><br>Publicaciones: %d<br>Amigos: %d'}",
                usuario.getId(),
                usuario.getNombre(),
                usuario.getNombre(),
                usuario.getPublicacionesIds().size(),
                usuario.getAmigosIds().size()
            ));

            // Agregar aristas (solo una vez por par para evitar duplicados)
            for (String amigoId : usuario.getAmigosIds()) {
                // Solo agregar la arista si el ID del amigo es "mayor" para evitar duplicados
                if (usuario.getId().compareTo(amigoId) < 0) {
                    if (edges.length() > 1) edges.append(",");
                    edges.append(String.format(
                        "{from: '%s', to: '%s'}",
                        usuario.getId(),
                        amigoId
                    ));
                }
            }
        }

        nodes.append("]");
        edges.append("]");

        model.addAttribute("nodesData", nodes.toString());
        model.addAttribute("edgesData", edges.toString());

        return "view/red-social";
    }
}
