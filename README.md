# README criado por IA

# Sistema de Internação Veterinária (VetCare)

Sistema em Java (console interativo) com persistência JDBC em PostgreSQL para controle de leitos (baias), cadastro de pacientes veterinários, prontuário clínico e faturamento hospitalar polimórfico.

## Estrutura do Projeto

- `script_banco.sql`: Script oficial PostgreSQL contendo os `CREATE TABLE` (`animal`, `baia`, `internacao`, `procedimento_realizado`) e carga inicial de testes (4 animais, 4 baias, 2 internações e 4 procedimentos).
- `src/App.java`: Ponto de entrada da aplicação.
- `src/vetcare/model/`:
  - Enumerações: `SituacaoCadastro`, `StatusInternacao`, `EspeciePorte`, `TipoBaia`, `TipoProcedimento`.
  - Interface polimórfica: `Faturavel` (`calcularCusto()` e `gerarLinhaFatura()`).
  - Entidades com proteção de estado (sem setters abertos): `Animal`, `Baia`, `ProcedimentoRealizado`, `Internacao`.
- `src/vetcare/dao/`:
  - `ConexaoFactory`: Conexão JDBC configurada por padrão para `jdbc:postgresql://localhost:5432/vetcare` (`postgres` / `12345`), podendo ser sobrescrita via variáveis de ambiente `VETCARE_DB_URL`, `VETCARE_DB_USER` e `VETCARE_DB_PASSWORD`.
  - `AnimalDAO`, `BaiaDAO`, `ProcedimentoRealizadoDAO`, `InternacaoDAO`: Uso estrito de `try-with-resources`, `PreparedStatement` parametrizados (`?`), controle transacional explícito (`setAutoCommit(false)`, `commit()`, `rollback()`) e reconstrução completa de `Internacao` em memória.
- `src/vetcare/ui/ConsoleUI.java`: Menus e submenus interativos no console.
- `lib/postgresql-42.7.5.jar`: Driver JDBC do PostgreSQL.

## Como Preparar o Banco e Executar

1. **Executar o script no PostgreSQL** (banco `vetcare`):
   ```bash
   psql postgresql://postgres:12345@localhost:5432/vetcare -f script_banco.sql
   ```

2. **Compilar**:
   ```bash
   javac -cp "lib/postgresql-42.7.5.jar" -d bin src/App.java src/vetcare/model/*.java src/vetcare/dao/*.java src/vetcare/ui/*.java
   ```

3. **Executar**:
   ```bash
   java -cp "bin:lib/postgresql-42.7.5.jar" App
   ```
