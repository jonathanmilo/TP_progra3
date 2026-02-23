package tp.demo.utils;

import tp.demo.model.Usuario;
import tp.demo.repository.UsuarioRepository;

import java.util.*;

public class BFS {
    public static class ResultadoAlcance {
        public Set<String> directos = new HashSet<>();
        public Set<String> potenciales = new HashSet<>();
    }

    public static ResultadoAlcance  calcularAlcanceDinamico(UsuarioRepository usuarios, String idUsuarioInicial, int profundidadMax) {
        ResultadoAlcance resultado = new ResultadoAlcance();
        Set<String> visitados = new HashSet<>();
        Queue<String> cola = new LinkedList<>();
        Map<String, Integer> niveles = new HashMap<>();

        cola.add(idUsuarioInicial);
        visitados.add(idUsuarioInicial);
        niveles.put(idUsuarioInicial, 0);

        while (!cola.isEmpty()) {
            String actualId = cola.poll();
            int nivelActual = niveles.get(actualId);

            if (nivelActual < profundidadMax) {
                Usuario actual = usuarios.findById(actualId).orElse(null);

                if (actual != null && actual.getAmigosIds() != null) {
                    List<String> todosLosAmigos = new ArrayList<>(actual.getAmigosIds());
                    List<String> sublistaAProcesar;

                    // --- SAMPLING DINÁMICO (20%) ---
                    // No quiero procesar a todos los amigos del nivel 1 para evitar un crecimiento exponencial
                    if (nivelActual == 1) {
                        int tamañoTotal = todosLosAmigos.size();
                        int kDinamico = (int) Math.ceil(tamañoTotal * 0.20);

                        Collections.shuffle(todosLosAmigos); // Aleatoriedad para que la muestra sea justa
                        sublistaAProcesar = todosLosAmigos.subList(0, kDinamico);
                    } else {
                        sublistaAProcesar = todosLosAmigos;
                    }

                    for (String amigoId : sublistaAProcesar) {
                        if (!visitados.contains(amigoId)) {
                            visitados.add(amigoId);
                            int nuevoNivel = nivelActual + 1;
                            niveles.put(amigoId, nuevoNivel);
                            cola.add(amigoId);

                            if (nuevoNivel == 1) {
                                resultado.directos.add(amigoId);
                            } else {
                                resultado.potenciales.add(amigoId);
                            }
                        }
                    }
                }
            }
        }
        return resultado;
    }
}