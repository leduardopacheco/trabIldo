# Sistema Cliente-Servidor com Replicação e Eleição de Líder

Sistema distribuído em Java (Spring Boot) com replicação de dados, detecção de falhas e eleição automática de servidor primário.

## Estrutura do Projeto

```
ildov2/
├── client-app          # Porta 8090 - Envia mensagens ao gateway
├── gateway-service      # Porta 8080 - Balanceador e eleição de líder
├── server-primaria      # Porta 8081 - Servidor primário
├── server-replica1     # Porta 8082 - Réplica 1
├── server-replica2     # Porta 8083 - Réplica 2
└── docs/
    ├── arquitetura.md
    └── relatorio-eleicao-lider.md
```

## Como Executar

### 1. Compilar

```bash
mvn clean install
```

### 2. Iniciar os Serviços (em terminais separados)

```bash
# Terminal 1 - Gateway
cd gateway-service && mvn spring-boot:run

# Terminal 2 - Primária
cd server-primaria && mvn spring-boot:run

# Terminal 3 - Réplica 1
cd server-replica1 && mvn spring-boot:run

# Terminal 4 - Réplica 2
cd server-replica2 && mvn spring-boot:run

# Terminal 5 - Cliente
cd client-app && mvn spring-boot:run
```

### 3. Acessar o Cliente

Abra no navegador: **http://localhost:8090**

## Testes

### Teste 1: Sistema normal
- Envie mensagens pelo cliente
- Verifique os arquivos: `database.txt`, `database-replica1.txt`, `database-replica2.txt`

### Teste 2: Derrubar primária
```bash
# Pare o processo server-primaria (Ctrl+C)
```
- O gateway deve eleger `server-replica1` como nova primária (prioridade 1)

### Teste 3: Enviar nova mensagem
- Com a primária derrubada, envie mensagem pelo cliente
- O sistema deve continuar funcionando via réplica promovida

### Teste 4: Subir primária novamente
- Inicie novamente o `server-primaria`
- Ela deve sincronizar dados e operar como réplica

## Endpoints dos Nós

| Endpoint         | Descrição                          |
|------------------|------------------------------------|
| `POST /save`     | Aceita apenas quando nó é PRIMARY  |
| `POST /replicate`| Recebe mensagem replicada          |
| `POST /sync`     | Sincroniza lista completa          |
| `POST /become-primary` | Define nó como PRIMARY   |
| `POST /become-replica` | Define nó como REPLICA    |
| `GET /messages`  | Retorna todas as mensagens         |
| `GET /health`    | Status e role do nó                |

## Requisitos

- Java 17+
- Maven 3.6+
