#!/bin/bash

# ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
# PROBLEMA 3: Optimización de Portada (Knapsack DP)
#
# Prueba AMBOS endpoints:
#   GET /publicaciones/optimizar-portada?espacioDisponible=N
#       → portada global con TODAS las publicaciones
#   GET /publicaciones/optimizar-portada/{id}?espacioDisponible=N
#       → portada personalizada con publicaciones de amigos (BFS)
#         - amigos directos: relevancia × 1.0
#         - amigos de amigos: relevancia × 0.5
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
echo -e "${CYAN}     🏠 PROBLEMA 3: Optimización de Portada${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo -e "${MAGENTA}Algoritmo:${NC} Knapsack 0/1 con Programación Dinámica"
echo -e "${MAGENTA}Objetivo:${NC}  Maximizar relevancia sin exceder espacio disponible"
echo -e "${MAGENTA}Portada global:${NC}       todas las publicaciones, beneficio = relevancia"
echo -e "${MAGENTA}Portada personalizada:${NC} solo amigos BFS, con factor de distancia social"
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

# ─── PASO 1: Crear usuarios con red social ────────────────────────────────────
# Red social para el test de portada personalizada:
#
#   alice  ──amigo──> bob, charlie
#   bob    ──amigo──> alice, diana, eve
#   charlie──amigo──> alice, frank
#   diana  ──amigo──> bob
#   eve    ──amigo──> bob, frank
#   frank  ──amigo──> charlie, eve
#
# Portada personalizada de ALICE:
#   Directos (nivel 1): bob, charlie           → relevancia × 1.0
#   Potenciales (nivel 2, 20% sampling): diana, eve, frank → relevancia × 0.5

echo -e "${BLUE}👥 PASO 1: Creando usuarios y red social...${NC}"
echo ""

ID_ALICE=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@alice","tiempoMaximoExposicion":120}' | jq -r '.id')
echo "  ✅ @alice   — id: ${ID_ALICE}"

ID_BOB=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@bob","tiempoMaximoExposicion":90}' | jq -r '.id')
echo "  ✅ @bob     — id: ${ID_BOB}"

ID_CHARLIE=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@charlie","tiempoMaximoExposicion":60}' | jq -r '.id')
echo "  ✅ @charlie — id: ${ID_CHARLIE}"

ID_DIANA=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@diana","tiempoMaximoExposicion":60}' | jq -r '.id')
echo "  ✅ @diana   — id: ${ID_DIANA}"

ID_EVE=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@eve","tiempoMaximoExposicion":60}' | jq -r '.id')
echo "  ✅ @eve     — id: ${ID_EVE}"

ID_FRANK=$(curl -s -X POST "${BASE_URL}/usuarios" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"@frank","tiempoMaximoExposicion":60}' | jq -r '.id')
echo "  ✅ @frank   — id: ${ID_FRANK}"

echo ""
echo "  Estableciendo amistades bidireccionales..."
# alice ↔ bob, charlie
curl -s -X POST "${BASE_URL}/usuarios/${ID_ALICE}/amigo/${ID_BOB}"     > /dev/null 2>&1
curl -s -X POST "${BASE_URL}/usuarios/${ID_ALICE}/amigo/${ID_CHARLIE}" > /dev/null 2>&1
# bob ↔ diana, eve
curl -s -X POST "${BASE_URL}/usuarios/${ID_BOB}/amigo/${ID_DIANA}"     > /dev/null 2>&1
curl -s -X POST "${BASE_URL}/usuarios/${ID_BOB}/amigo/${ID_EVE}"       > /dev/null 2>&1
# charlie ↔ frank
curl -s -X POST "${BASE_URL}/usuarios/${ID_CHARLIE}/amigo/${ID_FRANK}" > /dev/null 2>&1
# eve ↔ frank
curl -s -X POST "${BASE_URL}/usuarios/${ID_EVE}/amigo/${ID_FRANK}"     > /dev/null 2>&1

echo "  ✅ Amistades establecidas"
echo ""
echo -e "${GREEN}✅ 6 usuarios con red social creada${NC}"
echo ""
echo -e "${YELLOW}  Red de alice:${NC}"
echo "    Directos   (nivel 1): @bob, @charlie"
echo "    Potenciales(nivel 2): @diana, @eve, @frank (con 20% sampling)"
echo ""

# ─── PASO 2: Crear publicaciones ───────────────────────────────────────────────
echo -e "${BLUE}📢 PASO 2: Creando publicaciones con diferentes tamaños y engagement...${NC}"
echo ""
echo -e "${YELLOW}  Tipos y tamaños automáticos:${NC}"
echo "    VIDEO=4 | IMAGEN=2 | ENCUESTA=2 | TEXTO=1"
echo ""

declare -a POSTS

# Publicaciones de BOB (amigo directo de alice → factor 1.0)
POSTS[0]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"🔥 Tutorial IA Completo 2026\",\"idCreador\":\"${ID_BOB}\",\"tipo\":\"VIDEO\",\"costo\":200,\"duracion\":30}" \
  | jq -r '.id')
echo "  📽️  [BOB]     Tutorial IA Completo 2026     (VIDEO,    tamaño 4)"

POSTS[1]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"📸 Setup de Programación\",\"idCreador\":\"${ID_BOB}\",\"tipo\":\"IMAGEN\",\"costo\":120,\"duracion\":20}" \
  | jq -r '.id')
echo "  🖼️  [BOB]     Setup de Programación          (IMAGEN,   tamaño 2)"

POSTS[2]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"💡 Tips para entrevistas técnicas\",\"idCreador\":\"${ID_BOB}\",\"tipo\":\"TEXTO\",\"costo\":80,\"duracion\":10}" \
  | jq -r '.id')
echo "  📝 [BOB]     Tips para entrevistas técnicas (TEXTO,    tamaño 1)"

# Publicaciones de CHARLIE (amigo directo de alice → factor 1.0)
POSTS[3]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"📊 ¿Qué lenguaje prefieres?\",\"idCreador\":\"${ID_CHARLIE}\",\"tipo\":\"ENCUESTA\",\"costo\":90,\"duracion\":12}" \
  | jq -r '.id')
echo "  📊 [CHARLIE] ¿Qué lenguaje prefieres?        (ENCUESTA, tamaño 2)"

POSTS[4]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"📹 Demo de Proyecto Fullstack\",\"idCreador\":\"${ID_CHARLIE}\",\"tipo\":\"VIDEO\",\"costo\":150,\"duracion\":25}" \
  | jq -r '.id')
echo "  📽️  [CHARLIE] Demo de Proyecto Fullstack      (VIDEO,    tamaño 4)"

# Publicaciones de DIANA (potencial nivel 2 de alice → factor 0.5)
POSTS[5]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"🖼️ Infografía Tech Stack 2026\",\"idCreador\":\"${ID_DIANA}\",\"tipo\":\"IMAGEN\",\"costo\":100,\"duracion\":15}" \
  | jq -r '.id')
echo "  🖼️  [DIANA]   Infografía Tech Stack 2026     (IMAGEN,   tamaño 2)"

# Publicaciones de EVE (potencial nivel 2 de alice → factor 0.5)
POSTS[6]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"📝 Guía Rápida de Python\",\"idCreador\":\"${ID_EVE}\",\"tipo\":\"TEXTO\",\"costo\":70,\"duracion\":8}" \
  | jq -r '.id')
echo "  📝 [EVE]     Guía Rápida de Python          (TEXTO,    tamaño 1)"

# Publicaciones de FRANK (potencial nivel 2 de alice → factor 0.5)
POSTS[7]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"📄 Introducción a Git\",\"idCreador\":\"${ID_FRANK}\",\"tipo\":\"TEXTO\",\"costo\":60,\"duracion\":7}" \
  | jq -r '.id')
echo "  📝 [FRANK]   Introducción a Git             (TEXTO,    tamaño 1)"

# Publicación de ALICE (no aparece en su propia portada personalizada)
POSTS[8]=$(curl -s -X POST "${BASE_URL}/publicaciones/crear" \
  -H "Content-Type: application/json" \
  -d "{\"contenido\":\"🌟 Post de Alice — no aparece en su portada\",\"idCreador\":\"${ID_ALICE}\",\"tipo\":\"TEXTO\",\"costo\":50,\"duracion\":5}" \
  | jq -r '.id')
echo "  📝 [ALICE]   Post propio (no aparece en portada personalizada)"

echo ""
echo -e "${GREEN}✅ 9 publicaciones creadas${NC}"
echo ""

# ─── PASO 3: Agregar engagement ────────────────────────────────────────────────
echo -e "${BLUE}❤️  PASO 3: Agregando likes y comentarios...${NC}"
echo ""

ALL_USERS=("${ID_ALICE}" "${ID_BOB}" "${ID_CHARLIE}" "${ID_DIANA}" "${ID_EVE}" "${ID_FRANK}")

# Tutorial IA (BOB): alto engagement → alta relevancia
echo -e "${YELLOW}  Tutorial IA (VIDEO, BOB): ~150 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..22}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[0]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[0]}/comentario?idUsuario=${uid}&cantidad=3" > /dev/null 2>&1
done

# Setup Programación (BOB): engagement alto
echo -e "${YELLOW}  Setup Programación (IMAGEN, BOB): ~120 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..17}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[1]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[1]}/comentario?idUsuario=${uid}&cantidad=3" > /dev/null 2>&1
done

# Tips entrevistas (BOB): engagement medio-alto
echo -e "${YELLOW}  Tips entrevistas (TEXTO, BOB): ~100 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..14}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[2]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[2]}/comentario?idUsuario=${uid}&cantidad=3" > /dev/null 2>&1
done

# Encuesta (CHARLIE): engagement medio
echo -e "${YELLOW}  Encuesta (ENCUESTA, CHARLIE): ~65 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..8}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[3]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[3]}/comentario?idUsuario=${uid}&cantidad=3" > /dev/null 2>&1
done

# Demo Proyecto (CHARLIE): engagement medio-alto
echo -e "${YELLOW}  Demo Proyecto (VIDEO, CHARLIE): ~90 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..12}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[4]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[4]}/comentario?idUsuario=${uid}&cantidad=3" > /dev/null 2>&1
done

# Infografía (DIANA): engagement bajo-medio
echo -e "${YELLOW}  Infografía Tech (IMAGEN, DIANA): ~50 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..7}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[5]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[5]}/comentario?idUsuario=${uid}&cantidad=1" > /dev/null 2>&1
done

# Guía Python (EVE): engagement bajo
echo -e "${YELLOW}  Guía Python (TEXTO, EVE): ~24 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  for i in {1..3}; do
    curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[6]}/like?idUsuario=${uid}" > /dev/null 2>&1
  done
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[6]}/comentario?idUsuario=${uid}&cantidad=1" > /dev/null 2>&1
done

# Intro Git (FRANK): engagement muy bajo
echo -e "${YELLOW}  Intro Git (TEXTO, FRANK): ~12 interacciones...${NC}"
for uid in "${ALL_USERS[@]}"; do
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[7]}/like?idUsuario=${uid}" > /dev/null 2>&1
  curl -s -X POST "${BASE_URL}/publicaciones/${POSTS[7]}/comentario?idUsuario=${uid}&cantidad=1" > /dev/null 2>&1
done

echo ""
echo -e "${GREEN}✅ Engagement agregado a todas las publicaciones${NC}"
echo ""

# Calcular relevancia
echo -e "${BLUE}🔄 Calculando relevancia global...${NC}"
curl -s -X POST "${BASE_URL}/publicaciones/relevantes/calcular" > /dev/null
echo -e "${GREEN}✅ Relevancia calculada${NC}"
echo ""

# ═══════════════════════════════════════════════════════════════════════════════
# PASO 4: PORTADA GLOBAL — /optimizar-portada?espacioDisponible=N
# ═══════════════════════════════════════════════════════════════════════════════
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo -e "${BLUE}🎯 PASO 4: Portada GLOBAL — todas las publicaciones${NC}"
echo "   Endpoint: GET /publicaciones/optimizar-portada?espacioDisponible=N"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

ESPACIO_GLOBAL=10
echo -e "${YELLOW}  Espacio disponible: ${ESPACIO_GLOBAL} unidades${NC}"
echo -e "${YELLOW}  Candidatas: las 9 publicaciones (tamaño total ≈ 17 unidades → no caben todas)${NC}"
echo ""

RESULTADO_GLOBAL=$(curl -s "${BASE_URL}/publicaciones/optimizar-portada?espacioDisponible=${ESPACIO_GLOBAL}")

echo -e "${CYAN}  Publicaciones seleccionadas:${NC}"
echo "$RESULTADO_GLOBAL" | jq -r '.publicacionesDestacadas[] | "    ✅ \(.contenido) (tipo=\(.tipo), tamaño=\(.tamaño), relevancia=\(.relevancia))"'

BENEFICIO_G=$(echo "$RESULTADO_GLOBAL"  | jq '.beneficioTotal')
ESPACIO_G=$(echo   "$RESULTADO_GLOBAL"  | jq '.espacioUsado')
CANTIDAD_G=$(echo  "$RESULTADO_GLOBAL"  | jq '.publicacionesDestacadas | length')

echo ""
echo "  📈 Publicaciones en portada: ${CANTIDAD_G}"
echo "  📈 Beneficio total:          ${BENEFICIO_G}"
echo "  📈 Espacio usado:            ${ESPACIO_G} / ${ESPACIO_GLOBAL} unidades"
echo ""

# ═══════════════════════════════════════════════════════════════════════════════
# PASO 5: PORTADA PERSONALIZADA — /optimizar-portada/{id}?espacioDisponible=N
# ═══════════════════════════════════════════════════════════════════════════════
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo -e "${BLUE}🎯 PASO 5: Portada PERSONALIZADA de @alice — solo sus amigos (BFS)${NC}"
echo "   Endpoint: GET /publicaciones/optimizar-portada/${ID_ALICE}?espacioDisponible=N"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo -e "${YELLOW}  Red de @alice:${NC}"
echo "    Amigos directos   (nivel 1): @bob, @charlie       → relevancia × 1.0"
echo "    Amigos potenciales(nivel 2): @diana, @eve, @frank → relevancia × 0.5"
echo "    Posts propios de @alice: NO incluidos"
echo ""

ESPACIO_PERSONAL=10
echo -e "${YELLOW}  Espacio disponible: ${ESPACIO_PERSONAL} unidades${NC}"
echo ""

RESULTADO_PERSONAL=$(curl -s "${BASE_URL}/publicaciones/optimizar-portada/${ID_ALICE}?espacioDisponible=${ESPACIO_PERSONAL}")

echo -e "${CYAN}  Publicaciones seleccionadas para @alice:${NC}"
echo "$RESULTADO_PERSONAL" | jq -r '.publicacionesDestacadas[] | "    ✅ \(.contenido) (creador=\(.idCreador), tipo=\(.tipo), tamaño=\(.tamaño), relevancia=\(.relevancia))"'

BENEFICIO_P=$(echo "$RESULTADO_PERSONAL" | jq '.beneficioTotal')
ESPACIO_P=$(echo   "$RESULTADO_PERSONAL" | jq '.espacioUsado')
CANTIDAD_P=$(echo  "$RESULTADO_PERSONAL" | jq '.publicacionesDestacadas | length')

echo ""
echo "  📈 Publicaciones en portada: ${CANTIDAD_P}"
echo "  📈 Beneficio total:          ${BENEFICIO_P}"
echo "  📈 Espacio usado:            ${ESPACIO_P} / ${ESPACIO_PERSONAL} unidades"
echo ""

# ═══════════════════════════════════════════════════════════════════════════════
# PASO 6: PORTADA PERSONALIZADA con espacio mayor (para ver más diferencias)
# ═══════════════════════════════════════════════════════════════════════════════
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo -e "${BLUE}🎯 PASO 6: Portada personalizada de @alice con espacio = 15${NC}"
echo "   (Aquí se nota el efecto del factor × 0.5 en amigos de nivel 2)"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

ESPACIO_AMPLIO=15
RESULTADO_AMPLIO=$(curl -s "${BASE_URL}/publicaciones/optimizar-portada/${ID_ALICE}?espacioDisponible=${ESPACIO_AMPLIO}")

echo -e "${CYAN}  Publicaciones seleccionadas (espacio=${ESPACIO_AMPLIO}):${NC}"
echo "$RESULTADO_AMPLIO" | jq -r '.publicacionesDestacadas[] | "    ✅ \(.contenido) (tipo=\(.tipo), tamaño=\(.tamaño), relevancia=\(.relevancia))"'

BENEFICIO_A=$(echo "$RESULTADO_AMPLIO"  | jq '.beneficioTotal')
ESPACIO_A=$(echo   "$RESULTADO_AMPLIO"  | jq '.espacioUsado')
CANTIDAD_A=$(echo  "$RESULTADO_AMPLIO"  | jq '.publicacionesDestacadas | length')

echo ""
echo "  📈 Publicaciones en portada: ${CANTIDAD_A}"
echo "  📈 Beneficio total:          ${BENEFICIO_A}"
echo "  📈 Espacio usado:            ${ESPACIO_A} / ${ESPACIO_AMPLIO} unidades"
echo ""

# ─── Resumen final ─────────────────────────────────────────────────────────────
echo -e "${GREEN}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo -e "${GREEN}✅ PROBLEMA 3 COMPLETADO${NC}"
echo -e "${GREEN}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${NC}"
echo ""
echo -e "${CYAN}📈 Comparación de portadas para espacio=${ESPACIO_GLOBAL}:${NC}"
echo "  Portada GLOBAL             → ${CANTIDAD_G} posts, beneficio=${BENEFICIO_G}, espacio=${ESPACIO_G}/${ESPACIO_GLOBAL}"
echo "  Portada PERSONALIZADA alice→ ${CANTIDAD_P} posts, beneficio=${BENEFICIO_P}, espacio=${ESPACIO_P}/${ESPACIO_PERSONAL}"
echo ""
echo -e "${YELLOW}💡 Diferencias observables:${NC}"
echo "  • La portada GLOBAL incluye publicaciones de cualquier usuario."
echo "  • La portada PERSONALIZADA solo incluye amigos de @alice (BFS nivel 2)."
echo "  • Publicaciones de amigos directos puntúan con relevancia × 1.0."
echo "  • Publicaciones de amigos de amigos puntúan con relevancia × 0.5."
echo "  • El post de @alice NO aparece en su propia portada personalizada."
echo ""
echo -e "${CYAN}🌐 Ver en navegador:${NC}"
echo "   Global:        ${BASE_URL}/view/optimizar-portada?espacioDisponible=${ESPACIO_GLOBAL}"
echo "   Personalizada: ${BASE_URL}/view/portada-personalizada?id=${ID_ALICE}&espacioDisponible=${ESPACIO_PERSONAL}"
echo ""

