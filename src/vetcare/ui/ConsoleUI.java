package vetcare.ui;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

import vetcare.dao.AnimalDAO;
import vetcare.dao.BaiaDAO;
import vetcare.dao.InternacaoDAO;
import vetcare.dao.ProcedimentoRealizadoDAO;
import vetcare.model.Animal;
import vetcare.model.Baia;
import vetcare.model.EspeciePorte;
import vetcare.model.Faturavel;
import vetcare.model.Internacao;
import vetcare.model.ProcedimentoRealizado;
import vetcare.model.SituacaoCadastro;
import vetcare.model.StatusInternacao;
import vetcare.model.TipoBaia;
import vetcare.model.TipoProcedimento;

public class ConsoleUI {
    private static final Locale LOCALE_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FMT_DATA_ENTRADA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FMT_DATA_EXIBICAO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_HORA_EXIBICAO = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Scanner scanner;
    private final AnimalDAO animalDAO;
    private final BaiaDAO baiaDAO;
    private final InternacaoDAO internacaoDAO;
    private final ProcedimentoRealizadoDAO procedimentoDAO;

    public ConsoleUI() {
        this.scanner = new Scanner(System.in);
        this.animalDAO = new AnimalDAO();
        this.baiaDAO = new BaiaDAO();
        this.internacaoDAO = new InternacaoDAO();
        this.procedimentoDAO = new ProcedimentoRealizadoDAO();
    }

    public void iniciar() {
        boolean executando = true;
        while (executando) {
            System.out.println("\n=======================================================");
            System.out.println("SISTEMA VETCARE");
            System.out.println("1 - Animais");
            System.out.println("2 - Baias (Leitos)");
            System.out.println("3 - Internações");
            System.out.println("4 - Sair");
            int opcao = lerInteiro("Opção: ");

            switch (opcao) {
                case 1 -> menuAnimais();
                case 2 -> menuBaias();
                case 3 -> menuInternacoes();
                case 4 -> {
                    System.out.println("Encerrando o Sistema VetCare. Até logo!");
                    executando = false;
                }
                default -> System.out.println("[!] Opção inválida. Escolha entre 1 e 4.");
            }
        }
    }

    // =========================================================================
    // 3.1) MÓDULO DE ANIMAIS
    // =========================================================================

    private void menuAnimais() {
        boolean voltar = false;
        while (!voltar) {
            System.out.println("\n-------------------------------------------------------");
            System.out.println("[Menu Animais]");
            System.out.println("1 - Cadastrar");
            System.out.println("2 - Pesquisar");
            System.out.println("3 - Alterar");
            System.out.println("4 - Inativar");
            System.out.println("5 - Voltar");
            int opcao = lerInteiro("Opção: ");

            try {
                switch (opcao) {
                    case 1 -> cadastrarAnimal();
                    case 2 -> menuPesquisarAnimalLoop();
                    case 3 -> alterarAnimal();
                    case 4 -> inativarAnimal();
                    case 5 -> voltar = true;
                    default -> System.out.println("[!] Opção inválida. Escolha entre 1 e 5.");
                }
            } catch (SQLException e) {
                System.out.println("[ERRO DE BANCO DE DADOS] " + e.getMessage());
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("[REGRA DE NEGÓCIO] " + e.getMessage());
            }
        }
    }

    private void cadastrarAnimal() throws SQLException {
        System.out.println("\n>>> Cadastrar Novo Animal");
        String nome = lerTextoObrigatorio("Nome do animal: ", 100);
        String nomeTutor = lerTextoObrigatorio("Nome do tutor: ", 120);
        String cpfTutor = lerTextoObrigatorio("CPF do tutor (até 14 caracteres): ", 14);
        String contatoTutor = lerTextoObrigatorio("Contato do tutor: ", 30);
        EspeciePorte especiePorte = escolherEspeciePorte(null);

        Animal novo = new Animal(nome, nomeTutor, cpfTutor, contatoTutor, especiePorte);
        Animal salvo = animalDAO.inserir(novo);

        System.out.printf("[OK] Animal cadastrado com sucesso! Código gerado: %d (Situação: %s)%n",
                salvo.getCodigo(), salvo.getSituacao());
    }

    private void menuPesquisarAnimalLoop() throws SQLException {
        boolean voltar = false;
        while (!voltar) {
            List<Animal> resultados = executarSubmenuPesquisaAnimal(true);
            if (resultados == null) {
                voltar = true;
            }
        }
    }

    /**
     * Executa uma rodada do submenu [Pesquisar Animal].
     * Retorna null caso o usuário escolha 4 - Voltar.
     */
    private List<Animal> executarSubmenuPesquisaAnimal(boolean exibirResultados) throws SQLException {
        System.out.println("\n-------------------------------------------------------");
        System.out.println("[Pesquisar Animal]");
        System.out.println("1 - Pelo código");
        System.out.println("2 - Pelo nome do animal");
        System.out.println("3 - Pelo nome/CPF tutor");
        System.out.println("4 - Voltar");
        int opcao = lerInteiro("Opção: ");

        List<Animal> encontrados;
        switch (opcao) {
            case 1 -> {
                long codigo = lerLongPositivo("Informe o código exato do animal: ");
                Optional<Animal> opt = animalDAO.buscarPorCodigo(codigo);
                encontrados = opt.map(List::of).orElseGet(Collections::emptyList);
            }
            case 2 -> {
                String termo = lerLinha("Informe parte do nome do animal (ou Enter para listar todos): ");
                encontrados = animalDAO.buscarPorNome(termo);
            }
            case 3 -> {
                String termo = lerLinha("Informe parte do nome ou CPF do tutor (ou Enter para listar todos): ");
                encontrados = animalDAO.buscarPorTutorOuCpf(termo);
            }
            case 4 -> {
                return null;
            }
            default -> {
                System.out.println("[!] Opção inválida.");
                return Collections.emptyList();
            }
        }

        if (exibirResultados) {
            exibirTabelaAnimais(encontrados);
        }
        return encontrados;
    }

    private Animal pesquisarEEscolherAnimal(String tituloAcao, boolean exigirAtivo) throws SQLException {
        System.out.println("\n>>> " + tituloAcao + " — Pesquise para selecionar o animal:");
        while (true) {
            List<Animal> resultados = executarSubmenuPesquisaAnimal(true);
            if (resultados == null) {
                return null;
            }
            if (resultados.isEmpty()) {
                System.out.println("[!] Nenhum animal encontrado. Tente outra pesquisa ou escolha 4 para voltar.");
                continue;
            }

            Animal escolhido = selecionarAnimalDaLista(resultados);
            if (escolhido == null) {
                continue;
            }
            if (exigirAtivo && escolhido.getSituacao() != SituacaoCadastro.ATIVO) {
                System.out.println("[REGRA DE NEGÓCIO] Este animal está INATIVO. Selecione um animal ATIVO.");
                continue;
            }
            return escolhido;
        }
    }

    private Animal selecionarAnimalDaLista(List<Animal> lista) {
        if (lista.size() == 1) {
            Animal unico = lista.get(0);
            if (confirmar(String.format("Selecionar o animal #%d - %s (Tutor: %s)? (S/N): ",
                    unico.getCodigo(), unico.getNome(), unico.getNomeTutor()))) {
                return unico;
            }
            return null;
        }

        String entrada = lerLinha("Digite o código de um dos animais listados acima (ou Enter para nova busca): ");
        if (entrada.isBlank()) {
            return null;
        }
        try {
            long cod = Long.parseLong(entrada.trim());
            for (Animal a : lista) {
                if (a.getCodigo() == cod) {
                    return a;
                }
            }
            System.out.println("[!] O código informado não consta nos resultados da pesquisa atual.");
        } catch (NumberFormatException e) {
            System.out.println("[!] Código inválido.");
        }
        return null;
    }

    private void alterarAnimal() throws SQLException {
        Animal animal = pesquisarEEscolherAnimal("Alterar Animal", true);
        if (animal == null) {
            return;
        }

        System.out.printf("%nEditando Animal #%d (pressione Enter para manter o valor atual)%n", animal.getCodigo());
        String novoNome = lerTextoOpcionalComPadrao("Nome do animal", animal.getNome(), 100);
        String novoTutor = lerTextoOpcionalComPadrao("Nome do tutor", animal.getNomeTutor(), 120);
        String novoCpf = lerTextoOpcionalComPadrao("CPF do tutor", animal.getCpfTutor(), 14);
        String novoContato = lerTextoOpcionalComPadrao("Contato do tutor", animal.getContatoTutor(), 30);
        EspeciePorte novaEspecie = escolherEspeciePorte(animal.getEspeciePorte());

        animal.atualizarDadosCadastrais(novoNome, novoTutor, novoCpf, novoContato, novaEspecie);
        animalDAO.atualizar(animal);
        System.out.println("[OK] Dados cadastrais do animal atualizados com sucesso!");
    }

    private void inativarAnimal() throws SQLException {
        Animal animal = pesquisarEEscolherAnimal("Inativar Animal", true);
        if (animal == null) {
            return;
        }

        if (internacaoDAO.existeInternacaoAtivaPorAnimal(animal.getCodigo())) {
            System.out.println("[OPERAÇÃO BLOQUEADA] Não é permitido inativar um animal que possui uma internação ATIVA.");
            return;
        }

        if (!confirmar(String.format("Confirma a inativação lógica do animal #%d - %s? (S/N): ",
                animal.getCodigo(), animal.getNome()))) {
            System.out.println("Operação cancelada.");
            return;
        }

        animal.inativar();
        animalDAO.inativar(animal);
        System.out.println("[OK] Animal inativado com sucesso (Situação: INATIVO).");
    }

    private void exibirTabelaAnimais(List<Animal> animais) {
        if (animais.isEmpty()) {
            System.out.println("\n[i] Nenhum animal encontrado para o filtro informado.");
            return;
        }
        System.out.println("\n---------------------------------------------------------------------------------------------------------");
        System.out.printf("%-6s | %-18s | %-16s | %-22s | %-14s | %-15s | %-7s%n",
                "CÓD.", "ANIMAL", "ESPÉCIE/PORTE", "TUTOR", "CPF TUTOR", "CONTATO", "SITUAÇÃO");
        System.out.println("---------------------------------------------------------------------------------------------------------");
        for (Animal a : animais) {
            System.out.printf("%-6d | %-18s | %-16s | %-22s | %-14s | %-15s | %-7s%n",
                    a.getCodigo(),
                    truncar(a.getNome(), 18),
                    a.getEspeciePorte().name(),
                    truncar(a.getNomeTutor(), 22),
                    a.getCpfTutor(),
                    truncar(a.getContatoTutor(), 15),
                    a.getSituacao().name());
        }
        System.out.println("---------------------------------------------------------------------------------------------------------");
    }

    // =========================================================================
    // 3.2) MÓDULO DE BAIAS / LEITOS
    // =========================================================================

    private void menuBaias() {
        boolean voltar = false;
        while (!voltar) {
            System.out.println("\n-------------------------------------------------------");
            System.out.println("[Menu Baias]");
            System.out.println("1 - Cadastrar Baia");
            System.out.println("2 - Pesquisar Baias");
            System.out.println("3 - Alterar Baia");
            System.out.println("4 - Inativar Baia");
            System.out.println("5 - Voltar");
            int opcao = lerInteiro("Opção: ");

            try {
                switch (opcao) {
                    case 1 -> cadastrarBaia();
                    case 2 -> menuPesquisarBaiaLoop();
                    case 3 -> alterarBaia();
                    case 4 -> inativarBaia();
                    case 5 -> voltar = true;
                    default -> System.out.println("[!] Opção inválida. Escolha entre 1 e 5.");
                }
            } catch (SQLException e) {
                System.out.println("[ERRO DE BANCO DE DADOS] " + e.getMessage());
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("[REGRA DE NEGÓCIO] " + e.getMessage());
            }
        }
    }

    private void cadastrarBaia() throws SQLException {
        System.out.println("\n>>> Cadastrar Nova Baia");
        String identificacao = lerTextoObrigatorio("Identificação única da baia (ex: UTI-01, COM-04): ", 30)
                .toUpperCase();

        if (baiaDAO.buscarPorIdentificacaoExata(identificacao).isPresent()) {
            System.out.println("[REGRA DE NEGÓCIO] Já existe uma baia cadastrada com a identificação '" + identificacao + "'.");
            return;
        }

        TipoBaia tipo = escolherTipoBaia(null);
        Baia nova = new Baia(identificacao, tipo);
        Baia salva = baiaDAO.inserir(nova);

        System.out.printf(LOCALE_BR,
                "[OK] Baia '%s' (%s - Diária R$ %.2f) cadastrada com código %d!%n",
                salva.getIdentificacao(), salva.getTipo().name(),
                salva.getTipo().getValorDiariaBase(), salva.getCodigo());
    }

    private void menuPesquisarBaiaLoop() throws SQLException {
        boolean voltar = false;
        while (!voltar) {
            List<Baia> resultados = executarSubmenuPesquisaBaia(false, true);
            if (resultados == null) {
                voltar = true;
            }
        }
    }

    /**
     * Executa o submenu de pesquisa de baias (3.2).
     * Quando apenasLivres = true, filtra/exige apenas baias livres e ativas.
     * Retorna null caso o usuário escolha 4 - Voltar.
     */
    private List<Baia> executarSubmenuPesquisaBaia(boolean apenasLivres, boolean exibirResultados) throws SQLException {
        System.out.println("\n-------------------------------------------------------");
        System.out.println(apenasLivres ? "[Pesquisar Baia Livre]" : "[Pesquisar Baias]");
        System.out.println("1 - Pelo código");
        System.out.println("2 - Pela identificação (ou parte dela)");
        System.out.println("3 - Listar apenas Baias Livres (com filtro opcional por TipoBaia)");
        System.out.println("4 - Voltar");
        int opcao = lerInteiro("Opção: ");

        List<Baia> encontradas;
        switch (opcao) {
            case 1 -> {
                long codigo = lerLongPositivo("Informe o código exato da baia: ");
                Optional<Baia> opt = baiaDAO.buscarPorCodigo(codigo);
                encontradas = opt.map(List::of).orElseGet(Collections::emptyList);
            }
            case 2 -> {
                String termo = lerLinha("Informe a identificação ou parte dela (ou Enter para listar todas): ");
                encontradas = baiaDAO.buscarPorIdentificacao(termo);
            }
            case 3 -> {
                TipoBaia filtro = escolherFiltroOpcionalTipoBaia();
                encontradas = baiaDAO.listarLivres(filtro);
            }
            case 4 -> {
                return null;
            }
            default -> {
                System.out.println("[!] Opção inválida.");
                return Collections.emptyList();
            }
        }

        if (apenasLivres) {
            List<Baia> filtradas = new ArrayList<>();
            for (Baia b : encontradas) {
                if (!b.isOcupada() && b.getSituacao() == SituacaoCadastro.ATIVO) {
                    filtradas.add(b);
                }
            }
            encontradas = filtradas;
        }

        if (exibirResultados) {
            exibirTabelaBaias(encontradas);
        }
        return encontradas;
    }

    private Baia pesquisarEEscolherBaia(String tituloAcao, boolean exigirLivre, boolean exigirAtiva) throws SQLException {
        System.out.println("\n>>> " + tituloAcao + " — Pesquise para selecionar a baia:");
        while (true) {
            List<Baia> resultados = executarSubmenuPesquisaBaia(exigirLivre, true);
            if (resultados == null) {
                return null;
            }
            if (resultados.isEmpty()) {
                System.out.println("[!] Nenhuma baia encontrada com esses critérios. Tente novamente ou escolha 4 para voltar.");
                continue;
            }

            Baia escolhida = selecionarBaiaDaLista(resultados);
            if (escolhida == null) {
                continue;
            }
            if (exigirAtiva && escolhida.getSituacao() != SituacaoCadastro.ATIVO) {
                System.out.println("[REGRA DE NEGÓCIO] Esta baia está INATIVA. Selecione uma baia ATIVA.");
                continue;
            }
            if (exigirLivre && escolhida.isOcupada()) {
                System.out.println("[REGRA DE NEGÓCIO] Esta baia está OCUPADA. Selecione uma baia livre.");
                continue;
            }
            return escolhida;
        }
    }

    private Baia selecionarBaiaDaLista(List<Baia> lista) {
        if (lista.size() == 1) {
            Baia unica = lista.get(0);
            if (confirmar(String.format("Selecionar a baia #%d - %s (%s)? (S/N): ",
                    unica.getCodigo(), unica.getIdentificacao(), unica.getTipo().name()))) {
                return unica;
            }
            return null;
        }

        String entrada = lerLinha("Digite o código de uma das baias listadas acima (ou Enter para nova busca): ");
        if (entrada.isBlank()) {
            return null;
        }
        try {
            long cod = Long.parseLong(entrada.trim());
            for (Baia b : lista) {
                if (b.getCodigo() == cod) {
                    return b;
                }
            }
            System.out.println("[!] O código informado não consta nos resultados da pesquisa atual.");
        } catch (NumberFormatException e) {
            System.out.println("[!] Código inválido.");
        }
        return null;
    }

    private void alterarBaia() throws SQLException {
        Baia baia = pesquisarEEscolherBaia("Alterar Baia", false, true);
        if (baia == null) {
            return;
        }

        System.out.printf("%nEditando Baia #%d (pressione Enter para manter o valor atual)%n", baia.getCodigo());
        String novaIdent = lerTextoOpcionalComPadrao("Identificação", baia.getIdentificacao(), 30).toUpperCase();

        Optional<Baia> existente = baiaDAO.buscarPorIdentificacaoExata(novaIdent);
        if (existente.isPresent() && !existente.get().getCodigo().equals(baia.getCodigo())) {
            System.out.println("[REGRA DE NEGÓCIO] Já existe outra baia com a identificação '" + novaIdent + "'.");
            return;
        }

        TipoBaia novoTipo = escolherTipoBaia(baia.getTipo());
        baia.atualizarDadosCadastrais(novaIdent, novoTipo);
        baiaDAO.atualizar(baia);
        System.out.println("[OK] Dados da baia atualizados com sucesso!");
    }

    private void inativarBaia() throws SQLException {
        Baia selecionada = pesquisarEEscolherBaia("Inativar Baia", false, true);
        if (selecionada == null) {
            return;
        }

        Baia baiaAtual = baiaDAO.buscarPorCodigo(selecionada.getCodigo())
                .orElseThrow(() -> new IllegalStateException("Baia não encontrada."));

        if (baiaAtual.isOcupada()) {
            System.out.println("[OPERAÇÃO BLOQUEADA] Não é permitido inativar uma baia que está ocupada (ocupada = true).");
            return;
        }

        if (!confirmar(String.format("Confirma a inativação lógica da baia #%d - %s? (S/N): ",
                baiaAtual.getCodigo(), baiaAtual.getIdentificacao()))) {
            System.out.println("Operação cancelada.");
            return;
        }

        baiaAtual.inativar();
        baiaDAO.inativar(baiaAtual);
        System.out.println("[OK] Baia inativada com sucesso (Situação: INATIVO).");
    }

    private void exibirTabelaBaias(List<Baia> baias) {
        if (baias.isEmpty()) {
            System.out.println("\n[i] Nenhuma baia encontrada para o filtro informado.");
            return;
        }
        System.out.println("\n--------------------------------------------------------------------------");
        System.out.printf("%-6s | %-14s | %-12s | %-13s | %-10s | %-8s%n",
                "CÓD.", "IDENTIFICAÇÃO", "TIPO", "DIÁRIA BASE", "OCUPAÇÃO", "SITUAÇÃO");
        System.out.println("--------------------------------------------------------------------------");
        for (Baia b : baias) {
            System.out.printf(LOCALE_BR, "%-6d | %-14s | %-12s | R$ %10.2f | %-10s | %-8s%n",
                    b.getCodigo(),
                    b.getIdentificacao(),
                    b.getTipo().name(),
                    b.getTipo().getValorDiariaBase(),
                    b.isOcupada() ? "OCUPADA" : "LIVRE",
                    b.getSituacao().name());
        }
        System.out.println("--------------------------------------------------------------------------");
    }

    // =========================================================================
    // 3.3) MÓDULO DE INTERNAÇÕES E PRONTUÁRIO CLÍNICO
    // =========================================================================

    private void menuInternacoes() {
        boolean voltar = false;
        while (!voltar) {
            System.out.println("\n-------------------------------------------------------");
            System.out.println("[Menu Internações]");
            System.out.println("1 - Abrir Internação (Escolher Animal e Baia Livre)");
            System.out.println("2 - Lançar Procedimento em Internação Ativa");
            System.out.println("3 - Encerrar Internação (Alta/Óbito + Fatura)");
            System.out.println("4 - Pesquisar Internações / Prontuários");
            System.out.println("5 - Voltar");
            int opcao = lerInteiro("Opção: ");

            try {
                switch (opcao) {
                    case 1 -> submenuAbrirInternacao();
                    case 2 -> lancarProcedimentoEmInternacaoAtiva();
                    case 3 -> encerrarInternacao();
                    case 4 -> submenuPesquisarInternacoes();
                    case 5 -> voltar = true;
                    default -> System.out.println("[!] Opção inválida. Escolha entre 1 e 5.");
                }
            } catch (SQLException e) {
                System.out.println("[ERRO DE BANCO DE DADOS] " + e.getMessage());
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("[REGRA DE NEGÓCIO] " + e.getMessage());
            }
        }
    }

    private void submenuAbrirInternacao() throws SQLException {
        Animal animalEscolhido = null;
        Baia baiaEscolhida = null;

        boolean voltar = false;
        while (!voltar) {
            System.out.println("\n-------------------------------------------------------");
            System.out.println("[Submenu: Abrir Internação]");
            System.out.printf("  • Animal selecionado : %s%n",
                    (animalEscolhido == null)
                            ? "[Nenhum]"
                            : String.format("#%d - %s (%s | Tutor: %s)",
                                    animalEscolhido.getCodigo(),
                                    animalEscolhido.getNome(),
                                    animalEscolhido.getEspeciePorte().name(),
                                    animalEscolhido.getNomeTutor()));
            System.out.printf(LOCALE_BR, "  • Baia selecionada   : %s%n",
                    (baiaEscolhida == null)
                            ? "[Nenhuma]"
                            : String.format(LOCALE_BR, "#%d - %s (%s - R$ %.2f/dia)",
                                    baiaEscolhida.getCodigo(),
                                    baiaEscolhida.getIdentificacao(),
                                    baiaEscolhida.getTipo().name(),
                                    baiaEscolhida.getTipo().getValorDiariaBase()));
            System.out.println("1 - Pesquisar e Escolher Animal");
            System.out.println("2 - Pesquisar e Escolher Baia Livre");
            System.out.println("3 - Informar Veterinário e Confirmar");
            System.out.println("4 - Voltar");
            int opcao = lerInteiro("Opção: ");

            switch (opcao) {
                case 1 -> {
                    Animal candidato = pesquisarEEscolherAnimal("Escolher Paciente para Internação", true);
                    if (candidato != null) {
                        if (internacaoDAO.existeInternacaoAtivaPorAnimal(candidato.getCodigo())) {
                            System.out.println("[CONFLITO BLOQUEADO] O animal '" + candidato.getNome()
                                    + "' já possui uma internação ATIVA e não pode ser internado novamente.");
                        } else {
                            animalEscolhido = candidato;
                            System.out.println("[OK] Animal selecionado para internação: " + animalEscolhido.getNome());
                        }
                    }
                }
                case 2 -> {
                    Baia candidata = pesquisarEEscolherBaia("Escolher Baia Livre para Internação", true, true);
                    if (candidata != null) {
                        baiaEscolhida = candidata;
                        System.out.println("[OK] Baia livre selecionada: " + baiaEscolhida.getIdentificacao());
                    }
                }
                case 3 -> {
                    if (animalEscolhido == null) {
                        System.out.println("[!] Selecione primeiro um Animal ativo na opção 1.");
                        break;
                    }
                    if (baiaEscolhida == null) {
                        System.out.println("[!] Selecione primeiro uma Baia livre na opção 2.");
                        break;
                    }

                    Animal animalAtual = animalDAO.buscarPorCodigo(animalEscolhido.getCodigo())
                            .orElseThrow(() -> new IllegalStateException("Animal selecionado não encontrado."));
                    Baia baiaAtual = baiaDAO.buscarPorCodigo(baiaEscolhida.getCodigo())
                            .orElseThrow(() -> new IllegalStateException("Baia selecionada não encontrada."));

                    if (internacaoDAO.existeInternacaoAtivaPorAnimal(animalAtual.getCodigo())) {
                        System.out.println("[CONFLITO BLOQUEADO] Este animal já possui uma internação ATIVA.");
                        animalEscolhido = null;
                        break;
                    }
                    if (baiaAtual.isOcupada() || baiaAtual.getSituacao() != SituacaoCadastro.ATIVO) {
                        System.out.println("[CONFLITO BLOQUEADO] A baia escolhida não está mais livre/ativa.");
                        baiaEscolhida = null;
                        break;
                    }

                    String veterinario = lerTextoObrigatorio("Nome do veterinário responsável: ", 120);
                    if (!confirmar("Confirmar abertura da internação e ocupação da baia? (S/N): ")) {
                        System.out.println("Abertura de internação cancelada.");
                        break;
                    }

                    Internacao nova = new Internacao(animalAtual, baiaAtual, veterinario);
                    Internacao registrada = internacaoDAO.abrirInternacao(nova);

                    System.out.printf(
                            "%n[OK] Internação #%d aberta com sucesso!%n"
                            + "     Animal: %s | Baia: %s (OCUPADA) | Entrada: %s às %s | Status: %s%n",
                            registrada.getCodigo(),
                            registrada.getAnimal().getNome(),
                            registrada.getBaia().getIdentificacao(),
                            registrada.getDataEntrada().format(FMT_DATA_EXIBICAO),
                            registrada.getHoraEntrada().format(FMT_HORA_EXIBICAO),
                            registrada.getStatus().name()
                    );
                    voltar = true;
                }
                case 4 -> voltar = true;
                default -> System.out.println("[!] Opção inválida. Escolha entre 1 e 4.");
            }
        }
    }

    private void lancarProcedimentoEmInternacaoAtiva() throws SQLException {
        System.out.println("\n>>> Lançar Procedimento no Prontuário");
        List<Internacao> ativas = internacaoDAO.listarAtivas();
        if (ativas.isEmpty()) {
            System.out.println("[i] Não há nenhuma internação ATIVA no momento.");
            return;
        }

        exibirTabelaInternacoesAtivas(ativas);
        Internacao escolhida = selecionarInternacaoDaLista(ativas,
                "Informe o código da internação ATIVA para lançar procedimento (ou Enter para cancelar): ");
        if (escolhida == null) {
            return;
        }

        TipoProcedimento tipo = escolherTipoProcedimento();
        String descricao = lerTextoObrigatorio("Descrição detalhada do procedimento: ", 200);
        double valorBase = lerDoubleNaoNegativo("Valor base cobrado (R$): ");

        double fatorAnimal = escolhida.getAnimal().getEspeciePorte().getFatorComplexidade();
        ProcedimentoRealizado novoProc = new ProcedimentoRealizado(
                tipo,
                descricao,
                LocalDateTime.now().withNano(0),
                valorBase,
                fatorAnimal
        );

        escolhida.adicionarProcedimento(novoProc);
        ProcedimentoRealizado salvo = procedimentoDAO.inserir(escolhida.getCodigo(), novoProc);

        System.out.printf(LOCALE_BR,
                "%n[OK] Procedimento #%d registrado no prontuário da internação #%d!%n  • %s%n",
                salvo.getCodigo(), escolhida.getCodigo(), salvo.gerarLinhaFatura());
    }

    private void encerrarInternacao() throws SQLException {
        System.out.println("\n>>> Encerrar Internação (Alta Médica ou Óbito) e Faturamento");
        List<Internacao> ativas = internacaoDAO.listarAtivas();
        if (ativas.isEmpty()) {
            System.out.println("[i] Não há internações ATIVAS pendentes de encerramento.");
            return;
        }

        exibirTabelaInternacoesAtivas(ativas);
        Internacao escolhida = selecionarInternacaoDaLista(ativas,
                "Informe o código da internação ATIVA que deseja encerrar (ou Enter para cancelar): ");
        if (escolhida == null) {
            return;
        }

        Internacao internacaoCompleta = internacaoDAO.buscarPorCodigo(escolhida.getCodigo())
                .orElseThrow(() -> new IllegalStateException("Internação não encontrada."));

        StatusInternacao desfecho = escolherDesfechoEncerramento();
        if (!confirmar(String.format(
                "Confirmar encerramento da internação #%d (%s) com desfecho %s e liberar a baia %s? (S/N): ",
                internacaoCompleta.getCodigo(),
                internacaoCompleta.getAnimal().getNome(),
                desfecho.name(),
                internacaoCompleta.getBaia().getIdentificacao()))) {
            System.out.println("Encerramento cancelado.");
            return;
        }

        String demonstrativoFatura = internacaoCompleta.fecharContaHospitalar(desfecho);
        internacaoDAO.encerrarInternacao(internacaoCompleta);

        System.out.println("[OK] Internação encerrada e baia liberada com sucesso!");
        System.out.print(demonstrativoFatura);
    }

    private void submenuPesquisarInternacoes() throws SQLException {
        boolean voltar = false;
        while (!voltar) {
            System.out.println("\n-------------------------------------------------------");
            System.out.println("[Submenu: Pesquisar Internações]");
            System.out.println("1 - Por Animal ou CPF/Nome do Tutor");
            System.out.println("2 - Por Período de Data de Entrada");
            System.out.println("3 - Por Período de Data de Saída");
            System.out.println("4 - Voltar");
            int opcao = lerInteiro("Opção: ");

            List<Internacao> resultados = null;
            switch (opcao) {
                case 1 -> {
                    String termo = lerLinha(
                            "Informe o código da internação, parte do nome do animal ou parte do CPF/nome do tutor: ");
                    resultados = internacaoDAO.pesquisarPorAnimalOuTutor(termo);
                }
                case 2 -> {
                    LocalDate[] periodo = lerPeriodoOpcional("entrada");
                    resultados = internacaoDAO.pesquisarPorDataEntrada(periodo[0], periodo[1]);
                }
                case 3 -> {
                    LocalDate[] periodo = lerPeriodoOpcional("saída");
                    resultados = internacaoDAO.pesquisarPorDataSaida(periodo[0], periodo[1]);
                }
                case 4 -> voltar = true;
                default -> System.out.println("[!] Opção inválida. Escolha entre 1 e 4.");
            }

            if (resultados != null) {
                exibirTabelaResumoInternacoes(resultados);
                if (!resultados.isEmpty()) {
                    oferecerDetalhamentoProntuario(resultados);
                }
            }
        }
    }

    private void exibirTabelaInternacoesAtivas(List<Internacao> ativas) {
        System.out.println("\n------------------------------------------------------------------------------------------------------");
        System.out.printf("%-6s | %-16s | %-20s | %-10s | %-19s | %-18s%n",
                "CÓD.", "ANIMAL", "TUTOR", "BAIA", "ENTRADA", "VETERINÁRIO");
        System.out.println("------------------------------------------------------------------------------------------------------");
        for (Internacao i : ativas) {
            String entradaFmt = i.getDataEntrada().format(FMT_DATA_EXIBICAO)
                    + " " + i.getHoraEntrada().format(FMT_HORA_EXIBICAO);
            System.out.printf("%-6d | %-16s | %-20s | %-10s | %-19s | %-18s%n",
                    i.getCodigo(),
                    truncar(i.getAnimal().getNome(), 16),
                    truncar(i.getAnimal().getNomeTutor(), 20),
                    i.getBaia().getIdentificacao(),
                    entradaFmt,
                    truncar(i.getVeterinarioResponsavel(), 18));
        }
        System.out.println("------------------------------------------------------------------------------------------------------");
    }

    private void exibirTabelaResumoInternacoes(List<Internacao> lista) {
        if (lista.isEmpty()) {
            System.out.println("\n[i] Nenhuma internação encontrada para os critérios informados.");
            return;
        }
        System.out.println("\n-----------------------------------------------------------------------------------------------------------------");
        System.out.printf("%-5s | %-14s | %-18s | %-8s | %-10s | %-10s | %-11s | %-13s%n",
                "CÓD.", "ANIMAL", "TUTOR", "BAIA", "ENTRADA", "SAÍDA", "STATUS", "TOTAL (R$)");
        System.out.println("-----------------------------------------------------------------------------------------------------------------");
        for (Internacao i : lista) {
            String saidaStr = (i.getDataSaida() != null) ? i.getDataSaida().format(FMT_DATA_EXIBICAO) : "Em aberto";
            System.out.printf(LOCALE_BR, "%-5d | %-14s | %-18s | %-8s | %-10s | %-10s | %-11s | R$ %10.2f%n",
                    i.getCodigo(),
                    truncar(i.getAnimal().getNome(), 14),
                    truncar(i.getAnimal().getNomeTutor(), 18),
                    i.getBaia().getIdentificacao(),
                    i.getDataEntrada().format(FMT_DATA_EXIBICAO),
                    saidaStr,
                    i.getStatus().name(),
                    i.getValorTotalFaturado());
        }
        System.out.println("-----------------------------------------------------------------------------------------------------------------");
    }

    private void oferecerDetalhamentoProntuario(List<Internacao> resultados) throws SQLException {
        while (true) {
            String entrada = lerLinha(
                    "Digite o código de uma internação listada para detalhar o prontuário completo (ou Enter para voltar): ");
            if (entrada.isBlank()) {
                return;
            }
            try {
                long cod = Long.parseLong(entrada.trim());
                boolean pertenceLista = false;
                for (Internacao item : resultados) {
                    if (item.getCodigo() == cod) {
                        pertenceLista = true;
                        break;
                    }
                }
                if (!pertenceLista) {
                    System.out.println("[!] Informe um código presente na listagem acima.");
                    continue;
                }
                Optional<Internacao> opt = internacaoDAO.buscarPorCodigo(cod);
                if (opt.isPresent()) {
                    exibirProntuarioDetalhado(opt.get());
                } else {
                    System.out.println("[!] Internação não encontrada.");
                }
            } catch (NumberFormatException e) {
                System.out.println("[!] Código inválido.");
            }
        }
    }

    private void exibirProntuarioDetalhado(Internacao i) {
        Animal a = i.getAnimal();
        Baia b = i.getBaia();
        String saidaCompleta = (i.getDataSaida() != null && i.getHoraSaida() != null)
                ? i.getDataSaida().format(FMT_DATA_EXIBICAO) + " às " + i.getHoraSaida().format(FMT_HORA_EXIBICAO)
                : "Em aberto (Paciente internado)";

        System.out.println("\n================================================================================");
        System.out.printf("                 PRONTUÁRIO CLÍNICO E FINANCEIRO — INTERNAÇÃO #%d%n", i.getCodigo());
        System.out.println("================================================================================");
        System.out.printf("Status          : %s%n", i.getStatus().name());
        System.out.printf("Veterinário     : %s%n", i.getVeterinarioResponsavel());
        System.out.printf(LOCALE_BR, "Animal          : #%d - %s | Espécie/Porte: %s (Fator: %.1f) | Situação: %s%n",
                a.getCodigo(), a.getNome(), a.getEspeciePorte().name(),
                a.getEspeciePorte().getFatorComplexidade(), a.getSituacao().name());
        System.out.printf("Tutor           : %s | CPF: %s | Contato: %s%n",
                a.getNomeTutor(), a.getCpfTutor(), a.getContatoTutor());
        System.out.printf(LOCALE_BR, "Baia / Leito    : #%d - %s | Tipo: %s (Diária: R$ %.2f) | Ocupada: %s%n",
                b.getCodigo(), b.getIdentificacao(), b.getTipo().name(),
                b.getTipo().getValorDiariaBase(), b.isOcupada() ? "SIM" : "NÃO");
        System.out.printf("Data/Hora Entr. : %s às %s%n",
                i.getDataEntrada().format(FMT_DATA_EXIBICAO), i.getHoraEntrada().format(FMT_HORA_EXIBICAO));
        System.out.printf("Data/Hora Saída : %s%n", saidaCompleta);
        System.out.printf(LOCALE_BR, "Estadia         : %d diária(s) -> R$ %.2f%n",
                i.calcularDiasInternado(), i.calcularCusto());
        System.out.println("--------------------------------------------------------------------------------");
        System.out.printf("PROCEDIMENTOS REALIZADOS NO PRONTUÁRIO (%d registro(s)):%n", i.getProcedimentos().size());

        if (i.getProcedimentos().isEmpty()) {
            System.out.println("  (Nenhum procedimento lançado nesta internação)");
        } else {
            for (ProcedimentoRealizado p : i.getProcedimentos()) {
                System.out.printf(LOCALE_BR, "  #%d %s%n", p.getCodigo(), p.gerarLinhaFatura());
            }
        }

        List<Faturavel> itens = new ArrayList<>();
        itens.add(i);
        itens.addAll(i.getProcedimentos());
        double somaCalculada = 0.0;
        for (Faturavel item : itens) {
            somaCalculada += item.calcularCusto();
        }

        System.out.println("--------------------------------------------------------------------------------");
        if (i.getStatus() == StatusInternacao.ATIVA) {
            System.out.printf(LOCALE_BR, "Total Faturado (Encerramento) : R$ %.2f (Conta ainda aberta)%n",
                    i.getValorTotalFaturado());
            System.out.printf(LOCALE_BR, "Parcial Estimada até o momento: R$ %.2f%n", somaCalculada);
        } else {
            System.out.printf(LOCALE_BR, "VALOR TOTAL FATURADO          : R$ %.2f%n", i.getValorTotalFaturado());
        }
        System.out.println("================================================================================");
    }

    private Internacao selecionarInternacaoDaLista(List<Internacao> lista, String prompt) {
        while (true) {
            String entrada = lerLinha(prompt);
            if (entrada.isBlank()) {
                return null;
            }
            try {
                long cod = Long.parseLong(entrada.trim());
                for (Internacao i : lista) {
                    if (i.getCodigo() == cod) {
                        return i;
                    }
                }
                System.out.println("[!] O código informado não está entre as internações ATIVAS listadas.");
            } catch (NumberFormatException e) {
                System.out.println("[!] Código numérico inválido.");
            }
        }
    }

    // =========================================================================
    // SELETORES DE ENUMERAÇÕES E UTILITÁRIOS DE ENTRADA
    // =========================================================================

    private EspeciePorte escolherEspeciePorte(EspeciePorte atual) {
        EspeciePorte[] valores = EspeciePorte.values();
        while (true) {
            System.out.println("Espécie / Porte:");
            for (int i = 0; i < valores.length; i++) {
                System.out.printf(LOCALE_BR, "  %d - %s (Fator de Complexidade: %.1f)%n",
                        i + 1, valores[i].name(), valores[i].getFatorComplexidade());
            }
            String prompt = (atual == null)
                    ? "Escolha a espécie/porte (1-" + valores.length + "): "
                    : "Escolha a espécie/porte (1-" + valores.length + ") [Enter para manter " + atual.name() + "]: ";
            String entrada = lerLinha(prompt);
            if (atual != null && entrada.isBlank()) {
                return atual;
            }
            try {
                int idx = Integer.parseInt(entrada.trim());
                if (idx >= 1 && idx <= valores.length) {
                    return valores[idx - 1];
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("[!] Opção inválida.");
        }
    }

    private TipoBaia escolherTipoBaia(TipoBaia atual) {
        TipoBaia[] valores = TipoBaia.values();
        while (true) {
            System.out.println("Tipo da Baia:");
            for (int i = 0; i < valores.length; i++) {
                System.out.printf(LOCALE_BR, "  %d - %s (Diária Base: R$ %.2f)%n",
                        i + 1, valores[i].name(), valores[i].getValorDiariaBase());
            }
            String prompt = (atual == null)
                    ? "Escolha o tipo da baia (1-" + valores.length + "): "
                    : "Escolha o tipo da baia (1-" + valores.length + ") [Enter para manter " + atual.name() + "]: ";
            String entrada = lerLinha(prompt);
            if (atual != null && entrada.isBlank()) {
                return atual;
            }
            try {
                int idx = Integer.parseInt(entrada.trim());
                if (idx >= 1 && idx <= valores.length) {
                    return valores[idx - 1];
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("[!] Opção inválida.");
        }
    }

    private TipoBaia escolherFiltroOpcionalTipoBaia() {
        TipoBaia[] valores = TipoBaia.values();
        while (true) {
            System.out.println("Filtrar por Tipo de Baia:");
            System.out.println("  0 - Todos os tipos");
            for (int i = 0; i < valores.length; i++) {
                System.out.printf(LOCALE_BR, "  %d - %s (Diária R$ %.2f)%n",
                        i + 1, valores[i].name(), valores[i].getValorDiariaBase());
            }
            int op = lerInteiro("Opção (0-" + valores.length + "): ");
            if (op == 0) {
                return null;
            }
            if (op >= 1 && op <= valores.length) {
                return valores[op - 1];
            }
            System.out.println("[!] Opção inválida.");
        }
    }

    private TipoProcedimento escolherTipoProcedimento() {
        TipoProcedimento[] valores = TipoProcedimento.values();
        while (true) {
            System.out.println("Tipo de Procedimento:");
            for (int i = 0; i < valores.length; i++) {
                System.out.printf(LOCALE_BR, "  %d - %s (Taxa Fixa de Insumos: R$ %.2f)%n",
                        i + 1, valores[i].name(), valores[i].getTaxaInsumosFixa());
            }
            int op = lerInteiro("Escolha o tipo (1-" + valores.length + "): ");
            if (op >= 1 && op <= valores.length) {
                return valores[op - 1];
            }
            System.out.println("[!] Opção inválida.");
        }
    }

    private StatusInternacao escolherDesfechoEncerramento() {
        while (true) {
            System.out.println("Selecione o desfecho clínico do encerramento:");
            System.out.println("  1 - ALTA_MEDICA");
            System.out.println("  2 - OBITO");
            int op = lerInteiro("Desfecho (1 ou 2): ");
            if (op == 1) {
                return StatusInternacao.ALTA_MEDICA;
            }
            if (op == 2) {
                return StatusInternacao.OBITO;
            }
            System.out.println("[!] Opção inválida. Escolha 1 (ALTA_MEDICA) ou 2 (OBITO).");
        }
    }

    private LocalDate[] lerPeriodoOpcional(String rotulo) {
        while (true) {
            LocalDate inicio = lerDataOpcional("Data inicial de " + rotulo + " (dd/MM/yyyy) [Enter para omitir]: ");
            LocalDate fim = lerDataOpcional("Data final de " + rotulo + " (dd/MM/yyyy) [Enter para omitir]: ");
            if (inicio != null && fim != null && fim.isBefore(inicio)) {
                System.out.println("[!] A data final não pode ser anterior à data inicial.");
                continue;
            }
            return new LocalDate[]{inicio, fim};
        }
    }

    private LocalDate lerDataOpcional(String prompt) {
        while (true) {
            String texto = lerLinha(prompt);
            if (texto.isBlank()) {
                return null;
            }
            try {
                return LocalDate.parse(texto.trim(), FMT_DATA_ENTRADA);
            } catch (DateTimeParseException e) {
                System.out.println("[!] Data inválida. Utilize o formato dd/MM/yyyy (ex: 10/12/2026) ou deixe em branco.");
            }
        }
    }

    private String lerLinha(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            System.out.println("\nFim da entrada detectado. Encerrando o Sistema VetCare.");
            System.exit(0);
        }
        return scanner.nextLine();
    }

    private String lerTextoObrigatorio(String prompt, int tamanhoMaximo) {
        while (true) {
            String valor = lerLinha(prompt).trim();
            if (valor.isEmpty()) {
                System.out.println("[!] Este campo é obrigatório.");
                continue;
            }
            if (valor.length() > tamanhoMaximo) {
                System.out.printf("[!] O texto deve ter no máximo %d caracteres (digitado: %d).%n",
                        tamanhoMaximo, valor.length());
                continue;
            }
            return valor;
        }
    }

    private String lerTextoOpcionalComPadrao(String rotulo, String valorAtual, int tamanhoMaximo) {
        while (true) {
            String valor = lerLinha(String.format("%s [%s]: ", rotulo, valorAtual)).trim();
            if (valor.isEmpty()) {
                return valorAtual;
            }
            if (valor.length() > tamanhoMaximo) {
                System.out.printf("[!] O texto deve ter no máximo %d caracteres.%n", tamanhoMaximo);
                continue;
            }
            return valor;
        }
    }

    private int lerInteiro(String prompt) {
        while (true) {
            String entrada = lerLinha(prompt).trim();
            try {
                return Integer.parseInt(entrada);
            } catch (NumberFormatException e) {
                System.out.println("[!] Digite um número inteiro válido.");
            }
        }
    }

    private long lerLongPositivo(String prompt) {
        while (true) {
            String entrada = lerLinha(prompt).trim();
            try {
                long valor = Long.parseLong(entrada);
                if (valor > 0) {
                    return valor;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("[!] Digite um código numérico inteiro positivo.");
        }
    }

    private double lerDoubleNaoNegativo(String prompt) {
        while (true) {
            String entrada = lerLinha(prompt).trim().replace(",", ".");
            try {
                double valor = Double.parseDouble(entrada);
                if (!Double.isNaN(valor) && !Double.isInfinite(valor) && valor >= 0.0) {
                    return valor;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("[!] Digite um valor numérico válido maior ou igual a zero (ex: 150,00).");
        }
    }

    private boolean confirmar(String prompt) {
        while (true) {
            String resp = lerLinha(prompt).trim().toUpperCase();
            if ("S".equals(resp) || "SIM".equals(resp)) {
                return true;
            }
            if ("N".equals(resp) || "NAO".equals(resp) || "NÃO".equals(resp)) {
                return false;
            }
            System.out.println("[!] Responda com S (Sim) ou N (Não).");
        }
    }

    private static String truncar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        if (texto.length() <= max) {
            return texto;
        }
        return texto.substring(0, max - 1) + "…";
    }
}
