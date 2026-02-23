package tp.demo.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Document(collection = "usuarios")
public class Usuario {
    @Id
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    public String id;

    public String nombre;

    public int tiempoMaximoExposicion;

   private Set<String> publicacionesIds = new HashSet<>();

    private Set<String> amigosIds = new HashSet<>();

    /**
    Cantidad de likes + comentarios en posteos publicados por el usuario
     */
    public int relevanciaEnPosteos = 0;

    public Usuario() {
    }
    
    public Usuario(String nombre) {
        this.nombre = nombre;
    }
    
    // Getters y setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getNombre() {
        return nombre;
    }
    
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getTiempoMaximoExposicion() { return tiempoMaximoExposicion; }

    public void setTiempoMaximoExposicion(int tiempo) { this.tiempoMaximoExposicion = tiempo; }

    public int getRelevanciaEnPosteos() { return relevanciaEnPosteos; }

    public void setRelevanciaEnPosteos(int relevancia) { this.relevanciaEnPosteos = relevancia; }

    /**
     * Incrementa la relevancia acumulada cuando una publicación del usuario gana engagement
     */
    public void incrementarRelevancia(int incremento) {
        this.relevanciaEnPosteos += incremento;
    }

    public void agregarAmigo(String amigoId) {
        this.amigosIds.add(amigoId);
    }

    public Set<String> getAmigosIds() {
        return amigosIds;
    }

    public Set<String> getPublicacionesIds() {
        return publicacionesIds;
    }

    public void setPublicacionesIds(String id){
        this.publicacionesIds.add(id);
    }
}