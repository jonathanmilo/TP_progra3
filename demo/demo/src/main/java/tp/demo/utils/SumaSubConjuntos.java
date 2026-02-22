package tp.demo.utils;

import tp.demo.model.NodoPublicacion;
import java.util.ArrayList;
import java.util.List;

public class SumaSubConjuntos {
    public static List<List<NodoPublicacion>> encontrarSubconjuntos(
            List<NodoPublicacion> nodos,
            int objetivo) {

        List<List<NodoPublicacion>> resultados = new ArrayList<>();
        backtracking(nodos, objetivo, 0, 0, new ArrayList<>(), resultados);
        return resultados;
    }
    private static void backtracking(
            List<NodoPublicacion> nodos,
            int objetivo,
            int indice,
            int sumaActual,
            List<NodoPublicacion> actual,
            List<List<NodoPublicacion>> resultados) {

        // Si encontramos suma exacta → guardamos copia
        if (sumaActual == objetivo) {
            resultados.add(new ArrayList<>(actual));
            return;
        }
        // Corte si superamos objetivo o terminamos lista
        if (sumaActual > objetivo || indice >= nodos.size()) {
            return;
        }
        NodoPublicacion nodoActual = nodos.get(indice);
        int peso = (int) nodoActual.getPeso();
        // 1️⃣ Incluir el nodo
        actual.add(nodoActual);
        backtracking(nodos, objetivo, indice + 1, sumaActual + peso, actual, resultados);

        // 2️⃣ No incluir el nodo
        actual.remove(actual.size() - 1);
        backtracking(nodos, objetivo, indice + 1, sumaActual, actual, resultados);
    }
}