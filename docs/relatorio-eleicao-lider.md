# Relatório: Algoritmo de Eleição de Líder

## 1. Objetivo

O gateway implementa um mecanismo de **eleição por prioridade** para garantir que sempre exista um servidor primário ativo, mesmo quando a primária original falha.

## 2. Estratégia: Eleição por Prioridade Numérica

Cada nó possui uma **prioridade** configurada no gateway:

| Nó             | Prioridade | Significado                    |
|----------------|------------|--------------------------------|
| server-replica1| 1          | Primeira opção para eleição   |
| server-replica2| 2          | Segunda opção                 |
| server-primaria| 3          | Primária original (menor prioridade) |

**Regra:** Em caso de falha da primária atual, o nó **saudável** com **menor prioridade numérica** é eleito como nova primária.

## 3. Fluxo do Algoritmo

### 3.1 Verificação de Saúde (Heartbeat)

- A cada **3 segundos**, o gateway executa `reconcileCluster()`
- Para cada nó, faz `GET /health`
- Timeout de 700ms para detectar falhas rapidamente

### 3.2 Detecção de Falha

- Se a primária atual não responder ao health check → considerada **falha**
- O gateway marca `healthyCurrent = null`

### 3.3 Eleição

```java
electPrimary() = nós.stream()
    .filter(isHealthy)
    .min(por prioridade)
    .orElse(null)
```

- Filtra apenas nós que respondem ao `/health`
- Escolhe o de **menor prioridade** (replica1 antes de replica2, replica2 antes de primaria)
- Se nenhum estiver saudável, retorna `null`

### 3.4 Atribuição de Papéis

Após eleger a nova primária:

1. **Nó eleito** → `POST /become-primary`
2. **Demais nós** → `POST /become-replica`

### 3.5 Sincronização

- O gateway obtém `GET /messages` da primária ativa
- Envia `POST /sync` com a lista completa para cada réplica saudável
- Garante que réplicas (incluindo a primária antiga ao retornar) tenham dados atualizados

## 4. Sincronização da Primária Antiga

Quando a primária original volta a ficar online:

1. O heartbeat detecta que ela está saudável
2. Ela **não** é eleita (prioridade 3 > 1 e 2)
3. Recebe `POST /become-replica`
4. Recebe `POST /sync` com os dados atuais da nova primária
5. Passa a operar como réplica

## 5. Comparação com Conceitos Raft/ZooKeeper

| Aspecto        | Este sistema      | Raft/ZooKeeper        |
|----------------|-------------------|------------------------|
| Líder          | Um primário       | Um líder               |
| Eleição        | Por prioridade    | Por termo/voto        |
| Consenso       | Não há votação    | Maioria de votos      |
| Sincronização  | Push da primária  | Log replicado         |

O algoritmo é **inspirado** na ideia de líder único e failover automático, mas simplificado para o escopo educacional.
