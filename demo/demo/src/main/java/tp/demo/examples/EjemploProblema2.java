package tp.demo.examples;

import tp.demo.model.Publicacion;
import tp.demo.model.ResultadoAsignacion;
import tp.demo.model.TipoPublicacion;
import tp.demo.model.Usuario;
import tp.demo.utils.KnapsackOptimizador;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * EJEMPLO EJECUTABLE LOCAL - PROBLEMA 2
 * Asignación de Publicidad usando Knapsack 0/1 con Programación Dinámica
 *
 * CÓMO FUNCIONA generarCampaña() EN EL SERVIDOR:
 *   1. InsertionSort desc por relevanciaEnPosteos → usuarios trending primero
 *   2. BFS por cada anuncio → publicacion.alcancePotencial = directos + potenciales
 *   3. Para cada usuario: Knapsack 0/1
 *        Peso      = duracion del anuncio
 *        Beneficio = alcancePotencial (BFS del creador)   ← NO es la relevancia
 *        Capacidad = tiempoMaximoExposicion del usuario
 *   4. Si el costo total del resultado cabe en el presupuesto restante → asignar
 *
 * DISEÑO — CATÁLOGO COMPARTIDO:
 *   El mismo anuncio puede asignarse a múltiples usuarios (modelo billboard).
 *   La restricción de unicidad sería un problema distinto (asignación 1-a-1).
 *
 * No requiere MongoDB ni servidor HTTP.
 * Ejecutar: Click derecho → Run 'EjemploProblema2.main()'
 */
public class EjemploProblema2 {

    public static void main(String[] args) {
        sep(); header("💰 PROBLEMA 2: Asignación de Publicidad"); sep();
        System.out.println("   Algoritmo : Knapsack 0/1 con Programación Dinámica");
        System.out.println("   Peso      : duración del anuncio (segundos)");
        System.out.println("   Beneficio : alcancePotencial = BFS del creador (directos + 20% potenciales)");
        System.out.println("   Capacidad : tiempoMaximoExposicion del usuario");
        System.out.println("   Objetivo  : maximizar nodos de red social alcanzados dentro del tiempo del usuario");
        sep();
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 1: Definir usuarios
        //   Ordenados por relevanciaEnPosteos desc (InsertionSort en el servidor).
        //   El usuario más influyente recibe los anuncios primero.
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 1 — Usuarios");

        List<Usuario> usuarios = new ArrayList<>();

        Usuario influencer = new Usuario();
        influencer.setNombre("@influencer_tech");
        influencer.setTiempoMaximoExposicion(120); // capacidad de la mochila = 120s
        influencer.setRelevanciaEnPosteos(250);
        usuarios.add(influencer);

        Usuario popular = new Usuario();
        popular.setNombre("@popular_user");
        popular.setTiempoMaximoExposicion(90);
        popular.setRelevanciaEnPosteos(120);
        usuarios.add(popular);

        Usuario medio = new Usuario();
        medio.setNombre("@usuario_medio");
        medio.setTiempoMaximoExposicion(60);
        medio.setRelevanciaEnPosteos(50);
        usuarios.add(medio);

        Usuario casual = new Usuario();
        casual.setNombre("@casual_user");
        casual.setTiempoMaximoExposicion(30);
        casual.setRelevanciaEnPosteos(10);
        usuarios.add(casual);

        System.out.println();
        System.out.printf("  %-20s  %9s  %12s%n", "Usuario", "Tiempo(s)", "Relevancia");
        System.out.println("  " + "─".repeat(45));
        for (Usuario u : usuarios) {
            System.out.printf("  %-20s  %9d  %12d%n",
                u.getNombre(), u.getTiempoMaximoExposicion(), u.getRelevanciaEnPosteos());
        }
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 2: Catálogo de anuncios con alcancePotencial calculado por BFS
        //
        //   En el servidor, generarCampaña() ejecuta BFS por cada publicación:
        //     alcancePotencial = resultado.directos.size() + resultado.potenciales.size()
        //
        //   Aquí simulamos esos valores según la conectividad del creador:
        //     @influencer_tech : 8 directos + ceil(8×0.20)=2 potenciales → alcance = 10
        //     @popular_user    : 5 directos + ceil(5×0.20)=1 potencial  → alcance =  6
        //     @usuario_medio   : 3 directos + ceil(3×0.20)=1 potencial  → alcance =  4
        //     @casual_user     : 1 directo  + ceil(1×0.20)=1 potencial  → alcance =  2
        //
        //   IMPORTANTE: alcancePotencial ES el beneficio del Knapsack.
        //   La relevancia del anuncio NO se usa como beneficio en Problema 2.
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 2 — Catálogo de anuncios (alcancePotencial = beneficio del Knapsack)");

        List<Publicacion> anuncios = new ArrayList<>();

        // creador @influencer_tech → BFS = 10
        anuncios.add(crearAnuncio("Oferta Smartphones 📱", 200, 30, 10));
        anuncios.add(crearAnuncio("Viajes a Cancún ✈️",   250, 40, 10));
        anuncios.add(crearAnuncio("Tips entrevistas 💡",  180, 20, 10));
        // creador @popular_user → BFS = 6
        anuncios.add(crearAnuncio("Ropa Primavera 👕",    150, 25,  6));
        anuncios.add(crearAnuncio("Restaurante 🍽️",        80, 15,  6));
        // creador @usuario_medio → BFS = 4
        anuncios.add(crearAnuncio("Concierto 🎸",         180, 35,  4));
        // creador @casual_user → BFS = 2
        anuncios.add(crearAnuncio("App Nueva 📲",         100, 20,  2));

        System.out.println();
        System.out.printf("  %-28s  %6s  %7s  %12s%n",
            "Anuncio", "Costo$", "Dur(s)", "AlcanceBFS ←beneficio");
        System.out.println("  " + "─".repeat(60));
        for (Publicacion a : anuncios) {
            System.out.printf("  %-28s  %6d  %7d  %12d%n",
                truncar(a.getContenido(), 28),
                a.getCosto(),
                a.getDuracion(),
                a.getAlcancePotencial());
        }
        System.out.println();
        System.out.println("  ℹ️  AlcanceBFS = directos + ceil(directos × 0.20) del creador en la red");
        System.out.println("  ℹ️  Este valor es el BENEFICIO del Knapsack — el algoritmo maximiza");
        System.out.println("     la suma de alcanceBFS de los anuncios seleccionados para cada usuario.");
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 3: InsertionSort desc por relevanciaEnPosteos
        //   El usuario más influyente recibe el presupuesto primero.
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 3 — InsertionSort desc por relevanciaEnPosteos");

        System.out.println();
        System.out.println("  Orden ANTES:");
        for (int i = 0; i < usuarios.size(); i++)
            System.out.printf("    [%d] %-20s → relevancia %d%n",
                i, usuarios.get(i).getNombre(), usuarios.get(i).getRelevanciaEnPosteos());

        // Insertion sort manual (mismo algoritmo que InsertionSort.insertionSortUsuariosDesc)
        for (int i = 1; i < usuarios.size(); i++) {
            Usuario llave = usuarios.get(i);
            int j = i - 1;
            while (j >= 0 && usuarios.get(j).getRelevanciaEnPosteos() < llave.getRelevanciaEnPosteos()) {
                usuarios.set(j + 1, usuarios.get(j));
                j--;
            }
            usuarios.set(j + 1, llave);
        }

        System.out.println();
        System.out.println("  Orden DESPUÉS (trending primero):");
        for (int i = 0; i < usuarios.size(); i++)
            System.out.printf("    [%d] %-20s → relevancia %d%n",
                i, usuarios.get(i).getNombre(), usuarios.get(i).getRelevanciaEnPosteos());
        System.out.println();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 4: Knapsack 0/1 por usuario
        //   maximizar  Σ alcancePotencial[i] × x[i]
        //   sujeto a   Σ duracion[i]         × x[i] ≤ tiempoMaximoExposicion
        //              x[i] ∈ {0,1}
        // ═══════════════════════════════════════════════════════════════════════
        header("PASO 4 — Knapsack 0/1 por usuario");

        int presupuestoTotal    = 2000;
        int presupuestoRestante = presupuestoTotal;
        List<ResultadoAsignacion> resultados = new ArrayList<>();

        System.out.println();
        System.out.println("  Presupuesto total de la empresa: $" + presupuestoTotal);
        System.out.println();

        long inicioTotal = System.nanoTime();

        for (Usuario usuario : usuarios) {
            System.out.println("  ┌─────────────────────────────────────────────────────────────");
            System.out.println("  │ 👤 " + usuario.getNombre());
            System.out.println("  │    relevanciaEnPosteos   : " + usuario.getRelevanciaEnPosteos() + "  (prioridad de asignación)");
            System.out.println("  │    tiempoMaximoExposicion: " + usuario.getTiempoMaximoExposicion() + "s  ← capacidad de la mochila");
            System.out.println("  │    Presupuesto disponible: $" + presupuestoRestante);
            System.out.println("  │");
            System.out.println("  │    Knapsack 0/1:");
            System.out.println("  │      Peso      = duracion del anuncio (seg)");
            System.out.println("  │      Beneficio = alcancePotencial (nodos BFS del creador)");
            System.out.println("  │      Capacidad = " + usuario.getTiempoMaximoExposicion() + "s");

            long inicio = System.nanoTime();
            ResultadoAsignacion resultado = KnapsackOptimizador.optimizarParaUsuario(usuario, anuncios);
            long fin = System.nanoTime();

            System.out.println("  │");
            System.out.println("  │    Anuncios seleccionados:");
            if (resultado.getAnunciosAsignados().isEmpty()) {
                System.out.println("  │      (ninguno — tiempo de exposición insuficiente)");
            } else {
                int durAcum = 0;
                int alcAcum = 0;
                for (Publicacion a : resultado.getAnunciosAsignados()) {
                    durAcum += a.getDuracion();
                    alcAcum += a.getAlcancePotencial();
                    System.out.printf("  │      ✔ %-28s  dur=%2ds  alcanceBFS=%d%n",
                        truncar(a.getContenido(), 28), a.getDuracion(), a.getAlcancePotencial());
                }
                System.out.println("  │              " + "─".repeat(42));
                System.out.printf("  │         Totales                              dur=%2ds  alcanceBFS=%d%n",
                    durAcum, alcAcum);
            }

            int costoUsuario = resultado.getCostoEconomicoTotal();
            System.out.println("  │");

            if (costoUsuario > 0 && costoTotalAcum(resultados) + costoUsuario <= presupuestoTotal) {
                resultados.add(resultado);
                presupuestoRestante -= costoUsuario;
                System.out.println("  │    ✅ ASIGNADO");
                System.out.println("  │       Anuncios          : " + resultado.getAnunciosAsignados().size());
                System.out.println("  │       Costo             : $" + costoUsuario);
                System.out.println("  │       Alcance BFS total : " + resultado.getAlcanceTotal() + " nodos");
                System.out.println("  │       Tiempo usado      : " + resultado.getTiempoTotalUsado() + "s / " + usuario.getTiempoMaximoExposicion() + "s");
                System.out.println("  │       Tiempo cálculo    : " + (fin - inicio) / 1_000 + " μs");
                System.out.println("  │       Presup. restante  : $" + presupuestoRestante);
            } else if (costoUsuario == 0) {
                System.out.println("  │    ⚠️  IGNORADO — Knapsack no encontró anuncios que quepan en el tiempo");
            } else {
                System.out.println("  │    ❌ SIN PRESUPUESTO — necesita $" + costoUsuario
                    + " pero solo quedan $" + presupuestoRestante);
            }
            System.out.println("  └─────────────────────────────────────────────────────────────");
            System.out.println();
        }

        long finTotal = System.nanoTime();

        // ═══════════════════════════════════════════════════════════════════════
        // PASO 5: Resumen final
        // ═══════════════════════════════════════════════════════════════════════
        sep();
        header("PASO 5 — Resumen final");
        sep();

        int alcanceTotalFinal = resultados.stream().mapToInt(ResultadoAsignacion::getAlcanceTotal).sum();
        int costoTotalFinal   = presupuestoTotal - presupuestoRestante;

        System.out.println();
        System.out.printf("  %-32s %d de %d%n",
            "Usuarios con anuncios asignados:", resultados.size(), usuarios.size());
        System.out.printf("  %-32s %d nodos de red social%n",
            "Alcance BFS total de la campaña:", alcanceTotalFinal);
        System.out.printf("  %-32s $%d / $%d  (%d%%)%n",
            "Costo total:",
            costoTotalFinal, presupuestoTotal,
            presupuestoTotal > 0 ? costoTotalFinal * 100 / presupuestoTotal : 0);
        System.out.printf("  %-32s %d μs%n",
            "Tiempo total de cálculo:", (finTotal - inicioTotal) / 1_000);
        System.out.println();
        sep();
        System.out.println("  ✅ InsertionSort garantiza que usuarios trending reciben anuncios primero.");
        System.out.println("  ✅ Knapsack 0/1 maximiza alcancePotencial (nodos BFS) por usuario.");
        System.out.println("  ✅ alcancePotencial refleja conexiones reales del creador en la red social.");
        System.out.println("  ℹ️  Catálogo compartido: el mismo anuncio puede asignarse a múltiples usuarios");
        System.out.println("     (modelo billboard — la restricción es el presupuesto total, no la unicidad).");
        sep();
        System.out.println();
    }

    // ─── helpers ───────────────────────────────────────────────────────────────

    private static int costoTotalAcum(List<ResultadoAsignacion> lista) {
        return lista.stream().mapToInt(ResultadoAsignacion::getCostoEconomicoTotal).sum();
    }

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
     * Crea un anuncio con su alcancePotencial ya calculado (simulando el BFS del servidor).
     * No necesita reacciones — el beneficio del Knapsack es alcancePotencial, no relevancia.
     */
    private static Publicacion crearAnuncio(String contenido, int costo, int duracion, int alcanceBFS) {
        Publicacion p = new Publicacion();
        p.setContenido(contenido);
        p.setIdCreador("empresa");
        p.setFechaCreacion(new Date());
        p.setCosto(costo);
        p.setDuracion(duracion);
        p.setAlcancePotencial(alcanceBFS);
        p.setTipo(TipoPublicacion.VIDEO);
        return p;
    }
}
