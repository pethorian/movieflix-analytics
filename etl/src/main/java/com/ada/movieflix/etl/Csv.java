package com.ada.movieflix.etl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

final class Csv {

    private Csv() { }

    /** Lê o arquivo com cabeçalho; fonte ainda não ingerida equivale a uma fonte vazia. */
    static List<Map<String, String>> ler(Path arquivo) throws IOException {
        if (!Files.exists(arquivo)) return List.of();
        var formato = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (var parser = formato.parse(Files.newBufferedReader(arquivo))) {
            return parser.stream().map(CSVRecord::toMap).toList();
        }
    }

    static void gravar(Path arquivo, String[] cabecalho, List<Object[]> linhas) throws IOException {
        Files.createDirectories(arquivo.getParent());
        var formato = CSVFormat.DEFAULT.builder().setHeader(cabecalho).setRecordSeparator('\n').get();
        try (var saida = Files.newBufferedWriter(arquivo); var printer = formato.print(saida)) {
            for (Object[] linha : linhas) printer.printRecord(linha);
        }
    }
}
