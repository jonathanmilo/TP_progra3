package tp.demo.examples;

import tp.demo.model.Publicacion;
import tp.demo.model.ResultadoPortada;
import tp.demo.model.TipoPublicacion;
import tp.demo.utils.KnapsackOptimizador;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * EJEMPLO EJECUTABLE LOCAL - PROBLEMA 3B: Portada Personalizada
 * Knapsack 0/1 con Programación Dinámica + factor de distancia social (BFS)
 *
 * DIFERENCIA RESPECTO A optimizarPortada() GLOBAL:
 *   - La portada GLOBAL usa todas las publicaciones con relevancia = R base.
 *   - La portada PERSONALIZADA filtra por la red social del usuario (BFS prof=2)
 *     y aplica un factor de distancia sobre la relevancia:
 *
 *       relevancia ajustada = (engagement / edadEnDias) * factorDistancia
 *
 *       factorDistancia = 1.0  → amigos directos   (nivel 1 del BFS)
 *       factorDistancia = 0.5  → amigos de amigos  (nivel 2 del BFS, 20% sampling)
 *
 *     Esto hace que el contenido de amigos cercanos sea SIEMPRE más relevante
 *     que el de conocidos lejanos con el mismo engagement.
 *
 * ALGORITMO:
 *   1. BFS desde el usuario actual (profundidad 2, sampling 20% en nivel 2)
 *   2. Recopilar publicaciones de cada nodo alcanzado
 *   3. Aplicar factorDistancia a cada publicación → relevancia ajustada
 *   4. Knapsack 0/1 DP:
 *        Peso      = tamaño de la publicación (según TipoPublicacion)
 *        Beneficio = relevancia ajustada
 *        Capacidad = espacioDisponible de la portada
 *   5. Ordenar resultado por relevancia ajustada desc
 *
 * No requiere MongoDB ni servidor HTTP.
 * Ejecutar: Click derecho → Run 'EjemploPortadaPersonalizada.main()'
 */
public class EjemploPortadaPersonalizada {

    public static void main(String[] args) {
        sep(); header("🌐 PROBLEMA 1 Obligatorio: Muro de novedades (BFS + Mochila)"); sep();
        System.out.println("   Algoritmo : Mochila con Programación Dinámica");
        System.out.println("   Peso      : tamaño de la publicación (VIDEO=4, IMAGEN=2, TEXTO/ENCUESTA=1-2)");
        System.out.println("   Beneficio : relevancia ajustada = (engagement/edadDías) × factorDistancia");
        System.out.println("   Factor    : 1.0 para amigos directos (nivel 1), 0.5 para amigos de amigos (nivel 2)");
        System.out.println("   Capacidad : espacioDisponible de la portada");
        sep();
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 1: Construir la red social (grafo)
        //
        //   Red social del usuario ALICE:
        //
        //   ALICE ──── BOB ──── DIANA
        //     │          └───── EVE ──── FRANK
        //     └── CHARLIE ────────────── FRANK
        //
        //   BFS desde ALICE (profundidad 2):
        //     Nivel 1 (directos)  : BOB, CHARLIE         → factor 1.0
        //     Nivel 2 (potenciales, 20% sampling): DIANA, EVE, FRANK → factor 0.5
        //     Propias de ALICE    : NO aparecen en su propia portada
        //
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 1 — Red social simulada");
        System.out.println();
        System.out.println("  Grafo de amistades:");
        System.out.println("    ALICE ──── BOB ──── DIANA");
        System.out.println("      │          └───── EVE ──── FRANK");
        System.out.println("      └── CHARLIE ─────────────── FRANK");
        System.out.println();
        System.out.println("  BFS desde ALICE (profundidad 2, sampling 20% en nivel 2):");
        System.out.println("    Nivel 1 → BOB, CHARLIE         (factor distancia = 1.0 → relevancia plena)");
        System.out.println("    Nivel 2 → DIANA, EVE, FRANK    (factor distancia = 0.5 → relevancia reducida)");
        System.out.println("    Excluidas → publicaciones propias de ALICE");
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 2: Crear publicaciones de cada usuario de la red
        //   fechaCreacion = ahora → edadEnDias = 1 → rBase = engagement
        //   relevanciaAjustada = rBase * factorDistancia
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 2 — Publicaciones y cálculo de relevancia ajustada");
        System.out.println();

        Date ahora = new Date();

        // Publicaciones de BOB (nivel 1, factor 1.0)
        Publicacion bobVideo   = crearPublicacion("🔥 Tutorial IA Completo 2026", TipoPublicacion.VIDEO,   150, 60, ahora, "BOB", 1.0f);
        Publicacion bobImagen  = crearPublicacion("📸 Setup de Programación",     TipoPublicacion.IMAGEN,   80, 40, ahora, "BOB", 1.0f);
        Publicacion bobTexto   = crearPublicacion("💡 Tips para entrevistas",      TipoPublicacion.TEXTO,    70, 30, ahora, "BOB", 1.0f);

        // Publicaciones de CHARLIE (nivel 1, factor 1.0)
        Publicacion charlieVideo   = crearPublicacion("📹 Demo Proyecto Fullstack", TipoPublicacion.VIDEO,   90, 40, ahora, "CHARLIE", 1.0f);
        Publicacion charlieEncuesta = crearPublicacion("📊 ¿Qué lenguaje preferís?", TipoPublicacion.ENCUESTA, 60, 25, ahora, "CHARLIE", 1.0f);

        // Publicaciones de DIANA (nivel 2, factor 0.5)
        Publicacion dianaImagen = crearPublicacion("🖼️ Infografía Tech Stack",     TipoPublicacion.IMAGEN,  100, 50, ahora, "DIANA", 0.5f);

        // Publicaciones de EVE (nivel 2, factor 0.5)
        Publicacion eveTexto   = crearPublicacion("📝 Guía Rápida de Python",      TipoPublicacion.TEXTO,    60, 20, ahora, "EVE",   0.5f);

        // Publicaciones de FRANK (nivel 2, factor 0.5)
        Publicacion frankTexto = crearPublicacion("📄 Introducción a Git",          TipoPublicacion.TEXTO,    30, 10, ahora, "FRANK", 0.5f);

        // Publicación propia de ALICE — NO incluida en su portada personalizada
        Publicacion alicePropia = crearPublicacion("🌟 Post de Alice (NO incluido)", TipoPublicacion.TEXTO,  200, 80, ahora, "ALICE", 1.0f);

        // Candidatos para la portada de ALICE (excluye sus propias publicaciones)
        List<Publicacion> candidatos = new ArrayList<>();
        candidatos.add(bobVideo);
        candidatos.add(bobImagen);
        candidatos.add(bobTexto);
        candidatos.add(charlieVideo);
        candidatos.add(charlieEncuesta);
        candidatos.add(dianaImagen);
        candidatos.add(eveTexto);
        candidatos.add(frankTexto);

        // Tabla de candidatos
        System.out.printf("  %-32s  %-8s  %-8s  %8s  %8s  %8s  %8s%n",
            "Publicación", "Creador", "Tipo", "Tamaño", "Likes", "Coment.", "Rel.Aj.");
        System.out.println("  " + "─".repeat(88));
        for (Publicacion p : candidatos) {
            System.out.printf("  %-32s  %-8s  %-8s  %8d  %8d  %8d  %8.1f%n",
                truncar(p.getContenido(), 32),
                p.getIdCreador(),
                p.tipo.toString(),
                p.getTamaño(),
                p.getLikes(),
                p.getComentarios(),
                p.relevancia);
        }
        System.out.println();
        System.out.println("  ℹ️  Rel.Aj. = (likes + comentarios) / edadDías × factorDistancia");
        System.out.println("     edadDías = 1 (publicado ahora)");
        System.out.println("     factor 1.0 → BOB, CHARLIE (amigos directos de ALICE)");
        System.out.println("     factor 0.5 → DIANA, EVE, FRANK (amigos de amigos de ALICE)");
        System.out.println();
        System.out.println("  ⚠️  Post de ALICE ('" + alicePropia.getContenido() + "') EXCLUIDO — no aparece en su propia portada");
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 3: Ejecutar Knapsack con distintos espacios disponibles
        //   Espacio pequeño (8):  fuerza al algoritmo a elegir solo los mejores
        //   Espacio mediano (12): selección intermedia
        //   Espacio amplio (18):  caben casi todos — se nota que los de nivel 2
        //                          entran, pero con menor relevancia ajustada
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 3 — Knapsack 0/1 con distintos espacios disponibles");

        int sumaTotalTamanos = candidatos.stream().mapToInt(Publicacion::getTamaño).sum();
        System.out.println();
        System.out.println("  Total candidatos : " + candidatos.size() + " publicaciones");
        System.out.println("  Suma de tamaños  : " + sumaTotalTamanos + " unidades (para caber todas se necesitaría ≥ " + sumaTotalTamanos + ")");
        System.out.println();

        int[] espacios = {8, 12, 18};

        for (int espacio : espacios) {
            sep();
            System.out.printf("  📏 ESPACIO DISPONIBLE EN PORTADA: %d unidades%n", espacio);
            sep();
            System.out.println();

            if (sumaTotalTamanos <= espacio) {
                System.out.println("  ✅ Caben TODAS las publicaciones candidatas.");
                System.out.printf("     Se usarán %d de %d unidades (%.1f%%)%n",
                    sumaTotalTamanos, espacio, sumaTotalTamanos * 100.0 / espacio);
            } else {
                System.out.printf("  ⚠️  NO caben todas — necesitaría %d, hay %d (faltan %d).%n",
                    sumaTotalTamanos, espacio, sumaTotalTamanos - espacio);
                System.out.println("     → El Knapsack elegirá la combinación de mayor relevancia ajustada total.");
            }
            System.out.println();

            long inicio = System.nanoTime();
            ResultadoPortada resultado = KnapsackOptimizador.optimizarPortada(candidatos, espacio);
            long fin = System.nanoTime();

            // Seleccionadas
            System.out.println("  ✅ Seleccionadas (" + resultado.getPublicacionesDestacadas().size() + "):");
            System.out.printf("  %-32s  %-8s  %-8s  %8s  %8s%n",
                "Publicación", "Creador", "Tipo", "Tamaño", "Rel.Aj.");
            System.out.println("  " + "─".repeat(70));
            int espacioUsado = 0;
            for (Publicacion p : resultado.getPublicacionesDestacadas()) {
                espacioUsado += p.getTamaño();
                System.out.printf("  %-32s  %-8s  %-8s  %8d  %8.1f%n",
                    truncar(p.getContenido(), 32),
                    p.getIdCreador(),
                    p.tipo.toString(),
                    p.getTamaño(),
                    p.relevancia);
            }
            System.out.println();

            // No seleccionadas
            System.out.println("  ❌ No seleccionadas:");
            for (Publicacion p : candidatos) {
                boolean sel = resultado.getPublicacionesDestacadas().stream()
                    .anyMatch(s -> s.getContenido().equals(p.getContenido()));
                if (!sel) {
                    System.out.printf("     • %-32s (tamaño=%d, rel.aj.=%.1f)%n",
                        truncar(p.getContenido(), 32), p.getTamaño(), p.relevancia);
                }
            }
            System.out.println();

            // Resumen del escenario
            double eficiencia = espacio > 0 ? (espacioUsado * 100.0 / espacio) : 0;
            System.out.println("  📈 Resumen:");
            System.out.printf("     Espacio usado          : %d / %d unidades (%.1f%%)%n",
                espacioUsado, espacio, eficiencia);
            System.out.printf("     Beneficio total (rel.) : %.1f%n",
                resultado.getPublicacionesDestacadas().stream()
                    .mapToDouble(p -> p.relevancia).sum());
            System.out.printf("     Tiempo de cálculo      : %d μs%n", (fin - inicio) / 1_000);
            System.out.println();
        }

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 4: Comparación directa — misma publicación, distinto factor
        // ═══════════════════════════════════════════════════════════════════════
        sep();
        header("PASO 4 — Efecto del factor de distancia social");
        sep();
        System.out.println();
        System.out.println("  La infografía de DIANA tiene MAYOR engagement bruto que el texto de BOB,");
        System.out.println("  pero DIANA está en nivel 2 (factor 0.5) y BOB en nivel 1 (factor 1.0).");
        System.out.println();
        System.out.printf("  %-32s  %-8s  %8s  %7s  %8s%n",
            "Publicación", "Creador", "Eng.Bruto", "Factor", "Rel.Aj.");
        System.out.println("  " + "─".repeat(70));
        System.out.printf("  %-32s  %-8s  %8d  %7.1f  %8.1f  ← nivel 1%n",
            truncar(bobTexto.getContenido(), 32),
            bobTexto.getIdCreador(),
            bobTexto.getLikes() + bobTexto.getComentarios(),
            1.0f, bobTexto.relevancia);
        System.out.printf("  %-32s  %-8s  %8d  %7.1f  %8.1f  ← nivel 2%n",
            truncar(dianaImagen.getContenido(), 32),
            dianaImagen.getIdCreador(),
            dianaImagen.getLikes() + dianaImagen.getComentarios(),
            0.5f, dianaImagen.relevancia);
        System.out.println();
        System.out.println("  → El Knapsack prefiere el post de BOB aunque DIANA tenga más likes brutos,");
        System.out.println("    porque la distancia social penaliza el contenido de amigos lejanos.");
        System.out.println("    Esto simula cómo los feeds reales priorizan contenido de amigos cercanos.");
        System.out.println();
        sep();
        System.out.println("  ✅ El BFS determina qué publicaciones son candidatas y su peso social.");
        System.out.println("  ✅ El Knapsack maximiza la relevancia ajustada dentro del espacio disponible.");
        System.out.println("  ✅ Resultado ordenado por relevancia ajustada descendente.");
        sep();
        System.out.println();
    }

    // ─── helpers ───────────────────────────────────────────────────────────────

    private static void sep() {
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }

    private static void header(String text) {
        System.out.println("   " + text);
    }

    private static String truncar(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    /**
     * Crea una publicación y aplica inmediatamente el factor de distancia social,
     * exactamente como lo hace PublicacionService.getPublicacionesCandidatas():
     *
     *   p.getRelevancia(factorDistancia)  →  relevancia = (engagement / edadDías) * factor
     *
     * Como fechaCreacion = ahora → edadEnDias = 1, así que relevancia = engagement * factor.
     */
    private static Publicacion crearPublicacion(String contenido, TipoPublicacion tipo,
                                                 int likes, int comentarios,
                                                 Date fecha, String creador,
                                                 float factorDistancia) {
        Publicacion p = new Publicacion();
        p.setContenido(contenido);
        p.setIdCreador(creador);
        p.setFechaCreacion(fecha);
        p.setTipo(tipo);

        for (int i = 0; i < likes; i++)      p.agregarLike("user_like_" + i);
        for (int i = 0; i < comentarios; i++) p.agregarComentarios("user_com_" + i, 1);

        // Aplica el factor de distancia social — igual que el servidor
        p.getRelevancia(factorDistancia);

        return p;
    }
}

