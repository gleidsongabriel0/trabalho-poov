package vetcare.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ProcedimentoRealizado implements Faturavel {
    private static final Locale LOCALE_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FMT_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Long codigo;
    private final TipoProcedimento tipo;
    private final String descricao;
    private final LocalDateTime dataHora;
    private final double valorBase;
    private final double fatorAnimal;

    public ProcedimentoRealizado(TipoProcedimento tipo, String descricao, LocalDateTime dataHora,
                                 double valorBase, double fatorAnimal) {
        this(null, tipo, descricao, dataHora, valorBase, fatorAnimal, false);
    }

    public ProcedimentoRealizado(Long codigo, TipoProcedimento tipo, String descricao, LocalDateTime dataHora,
                                 double valorBase, double fatorAnimal) {
        this(codigo, tipo, descricao, dataHora, valorBase, fatorAnimal, true);
    }

    private ProcedimentoRealizado(Long codigo, TipoProcedimento tipo, String descricao, LocalDateTime dataHora,
                                  double valorBase, double fatorAnimal, boolean exigirCodigo) {
        if (exigirCodigo && codigo == null) {
            throw new IllegalArgumentException("O código do procedimento reconstruído não pode ser nulo.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo de procedimento é obrigatório.");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("A descrição do procedimento é obrigatória.");
        }
        if (descricao.trim().length() > 200) {
            throw new IllegalArgumentException("A descrição deve ter no máximo 200 caracteres.");
        }
        if (dataHora == null) {
            throw new IllegalArgumentException("A data/hora do procedimento é obrigatória.");
        }
        if (valorBase < 0) {
            throw new IllegalArgumentException("O valor base do procedimento não pode ser negativo.");
        }
        if (fatorAnimal <= 0) {
            throw new IllegalArgumentException("O fator de complexidade do animal deve ser positivo.");
        }
        this.codigo = codigo;
        this.tipo = tipo;
        this.descricao = descricao.trim();
        this.dataHora = dataHora;
        this.valorBase = valorBase;
        this.fatorAnimal = fatorAnimal;
    }

    @Override
    public double calcularCusto() {
        return (valorBase * fatorAnimal) + tipo.getTaxaInsumosFixa();
    }

    @Override
    public String gerarLinhaFatura() {
        return String.format(
                LOCALE_BR,
                "[%s] %-13s | %s (Base: R$ %.2f x Fator %.1f + Insumos: R$ %.2f) -> R$ %.2f",
                dataHora.format(FMT_DATA_HORA),
                tipo.name(),
                descricao,
                valorBase,
                fatorAnimal,
                tipo.getTaxaInsumosFixa(),
                calcularCusto()
        );
    }

    public Long getCodigo() {
        return codigo;
    }

    public TipoProcedimento getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public double getValorBase() {
        return valorBase;
    }

    public double getFatorAnimal() {
        return fatorAnimal;
    }
}
