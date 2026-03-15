# Diagrama de Arquitetura

## Visão Geral

```text
           +----------------+
           | Gateway /      |
           | Eleição líder  |
           +--------+-------+
                    |
                    v
             server-primaria
              /            \
             v              v
     server-replica1   server-replica2
```

## Fluxo de Dados

1. **Cliente** envia mensagem via `POST /api/send`
2. **Gateway** recebe em `POST /send` e encaminha para a primária ativa
3. **Primária** persiste em `database.txt` e replica para ambas as réplicas
4. **Réplicas** recebem em `POST /replicate` e persistem em seus arquivos

## Portas

| Componente      | Porta |
|----------------|-------|
| client-app     | 8090  |
| gateway-service| 8080  |
| server-primaria| 8081  |
| server-replica1| 8082  |
| server-replica2| 8083  |

## Persistência

| Nó             | Arquivo              |
|----------------|----------------------|
| server-primaria| database.txt         |
| server-replica1| database-replica1.txt|
| server-replica2| database-replica2.txt|
