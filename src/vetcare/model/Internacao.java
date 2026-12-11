package vetcare.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class Internacao implements Faturavel {
    private static final Locale LOCALE_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Long codigo;
    private final Animal animal;
    private final Baia baia;
    private final String veterinarioResponsavel;
    private final LocalDate dataEntrada;
    private final LocalTime horaEntrada;
    private LocalDate dataSaida;
    private LocalTime horaSaida;
    private StatusInternacao status;
    private double valorTotalFaturado;
    private final List<ProcedimentoRealizado> procedimentos;

    public Internacao(Animal animal, Baia baia, String veterinarioResponsavel) {
        if (animal == null) {
            throw new IllegalArgumentException("O animal é obrigatório para abrir uma internação.");
        }
        if (animal.getSituacao() != SituacaoCadastro.ATIVO) {
            throw new IllegalStateException("Somente animais com cadastro ATIVO podem ser internados.");
        }
        if (baia == null) {
            throw new IllegalArgumentException("A baia é obrigatória para abrir uma internação.");
        }
        if (baia.getSituacao() != SituacaoCadastro.ATIVO || baia.isOcupada()) {
            throw new IllegalStateException("A baia escolhida deve estar ATIVA e livre.");
        }
        if (veterinarioResponsavel == null || veterinarioResponsavel.isBlank()) {
            throw new IllegalArgumentException("O nome do veterinário responsável é obrigatório.");
        }
        this.codigo = null;
        this.animal = animal;
        this.baia = baia;
        this.veterinarioResponsavel = veterinarioResponsavel.trim();
        this.dataEntrada = LocalDate.now();
        this.horaEntrada = LocalTime.now().withNano(0);
        this.dataSaida = null;
        this.horaSaida = null;
        this.status = StatusInternacao.ATIVA;
        this.valorTotalFaturado = 0.0;
        this.procedimentos = new ArrayList<>();
        this.baia.ocupar();
    }

    public Internacao(Long codigo, Animal animal, Baia baia, String veterinarioResponsavel,
                      LocalDate dataEntrada, LocalTime horaEntrada, LocalDate dataSaida,
                      LocalTime horaSaida, StatusInternacao status, double valorTotalFaturado,
                      List<ProcedimentoRealizado> procedimentos) {
        if (codigo == null) {
            throw new IllegalArgumentException("O código da internação reconstruída não pode ser nulo.");
        }
        if (animal == null || baia == null) {
            throw new IllegalArgumentException("Animal e Baia são obrigatórios na reconstrução da internação.");
        }
        if (veterinarioResponsavel == null || veterinarioResponsavel.isBlank()) {
            throw new IllegalArgumentException("O veterinário responsável é obrigatório.");
        }
        if (dataEntrada == null || horaEntrada == null || status == null) {
            throw new IllegalArgumentException("Data/hora de entrada e status são obrigatórios.");
        }
        this.codigo = codigo;
        this.animal = animal;
        this.baia = baia;
        this.veterinarioResponsavel = veterinarioResponsavel.trim();
        this.dataEntrada = dataEntrada;
        this.horaEntrada = horaEntrada;
        this.dataSaida = dataSaida;
        this.horaSaida = horaSaida;
        this.status = status;
        this.valorTotalFaturado = valorTotalFaturado;
        this.procedimentos = (procedimentos == null) ? new ArrayList<>() : new ArrayList<>(procedimentos);
    }

    public void adicionarProcedimento(ProcedimentoRealizado p) {
        if (this.status != StatusInternacao.ATIVA) {
            throw new IllegalStateException("Não é permitido adicionar procedimentos a uma internação já encerrada.");
        }
        if (p == null) {
            throw new IllegalArgumentException("O procedimento realizado não pode ser nulo.");
        }
        this.procedimentos.add(p);
    }

    public int calcularDiasInternado() {
        LocalDate dataReferencia = (this.dataSaida != null) ? this.dataSaida : LocalDate.now();
        long diferencaDias = ChronoUnit.DAYS.between(this.dataEntrada, dataReferencia);
        return (diferencaDias <= 0) ? 1 : (int) diferencaDias;
    }

    @Override
    public double calcularCusto() {
        return calcularDiasInternado() * this.baia.getTipo().getValorDiariaBase();
    }

    @Override
    public String gerarLinhaFatura() {
        int dias = calcularDiasInternado();
        return String.format(
                LOCALE_BR,
                "[ESTADIA]        Baia %s (%s) | %d diária(s) x R$ %.2f -> R$ %.2f",
                baia.getIdentificacao(),
                baia.getTipo().name(),
                dias,
                baia.getTipo().getValorDiariaBase(),
                calcularCusto()
        );
    }

    public String fecharContaHospitalar(StatusInternacao desfecho) {
        if (this.status != StatusInternacao.ATIVA || this.dataSaida != null) {
            throw new IllegalStateException("Esta internação já se encontra encerrada e seu estado é imutável.");
        }
        if (desfecho == null || desfecho == StatusInternacao.ATIVA) {
            throw new IllegalArgumentException("O desfecho de encerramento deve ser ALTA_MEDICA ou OBITO.");
        }

        this.dataSaida = LocalDate.now();
        this.horaSaida = LocalTime.now().withNano(0);
        this.status = desfecho;
        if (this.baia.isOcupada()) {
            this.baia.liberar();
        }

        List<Faturavel> itensConta = new ArrayList<>();
        itensConta.add(this);
        itensConta.addAll(this.procedimentos);

        StringBuilder sb = new StringBuilder();
        sb.append("\n================================================================================\n");
        sb.append("                    DEMONSTRATIVO DE FATURA HOSPITALAR - VETCARE                \n");
        sb.append("================================================================================\n");
        sb.append(String.format("Internação Nº   : %s%n", (codigo != null ? codigo : "(Nova)")));
        sb.append(String.format(LOCALE_BR, "Paciente        : %s (%s - Fator %.1f)%n",
                animal.getNome(), animal.getEspeciePorte().name(), animal.getEspeciePorte().getFatorComplexidade()));
        sb.append(String.format("Tutor           : %s | CPF: %s | Contato: %s%n",
                animal.getNomeTutor(), animal.getCpfTutor(), animal.getContatoTutor()));
        sb.append(String.format(LOCALE_BR, "Baia / Leito    : %s (%s - Diária R$ %.2f)%n",
                baia.getIdentificacao(), baia.getTipo().name(), baia.getTipo().getValorDiariaBase()));
        sb.append(String.format("Veterinário     : %s%n", veterinarioResponsavel));
        sb.append(String.format("Entrada         : %s às %s%n",
                dataEntrada.format(FMT_DATA), horaEntrada.format(FMT_HORA)));
        sb.append(String.format("Saída           : %s às %s%n",
                dataSaida.format(FMT_DATA), horaSaida.format(FMT_HORA)));
        sb.append(String.format("Desfecho Clínico: %s%n", status.name()));
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("ITENS FATURÁVEIS (Estadia + Procedimentos Clínicos):\n");

        double somaTotal = 0.0;
        for (Faturavel item : itensConta) {
            sb.append("  • ").append(item.gerarLinhaFatura()).append("\n");
            somaTotal += item.calcularCusto();
        }
        this.valorTotalFaturado = somaTotal;

        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(String.format(LOCALE_BR, "VALOR TOTAL FATURADO: R$ %.2f%n", this.valorTotalFaturado));
        sb.append("================================================================================\n");

        return sb.toString();
    }

    public Long getCodigo() {
        return codigo;
    }

    public Animal getAnimal() {
        return animal;
    }

    public Baia getBaia() {
        return baia;
    }

    public String getVeterinarioResponsavel() {
        return veterinarioResponsavel;
    }

    public LocalDate getDataEntrada() {
        return dataEntrada;
    }

    public LocalTime getHoraEntrada() {
        return horaEntrada;
    }

    public LocalDate getDataSaida() {
        return dataSaida;
    }

    public LocalTime getHoraSaida() {
        return horaSaida;
    }

    public StatusInternacao getStatus() {
        return status;
    }

    public double getValorTotalFaturado() {
        return valorTotalFaturado;
    }

    public List<ProcedimentoRealizado> getProcedimentos() {
        return Collections.unmodifiableList(procedimentos);
    }
}
