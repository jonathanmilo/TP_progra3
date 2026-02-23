#!/bin/bash

# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
# PROBLEMA 2: Asignación de Publicidad (Knapsack DP)
#
# CAMBIO IMPORTANTE: alcancePotencial ya no es un valor estático.
# El servidor lo calcula dinámicamente con BFS sobre la red social del creador:
#   alcancePotencial = directos + 20% de potenciales (profundidad 2)
#
# Este script construye una red social real para que el BFS funcione
# con datos significativos.
# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

BASE_URL="http://localhost:8080"

GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
CYAN='\033[0;36m'
MAGENTA='\033[0;35m'
NC='\033[0m'

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo -e "${CYAN}     💰 PROBLEMA 2: Asignación de Publicidad${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo -e "${MAGENTA}Algoritmo:${NC} Knapsack 0/1 con Programación Dinámica"
echo -e "${MAGENTA}Alcance:${NC}   BFS sobre red social del creador (directos + 20% potenciales)"
echo -e "${MAGENTA}Objetivo:${NC} Maximizar alcance sin exceder tiempo y presupuesto"
echo -e "${MAGENTA}Priorización:${NC} Usuarios trending primero (InsertionSort desc)"
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

# ─── Verificar servidor ────────────────────────────────────────────────────────
echo -e "${BLUE}🔍 Verificando servidor...${NC}"
if ! curl -s "${BASE_URL}/actuator/health" > /dev/null 2>&1; then
  echo -e "${RED}❌ ERROR: El servidor no está corriendo en ${BASE_URL}${NC}"
  exit 1
fi
echo -e "${GREEN}✅ Servidor corriendo${NC}"
echo ""

# ─── Limpiar BD ───────────────────────────────────────────────────────────────
echo -e "${BLUE}🗑️  Limpiando base de datos...${NC}"
curl -s -X DELETE "${BASE_URL}/publicaciones" > /dev/null
curl -s -X DELETE "${BASE_URL}/usuarios" > /dev/null
echo -e "${GREEN}✅ Base de datos limpia${NC}"
echo ""

# ─── PASO 1: Crear usuarios ───────────────────────────────────────────────────
# La red social que construimos:
#
#   influencer ──amigo──> popular, medio, u1, u2, u3, u4, u5, u6
#   popular    ──amigo──> influencer, casual, u7, u8, u9
#   medio      ──amigo──> influencer, u10, u11
#   casual     ──amigo──> popular
#
# BFS desde influencer (prof=2): 8 directos + ~3 potenciales al 20% → alcance ≈ 11
# BFS desde popular   (prof=2): 5 directos + ~2 potenciales al 20% → alcance ≈  7
# BFS desde medio     (prof=2): 3 directos + ~1 potencial  al 20% → alcance ≈  4
# BFS desde casual    (prof=2): 1 directo  + ~1 potencial  al 20% → alcance ≈  2

echo -e "${BLUE}👥 PASO 1: Creando red social (usuarios + amistades)...${NC}"
echo ""

# Usuarios principales (creadores de anuncios)
ID_INFLUENCER=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@influencer_tech","tiempoMaximoExposicion":120}' | jq -r '.id')
echo "  ✅ @influencer_tech  (120s exposición) — id: ${ID_INFLUENCER}"

ID_POPULAR=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@popular_user","tiempoMaximoExposicion":90}' | jq -r '.id')
echo "  ✅ @popular_user     (90s exposición)  — id: ${ID_POPULAR}"

ID_MEDIO=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@usuario_medio","tiempoMaximoExposicion":60}' | jq -r '.id')
echo "  ✅ @usuario_medio    (60s exposición)  — id: ${ID_MEDIO}"

ID_CASUAL=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@casual_user","tiempoMaximoExposicion":30}' | jq -r '.id')
echo "  ✅ @casual_user      (30s exposición)  — id: ${ID_CASUAL}"

# Usuarios secundarios (sólo para poblar la red social y dar alcance BFS real)
echo ""
echo "  Creando usuarios secundarios para la red..."
IDS_SEC=()
for i in {1..11}; do
  ID_SEC=$(curl -s -X POST "${BASE_URL}/usuarios" \
    -H "Content-Type: application/json" \
    -d "{\"nombre\":\"@sec_user_${i}\",\"tiempoMaximoExposicion\":30}" | jq -r '.id')
  IDS_SEC+=("$ID_SEC")
done
echo "  ✅ 11 usuarios secundarios creados"
echo ""

# Establecer amistades (bidireccionales via el endpoint /usuarios/{id}/amigo)
echo "  Estableciendo amistades..."

# influencer ↔ popular, medio + 6 secundarios
for id in "${ID_POPULAR}" "${ID_MEDIO}" \
          "${IDS_SEC[0]}" "${IDS_SEC[1]}" "${IDS_SEC[2]}" \
          "${IDS_SEC[3]}" "${IDS_SEC[4]}" "${IDS_SEC[5]}"; do
  curl -s -X POST "${BASE_URL}/usuarios/${ID_INFLUENCER}/amigo/${id}" > /dev/null 2>&1
done

# popular ↔ casual + 3 secundarios
for id in "${ID_CASUAL}" "${IDS_SEC[6]}" "${IDS_SEC[7]}" "${IDS_SEC[8]}"; do
  curl -s -X POST "${BASE_URL}/usuarios/${ID_POPULAR}/amigo/${id}" > /dev/null 2>&1
done

# medio ↔ 2 secundarios adicionales
for id in "${IDS_SEC[9]}" "${IDS_SEC[10]}"; do
  curl -s -X POST "${BASE_URL}/usuarios/${ID_MEDIO}/amigo/${id}" > /dev/null 2>&1
done

echo "  ✅ Amistades establecidas"
echo ""
echo -e "${GREEN}✅ Red social creada con 15 usuarios${NC}"
echo ""
echo -e "${YELLOW}  Red social esperada:${NC}"
echo "  @influencer_tech → 8 amigos directos → BFS ≈ 8 + ~3 potenciales(20%) = ~11"
echo "  @popular_user    → 5 amigos directos → BFS ≈ 5 + ~2 potenciales(20%) = ~7"
echo "  @usuario_medio   → 3 amigos directos → BFS ≈ 3 + ~1 potencial(20%)  = ~4"
echo "  @casual_user     → 1 amigo directo   → BFS ≈ 1 + ~1 potencial(20%)  = ~2"
echo ""

# ─── PASO 2: Crear publicaciones SIN alcancePotencial fijo ─────────────────────
# El servidor calculará alcancePotencial via BFS en generarCampaña()
echo -e "${BLUE}📢 PASO 2: Creando publicaciones (alcancePotencial calculado por BFS)...${NC}"
echo ""

declare -a POSTS

echo -e "${YELLOW}  Publicaciones de @influencer_tech (trending — BFS alto):${NC}"
POSTS[0]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Tutorial IA 2026 🤖\",\"idCreador\":\"${ID_INFLUENCER}\",\"costo\":200,\"duracion\":30,\"tipo\":\"VIDEO\"}" \
  | jq -r '.id')
echo "  ✅ Tutorial IA 2026 (VIDEO, $200, 30s)"

POSTS[1]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Setup profesional 🖥️\",\"idCreador\":\"${ID_INFLUENCER}\",\"costo\":150,\"duracion\":25,\"tipo\":\"IMAGEN\"}" \
  | jq -r '.id')
echo "  ✅ Setup profesional (IMAGEN, \$150, 25s)"

POSTS[2]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Tips entrevistas técnicas 💡\",\"idCreador\":\"${ID_INFLUENCER}\",\"costo\":180,\"duracion\":20,\"tipo\":\"TEXTO\"}" \
  | jq -r '.id')
echo "  ✅ Tips entrevistas (TEXTO, \$180, 20s)"

echo ""
echo -e "${YELLOW}  Publicaciones de @popular_user (BFS medio):${NC}"
POSTS[3]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Proyectos en GitHub 🐙\",\"idCreador\":\"${ID_POPULAR}\",\"costo\":100,\"duracion\":15,\"tipo\":\"TEXTO\"}" \
  | jq -r '.id')
echo "  ✅ Proyectos en GitHub (TEXTO, \$100, 15s)"

POSTS[4]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Reseña de React 19 ⚛️\",\"idCreador\":\"${ID_POPULAR}\",\"costo\":120,\"duracion\":18,\"tipo\":\"TEXTO\"}" \
  | jq -r '.id')
echo "  ✅ Reseña de React 19 (TEXTO, \$120, 18s)"

echo ""
echo -e "${YELLOW}  Publicación de @usuario_medio (BFS bajo):${NC}"
POSTS[5]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Aprendiendo Python 🐍\",\"idCreador\":\"${ID_MEDIO}\",\"costo\":80,\"duracion\":12,\"tipo\":\"TEXTO\"}" \
  | jq -r '.id')
echo "  ✅ Aprendiendo Python (TEXTO, \$80, 12s)"

echo ""
echo -e "${YELLOW}  Publicación de @casual_user (BFS mínimo):${NC}"
POSTS[6]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"Mi primera app móvil 📱\",\"idCreador\":\"${ID_CASUAL}\",\"costo\":60,\"duracion\":10,\"tipo\":\"VIDEO\"}" \
  | jq -r '.id')
echo "  ✅ Mi primera app móvil (VIDEO, \$60, 10s)"

echo ""
echo -e "${GREEN}✅ 7 publicaciones creadas (sin alcancePotencial fijo → BFS lo calculará)${NC}"
echo ""

# ─── PASO 3: Agregar engagement (para calcular relevancia de usuarios) ──────────
echo -e "${BLUE}❤️  PASO 3: Agregando engagement para calcular relevancia de usuarios...${NC}"
echo ""

ALL_USERS=("${ID_INFLUENCER}" "${ID_POPULAR}" "${ID_MEDIO}" "${ID_CASUAL}")

echo -e "${YELLOW}  Tutorial IA (influencer): ~70 reacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..15}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[0]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[0]}/comentario?idUsuario=${uid}&cantidad=3" > /dev/null 2>&1
done

echo -e "${YELLOW}  Setup profesional (influencer): ~55 reacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..10}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[1]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[1]}/comentario?idUsuario=${uid}&cantidad=4" > /dev/null 2>&1
done

echo -e "${YELLOW}  Tips entrevistas (influencer): ~50 reacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..9}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[2]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[2]}/comentario?idUsuario=${uid}&cantidad=4" > /dev/null 2>&1
done

echo -e "${YELLOW}  Proyectos GitHub (popular): ~30 reacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..6}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[3]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[3]}/comentario?idUsuario=${uid}&cantidad=2" > /dev/null 2>&1
done

echo -e "${YELLOW}  Reseña React (popular): ~28 reacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..5}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[4]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[4]}/comentario?idUsuario=${uid}&cantidad=2" > /dev/null 2>&1
done

echo -e "${YELLOW}  Python (medio): ~8 reacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[5]}/like?idUsuario=${uid}" > /dev/null 2>&1
done
curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[5]}/comentario?idUsuario=${ID_POPULAR}&cantidad=4" > /dev/null 2>&1

echo ""
echo -e "${GREEN}✅ Engagement agregado (relevancia de usuarios actualizada automáticamente)${NC}"
echo ""

# ─── PASO 4: Calcular relevancia global ───────────────────────────────────────
echo -e "${BLUE}🔄 PASO 4: Calculando relevancia global...${NC}"
curl -s -X POST "${BASE_URL}/publicaciones/relevantes/calcular" > /dev/null
echo -e "${GREEN}✅ Relevancia calculada${NC}"
echo ""

# ─── PASO 5: Ejecutar optimización de publicidad ──────────────────────────────
echo -e "${BLUE}🎯 PASO 5: Ejecutando optimización de publicidad...${NC}"
echo ""
echo -e "${YELLOW}  El servidor ahora:${NC}"
echo "  1. Corre BFS desde cada publicacion.idCreador (profundidad 2)"
echo "  2. alcancePotencial = directos.size() + potenciales.size()"
echo "  3. Ordena usuarios por relevancia (InsertionSort desc)"
echo "  4. Aplica Knapsack 0/1 por usuario (peso=duracion, beneficio=relevancia)"
echo ""

PRESUPUESTO=800
echo -e "${YELLOW}  Presupuesto total: \$${PRESUPUESTO}${NC}"
echo ""

RESULTADO=$(curl -s "${BASE_URL}/publicaciones/optimizar-publicidad?presupuestoEmpresa=${PRESUPUESTO}")

if [ -z "$RESULTADO" ] || [ "$RESULTADO" = "null" ]; then
  echo -e "${RED}❌ Sin respuesta del servidor${NC}"
  exit 1
fi

echo -e "${CYAN}📊 Resultados por usuario:${NC}"
echo ""
echo "$RESULTADO" | jq -r '.[] | "  👤 \(.usuarioNombre)\n     • Anuncios asignados: \(.anunciosAsignados | length)\n     • Alcance BFS total:   \(.alcanceTotal) nodos\n     • Costo económico:     $\(.costoEconomicoTotal)\n     • Tiempo de exposición:\(.tiempoTotalUsado)s\n"'

ALCANCE_TOTAL=$(echo "$RESULTADO" | jq '[.[] | .alcanceTotal] | add // 0')
COSTO_TOTAL=$(echo  "$RESULTADO" | jq '[.[] | .costoEconomicoTotal] | add // 0')
USUARIOS_ALCANZADOS=$(echo "$RESULTADO" | jq '[.[] | select(.costoEconomicoTotal > 0)] | length')

echo ""
echo -e "${GREEN}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo -e "${GREEN}✅ PROBLEMA 2 COMPLETADO${NC}"
echo -e "${GREEN}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo ""
echo -e "${CYAN}📈 Resumen:${NC}"
echo "  • Usuarios con anuncios:  ${USUARIOS_ALCANZADOS}"
echo "  • Alcance BFS total:      ${ALCANCE_TOTAL} nodos de red social"
echo "  • Costo total:            \$${COSTO_TOTAL} / \$${PRESUPUESTO}"
if [ "$PRESUPUESTO" -gt 0 ]; then
  echo "  • Eficiencia:             $(echo "scale=1; $COSTO_TOTAL * 100 / $PRESUPUESTO" | bc)%"
fi
echo ""
echo -e "${CYAN}🌐 Ver en navegador:${NC}"
echo "   ${BASE_URL}/view/optimizar-publicidad?presupuesto=${PRESUPUESTO}"
echo ""
echo -e "${YELLOW}💡 Observación:${NC} El alcance BFS refleja conexiones reales en la red social."
echo "   Creadores con más amigos → mayor alcancePotencial → Knapsack los prioriza."
echo ""

