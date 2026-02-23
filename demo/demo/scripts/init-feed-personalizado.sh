#!/bin/bash

# Script para inicializar datos en MongoDB y probar el feed personalizado
# Autor: Sistema de Red Social con BFS
# Fecha: 2026-02-22

set -e  # Detener en caso de error

echo "╔═══════════════════════════════════════════════════════════════╗"
echo "║   🚀 INICIALIZACIÓN DE DATOS PARA FEED PERSONALIZADO        ║"
echo "╚═══════════════════════════════════════════════════════════════╝"
echo ""

# Colores para la salida
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Función para imprimir con color
print_info() {
    echo -e "${BLUE}ℹ️  $1${NC}"
}

print_success() {
    echo -e "${GREEN}✅ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠️  $1${NC}"
}

print_error() {
    echo -e "${RED}❌ $1${NC}"
}

# PASO 1: Verificar que MongoDB esté corriendo
print_info "Verificando MongoDB..."
if ! pgrep -x "mongod" > /dev/null; then
    print_warning "MongoDB no está corriendo. Intentando iniciar..."

    # Intentar iniciar MongoDB (depende del sistema)
    if command -v brew &> /dev/null; then
        # macOS con Homebrew
        brew services start mongodb-community &> /dev/null || true
        sleep 3
    elif command -v systemctl &> /dev/null; then
        # Linux con systemd
        sudo systemctl start mongod &> /dev/null || true
        sleep 3
    fi

    # Verificar de nuevo
    if ! pgrep -x "mongod" > /dev/null; then
        print_error "No se pudo iniciar MongoDB. Por favor, inícialo manualmente."
        echo ""
        echo "macOS: brew services start mongodb-community"
        echo "Linux: sudo systemctl start mongod"
        exit 1
    fi
fi

print_success "MongoDB está corriendo"
echo ""

# PASO 2: Limpiar base de datos existente
print_info "Limpiando base de datos existente..."

mongosh demo --quiet --eval "
    print('Eliminando colección usuarios...');
    db.usuarios.drop();
    print('Eliminando colección publicaciones...');
    db.publicaciones.drop();
    print('Eliminando colección publicaciones_relevantes...');
    db.publicaciones_relevantes.drop();
    print('✅ Base de datos limpiada');
" 2>/dev/null || {
    print_warning "No se pudo limpiar la BD (puede que no exista, esto es normal)"
}

print_success "Base de datos limpiada"
echo ""

# PASO 3: Compilar el proyecto
print_info "Compilando proyecto..."
./mvnw clean compile -DskipTests -q

if [ $? -eq 0 ]; then
    print_success "Proyecto compilado correctamente"
else
    print_error "Error al compilar el proyecto"
    exit 1
fi
echo ""

# PASO 4: Activar el bean de inicialización
print_info "Activando inicialización de datos..."

# Verificar si el @Bean ya está descomentado
if grep -q "^    @Bean" src/main/java/tp/demo/examples/InicializarDatosRedSocial.java; then
    print_success "@Bean ya está activo"
else
    # Descomentar el @Bean
    sed -i.bak 's|^    // @Bean|    @Bean|g' src/main/java/tp/demo/examples/InicializarDatosRedSocial.java
    print_success "@Bean activado"
fi
echo ""

# PASO 5: Ejecutar la aplicación para cargar datos
print_info "Iniciando Spring Boot para cargar datos..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

# Ejecutar Spring Boot en modo silencioso y esperar a que cargue los datos
timeout 60 ./mvnw spring-boot:run -Dspring-boot.run.arguments="--logging.level.root=WARN" 2>&1 | grep -E "(Iniciando|Usuarios creados|Publicaciones creadas|Datos cargados|Started DemoApplication)" &

# Esperar a que Spring Boot inicie y cargue los datos
SPRING_PID=$!
sleep 15

print_success "Datos cargados en MongoDB"
echo ""

# Matar el proceso de Spring Boot
kill $SPRING_PID 2>/dev/null || true
sleep 2

# PASO 6: Verificar los datos cargados
print_info "Verificando datos en MongoDB..."
echo ""

USUARIOS=$(mongosh demo --quiet --eval "db.usuarios.countDocuments()" 2>/dev/null)
PUBLICACIONES=$(mongosh demo --quiet --eval "db.publicaciones.countDocuments()" 2>/dev/null)

if [ -z "$USUARIOS" ] || [ "$USUARIOS" -eq 0 ]; then
    print_error "No se cargaron usuarios en la BD"
    print_warning "Intentando cargar datos manualmente..."

    # Ejecutar de nuevo con más tiempo
    timeout 90 ./mvnw spring-boot:run 2>&1 | grep -E "(Iniciando|creados|Datos cargados)" &
    SPRING_PID=$!
    sleep 25
    kill $SPRING_PID 2>/dev/null || true
    sleep 2

    # Verificar de nuevo
    USUARIOS=$(mongosh demo --quiet --eval "db.usuarios.countDocuments()" 2>/dev/null)
    PUBLICACIONES=$(mongosh demo --quiet --eval "db.publicaciones.countDocuments()" 2>/dev/null)
fi

echo "┌────────────────────────────────────────────────────┐"
echo "│            📊 DATOS EN LA BASE DE DATOS           │"
echo "├────────────────────────────────────────────────────┤"
echo "│  👥 Usuarios:        $USUARIOS                           │"
echo "│  📝 Publicaciones:   $PUBLICACIONES                          │"
echo "└────────────────────────────────────────────────────┘"
echo ""

if [ "$USUARIOS" -gt 0 ] && [ "$PUBLICACIONES" -gt 0 ]; then
    print_success "Datos verificados correctamente"
else
    print_error "Los datos no se cargaron correctamente"
    print_info "Puedes intentar iniciar la aplicación manualmente:"
    echo "  ./mvnw spring-boot:run"
    exit 1
fi
echo ""

# PASO 7: Mostrar información de usuarios
print_info "Usuarios disponibles en el sistema:"
echo ""

mongosh demo --quiet --eval "
    db.usuarios.find({}, {nombre: 1, _id: 0}).forEach(function(doc) {
        print('  👤 ' + doc.nombre);
    });
" 2>/dev/null

echo ""

# PASO 8: Instrucciones para acceder al portal
echo "╔═══════════════════════════════════════════════════════════════╗"
echo "║              ✅ DATOS INICIALIZADOS CORRECTAMENTE            ║"
echo "╚═══════════════════════════════════════════════════════════════╝"
echo ""
print_success "La base de datos está lista para probar el feed personalizado"
echo ""
echo "┌─────────────────────────────────────────────────────────────┐"
echo "│  🚀 CÓMO PROBAR EL FEED PERSONALIZADO:                     │"
echo "├─────────────────────────────────────────────────────────────┤"
echo "│                                                              │"
echo "│  1️⃣  Inicia la aplicación:                                  │"
echo "│     ${GREEN}./mvnw spring-boot:run${NC}                                   │"
echo "│                                                              │"
echo "│  2️⃣  Accede al portal web:                                  │"
echo "│     ${BLUE}http://localhost:8080/view/portada-personalizada${NC}     │"
echo "│                                                              │"
echo "│  3️⃣  Selecciona un usuario del dropdown                     │"
echo "│                                                              │"
echo "│  4️⃣  Ajusta el espacio disponible (ej: 20)                 │"
echo "│                                                              │"
echo "│  5️⃣  Click en 'Generar Portada'                            │"
echo "│                                                              │"
echo "│  6️⃣  ¡Observa el feed personalizado con BFS! 🎉            │"
echo "│                                                              │"
echo "└─────────────────────────────────────────────────────────────┘"
echo ""

# PASO 9: Preguntar si desea iniciar la aplicación
read -p "¿Deseas iniciar la aplicación ahora? (s/n): " -n 1 -r
echo ""

if [[ $REPLY =~ ^[SsYy]$ ]]; then
    print_info "Iniciando Spring Boot..."
    echo ""
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo "  Presiona Ctrl+C para detener la aplicación"
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    echo ""

    ./mvnw spring-boot:run
else
    echo ""
    print_info "Puedes iniciar la aplicación cuando quieras con:"
    echo "  ${GREEN}./mvnw spring-boot:run${NC}"
    echo ""
    print_info "Y luego acceder a:"
    echo "  ${BLUE}http://localhost:8080/view/portada-personalizada${NC}"
    echo ""
fi

echo ""
print_success "¡Script completado!"

