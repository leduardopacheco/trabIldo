#!/bin/bash
# Script para iniciar todos os serviços do sistema distribuído
# Execute cada comando em um terminal separado

echo "=== Sistema Distribuído - Comandos para iniciar ==="
echo ""
echo "1. Gateway (porta 8080):"
echo "   cd gateway-service && mvn spring-boot:run"
echo ""
echo "2. Primária (porta 8081):"
echo "   cd server-primaria && mvn spring-boot:run"
echo ""
echo "3. Réplica 1 (porta 8082):"
echo "   cd server-replica1 && mvn spring-boot:run"
echo ""
echo "4. Réplica 2 (porta 8083):"
echo "   cd server-replica2 && mvn spring-boot:run"
echo ""
echo "5. Cliente (porta 8090):"
echo "   cd client-app && mvn spring-boot:run"
echo ""
echo "Cliente web: http://localhost:8090"
